package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.trStatic
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Self-update engine modeled on Udukkai's GitHub Releases updater + Android 12+ PackageInstaller.
 * Tracks stable (non-draft, non-prerelease) GitHub releases only.
 * Included strictly in `debug` and `release` builds (never in `playRelease`).
 */
object AppUpdate {
    private const val TAG = "IraUpdate"
    private const val CHECK_EVERY_MS = 24 * 60 * 60 * 1000L
    private const val RETRY_AFTER_MS = 60 * 60 * 1000L
    private const val PREFS_NAME = "bsnl_voice_update"
    private const val KEY_NEXT_CHECK = "next_check"
    private const val KEY_RELEASE = "release"
    private const val KEY_CHECKED_BY = "checked_by"
    private const val KEY_WIFI_PREFETCH = "wifi_prefetch"
    private const val KEY_LAST_CHECKED_MS = "last_checked_ms"
    private const val KEY_INSTALLING = "installing"
    private const val KEY_PROMPTED = "prompted"
    private const val CHANNEL_ID = "app_updates"
    internal const val ACTION_RESULT = "com.iraps.bsnl.kural.UPDATE_RESULT"

    val repoSlug: String get() = BuildConfig.GITHUB_RELEASES_REPO
    val releasesApiUrl: String get() = "https://api.github.com/repos/$repoSlug/releases?per_page=30"
    val releasesPageUrl: String get() = "https://github.com/$repoSlug/releases"

    data class Release(
        val version: String,
        val apkUrl: String,
        val size: Long,
        val sha256: String?,
        val htmlUrl: String = "",
        val notes: List<ReleaseNotes> = emptyList()
    )

    data class ReleaseNotes(val version: String, val body: String) {
        val sections by lazy { parseNotes(body) }
    }

    data class NoteSection(val title: String?, val items: List<String>)

    enum class Phase { Ready, Downloading, Installing, Failed }

    var available by mutableStateOf<Release?>(null)
        private set
    val availableVersion: String? get() = available?.version
    var phase by mutableStateOf(Phase.Ready)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var checking by mutableStateOf(false)
        private set
    var wifiAutoDownload by mutableStateOf(true)
        private set
    var lastCheckedMs by mutableStateOf(0L)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set

    internal var dismissedBannerVersion by mutableStateOf<String?>(null)

    private lateinit var app: Context
    private lateinit var prefs: SharedPreferences
    private val scope = MainScope()
    private var download: Deferred<File?>? = null
    private var downloadVersion: String? = null
    private var awaitingPermission = false
    private var startedActivities = 0
    private var callbacksRegistered = false
    private var autoTried: String? = null

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        wifiAutoDownload = prefs.getBoolean(KEY_WIFI_PREFETCH, true)
        lastCheckedMs = prefs.getLong(KEY_LAST_CHECKED_MS, 0L)

        available = savedRelease()?.takeIf { isNewer(it.version) }
        val keep = available?.let { apkFile(it).name }
        dir().listFiles()?.forEach { if (it.name != keep) it.delete() }

