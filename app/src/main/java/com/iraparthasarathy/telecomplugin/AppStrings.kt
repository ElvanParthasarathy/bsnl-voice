package com.iraparthasarathy.telecomplugin

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.elvan.navil.GlobalHeaderState
import com.elvan.navil.NavilText
import com.elvan.navil.NavilTheme
import java.util.Locale

/**
 * Strictly two supported UI languages: Tamil (`ta`) and English (`en`),
 * plus `SYSTEM` (Device language) which resolves automatically to Tamil or English.
 */
enum class AppLang(val code: String) {
    SYSTEM("system"),
    TAMIL("ta"),
    ENGLISH("en");

    fun resolve(): AppLang = when (this) {
        SYSTEM -> fromDeviceLocale()
        TAMIL -> TAMIL
        ENGLISH -> ENGLISH
    }

    val nativeLabel: String
        get() = when (this) {
            SYSTEM -> S.deviceLanguage(resolve())
            TAMIL -> "தமிழ்"
            ENGLISH -> "English"
        }

    companion object {
        fun fromCode(code: String?): AppLang = when (code) {
            "ta" -> TAMIL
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

    private fun applyTheme(mode: AppThemeMode) {
        NavilTheme.darkOverride = when (mode) {
            AppThemeMode.SYSTEM -> null
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
    }
}

/**
 * Bilingual string lookup for BSNL Landline (Tamil & English only).
 * Acronyms, brand names, and technical terms intentionally remain in English inside Tamil copy.
 */
object S {
    private fun t(ta: String, en: String, lang: AppLang = AppLangStore.resolved): String =
        if (lang.resolve() == AppLang.TAMIL) ta else en

    fun navilText(nt: NavilText): String = when (nt) {
        NavilText.Add -> t("சேர்", "Add")
        NavilText.All -> t("அனைத்தும்", "All")
        NavilText.Back -> t("பின்செல்", "Back")
        NavilText.Cancel, NavilText.CancelButton -> t("ரத்து", "Cancel")
        NavilText.Discard -> t("கைவிடு", "Discard")
        NavilText.Edit -> t("திருத்து", "Edit")
        NavilText.HidePassword -> t("கடவுச்சொல் மறை", "Hide password")
        NavilText.More -> t("மேலும்", "More")
        NavilText.Preview -> t("முன்னோட்டம்", "Preview")
        NavilText.Save -> t("சேமி", "Save")
        NavilText.Search -> t("தேடு...", "Search...")
        NavilText.Select -> t("தேர்ந்தெடு", "Select")
        NavilText.Selected -> t("தேர்ந்தெடுக்கப்பட்டது", "Selected")
        NavilText.ShowPassword -> t("கடவுச்சொல் காட்டு", "Show password")
    }

    // Core titles (brand & acronyms stay English)
    val appName get() = t("BSNL குரல்", "BSNL Voice")
    val appSubtitle get() = "IraPs SIP"
    val on get() = t("இயங்குகிறது", "On")
    val off get() = t("நிறுத்தப்பட்டுள்ளது", "Off")
    val yes get() = t("ஆம்", "Yes")
    val cancel get() = t("ரத்து", "Cancel")
    val save get() = t("சேமி", "Save")
    val close get() = t("மூடு", "Close")
    val delete get() = t("நீக்கு", "Delete")
    val deleteAll get() = t("அனைத்தையும் நீக்கு", "Delete all")
    val play get() = t("இயக்கு", "Play")
    val copy get() = t("நகலெடு", "Copy")
    val clear get() = t("துடை", "Clear")
    val notSet get() = t("அமைக்கப்படவில்லை", "Not set")
    val safeOtherPhone get() = t("மற்றொரு போனில் பாதுகாப்பாகப் பயன்படுத்தலாம்", "Safe to use another phone")

    // Language onboarding & settings
    fun deviceLanguage(lang: AppLang) = t("சாதன மொழி", "Device language", lang)
    fun deviceLanguageDesc(lang: AppLang) = t(
        "தானியங்கி (${if (AppLang.fromDeviceLocale() == AppLang.TAMIL) "தமிழ்" else "English"})",
        "Auto (${if (AppLang.fromDeviceLocale() == AppLang.TAMIL) "தமிழ்" else "English"})",
        lang
    )
    fun languageTitle(lang: AppLang) = t("மொழி", "Language", lang)
    fun languageSubtitle(lang: AppLang) = t("உங்களுக்கு விருப்பமான மொழியைத் தேர்ந்தெடுக்கவும்", "Select your preferred language", lang)
    fun langTamilDesc(lang: AppLang) = t("தமிழ் (Tamil)", "Tamil", lang)
    fun langEnglishDesc(lang: AppLang) = t("ஆங்கிலம் (English)", "English", lang)
    fun continueText(lang: AppLang) = t("தொடரவும்", "Continue", lang)
    val languageInfo get() = t(
        "இந்த செயலி தமிழ் மற்றும் English ஆகிய இரண்டு மொழிகளை மட்டுமே ஆதரிக்கிறது.",
        "This app supports Tamil and English only."
    )

    // Display / Theme
    val display get() = t("தோற்றம்", "Display")
    val displayDesc get() = when (AppLangStore.themeMode) {
        AppThemeMode.SYSTEM -> autoTheme
        AppThemeMode.LIGHT -> lightMode
        AppThemeMode.DARK -> darkMode
    }
    val lightMode get() = t("ஒளி நிலை", "Light Mode")
    val darkMode get() = t("இருள் நிலை", "Dark Mode")
    val autoTheme get() = t("தானியங்கு", "System Auto")
    val autoThemeDesc get() = t("சாதனத்தின் Light / Dark அமைப்பைப் பின்பற்றும்", "Match the phone's Light / Dark mode")

    // Search (exact Udukkai phrasing)
    val searchWord get() = t("தேடவும்", "Search")
    val searchSettings get() = t("அமைப்புகளில் தேடு", "Search settings")
    val searchSettingsHint get() = t("அமைப்பின் பெயரால் தேடுக", "Find any setting by its name")
    val searchHint get() = t("SIP, Recording, Theme, தமிழ்...", "Search SIP, Recording, Theme, Language...")
    val recentSearches get() = t("அண்மைத் தேடல்கள்", "Recent searches")
    val clearAll get() = t("அனைத்தையும் அழி", "Clear all")
    val noSearchResults get() = t("எதுவும் கிடைக்கவில்லை", "Nothing found")

    // Section headers
    val secStatus get() = t("நிலை மற்றும் அழைப்பு", "Status & Calling")
    val secAccount get() = t("SIP கணக்கு", "SIP Account")
    val secSelfHeal get() = t("தானியங்கி சீரமைப்பு", "Self-Healing")
    val secTools get() = t("கருவிகள்", "Tools")
    val secMore get() = t("மேலும்", "More")

    // Status rows
    val registration get() = t("பதிவு நிலை", "Registration")
    val callingAccount get() = t("அழைப்புக் கணக்கு", "Calling account")
    val acctEnabled get() = t("இயக்கப்பட்டது • BSNL Voice", "Enabled • BSNL Voice")
    val acctDisabled get() = t("பதிவானது • Calling accounts-இல் இயக்கவும்", "Registered • Tap to enable in Calling accounts")
    val mediaHealth get() = t("அழைப்பு & Audio நிலை", "Call & media health")
    fun mediaIdle(heals: Int) = t("ஓய்வு • கடந்த சீரமைப்புகள் $heals • Logs காண்க", "Idle • Last heals $heals • Tap for logs")

    // Account rows
    val serverAndPort get() = t("SIP Server & Port", "SIP server & port")
    val serverHint get() = "SIP Server IP"
    val portHint get() = "Port (5060)"
    val username get() = t("பயனர் பெயர் (Username)", "Username")
    val password get() = t("கடவுச்சொல் (Password)", "Password")
    val reregister get() = t("SIP மீண்டும் பதிவு செய்", "Re-register SIP & refresh icon")
    val reregisterToast get() = t("BSNL SIP மீண்டும் பதிவு செய்யப்படுகிறது…", "Re-registering BSNL SIP…")

    // Self-healing rows
    val autoRotate get() = t("Wi-Fi மாறும்போது Auto-reset", "Auto-reset on Wi-Fi change")
    val autoRotateDesc get() = t("மீண்டும் இணையும்போது புதிய SIP Port பெறும்", "Grab a fresh SIP port after reconnects")
    val fastHeal get() = t("அழைப்பில் Fast auto-heal", "Fast mid-call auto-heal")
    val fastHealDesc get() = t("re-INVITE மூலம் ஒருவழி Audio சிக்கலைச் சரிசெய்யும்", "Fix one-way audio automatically via re-INVITE")
    val dialPlan get() = t("இந்திய எண்களைச் சீரமை", "Normalize Indian numbers")
    val dialPlanDesc get() = t("Mobile எண்களை 0 முன்னொட்டாக மாற்றும்", "Convert mobile numbers to leading 0 format")
    val keepAlive get() = t("பின்னணியில் Keep alive", "Keep alive in background")
    val keepAliveDesc get() = t("Incoming அழைப்புகளைத் தவறாமல் பெறத் தேவை", "Required to receive incoming calls reliably")

    // Call Recording (short subtitle prevents Tamil ellipsis!)
    val callRecording get() = t("Call recording", "Call recording")
    val autoRecordShort get() = t("தானியங்கி பதிவு", "Auto record calls")
    val stereoWav get() = t("Stereo WAV (இடது = நீங்கள், வலது = அவர்கள்)", "Stereo WAV (Left = You, Right = Them)")
    val monoWav get() = t("Mono WAV (இரண்டும் கலந்தது)", "Mono WAV (Mixed)")
    val saveLocation get() = t("சேமிப்பு இடம்", "Save location")
    val autoDelete get() = t("Auto-delete", "Auto-delete")
    val days30 get() = t("30 நாட்கள் (Samsung இயல்புநிலை)", "30 days (Samsung default)")
    val days90 get() = t("90 நாட்கள்", "90 days")
    val keepForever get() = t("ஒருபோதும் வேண்டாம்", "Never (keep forever)")
    fun recordingsCount(n: Int) = t("பதிவுகள் ($n)", "Recorded calls ($n)")
    val noRecordings get() = t(
        "BSNL Voice Call recordings எதுவும் இல்லை.\n\nசேமிப்பு இடம்: Recordings/Call/",
        "No BSNL Voice recordings yet.\n\nSaved in: Internal storage/Recordings/Call/"
    )
    val confirmDeleteOne get() = t("இந்தப் பதிவை நீக்கவா?", "Delete this recording?")
    fun confirmDeleteAll(n: Int) = t("$n பதிவுகளையும் நீக்கவா?", "Delete all $n recordings?")
    val confirmDeleteAllMsg get() = t(
        "BSNL Voice உருவாக்கிய பதிவுகள் மட்டுமே நீக்கப்படும்.",
        "Only deletes recordings created by BSNL Voice."
    )
    val openDialer get() = t("Default Dialer திற", "Open default dialer")
    val liveLogs get() = t("Live Diagnostics Log", "Live diagnostics log")
    val liveLogsDesc get() = t("SIP, NAT, RTCP-RR & Heal விவரங்கள்", "View SIP, NAT, RTCP-RR & heal events")
    val noLogs get() = t("இன்னும் Logs இல்லை.", "No log entries yet.")
    val logsCopied get() = t("Logs நகலெடுக்கப்பட்டன", "Logs copied")
    val deleted get() = t("நீக்கப்பட்டது", "Deleted")
    val deleteFailed get() = t("நீக்குதல் தோல்வி", "Delete failed")
    val noAudioPlayer get() = t("Audio player கிடைக்கவில்லை", "No audio player found")
    fun removedOld(n: Int) = t("$n பழைய பதிவு(கள்) நீக்கப்பட்டன", "Removed $n old recording(s)")

    // About, Developer & Legal
    val about get() = t("பற்றி", "About")
    val aboutDesc get() = t("App info, IraPs Ondru & Legal", "App info, IraPs Ondru & Legal")
    val aboutApp get() = t("செயலி பற்றி", "About app")
    val companyName get() = "IraPs"
    val elvanNavil get() = "IraPs Ondru"
    val elvanNavilDesc get() = t("Ondru UI வடிவமைப்பு & மேம்பாடு", "Ondru UI design & engineering")
    val appDetails get() = t("செயலி விவரங்கள்", "App details")
    val version get() = t("பதிப்பு", "Version")
    val buildNumber get() = "Build number"
    val engineVersion get() = "Engine version"
    val packageName get() = "Package name"
    val appSource get() = "App source"
    val appSourceValue get() = "IraPs • Local Build"
    val madeBy get() = t("உருவாக்கியவர்", "Made by")
    val whatItDoes get() = t("இதன் சிறப்புகள்", "What it does")
    val feat1Title get() = t("BSNL FTTH Voice Calling", "BSNL FTTH Voice Calling")
    val feat1Desc get() = t("உங்கள் Default Dialer-லேயே நேரடி SIP அழைப்புகள்", "Native SIP calls right inside your default dialer")
    val feat2Title get() = t("Self-Healing & Jitter Buffer", "Self-Healing & Jitter Buffer")
    val feat2Desc get() = t("Wi-Fi மாற்றம், ஒருவழி Audio & Packet loss சீரமைப்பு", "Auto-recovers Wi-Fi drops, one-way audio & packet loss")
    val feat3Title get() = t("RFC 4733 DTMF & Clean Audio", "RFC 4733 DTMF & Clean Audio")
    val feat3Desc get() = t("198 IVR பொத்தான்கள் மற்றும் NS + AEC இயல்புநிலை", "Working IVR keypresses with NS + AEC enabled")
    val feat4Title get() = t("Samsung-Style Call Recording", "Samsung-Style Call Recording")
    val feat4Desc get() = t("Recordings/Call/-இல் Local Stereo WAV (30d Auto-delete)", "Local Stereo WAV in Recordings/Call/ with 30-day wipe")
    val credits get() = t("நன்றி & உருவாக்கம்", "Credits")
    val designedBuiltBy get() = t("வடிவமைப்பு & உருவாக்கம்", "Designed & built by")
    val makerName get() = t("Jaiprakash Parthasarathy", "Jaiprakash Parthasarathy")
    val contactSection get() = t("தொடர்புக்கு", "Contact")
    val email get() = "Email"
    val location get() = t("இடம்", "Location")
    val chennaiTn get() = t("சென்னை, தமிழ்நாடு", "Chennai, Tamil Nadu")
    val mantraToast get() = t("Crafted with care • IraPs SIP", "Crafted with care • IraPs SIP")

    // Legal
    val legalSection get() = t("சட்ட விவரங்கள்", "Legal")
    val privacyPolicy get() = t("Privacy Policy", "Privacy policy")
    val privacyPolicyHint get() = t("உங்கள் தரவு அனைத்தும் சாதனத்திலேயே பாதுகாப்பாக இருக்கும்", "All data and recordings stay locally on your device")
    val termsOfUse get() = t("Terms of Use", "Terms of use")
    val termsOfUseHint get() = t("BSNL FTTH தனிப்பட்ட பயன்பாட்டு விதிகள்", "Rules for personal BSNL FTTH SIP usage")
    val openSourceLicences get() = t("Open-source licences", "Open-source licences")
    val openSourceLicencesHint get() = t("Ondru UI, Material Symbols, Kotlin & G.711 PLC", "Ondru UI, Material Symbols, Kotlin & G.711 PLC")

    val confirmMasterOffTitle get() = t("BSNL Voice-ஐ நிறுத்தவா?", "Turn off BSNL Voice?")
    val confirmMasterOffMsg get() = t(
        "உங்கள் இணைப்பு பாதுகாப்பாகப் பிரிக்கப்படும். பின்னர் மற்றொரு போனில் பயன்படுத்தலாம்.",
        "This unregisters cleanly so you can safely use another phone."
    )

    // Audio, Calling, Diagnostics & Security extras
    val audioCalling get() = t("நம்பகத்தன்மை", "Reliability")
    val audioCallingDesc get() = t("Drop alert & Battery", "Drop alert & battery")
    val testLine get() = t("Test line", "Test line")
    val testLineDesc get() = t("இணைப்பு & Audio சோதனை • Logs", "Check connection, audio & logs")
    val viewLogs get() = t("Logs", "Logs")
    val backupRestore get() = t("Backup / Restore", "Backup / restore")
    val backupRestoreDesc get() = t("மற்றொரு போனுக்கு மாற்றவும்", "Move settings between phones")
    val stereoRec get() = t("Stereo (இடது = நீங்கள், வலது = அவர்கள்)", "Stereo (Left = You, Right = Them)")
    val monoRec get() = t("Mono (இரண்டும் கலந்தது)", "Mono (Mixed)")
    val passwordEncrypted get() = t("Keystore AES-256 பாதுகாக்கப்பட்டது", "Encrypted • Keystore AES-256")

    val secDsp get() = t("குரல் & Audio DSP", "Voice & Audio DSP")
    val agcTitle get() = t("Automatic Gain Control (AGC)", "Automatic Gain Control (AGC)")
    val agcDesc get() = t("மென்மையான அல்லது தொலைவு குரலைச் சீராக்கும்", "Balances quiet or distant speech automatically")
    val swDspTitle get() = t("Software DSP Fallback", "Software DSP fallback")
    val swDspDesc get() = t("OS NS இல்லாத போன்களில் High-pass + Gate", "High-pass + soft gate if OS NS is missing")
    val micGain get() = t("Mic gain", "Mic gain")
    val speakerGain get() = t("Speaker gain", "Speaker gain")
    val dtmfMode get() = t("DTMF முறை", "DTMF mode")
    val dtmfAuto get() = t("Auto (RFC 4733 → SIP INFO)", "Auto (RFC 4733 → SIP INFO)")
    val dtmfRfc get() = "RFC 4733 (telephone-event)"
    val dtmfInfo get() = "SIP INFO (dtmf-relay)"
    val dtmfInband get() = t("In-band Audio tones", "In-band audio tones")

    val secIncoming get() = t("அழைப்பு & பாதுகாப்பு", "Calls & Reliability")
    val autoAnswer get() = t("Auto-answer", "Auto-answer")
    val autoAnswerDesc get() = t("Incoming அழைப்பை 0.6s-இல் தானாக ஏற்கும்", "Answer incoming calls automatically after 0.6s")
    val blockedNumbers get() = t("Blocked numbers", "Blocked numbers")
    val blockedNumbersNone get() = t("எதுவும் இல்லை", "None")
    val blockedHint get() = t("Comma-ஆல் பிரித்து எண்களை உள்ளிடவும்", "Enter numbers separated by commas")
    val homeWifiOnly get() = t("Home Wi-Fi Only", "Home Wi-Fi only")
    val homeWifiNotSet get() = t("தற்போதைய Wi-Fi Gateway-ஐப் பதியவும்", "Tap to save current Wi-Fi gateway")
    val dropAlert get() = t("Silent-drop alert", "Silent-drop alert")
    val dropAlertDesc get() = t("Wi-Fi-இல் SIP 60s நின்றால் அறிவிக்கும்", "Notify if SIP stays offline > 60s on Wi-Fi")
    val batteryOpt get() = t("Battery optimization", "Battery optimization")
    val batteryOptOk get() = t("Unrestricted • Incoming தயாராக இருக்கும்", "Unrestricted • Incoming calls stay reliable")
    val batteryOptWarn get() = t("Restricted • அனுமதிக்கத் தட்டவும்", "Restricted • Tap to exempt for reliable calls")

    // Recording upgrades
    val recFormat get() = t("Format", "Format")
    val recFormatWav get() = t("WAV (Lossless)", "WAV (lossless)")
    val recFormatM4a get() = t("M4A / AAC (சிறிய கோப்பு ~8x)", "M4A / AAC (~8x smaller)")
    val contactNames get() = t("Contact names in filename", "Contact names in filename")
    val contactNamesOk get() = t("Contacts அனுமதி வழங்கப்பட்டது", "Contacts permission granted")
    val contactNamesAsk get() = t("அனுமதிக்கத் தட்டவும் (விருப்பத்தேர்வு)", "Tap to allow (optional)")
    val share get() = t("பகிர்", "Share")
    val searchRecordings get() = t("பதிவுகளைத் தேடு...", "Filter recordings...")
    val exportBackup get() = t("Export code (Copy)", "Export encrypted code")
    val importBackup get() = t("Import code", "Import encrypted code")
    val passphraseHint get() = t("Passphrase (குறைந்தது 4 எழுத்துகள்)", "Passphrase (min 4 chars)")
    val backupCodeHint get() = "IRABACKUP1:..."
    val backupCopied get() = t("Encrypted backup நகலெடுக்கப்பட்டது", "Encrypted backup copied")
    val backupRestored get() = t("அமைப்புகள் மீட்டெடுக்கப்பட்டன!", "Settings restored!")
    val backupFailed get() = t("Passphrase தவறு அல்லது கோப்பு பிழை", "Invalid passphrase or backup code")
    val homeGwSaved get() = t("Home Wi-Fi gateway சேமிக்கப்பட்டது", "Home Wi-Fi gateway saved")

    // Sign-in & Firebase RTDB sync (exact Udukkai phrasing)
    val loginToAccessApp get() = t("செயலியை அணுக உள்நுழையவும்", "Login to access your app")
    val emailAddress get() = t("மின்னஞ்சல் முகவரி", "Email Address")
    val logIn get() = t("உள்நுழை", "Log in")
    val orDivider get() = t("அல்லது", "or")
    val forgotPassword get() = t("கடவுச்சொல் மறந்ததா?", "Forgot password?")
    val signInWithGoogle get() = t("Google உள்நுழைவு", "Sign in with Google")
    val accountNotAllowed get() = t(
        "இந்த கணக்கில் இந்தச் செயலியைப் பயன்படுத்த இயலாது.",
        "This account is not allowed to use this app."
    )
    val signInFailed get() = t(
        "உள்நுழைய இயலவில்லை. இணையத்தைச் சரிபார்த்து மீண்டும் முயலவும்.",
        "Could not sign in. Check the internet and try again."
    )
    val wrongEmailOrPassword get() = t("மின்னஞ்சல் அல்லது கடவுச்சொல் தவறு.", "Wrong email or password.")
    val enterEmailFirst get() = t("முதலில் மின்னஞ்சலை உள்ளிடவும்.", "Enter your email first.")
    val passwordRequired get() = t("கடவுச்சொல் தேவை", "Password is required")
    val googleSignInNeedsSha get() = t(
        "Google Sign-In-க்கு Firebase SHA-1 சேர்த்து புதிய google-services.json தேவை.",
        "Google Sign-In needs SHA-1 added in Firebase Console and an updated google-services.json."
    )
    val resetPasswordTitle get() = t("கடவுச்சொல்லை மீட்டமை", "Reset password")
    val resetPasswordHint get() = t("மீட்டமைப்பு இணைப்பைப் பெற மின்னஞ்சலை உள்ளிடவும்.", "Enter your email to get a reset link.")
    val sendResetLink get() = t("இணைப்பை அனுப்பு", "Send reset link")
    val backToLogIn get() = t("உள்நுழைவுக்குத் திரும்பு", "Back to log in")
    val resetMailSent get() = t("கடவுச்சொல் மாற்ற மின்னஞ்சல் அனுப்பப்பட்டது.", "Password reset mail sent.")
    val resetNotSent get() = t("அனுப்ப முடியவில்லை. இணையத்தைச் சரிபார்க்கவும்.", "Could not send. Check your internet.")
    val secCloudAccount get() = t("கணக்கு", "Account")
    val cloudSyncNow get() = t("RTDB ஒத்திசைவு", "Sync now")
    val signOut get() = t("வெளியேறு", "Sign out")
    val signOutConfirmTitle get() = t("வெளியேறவா?", "Sign out?")
    val signOutConfirmMsg get() = t("பின்னர் மீண்டும் உள்நுழைந்து உங்கள் அமைப்புகளைப் பெறலாம்.", "You can sign back in anytime to sync your BSNL SIP setup.")
    val rtdbUrlTitle get() = "Realtime Database URL"
    val rtdbUrlHint get() = "https://your-project-default-rtdb.region.firebasedatabase.app"

    // Welcome & onboarding gate (exact Udukkai flow)
    val welcomeTitle get() = t("BSNL குரலுக்கு நல்வரவு", "Welcome to BSNL Voice")
    val welcomeSubtitle get() = t("உங்கள் FTTH தரைவழி அழைப்புகள் Android Dialer-இலேயே", "Your BSNL FTTH landline right inside your dialer")
    val tapGetStarted get() = t("தொடங்க கீழ் உள்ள பொத்தானைத் தட்டவும்", "Tap \"Get Started\" to continue with BSNL Voice.")
    val getStartedBtn get() = t("தொடங்குக", "Get Started")
    val restoreErrorTitle get() = t("Cloud அமைப்பைப் பெற முடியவில்லை", "Could not load your config")
    val restoreErrorMsg get() = t(
        "இணையம் மற்றும் email சரிபார்ப்பைச் சரிபார்த்து மீண்டும் முயலவும்.",
        "Check your connection and email verification, then retry or continue manually."
    )
    val retrySync get() = t("மீண்டும் முயல்க", "Retry sync")
    val continueManually get() = t("கைமுறையாகத் தொடரவும்", "Continue manually")

    // Software Update (Udukkai GitHub Releases flow — stable releases only)
    val softwareUpdateTitle get() = t("செயலி புதுப்பிப்பு", "Software Update")
    val updateBannerBadge get() = t("✦ புதுப்பிப்பு", "✦ UPDATE")
    fun updateBannerTitle(version: String): String =
        t("புதிய பதிப்பு v$version கிடைத்துள்ளது", "New update v$version available")
    val updateBannerMsg get() = t("ஒரு தொடுதலில் பின்னணியில் நிறுவத் தட்டவும்", "Tap to view changes and install seamlessly")
    val updateActionBtn get() = t("புதுப்பி", "Update")
    val whatsNewTitle get() = t("புதிய மாற்றங்கள்", "What's New")
    val updateDefaultNotes get() = t("செயலி மேம்பாடுகள் மற்றும் பிழைத் திருத்தங்கள் சேர்க்கப்பட்டுள்ளன.", "Performance improvements and bug fixes included.")
    fun updateDownloading(sizeText: String): String = t("பதிவிறக்குகிறது$sizeText...", "Downloading$sizeText...")
    val updateInstalling get() = t("பின்னணியில் அமைதியாக நிறுவுகிறது...", "Installing silently in background...")
    val updateNowBtn get() = t("இப்போதே புதுப்பி", "Update Now")
    val updateTryAgain get() = t("மீண்டும் முயல்க", "Try Again")
    val updateCheckNow get() = t("புதுப்பிப்புகளைத் தேடு", "Check for updates")
    val updateChecking get() = t("சரிபார்க்கிறது...", "Checking for updates...")
    val updateUpToDateTitle get() = t("நிகழ்காலப் பதிப்பில் உள்ளது", "App is up to date")
    val updateCheckFailedTitle get() = t("சரிபார்க்க இயலவில்லை", "Couldn't check for updates")
    fun updateAvailableTitle(version: String): String =
        t("பதிப்பு v$version தயாராக உள்ளது", "Version v$version ready")
    val updateOptionsTitle get() = t("விருப்பங்கள்", "Options")
    val updateWifiAuto get() = t("Wi-Fi-இல் தானியங்கிப் பதிவிறக்கம்", "Auto-download on Wi-Fi")
    val updateWifiAutoDesc get() = t("அடுத்த பதிப்பைப் பின்னணியில் முன்கூட்டியே பதிவிறக்கி நிறுவவும்", "Pre-fetch and silently install updates on Wi-Fi")
    val updateOpenGitHub get() = t("GitHub Releases திற", "Open GitHub Releases")
    val updateNeverChecked get() = t("இன்னும் சரிபார்க்கவில்லை", "Not checked yet")
    val updateLastChecked get() = t("கடைசியாகச் சரிபார்த்தது", "Last checked")
    val updateInstalledToast get() = t("செயலி வெற்றிகரமாகப் புதுப்பிக்கப்பட்டது", "App updated successfully")

    val distLabel: String
        get() = when {
            BuildConfig.IS_PLAY_STORE_BUILD && BuildConfig.HAS_FIREBASE -> "Google Play (Personal)"
            BuildConfig.IS_PLAY_STORE_BUILD -> "Google Play"
            BuildConfig.HAS_FIREBASE -> "Personal (Firebase)"
            else -> "GitHub Releases"
        }

    // Account settings, Google link/unlink & Password change/create (exact Udukkai flows)
    val displayNameLabel get() = t("பெயர்", "Display name")
    val nameUpdatedToast get() = t("பெயர் புதுப்பிக்கப்பட்டது", "Display name updated")
    val googleLinkTitle get() = t("Google இணைப்பு", "Google link")
    val connectedLabel get() = t("இணைக்கப்பட்டுள்ளது", "Connected")
    val notConnectedLabel get() = t("இணைக்கப்படவில்லை", "Not connected")
    val passwordSetLabel get() = t("கடவுச்சொல் அமைக்கப்பட்டுள்ளது", "Password set")
    val noPasswordSetLabel get() = t("கடவுச்சொல் இல்லை", "No password set")
    val logoutApplication get() = t("இந்தச் சாதனத்திலிருந்து வெளியேறு", "Sign out from this device")
    val linkGoogle get() = t("Google கணக்கை இணை", "Link Google account")
    val disconnectGoogle get() = t("Google இணைப்பை நீக்கு", "Disconnect Google")
    val disconnectBtn get() = t("நீக்கு", "Disconnect")
    val googleEmailMismatch get() = t("அதே மின்னஞ்சல் கொண்ட Google கணக்கையே இணைக்கவும்.", "Please choose the Google account matching your email.")
    val googleUnlinkedToast get() = t("Google இணைப்பு நீக்கப்பட்டது", "Google account unlinked")
    val failedToUnlink get() = t("இணைப்பை நீக்க இயலவில்லை", "Could not unlink Google")
    val createBtn get() = t("உருவாக்கு", "Create")
    val googleLinkedDesc get() = t("நீங்கள் Google அல்லது மின்னஞ்சல் + கடவுச்சொல் மூலம் உள்நுழையலாம்.", "You can sign in with Google or your email and password.")
    val googleUnlinkedDesc get() = t("வேகமாக உள்நுழைய அதே மின்னஞ்சல் Google கணக்கை இணைக்கவும்.", "Link the matching Google account for faster sign-in.")
    val unlinkConfirmTitle get() = t("Google இணைப்பை நீக்கவா?", "Unlink Google?")
    val unlinkMessage get() = t("பின்னர் மின்னஞ்சல் மற்றும் கடவுச்சொல் மூலம் தொடர்ந்து உள்நுழையலாம்.", "You can keep signing in with your email and password.")
    val createPasswordFirstTitle get() = t("முதலில் கடவுச்சொல் உருவாக்கவும்", "Create a password first")
    val createPasswordFirstMsg get() = t("Google-ஐ நீக்கும் முன் உங்கள் கணக்கிற்கு கடவுச்சொல் அமைக்கவும்.", "Set a password before unlinking Google so you don't lose access.")
    val createPasswordBtn get() = t("கடவுச்சொல் உருவாக்கு", "Create password")
    val enterCurrentPassword get() = t("தற்போதைய கடவுச்சொல்லை உள்ளிடவும்", "Enter current password")
    val confirmIdentityMsg get() = t("தொடர உங்கள் அடையாளத்தை உறுதிப்படுத்தவும்.", "Confirm your identity to continue.")
    val currentPasswordLabel get() = t("தற்போதைய கடவுச்சொல்", "Current password")
    val verifyAndContinue get() = t("சரிபார்த்துத் தொடர்", "Verify & continue")
    val createNewPasswordTitle get() = t("புதிய கடவுச்சொல் உருவாக்கு", "Create new password")
    val signedInGoogleCreatePassSub get() = t("மின்னஞ்சல் + கடவுச்சொல் உள்நுழைவிற்கும் புதிய கடவுச்சொல் அமைக்கவும்.", "Add a password so you can also sign in with email.")
    val newPasswordLabel get() = t("புதிய கடவுச்சொல்", "New password")
    val confirmPasswordLabel get() = t("கடவுச்சொல்லை உறுதிப்படுத்து", "Confirm password")
    val atLeast6Chars get() = t("குறைந்தது 6 எழுத்துகள்", "At least 6 characters")
    val passwordsMatch get() = t("கடவுச்சொற்கள் பொருந்துகின்றன", "Passwords match")
    val updatePasswordBtn get() = t("கடவுச்சொல்லைப் புதுப்பி", "Update password")
    val passwordUpdatedTitle get() = t("கடவுச்சொல் புதுப்பிக்கப்பட்டது", "Password updated")
    val passwordCreatedTitle get() = t("கடவுச்சொல் உருவாக்கப்பட்டது", "Password created")
    val returningToAccount get() = t("கணக்கு அமைப்புகளுக்குத் திரும்புகிறது...", "Returning to account settings...")
    val incorrectPasswordMsg get() = t("தற்போதைய கடவுச்சொல் தவறு.", "Incorrect current password.")
    val genericErrorMsg get() = t("பிழை ஏற்பட்டது. மீண்டும் முயலவும்.", "Something went wrong. Try again.")
    val noInternetTitle get() = t("இணைய இணைப்பு இல்லை", "No internet connection")
    val noInternetDesc get() = t("உங்கள் கணக்கு விவரங்களைப் பார்க்க இணையத்துடன் இணைக்கவும்.", "Connect to the internet to manage your account.")
    val secFeatures get() = t("அழைப்பு வசதிகள்", "Calling Features")
    val secPreferences get() = t("விருப்பத்தேர்வுகள்", "Preferences")
    val secSignInSecurity get() = t("பாதுகாப்பு மற்றும் உள்நுழைவு", "Sign-in & Security")
    val secCloudSync get() = t("Cloud ஒத்திசைவு", "Cloud Sync")
    fun activeOnOtherPhone(device: String): String =
        t("$device-இல் இயங்குகிறது • இங்கே OFF", "Active on $device • turned Off here")
    fun handoffNotificationText(device: String): String =
        t("BSNL குரல் $device-க்கு மாற்றப்பட்டது — இங்கே OFF செய்யப்பட்டது.", "Moved to $device — turned Off here automatically.")
    fun remoteEnabledNotificationText(byName: String): String =
        t("$byName-ஆல் BSNL குரல் இங்கே ON செய்யப்பட்டது.", "Turned On remotely by $byName.")
    fun remoteTurnedOffNotificationText(byName: String): String =
        t("$byName-ஆல் BSNL குரல் இங்கே OFF செய்யப்பட்டது.", "Turned Off remotely by $byName.")

    // Family Devices & reciprocal relations (personal flavor only)
    val familyDevicesTitle get() = t("குடும்பச் சாதனங்கள்", "Family devices")
    val familyDevicesDesc get() = t("நேரலை நிலை & ஒரே தொடுதலில் மாற்றம்", "Live status & instant line switch")
    val activeLineSection get() = t("இயங்கும் இணைப்பு", "Active line")
    val noActiveLineTitle get() = t("எல்லாச் சாதனங்களும் OFF", "All devices are Off")
    val noActiveLineDesc get() = t("எந்தச் சாதனத்தின் switch-ஐயும் ON செய்தால் அது உடனே இயங்கும்.", "Toggle any device On to switch the line instantly.")
    val singleLineRuleHint get() = t("BSNL மோதலைத் தவிர்க்க ஒரு நேரத்தில் 1 சாதனம் மட்டுமே இயங்கும்.", "Only 1 device stays active at a time — no approval popup.")
    val unknownDevice get() = t("மற்றொரு சாதனம்", "Another device")
    val yourProfileSection get() = t("உங்கள் விவரம்", "Your profile")
    val myRoleTitle get() = t("உங்கள் உறவுப் பங்கு", "Your role")
    val myRoleDesc get() = t("தானியங்கி எதிர் உறவுப் பெயர்களுக்கு", "Used for auto reciprocal labels")
    val roleUnset get() = t("அமைக்கவில்லை", "Not set")
    val roleMale get() = t("ஆண் (Male)", "Male")
    val roleFemale get() = t("பெண் (Female)", "Female")
    val showWifiNameTitle get() = t("Wi-Fi பெயரைக் காட்டு", "Show Wi-Fi name (SSID)")
    val showWifiNameDesc get() = t("இணைந்துள்ள Wi-Fi பெயரைக் காட்ட Location அனுமதி தேவை", "Grant location permission to display connected Wi-Fi name")
    val wifiNameEnabledToast get() = t("Wi-Fi பெயர் காட்சி இயக்கப்பட்டது", "Wi-Fi name enabled")
    val devicesSectionTitle get() = t("சாதனங்கள்", "Devices")
    val noDevicesYet get() = t("சாதனங்கள் எதுவும் பதிவாகவில்லை", "No devices registered yet")
    val connectingCloudStatus get() = t("Firebase-உடன் இணைகிறது…", "Connecting to cloud…")
    val noDevicesYetDesc get() = t("குடும்பத்தினர் அனைவரும் உள்நுழைந்ததும் இங்கே நேரலையாகக் காணலாம்.", "Each signed-in family phone appears here automatically.")
    val thisPhoneBadge get() = t("இந்தப் போன்", "This phone")
    val networkMobile get() = t("Mobile Data", "Mobile Data")
    val networkNone get() = t("இணையம் இல்லை", "No internet")
    val statusRegistered get() = t("பதிவானது (தயார்)", "Registered (Ready)")
    val statusConnecting get() = t("இணைகிறது…", "Connecting")
    val statusFailed get() = t("தோல்வி", "Failed")
    val statusOff get() = t("நிறுத்தம்", "Off")
    val statusUnreachable get() = t("அணுக இயலாது / ஆஃப்லைன்", "Unreachable / Offline")
    val statusNever get() = t("இன்னும் இல்லை", "Never")
    val justNowLabel get() = t("இப்போதுதான்", "Just now")
    val lastSeenLabel get() = t("கடைசி இணைப்பு", "Last seen")
    val renameLabel get() = t("பெயர் மாற்று", "Rename")
    val renameDeviceTitle get() = t("சாதனப் பெயரை மாற்று", "Rename device")
    val setRelationLabel get() = t("உறவு சேர்", "Relationship")
    val relationshipTitle get() = t("உறவு முறை", "Relationship")
    val pickYourRoleOnceTitle get() = t("உங்கள் பங்கை ஒருமுறை தேர்வு செய்க", "Pick your role once (for both phones)")
    val skipForNow get() = t("இப்போது தவிர்", "Skip for now")
    val relationSavedToast get() = t("இரு பக்கமும் உறவுப் பெயர் புதுப்பிக்கப்பட்டது", "Reciprocal relationship updated")
    val roleSavedToast get() = t("பங்கு சேமிக்கப்பட்டது", "Role saved")
    fun switchedLineToToast(name: String) = t("இணைப்பு $name-க்கு மாற்றப்பட்டது", "Switched line to $name")
    fun turnedOffLineToast(name: String) = t("$name நிறுத்தப்பட்டது", "Turned off $name")
    val syncServiceReadyText get() = t("உடனடி மாற்றத்திற்குத் தயார்", "Ready for instant switch")
    val forceStopNote get() = t(
        "குறிப்பு: Android Settings-இல் Force Stop செய்தால், மீண்டும் செயலியைத் திறக்கும் வரை தொலைநிலை மாற்றம் இயங்காது.",
        "Note: If Android Force Stop is used in System Settings, remote switching pauses until the app is opened again."
    )

    // Relationship categories (English + Tamil)
    val relNone get() = t("அமைக்கவில்லை", "Not set")
    val relFather get() = t("அப்பா (Father)", "Father (Appa)")
    val relMother get() = t("அம்மா (Mother)", "Mother (Amma)")
    val relSon get() = t("மகன் (Son)", "Son (Magan)")
    val relDaughter get() = t("மகள் (Daughter)", "Daughter (Magal)")
    val relElderBrother get() = t("அண்ணன் (Annan)", "Elder Brother (Annan)")
    val relElderSister get() = t("அக்கா (Akka)", "Elder Sister (Akka)")
    val relYoungerBrother get() = t("தம்பி (Thambi)", "Younger Brother (Thambi)")
    val relYoungerSister get() = t("தங்கை (Thangai)", "Younger Sister (Thangai)")
    val relHusband get() = t("கணவர் (Husband)", "Husband")
    val relWife get() = t("மனைவி (Wife)", "Wife")
    val relGrandfather get() = t("தாத்தா (Thatha)", "Grandfather (Thatha)")
    val relGrandmother get() = t("பாட்டி (Paati)", "Grandmother (Paati)")
    val relGrandson get() = t("பேரன் (Grandson)", "Grandson")
    val relGranddaughter get() = t("பேத்தி (Granddaughter)", "Granddaughter")
    val relUncle get() = t("மாமா / சித்தப்பா", "Uncle")
    val relAunt get() = t("அத்தை / சித்தி", "Aunt")
    val relNephew get() = t("மருமகன்", "Nephew")
    val relNiece get() = t("மருமகள்", "Niece")
    val relCousin get() = t("உறவினர் (Cousin)", "Cousin")
    val relOther get() = t("குடும்பத்தினர்", "Family / Other")

    // Unified SIP Account screen (Login-screen style) & clean Family Devices labels
    val secAccounts get() = t("கணக்குகள்", "Accounts")
    val sipAccountTitle get() = t("SIP கணக்கு", "SIP account")
    val sipAccountSubtitle get() = t(
        "உங்கள் BSNL FTTH SIP விவரங்களை ஒரே இடத்தில் சேமிக்கவும்.",
        "Enter your BSNL FTTH SIP details and save once."
    )
    val sipServerRequired get() = t("SIP Server IP தேவை", "SIP server IP is required")
    val sipPortInvalid get() = t("சரியான Port (1–65535) உள்ளிடவும்", "Enter a valid port (1–65535)")
    val sipUsernameRequired get() = t("பயனர் பெயர் தேவை", "Username is required")
    val sipSavedToast get() = t("SIP கணக்கு சேமிக்கப்பட்டது", "SIP account saved")
    val statusReadyShort get() = t("தயார்", "Ready")
    val statusReadyThisPhone get() = t("இந்தப் போன், தயார்", "This phone, ready")
    val statusOfflineShort get() = t("ஆஃப்லைன்", "Offline")
    val turnOffActiveLine get() = t("இயங்கும் இணைப்பை நிறுத்து", "Turn off active line")
    val turnOffActiveLineDesc get() = t("எல்லாப் போன்களையும் OFF நிலைக்கு மாற்றும்", "Sets every family device to Off")
    val deviceDetailsTitle get() = t("சாதன விவரம்", "Device details")
    val connectionLabel get() = t("இணைப்பு", "Connection")
    val networkLabel get() = t("நெட்வொர்க்", "Network")
    val secDetails get() = t("விவரங்கள்", "Details")
    val makeDeviceActiveTitle get() = t("இந்தச் சாதனத்தை இயக்கு", "Make active")
}
