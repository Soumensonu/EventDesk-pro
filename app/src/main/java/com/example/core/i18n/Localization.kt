package com.example.core.i18n

enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String
) {
    ENGLISH("en", "English", "English"),
    BENGALI("bn", "Bengali", "বাংলা"),
    HINDI("hi", "Hindi", "हिन्दी"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    TELUGU("te", "Telugu", "తెలుగు"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    MALAYALAM("ml", "Malayalam", "മലയാളം")
}

data class LocalizedStrings(
    val appTitle: String,
    val offlineReady: String,
    val onlineReady: String = "Online Ready",
    val controlRoom: String,
    val activeEvents: String,
    val clientDues: String,
    val vendorPayables: String,
    val collectionProgress: String,
    val urgentActions: String,
    val ongoing: String,
    val upcoming: String,
    val completed: String,
    val navHome: String,
    val navEvents: String,
    val navStock: String,
    val navLedger: String,
    val navMore: String = "More",
    val managerMode: String,
    val fieldMode: String,
    val createEvent: String,
    val moduleStudio: String,
    val settings: String,
    val pettyCashWallet: String,
    val uploadBill: String,
    val assignedEvent: String,
    val privacyLockedNote: String,
    val nonDestructiveBanner: String
)

object LocalizationEngine {
    private val en = LocalizedStrings(
        appTitle = "EventDesk Pro",
        offlineReady = "Local Ready",
        onlineReady = "Online Ready",
        controlRoom = "Control Room",
        activeEvents = "Active",
        clientDues = "Client Dues",
        vendorPayables = "Payables",
        collectionProgress = "Collected",
        urgentActions = "Urgent Action Strip",
        ongoing = "Ongoing",
        upcoming = "Upcoming",
        completed = "Completed",
        navHome = "Home",
        navEvents = "Events",
        navStock = "Godown",
        navLedger = "Ledger",
        navMore = "More",
        managerMode = "Manager Mode",
        fieldMode = "Field Mode",
        createEvent = "New Event",
        moduleStudio = "Module Studio",
        settings = "Settings",
        pettyCashWallet = "Petty Cash Wallet",
        uploadBill = "+ Upload Bill",
        assignedEvent = "Today's Assigned Event",
        privacyLockedNote = "Financials & rates hidden for Supervisor role",
        nonDestructiveBanner = "Disabling a module only hides it from screens — your saved data is never deleted."
    )

    private val bn = en.copy(
        offlineReady = "লোকাল প্রস্তুত",
        onlineReady = "অনলাইন প্রস্তুত",
        controlRoom = "কন্ট্রোল রুম",
        activeEvents = "চলমান",
        clientDues = "বকেয়া",
        vendorPayables = "দেয়",
        collectionProgress = "সংগৃহীত",
        urgentActions = "জরুরি পদক্ষেপ",
        ongoing = "চলমান",
        upcoming = "আসন্ন",
        completed = "সম্পন্ন",
        navHome = "হোম",
        navEvents = "ইভেন্ট",
        navStock = "গোডাউন",
        navLedger = "খাতা",
        navMore = "আরও",
        managerMode = "ম্যানেজার মোড",
        fieldMode = "ফিল্ড মোড",
        createEvent = "নতুন ইভেন্ট",
        moduleStudio = "মডিউল স্টুডিও",
        settings = "সেটিংস",
        pettyCashWallet = "পেটি ক্যাশ ওয়ালেট",
        uploadBill = "+ বিল আপলোড",
        assignedEvent = "আজকের নির্ধারিত ইভেন্ট"
    )

    private val hi = en.copy(
        offlineReady = "लोकल तैयार",
        onlineReady = "ऑनलाइन तैयार",
        controlRoom = "कंट्रोल रूम",
        activeEvents = "सक्रिय",
        clientDues = "बकाया",
        vendorPayables = "देय राशि",
        collectionProgress = "प्राप्त",
        urgentActions = "तत्काल कार्य",
        ongoing = "चालू",
        upcoming = "आगामी",
        completed = "पूर्ण",
        navHome = "होम",
        navEvents = "इवेंट्स",
        navStock = "गोदाम",
        navLedger = "खाता",
        navMore = "और",
        managerMode = "मैनेजर मोड",
        fieldMode = "फील्ड मोड",
        createEvent = "नया इवेंट",
        moduleStudio = "मॉड्यूल स्टूडियो",
        settings = "सेटिंग्स",
        pettyCashWallet = "पेटी कैश वॉलेट",
        uploadBill = "+ बिल अपलोड करें",
        assignedEvent = "आज का निर्धारित इवेंट"
    )

    private val od = en.copy(
        offlineReady = "ଲୋକାଲ୍ ପ୍ରସ୍ତୁତ",
        onlineReady = "ଅନଲାଇନ୍ ପ୍ରସ୍ତୁତ",
        controlRoom = "କଣ୍ଟ୍ରୋଲ୍ ରୁମ୍",
        activeEvents = "ସକ୍ରିୟ",
        clientDues = "ବାକି",
        vendorPayables = "ଦେୟ",
        collectionProgress = "ସଂଗୃହୀତ",
        navHome = "ହୋମ୍",
        navEvents = "ଇଭେଣ୍ଟ",
        navStock = "ଗୋଦାମ",
        navLedger = "ହିସାବ",
        navMore = "ଅଧିକ",
        createEvent = "ନୂଆ ଇଭେଣ୍ଟ",
        settings = "ସେଟିଂସ୍"
    )

    private val ta = en.copy(
        offlineReady = "உள்ளூர் தயார்",
        onlineReady = "ஆன்லைன் தயார்",
        controlRoom = "கட்டுப்பாட்டு அறை",
        activeEvents = "நடப்பில்",
        clientDues = "நிலுவை",
        vendorPayables = "செலுத்த வேண்டியவை",
        collectionProgress = "வசூல்",
        navHome = "முகப்பு",
        navEvents = "நிகழ்வுகள்",
        navStock = "கிடங்கு",
        navLedger = "கணக்கு",
        navMore = "மேலும்",
        createEvent = "புதிய நிகழ்வு",
        settings = "அமைப்புகள்"
    )

    private val te = en.copy(
        offlineReady = "లోకల్ సిద్ధం",
        onlineReady = "ఆన్‌లైన్ సిద్ధం",
        controlRoom = "కంట్రోల్ రూమ్",
        activeEvents = "క్రియాశీల",
        clientDues = "బకాయిలు",
        vendorPayables = "చెల్లింపులు",
        collectionProgress = "వసూలు",
        navHome = "హోమ్",
        navEvents = "ఈవెంట్స్",
        navStock = "గోడౌన్",
        navLedger = "లెడ్జర్",
        navMore = "మరిన్ని",
        createEvent = "కొత్త ఈవెంట్",
        settings = "సెట్టింగ్‌లు"
    )

    private val kn = en.copy(
        offlineReady = "ಲೋಕಲ್ ಸಿದ್ಧ",
        onlineReady = "ಆನ್‌ಲೈನ್ ಸಿದ್ಧ",
        controlRoom = "ಕಂಟ್ರೋಲ್ ರೂಮ್",
        activeEvents = "ಸಕ್ರಿಯ",
        clientDues = "ಬಾಕಿ",
        vendorPayables = "ಪಾವತಿಗಳು",
        collectionProgress = "ಸಂಗ್ರಹಣೆ",
        navHome = "ಹೋಮ್",
        navEvents = "ಈವೆಂಟ್ಸ್",
        navStock = "ಗೋಡೌನ್",
        navLedger = "ಲೆಡ್ಜರ್",
        navMore = "ಇನ್ನಷ್ಟು",
        createEvent = "ಹೊಸ ಈವೆಂಟ್",
        settings = "ಸೆಟ್ಟಿಂಗ್ಸ್"
    )

    private val ml = en.copy(
        offlineReady = "ലോക്കൽ തയ്യാർ",
        onlineReady = "ഓൺലൈൻ തയ്യാർ",
        controlRoom = "കൺട്രോൾ റൂം",
        activeEvents = "സജീവം",
        clientDues = "ബാക്കി",
        vendorPayables = "നൽകാനുള്ളത്",
        collectionProgress = "ശേഖരിച്ചത്",
        navHome = "ഹോം",
        navEvents = "ഇവന്റുകൾ",
        navStock = "ഗോഡൗൺ",
        navLedger = "ലെഡ്ജർ",
        navMore = "കൂടുതൽ",
        createEvent = "പുതിയ ഇവന്റ്",
        settings = "ക്രമീകരണങ്ങൾ"
    )

    fun strings(language: AppLanguage): LocalizedStrings = when (language) {
        AppLanguage.ENGLISH -> en
        AppLanguage.BENGALI -> bn
        AppLanguage.HINDI -> hi
        AppLanguage.ODIA -> od
        AppLanguage.TAMIL -> ta
        AppLanguage.TELUGU -> te
        AppLanguage.KANNADA -> kn
        AppLanguage.MALAYALAM -> ml
    }

    fun formatShareGreeting(language: AppLanguage, eventTitle: String, venue: String): String =
        when (language) {
            AppLanguage.ENGLISH -> "EventDesk Pro Brief — $eventTitle at $venue"
            AppLanguage.BENGALI -> "EventDesk Pro সংক্ষিপ্তসার — $eventTitle ($venue)"
            AppLanguage.HINDI -> "EventDesk Pro विवरण — $eventTitle ($venue)"
            AppLanguage.ODIA -> "EventDesk Pro ବିବରଣୀ — $eventTitle ($venue)"
            AppLanguage.TAMIL -> "EventDesk Pro சுருக்கம் — $eventTitle ($venue)"
            AppLanguage.TELUGU -> "EventDesk Pro వివరాలు — $eventTitle ($venue)"
            AppLanguage.KANNADA -> "EventDesk Pro ವಿವರ — $eventTitle ($venue)"
            AppLanguage.MALAYALAM -> "EventDesk Pro വിവരങ്ങൾ — $eventTitle ($venue)"
        }
}
