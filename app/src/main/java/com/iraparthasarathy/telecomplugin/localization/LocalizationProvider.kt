package com.iraparthasarathy.telecomplugin.localization

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.elvan.navil.GlobalHeaderState
import com.elvan.navil.NavilText
import com.elvan.navil.NavilTheme
import com.iraparthasarathy.telecomplugin.BuildConfig
import com.iraparthasarathy.telecomplugin.localization.language_keys.en
import com.iraparthasarathy.telecomplugin.localization.language_keys.ta
import com.iraparthasarathy.telecomplugin.localization.language_keys.taLatn
import java.util.Locale

/**
 * Supported UI languages matching Udukkai: System, Tamil (`ta`),
 * Tamil Latin / Tanglish (`ta-Latn`), and English (`en`).
 */
enum class AppLang(val code: String) {
    SYSTEM("system"),
    TAMIL("ta"),
    TAMIL_LATIN("ta-Latn"),
    ENGLISH("en");

    fun resolve(): AppLang = when (this) {
        SYSTEM -> fromDeviceLocale()
        TAMIL -> TAMIL
        TAMIL_LATIN -> TAMIL_LATIN
        ENGLISH -> ENGLISH
    }

    val nativeLabel: String
        get() = when (this) {
            SYSTEM -> K.deviceLanguage.trStatic()
            TAMIL -> "தமிழ்"
            TAMIL_LATIN -> "Thamizh"
            ENGLISH -> "English"
        }

    companion object {
        fun fromCode(code: String?): AppLang = when (code) {
            "ta" -> TAMIL
            "ta-Latn" -> TAMIL_LATIN
            "en" -> ENGLISH
            else -> SYSTEM
        }

        fun fromDeviceLocale(): AppLang =
            if (Locale.getDefault().language.startsWith("ta")) TAMIL else ENGLISH
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode = when (code) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

/**
 * CompositionLocal holding the currently active resolved language code ("ta" or "en").
 * Matches Udukkai's `LocalAppLanguage`.
 */
val LocalAppLanguage = compositionLocalOf { AppLang.ENGLISH.code }

/**
 * UI Language & Theme state manager with disk persistence.
 * Keeps existing SharedPreferences keys untouched so upgrades never lose user choices.
 * Completely isolated from Firebase Auth, active device selection, and family relations.
 */
object AppLangStore {
    private const val PREFS = "ira_telecom_plugin_prefs"
    private const val KEY_LANG = "app_language"
    private const val KEY_LANG_PICKED = "app_language_picked"
    private const val KEY_WELCOME_DONE = "app_welcome_done"
    private const val KEY_THEME = "app_theme_mode"
    private const val KEY_HEADER_EXPANDED = "header_expanded"

    var current: AppLang by mutableStateOf(AppLang.SYSTEM)
        private set
    val resolved: AppLang
        get() = current.resolve()
    val activeLanguageCode: String
        get() = resolved.code
    var onboardingDone: Boolean by mutableStateOf(true)
        private set
    var welcomeDone: Boolean by mutableStateOf(false)
        private set
    var themeMode: AppThemeMode by mutableStateOf(AppThemeMode.SYSTEM)
        private set

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        onboardingDone = p.getBoolean(KEY_LANG_PICKED, false)
        welcomeDone = p.getBoolean(KEY_WELCOME_DONE, false)
        current = AppLang.fromCode(p.getString(KEY_LANG, null))
        themeMode = AppThemeMode.fromCode(p.getString(KEY_THEME, null))
        applyTheme(themeMode)
        if (p.contains(KEY_HEADER_EXPANDED)) {
            GlobalHeaderState.expanded.value = p.getBoolean(KEY_HEADER_EXPANDED, true)
        }
    }

    fun markWelcomeDone(context: Context) {
        welcomeDone = true
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WELCOME_DONE, true)
            .apply()
    }