        if (!callbacksRegistered) {
            callbacksRegistered = true
            (app as Application).registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
                override fun onActivityStarted(activity: Activity) { startedActivities++ }
                override fun onActivityStopped(activity: Activity) {
                    startedActivities = (startedActivities - 1).coerceAtLeast(0)
                    if (startedActivities == 0) {
                        scope.launch {
                            delay(1500)
                            autoInstallIfIdle()
                        }
                    }
                }
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            })
        }
    }

    fun updateWifiAutoDownload(enabled: Boolean) {
        if (!::prefs.isInitialized) return
        wifiAutoDownload = enabled
        prefs.edit().putBoolean(KEY_WIFI_PREFETCH, enabled).apply()
    }

    fun openUpdateScreen(context: Context) {
        context.startActivity(Intent(context, SoftwareUpdateActivity::class.java))
    }

    fun checkIfDue() = check(force = false)

    fun checkNow() {
        dismissedBannerVersion = null
        check(force = true)
    }

    private fun check(force: Boolean) {
        if (!::app.isInitialized) return
        val newInstall = prefs.getString(KEY_CHECKED_BY, null) != BuildConfig.VERSION_NAME
        if (checking || (!force && !newInstall && System.currentTimeMillis() < prefs.getLong(KEY_NEXT_CHECK, 0L))) {
            return
        }
        checking = true
        lastError = null
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { fetchLatest() } }
            checking = false
            val now = System.currentTimeMillis()

            result.onFailure { err ->
                Log.w(TAG, "Update check failed (${err.message}); retry in 1h")
                lastError = err.message ?: "Could not reach GitHub"
                prefs.edit()
                    .putLong(KEY_NEXT_CHECK, now + RETRY_AFTER_MS)
                    .putString(KEY_CHECKED_BY, BuildConfig.VERSION_NAME)
                    .apply()
                return@launch
            }

            val latest = result.getOrNull()
            lastCheckedMs = now
            prefs.edit()
                .putLong(KEY_NEXT_CHECK, now + CHECK_EVERY_MS)
                .putLong(KEY_LAST_CHECKED_MS, now)
                .putString(KEY_CHECKED_BY, BuildConfig.VERSION_NAME)
                .apply {
                    if (latest != null) putString(KEY_RELEASE, latest.toJson()) else remove(KEY_RELEASE)
                }
                .apply()

            val newer = latest?.takeIf { isNewer(it.version) }
            Log.i(TAG, "Check [RELEASE]: latest=${latest?.version ?: "none"}, current=${BuildConfig.VERSION_NAME}")
            if (phase == Phase.Downloading || phase == Phase.Installing) return@launch
            if (newer != available) {
                available = newer
                phase = Phase.Ready
            }
            if (newer != null && wifiAutoDownload && !isMetered()) {
                val ready = apkFor(newer)
                scope.launch {
                    ready.await()
                    autoInstallIfIdle()
                }
            }
        }
    }

    private fun canUpdateSilently(): Boolean = Build.VERSION.SDK_INT >= 31 && runCatching {
        app.packageManager.canRequestPackageInstalls() &&
            app.packageManager.getInstallSourceInfo(app.packageName).installingPackageName == app.packageName
    }.getOrDefault(false)

    private fun autoInstallIfIdle() {
        val release = available ?: return
        if (!wifiAutoDownload || startedActivities > 0 || phase != Phase.Ready || autoTried == release.version) return
        if (isMetered() || !canUpdateSilently()) return
        autoTried = release.version
        Log.i(TAG, "Installing ${release.version} in background")
        install(app)
    }

    fun install(context: Context) {
        val release = available ?: return
        if (phase == Phase.Downloading || phase == Phase.Installing) return
        if (!app.packageManager.canRequestPackageInstalls()) {
            awaitingPermission = true
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        phase = Phase.Downloading
        scope.launch {
            val apk = apkFor(release).await()
            if (apk == null) {
                phase = Phase.Failed
                return@launch
            }
            phase = Phase.Installing
            runCatching { withContext(Dispatchers.IO) { commit(apk, release) } }.onFailure {
                Log.w(TAG, "Install failed to start: ${it.message}", it)
                phase = Phase.Failed
            }
        }
    }

    fun onWindowResumed(context: Context) {
        if (!awaitingPermission) return
        awaitingPermission = false
        if (::app.isInitialized && app.packageManager.canRequestPackageInstalls()) {
            install(context)
        }
    }

    internal fun onInstallResult(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                if (startedActivities == 0) {
                    val session = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
                    if (session >= 0) runCatching { context.packageManager.packageInstaller.abandonSession(session) }
                    prefs.edit().remove(KEY_INSTALLING).remove(KEY_PROMPTED).apply()
                    phase = Phase.Ready
                    return
                }
                val confirm = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirm == null) {
                    phase = Phase.Failed
                    return
                }
                prefs.edit().putBoolean(KEY_PROMPTED, true).apply()
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                prefs.edit().remove(KEY_INSTALLING).remove(KEY_PROMPTED).apply()
                phase = Phase.Ready
            }
            else -> {
                Log.w(TAG, "Install failed ($status): ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                prefs.edit().remove(KEY_INSTALLING).remove(KEY_PROMPTED).apply()
                phase = Phase.Failed
            }
        }
    }

    internal fun onUpdated(context: Context) {
        if (!::prefs.isInitialized) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        val version = prefs.getString(KEY_INSTALLING, null) ?: return
        val prompted = prefs.getBoolean(KEY_PROMPTED, false)
        prefs.edit().remove(KEY_INSTALLING).remove(KEY_PROMPTED).apply()
        Log.i(TAG, "Updated successfully to ${BuildConfig.VERSION_NAME} (installed $version)")
        if (prompted || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "App updates", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bsnl_sip)
            .setColor(0xFF0EBB4D.toInt())
            .setContentTitle("${K.appName.trStatic()} v${BuildConfig.VERSION_NAME}")
            .setContentText(K.updateInstalledToast.trStatic())
            .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .setSilent(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(9002, notification) }
    }

    private fun fetchLatest(): Release? {
        val conn = (URL(releasesApiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "BSNLVoice/${BuildConfig.VERSION_NAME}")
            connectTimeout = 15000
            readTimeout = 15000
        }
        try {
            conn.connect()
            val code = conn.responseCode
            if (code == 404) {
                error("No published GitHub releases yet ($repoSlug)")
            }
            if (code !in 200..299) {
                error("GitHub HTTP $code")
            }
            val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
            return parseReleases(JSONArray(jsonStr), BuildConfig.VERSION_NAME, BuildConfig.FLAVOR)
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseReleases(json: JSONArray, current: String, flavor: String): Release? {
        val published = (0 until json.length()).map { json.getJSONObject(it) }
            .filter { !it.optBoolean("draft") && !it.optBoolean("prerelease") }
            .filter { obj -> !isPrereleaseTag(obj.optString("tag_name").removePrefix("v")) }

        val latest = published.mapNotNull { parseRelease(it, flavor) }
            .maxWithOrNull { a, b -> compareVersions(a.version, b.version) } ?: return null

        val notes = published
            .map { ReleaseNotes(it.optString("tag_name").removePrefix("v"), it.optString("body")) }
            .filter { compareVersions(it.version, current) > 0 && compareVersions(it.version, latest.version) <= 0 }
            .filter { it.sections.isNotEmpty() || it.body.isNotBlank() }
            .sortedWith { a, b -> compareVersions(b.version, a.version) }

        return latest.copy(notes = notes)
    }

    internal fun parseRelease(json: JSONObject, flavor: String): Release? {
        val version = json.optString("tag_name").removePrefix("v").ifBlank { return null }
        val assets = json.optJSONArray("assets") ?: return null
        val files = (0 until assets.length()).map { assets.getJSONObject(it) }
        val idx = pickApkIndex(files.map { it.optString("name") }, flavor) ?: return null
        val apk = files[idx]
        return Release(
            version = version,
            apkUrl = apk.optString("browser_download_url").ifBlank { return null },
            size = apk.optLong("size"),
            sha256 = apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
            htmlUrl = json.optString("html_url"),
            notes = listOf(ReleaseNotes(version, json.optString("body"))).filter { it.sections.isNotEmpty() }
        )
    }

    /** Strictly match the current flavor's APK so a `personal` phone never receives a `public` APK or vice versa. */
    private fun pickApkIndex(names: List<String>, flavor: String): Int? {
        val tokens = when (flavor.lowercase()) {
            "personal" -> listOf("personal", "firebase", "internal")
            "public", "github" -> listOf("public", "github")
            else -> return null
        }
        val match = names.indexOfFirst { raw ->
            val lower = raw.lowercase()
            lower.endsWith(".apk") && tokens.any { lower.contains(it) }
        }
        return if (match >= 0) match else null
    }

    private fun isPrereleaseTag(version: String): Boolean {
        val lower = version.lowercase()
        return lower.contains("-beta") || lower.contains("-dev") || lower.contains("-alpha") || lower.contains("-rc")
    }

    internal fun parseNotes(body: String): List<NoteSection> {
        val sections = mutableListOf<NoteSection>()
        var title: String? = null
        val items = mutableListOf<String>()
        fun flush() {
            if (items.isNotEmpty()) sections += NoteSection(title, items.toList())
            items.clear()
        }
        for (raw in body.lineSequence()) {
            val line = raw.trim()
            if (line == "---") break
            when {
                line.startsWith("#") -> {
                    flush()
                    title = plain(line.trimStart('#').trim()).ifBlank { null }
                }
                line.startsWith("- ") || line.startsWith("* ") -> items += plain(line.substring(2).trim())
                line.isNotEmpty() && items.isNotEmpty() && raw.startsWith("  ") -> {
                    items[items.lastIndex] = items[items.lastIndex] + " " + plain(line)
                }
            }
        }
        flush()
        return sections
    }

    private fun plain(markdown: String) = markdown
        .replace(Regex("""\[([^\]]+)]\([^)]*\)"""), "$1")
        .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
        .replace(Regex("""`([^`]+)`"""), "$1")

    internal fun compareVersions(a: String, b: String): Int {
        val x = a.substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }

    private fun isNewer(version: String) = compareVersions(version, BuildConfig.VERSION_NAME) > 0
    private fun isMetered() = app.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered != false

    private fun apkFor(release: Release): Deferred<File?> {
        download?.takeIf { it.isActive && downloadVersion == release.version }?.let { return it }
        downloadVersion = release.version
        return scope.async(Dispatchers.IO) {
            runCatching { downloadApk(release) }
                .onFailure { Log.w(TAG, "Download of ${release.version} failed: ${it.message}") }
                .getOrNull()
        }.also { download = it }
    }

    private fun downloadApk(release: Release): File {
        val file = apkFile(release)
        if (file.length() == release.size && (release.sha256 == null || file.sha256() == release.sha256)) {
            progress = 1f
            return file
        }
        progress = 0f
        val part = File(dir(), file.name + ".part")
        if (part.exists()) part.delete()

        var currentUrl = release.apkUrl
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "BSNLVoice/${BuildConfig.VERSION_NAME}")
                connectTimeout = 30000
                readTimeout = 30000
            }
            conn.connect()
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location") ?: error("Redirect without Location")
                conn.disconnect()
                currentUrl = location
                redirects++
                if (redirects > 5) error("Too many redirects")
            } else {
                check(code in 200..299) { "HTTP $code from $currentUrl" }
                break
            }
        }

        val total = release.size.takeIf { it > 0 } ?: conn.contentLength.toLong()
        val digest = MessageDigest.getInstance("SHA-256")
        var read = 0L
        try {
            part.outputStream().use { out ->
                conn.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        digest.update(buffer, 0, n)
                        read += n
                        if (total > 0) progress = (read.toFloat() / total).coerceIn(0f, 1f)
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        check(release.size <= 0 || read == release.size) { "Received $read bytes, expected ${release.size}" }
        release.sha256?.let { check(digest.digest().hex() == it) { "SHA-256 mismatch" } }
        check(part.renameTo(file)) { "Failed to rename ${part.name}" }
        return file
    }

    private fun isThisApp(apk: File): Boolean =
        app.packageManager.getPackageArchiveInfo(apk.path, 0)?.packageName == app.packageName

    private fun commit(apk: File, release: Release) {
        if (!isThisApp(apk)) {
            apk.delete()
            error("${apk.name} is not an APK of ${app.packageName}")
        }
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        val session = installer.openSession(id)
        try {
            session.openWrite("bsnl_voice_update.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            prefs.edit().putString(KEY_INSTALLING, release.version).putBoolean(KEY_PROMPTED, false).commit()
            val result = Intent(app, UpdateReceiver::class.java).setAction(ACTION_RESULT)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            session.commit(PendingIntent.getBroadcast(app, id, result, flags).intentSender)
            session.close()
        } catch (e: Exception) {
            session.abandon()
            throw e
        }
    }

    private fun dir() = File(app.cacheDir, "update").apply { mkdirs() }
    private fun apkFile(release: Release) = File(dir(), "BSNLVoice-${release.version}.apk")

    private fun savedRelease(): Release? = prefs.getString(KEY_RELEASE, null)?.let {
        runCatching {
            val o = JSONObject(it)
            val notes = o.optJSONArray("notes") ?: JSONArray()
            Release(
                version = o.getString("version"),
                apkUrl = o.getString("url"),
                size = o.getLong("size"),
                sha256 = o.optString("sha256").ifBlank { null },
                htmlUrl = o.optString("htmlUrl"),
                notes = (0 until notes.length()).map { i ->
                    notes.getJSONObject(i).let { n -> ReleaseNotes(n.getString("version"), n.getString("body")) }
                }
            )
        }.getOrNull()
    }

    private fun Release.toJson(): String = JSONObject().apply {
        put("version", version)
        put("url", apkUrl)
        put("size", size)
        put("sha256", sha256 ?: "")
        put("htmlUrl", htmlUrl)
        put("notes", JSONArray().apply {
            notes.forEach { put(JSONObject().apply { put("version", it.version); put("body", it.body) }) }
        })
    }.toString()

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().hex()
    }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}

class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AppUpdate.ACTION_RESULT -> AppUpdate.onInstallResult(context, intent)
            Intent.ACTION_MY_PACKAGE_REPLACED -> AppUpdate.onUpdated(context)
        }
    }
}
