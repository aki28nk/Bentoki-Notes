package com.example.util

data class VoiceLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
    val flag: String
)

object VoiceLanguages {
    val ALL: List<VoiceLanguage> = listOf(
        VoiceLanguage("auto", "Auto Detect", "Automatic", "🌐"),
        VoiceLanguage("en-US", "English (US)", "English", "🇺🇸"),
        VoiceLanguage("en-GB", "English (UK)", "English", "🇬🇧"),
        VoiceLanguage("en-IN", "English (India)", "English", "🇮🇳"),
        VoiceLanguage("en-AU", "English (Australia)", "English", "🇦🇺"),
        VoiceLanguage("en-CA", "English (Canada)", "English", "🇨🇦"),
        VoiceLanguage("hi-IN", "Hindi", "हिन्दी", "🇮🇳"),
        VoiceLanguage("ta-IN", "Tamil", "தமிழ்", "🇮🇳"),
        VoiceLanguage("te-IN", "Telugu", "తెలుగు", "🇮🇳"),
        VoiceLanguage("kn-IN", "Kannada", "ಕನ್ನಡ", "🇮🇳"),
        VoiceLanguage("ml-IN", "Malayalam", "മലയാളം", "🇮🇳"),
        VoiceLanguage("bn-IN", "Bengali (India)", "বাংলা", "🇮🇳"),
        VoiceLanguage("bn-BD", "Bengali (Bangladesh)", "বাংলা", "🇧🇩"),
        VoiceLanguage("mr-IN", "Marathi", "मराठी", "🇮🇳"),
        VoiceLanguage("gu-IN", "Gujarati", "ગુજરાતી", "🇮🇳"),
        VoiceLanguage("pa-IN", "Punjabi", "ਪੰਜਾਬੀ", "🇮🇳"),
        VoiceLanguage("ur-IN", "Urdu (India)", "اردو", "🇮🇳"),
        VoiceLanguage("ur-PK", "Urdu (Pakistan)", "اردو", "🇵🇰"),
        VoiceLanguage("es-ES", "Spanish (Spain)", "Español", "🇪🇸"),
        VoiceLanguage("es-MX", "Spanish (Mexico)", "Español", "🇲🇽"),
        VoiceLanguage("es-US", "Spanish (US)", "Español", "🇺🇸"),
        VoiceLanguage("fr-FR", "French (France)", "Français", "🇫🇷"),
        VoiceLanguage("fr-CA", "French (Canada)", "Français", "🇨🇦"),
        VoiceLanguage("de-DE", "German", "Deutsch", "🇩🇪"),
        VoiceLanguage("it-IT", "Italian", "Italiano", "🇮🇹"),
        VoiceLanguage("pt-BR", "Portuguese (Brazil)", "Português", "🇧🇷"),
        VoiceLanguage("pt-PT", "Portuguese (Portugal)", "Português", "🇵🇹"),
        VoiceLanguage("ru-RU", "Russian", "Русский", "🇷🇺"),
        VoiceLanguage("zh-CN", "Chinese (Simplified)", "简体中文", "🇨🇳"),
        VoiceLanguage("zh-TW", "Chinese (Traditional)", "繁體中文", "🇹🇼"),
        VoiceLanguage("zh-HK", "Cantonese (Hong Kong)", "廣東話", "🇭🇰"),
        VoiceLanguage("ja-JP", "Japanese", "日本語", "🇯🇵"),
        VoiceLanguage("ko-KR", "Korean", "한국어", "🇰🇷"),
        VoiceLanguage("ar-SA", "Arabic (Saudi Arabia)", "العربية", "🇸🇦"),
        VoiceLanguage("ar-AE", "Arabic (UAE)", "العربية", "🇦🇪"),
        VoiceLanguage("ar-EG", "Arabic (Egypt)", "العربية", "🇪🇬"),
        VoiceLanguage("tr-TR", "Turkish", "Türkçe", "🇹🇷"),
        VoiceLanguage("nl-NL", "Dutch", "Nederlands", "🇳🇱"),
        VoiceLanguage("pl-PL", "Polish", "Polski", "🇵🇱"),
        VoiceLanguage("uk-UA", "Ukrainian", "Українська", "🇺🇦"),
        VoiceLanguage("vi-VN", "Vietnamese", "Tiếng Việt", "🇻🇳"),
        VoiceLanguage("th-TH", "Thai", "ไทย", "🇹🇭"),
        VoiceLanguage("id-ID", "Indonesian", "Bahasa Indonesia", "🇮🇩"),
        VoiceLanguage("ms-MY", "Malay", "Bahasa Melayu", "🇲🇾"),
        VoiceLanguage("fil-PH", "Filipino / Tagalog", "Filipino", "🇵🇭"),
        VoiceLanguage("sv-SE", "Swedish", "Svenska", "🇸🇪"),
        VoiceLanguage("no-NO", "Norwegian", "Norsk", "🇳🇴"),
        VoiceLanguage("da-DK", "Danish", "Dansk", "🇩🇰"),
        VoiceLanguage("fi-FI", "Finnish", "Suomi", "🇫🇮"),
        VoiceLanguage("el-GR", "Greek", "Ελληνικά", "🇬🇷"),
        VoiceLanguage("he-IL", "Hebrew", "עברית", "🇮🇱"),
        VoiceLanguage("cs-CZ", "Czech", "Čeština", "🇨🇿"),
        VoiceLanguage("sk-SK", "Slovak", "Slovenčina", "🇸🇰"),
        VoiceLanguage("hu-HU", "Hungarian", "Magyar", "🇭🇺"),
        VoiceLanguage("ro-RO", "Romanian", "Română", "🇷🇴"),
        VoiceLanguage("bg-BG", "Bulgarian", "Български", "🇧🇬"),
        VoiceLanguage("hr-HR", "Croatian", "Hrvatski", "🇭🇷"),
        VoiceLanguage("sr-RS", "Serbian", "Српски", "🇷🇸"),
        VoiceLanguage("sl-SI", "Slovenian", "Slovenščina", "🇸🇮"),
        VoiceLanguage("et-EE", "Estonian", "Eesti", "🇪🇪"),
        VoiceLanguage("lv-LV", "Latvian", "Latviešu", "🇱🇻"),
        VoiceLanguage("lt-LT", "Lithuanian", "Lietuvių", "🇱🇹"),
        VoiceLanguage("fa-IR", "Persian (Farsi)", "فارسی", "🇮🇷"),
        VoiceLanguage("sw-KE", "Swahili", "Kiswahili", "🇰🇪"),
        VoiceLanguage("af-ZA", "Afrikaans", "Afrikaans", "🇿🇦"),
        VoiceLanguage("zu-ZA", "Zulu", "isiZulu", "🇿🇦"),
        VoiceLanguage("am-ET", "Amharic", "አማርኛ", "🇪🇹"),
        VoiceLanguage("ne-NP", "Nepali", "नेपाली", "🇳🇵"),
        VoiceLanguage("si-LK", "Sinhala", "සිංහල", "🇱🇰"),
        VoiceLanguage("my-MM", "Burmese", "မြန်မာ", "🇲🇲"),
        VoiceLanguage("km-KH", "Khmer", "ខ្មែរ", "🇰🇭"),
        VoiceLanguage("lo-LA", "Lao", "ລາວ", "🇱🇦"),
        VoiceLanguage("ka-GE", "Georgian", "ქართული", "🇬🇪"),
        VoiceLanguage("hy-AM", "Armenian", "Հայերեն", "🇦🇲"),
        VoiceLanguage("az-AZ", "Azerbaijani", "Azərbaycan", "🇦🇿"),
        VoiceLanguage("kk-KZ", "Kazakh", "Қазақ тілі", "🇰🇿"),
        VoiceLanguage("uz-UZ", "Uzbek", "Oʻzbek", "🇺🇿"),
        VoiceLanguage("ca-ES", "Catalan", "Català", "🇪🇸"),
        VoiceLanguage("eu-ES", "Basque", "Euskara", "🇪🇸"),
        VoiceLanguage("gl-ES", "Galician", "Galego", "🇪🇸"),
        VoiceLanguage("is-IS", "Icelandic", "Íslenska", "🇮🇸"),
        VoiceLanguage("ga-IE", "Irish", "Gaeilge", "🇮🇪"),
        VoiceLanguage("cy-GB", "Welsh", "Cymraeg", "🏴󠁧󠁢󠁷󠁬󠁳󠁿")
    )

    fun filter(query: String): List<VoiceLanguage> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return ALL
        return ALL.filter {
            it.name.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }

    fun byCode(code: String): VoiceLanguage =
        ALL.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL.first()
}