    fun setLanguage(context: Context, lang: AppLang, markOnboarded: Boolean = true) {
        current = lang
        if (markOnboarded) onboardingDone = true
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, lang.code)
            .putBoolean(KEY_LANG_PICKED, if (markOnboarded) true else onboardingDone)
            .apply()
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        themeMode = mode
        applyTheme(mode)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, mode.code)
            .apply()
    }

    fun persistHeaderExpanded(context: Context, expanded: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HEADER_EXPANDED, expanded)
            .apply()
    }

    fun displayThemeLabel(): String = when (themeMode) {
        AppThemeMode.SYSTEM -> K.autoTheme.trStatic()
        AppThemeMode.LIGHT -> K.lightMode.trStatic()
        AppThemeMode.DARK -> K.darkMode.trStatic()
    }

    fun distLabel(): String = when {
        BuildConfig.IS_PLAY_STORE_BUILD && BuildConfig.HAS_FIREBASE -> "Google Play (Personal)"
        BuildConfig.IS_PLAY_STORE_BUILD -> "Google Play"
        BuildConfig.HAS_FIREBASE -> "Personal (Firebase)"
        else -> "GitHub Releases"
    }

    fun navilText(nt: NavilText): String = when (nt) {
        NavilText.Add -> K.navilAdd.trStatic()
        NavilText.All -> K.navilAll.trStatic()
        NavilText.Back -> K.navilBack.trStatic()
        NavilText.Cancel, NavilText.CancelButton -> K.cancel.trStatic()
        NavilText.Discard -> K.navilDiscard.trStatic()
        NavilText.Edit -> K.navilEdit.trStatic()
        NavilText.HidePassword -> K.navilHidePassword.trStatic()
        NavilText.More -> K.navilMore.trStatic()
        NavilText.Preview -> K.navilPreview.trStatic()
        NavilText.Save -> K.save.trStatic()
        NavilText.Search -> K.navilSearch.trStatic()
        NavilText.Select -> K.navilSelect.trStatic()
        NavilText.Selected -> K.navilSelected.trStatic()
        NavilText.ShowPassword -> K.navilShowPassword.trStatic()
    }

    private fun applyTheme(mode: AppThemeMode) {
        NavilTheme.darkOverride = when (mode) {
            AppThemeMode.SYSTEM -> null
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
    }
}

/**
 * Provider composable wrapping the tree with the active UI language.
 * Matches Udukkai's `ProvideAppLanguage`.
 */
@Composable
fun ProvideAppLanguage(
    language: AppLang = AppLangStore.current,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppLanguage provides language.resolve().code) {
        content()
    }
}

/**
 * Extension on String for reactive translations in Compose UI.
 * Usage: `Text(K.appName.tr())`
 */
@Composable
fun String.tr(): String = trWithLang(LocalAppLanguage.current)

/**
 * Reactive formatted translation replacing `{0}`, `{1}`, ... placeholders.
 */
@Composable
fun String.tr(vararg args: Any?): String = applyArgs(trWithLang(LocalAppLanguage.current), args)

/**
 * Translates this string key explicitly into the requested language code (`ta`, `en`, or `system`).
 */
fun String.trWithLang(langCode: String): String {
    val effectiveCode = if (langCode == AppLang.SYSTEM.code) AppLang.fromDeviceLocale().code else langCode
    return when (effectiveCode) {
        AppLang.TAMIL.code -> ta[this] ?: en[this] ?: this
        AppLang.TAMIL_LATIN.code -> taLatn[this]
            ?: ta[this]?.let { NavilMozhimaatri.transliterate(it).replace("%S", "%s") }
            ?: en[this]
            ?: this
        AppLang.ENGLISH.code -> en[this] ?: ta[this] ?: this
        else -> en[this] ?: ta[this] ?: this
    }
}

/**
 * Translates this string key explicitly for a given [AppLang].
 */
fun String.trWithLang(lang: AppLang): String = trWithLang(lang.resolve().code)

/**
 * Translates and formats this string key explicitly for a given [AppLang].
 */
fun String.trWithLang(lang: AppLang, vararg args: Any?): String =
    applyArgs(trWithLang(lang.resolve().code), args)

/**
 * Non-composable translation using [AppLangStore.activeLanguageCode].
 * Ideal for services, notifications, click handlers, and background tasks.
 */
fun String.trStatic(): String = trWithLang(AppLangStore.activeLanguageCode)

/**
 * Non-composable formatted translation replacing `{0}`, `{1}`, ... placeholders.
 */
fun String.trStatic(vararg args: Any?): String = applyArgs(trStatic(), args)

private fun applyArgs(template: String, args: Array<out Any?>): String {
    if (args.isEmpty()) return template
    var out = template
    args.forEachIndexed { idx, value ->
        out = out.replace("{$idx}", value?.toString().orEmpty())
    }
    return out
}
