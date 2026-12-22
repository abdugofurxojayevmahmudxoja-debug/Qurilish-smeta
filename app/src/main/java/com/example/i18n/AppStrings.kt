package com.example.i18n

data class AppLanguage(
    val code: String,
    val label: String,
    val reviewed: Boolean,
    val rtl: Boolean = false
)

val supportedLanguages: List<AppLanguage> = listOf(
    AppLanguage("uz", "O'zbek (lotin)", reviewed = true),
    AppLanguage("uz_new", "O'zbek (yangi alifbo)", reviewed = false),
    AppLanguage("uz_cyrl", "Ўзбек (кирилл)", reviewed = false),
    AppLanguage("kaa", "Qaraqalpaqsha", reviewed = false),
    AppLanguage("en", "English", reviewed = true),
    AppLanguage("ru", "Русский", reviewed = false),
    AppLanguage("kk", "Қазақша", reviewed = false),
    AppLanguage("ky", "Кыргызча", reviewed = false),
    AppLanguage("tg", "Тоҷикӣ", reviewed = false),
    AppLanguage("tk", "Türkmençe", reviewed = false),
    AppLanguage("prs", "دری / پښتو", reviewed = false, rtl = true),
    AppLanguage("tr", "Türkçe", reviewed = false),
    AppLanguage("az", "Azərbaycan", reviewed = false),
    AppLanguage("fa", "فارسی", reviewed = false, rtl = true),
    AppLanguage("hi", "हिन्दी", reviewed = false),
    AppLanguage("zh", "中文", reviewed = false),
    AppLanguage("de", "Deutsch", reviewed = false),
    AppLanguage("es", "Español", reviewed = false)
)

data class LocalizedStrings(
    val slogan: String,
    val tabCalc: String,
    val tabMarket: String,
    val tabPlanner: String,
    val tabHub: String,
    val tabProfile: String,
    val modeStandard: String,
    val modeAi: String,
    val modeDetail: String,
    val calcTitle: String,
    val wallAreaLabel: String,
    val concreteVolLabel: String,
    val wasteLabel: String,
    val saveVersion: String,
    val copyJson: String,
    val totalEstimate: String,
    val formulaLabel: String,
    val signInGoogle: String,
    val whoAreYou: String,
    val verifiedBadge: String,
    val unverifiedBadge: String,
    val comingSoon: String,
    val aiNote: String,
    val aiAssistantTitle: String,
    val askAiPlaceholder: String,
    val marketTitle: String,
    val plannerTitle: String,
    val calcFromPlan: String,
    val trackerTitle: String,
    val jobsTitle: String,
    val craftsmenTitle: String,
    val settingsTitle: String,
    val myNorms: String,
    val adminPanel: String
)

private val uzStrings = LocalizedStrings(
    slogan = "Qurilish xarajatlarini ishonchli va aniq hisoblaymiz: tez, qulay, aniq natija.",
    tabCalc = "Smeta",
    tabMarket = "Market",
    tabPlanner = "Reja",
    tabHub = "Jarayon",
    tabProfile = "Profil",
    modeStandard = "Standart",
    modeAi = "AI Prompt",
    modeDetail = "Batafsil",
    calcTitle = "Uy Qurilish Kalkulyatori",
    wallAreaLabel = "Devor maydoni (net, m²)",
    concreteVolLabel = "Beton hajmi M300 (m³)",
    wasteLabel = "Otxod / zaxira (%)",
    saveVersion = "Versiya saqlash",
    copyJson = "JSON nusxa",
    totalEstimate = "Jami taxminiy summa",
    formulaLabel = "Formula",
    signInGoogle = "Google orqali kirish",
    whoAreYou = "Siz kimsiz?",
    verifiedBadge = "Tasdiqlangan",
    unverifiedBadge = "Tasdiqlanmagan",
    comingSoon = "Tez orada",
    aiNote = "Ustalar narxi AI tomonidan taxminiy hisoblanadi, yakuniy narxni usta belgilaydi.",
    aiAssistantTitle = "AI Yordamchi (Smetachi)",
    askAiPlaceholder = "Formula yoki uy o'lchamlarini yozing...",
    marketTitle = "Materiallar Marketi",
    plannerTitle = "2D / 3D Uy Rejasi",
    calcFromPlan = "Rejadan smeta hisoblash",
    trackerTitle = "24/7 Live Nazorat",
    jobsTitle = "E'lonlar",
    craftsmenTitle = "Ustalarni topish",
    settingsTitle = "Sozlamalar",
    myNorms = "Mening normalarim (N1–N6)",
    adminPanel = "Admin panel"
)

private val enStrings = LocalizedStrings(
    slogan = "Reliable, formula-backed construction estimation: fast, clear, exact results.",
    tabCalc = "Estimate",
    tabMarket = "Market",
    tabPlanner = "Plan",
    tabHub = "Site Hub",
    tabProfile = "Profile",
    modeStandard = "Standard",
    modeAi = "AI Prompt",
    modeDetail = "Detailed",
    calcTitle = "House Construction Estimator",
    wallAreaLabel = "Net wall area (m²)",
    concreteVolLabel = "Concrete volume M300 (m³)",
    wasteLabel = "Waste reserve (%)",
    saveVersion = "Save version",
    copyJson = "Copy JSON",
    totalEstimate = "Total estimated cost",
    formulaLabel = "Formula",
    signInGoogle = "Continue with Google",
    whoAreYou = "Who are you?",
    verifiedBadge = "Verified",
    unverifiedBadge = "Unverified",
    comingSoon = "Coming soon",
    aiNote = "Labour rates are estimated for guidance only; final rates are set by the contractor.",
    aiAssistantTitle = "AI Estimator Assistant",
    askAiPlaceholder = "Ask about a formula or house dimensions...",
    marketTitle = "Materials Marketplace",
    plannerTitle = "2D / 3D House Planner",
    calcFromPlan = "Calculate Project Cost",
    trackerTitle = "24/7 Live Tracker",
    jobsTitle = "Job Board (E'lonlar)",
    craftsmenTitle = "Find Craftsmen",
    settingsTitle = "Settings",
    myNorms = "My Norms (N1–N6)",
    adminPanel = "Admin Panel"
)

private val ruStrings = enStrings.copy(
    slogan = "Надёжная смета строительства на основе формул: быстро, прозрачно, точно.",
    tabCalc = "Смета", tabMarket = "Маркет", tabPlanner = "План", tabHub = "Объект", tabProfile = "Профиль",
    modeStandard = "Стандарт", modeAi = "AI Промпт", modeDetail = "Детально",
    calcTitle = "Калькулятор строительства", wallAreaLabel = "Площадь стен (нетто, м²)",
    concreteVolLabel = "Объём бетона M300 (м³)", wasteLabel = "Запас / отход (%)",
    saveVersion = "Сохранить версию", copyJson = "Копировать JSON", totalEstimate = "Итого по смете",
    formulaLabel = "Формула", signInGoogle = "Войти через Google", whoAreYou = "Кто вы?",
    verifiedBadge = "Подтверждён", unverifiedBadge = "Не подтверждён", comingSoon = "Скоро",
    aiAssistantTitle = "AI Ассистент (Сметчик)", askAiPlaceholder = "Спросите про формулу или параметры дома...",
    marketTitle = "Маркетплейс материалов", plannerTitle = "2D / 3D План дома",
    calcFromPlan = "Рассчитать по плану", trackerTitle = "Live-контроль 24/7",
    jobsTitle = "Объявления", craftsmenTitle = "Найти мастеров",
    settingsTitle = "Настройки", myNorms = "Мои нормы (N1–N6)", adminPanel = "Админ панель"
)

private val uzNewStrings = uzStrings.copy(
    calcTitle = "Uy Quriliş Kalkulyatori",
    tabProfile = "Profil",
    tabHub = "Jarayon"
)

fun getStrings(code: String): LocalizedStrings = when (code) {
    "uz" -> uzStrings
    "en" -> enStrings
    "ru" -> ruStrings
    "uz_new" -> uzStrings.copy(calcTitle = "Uy Quriliş Kalkulyatori", modeDetail = "Batafsil", jobsTitle = "E'lonlar", tabMarket = "Market")
    "uz_cyrl" -> uzStrings.copy(
        tabCalc = "Смета", tabMarket = "Маркет", tabPlanner = "Режа", tabHub = "Жараён", tabProfile = "Профиль",
        calcTitle = "Уй Қурилиш Калкулятори", signInGoogle = "Google орқали кириш", whoAreYou = "Сиз кимсиз?",
        verifiedBadge = "Тасдиқланган", unverifiedBadge = "Тасдиқланмаган", totalEstimate = "Жами тахминий сумма"
    )
    "kaa" -> uzStrings.copy(calcTitle = "Úy Qurılıs Kalkulyatorı", whoAreYou = "Siz kimisiz?")
    "kk" -> ruStrings.copy(tabCalc = "Смета", calcTitle = "Үй құрылыс калькуляторы", whoAreYou = "Сіз кімсіз?")
    "ky" -> ruStrings.copy(calcTitle = "Үй курулуш калькулятору", whoAreYou = "Сиз кимсиз?")
    "tg" -> ruStrings.copy(calcTitle = "Ҳисобкунаки сохтмони хона", whoAreYou = "Шумо кистед?")
    "tk" -> uzStrings.copy(calcTitle = "Öý gurluşyk kalkulýatory", whoAreYou = "Siz kim?")
    "tr" -> enStrings.copy(
        tabCalc = "Metraj", tabMarket = "Market", tabPlanner = "Plan", tabHub = "Şantiye", tabProfile = "Profil",
        calcTitle = "Ev İnşaat Hesaplayıcı", whoAreYou = "Siz kimsiniz?", verifiedBadge = "Onaylı", unverifiedBadge = "Onaysız"
    )
    "az" -> enStrings.copy(
        tabCalc = "Smeta", tabMarket = "Market", tabPlanner = "Plan", tabHub = "Tikinti", tabProfile = "Profil",
        calcTitle = "Ev Tikinti Kalkulyatoru", whoAreYou = "Siz kimsiniz?", verifiedBadge = "Təsdiqlənib"
    )
    "fa", "prs" -> enStrings.copy(
        tabCalc = "برآورد", tabMarket = "بازار", tabPlanner = "نقشه", tabHub = "پیگیری", tabProfile = "پروفایل",
        calcTitle = "محاسبه‌گر ساخت خانه", totalEstimate = "جمع کل برآورد", whoAreYou = "شما چه نقشی دارید؟",
        verifiedBadge = "تایید شده", unverifiedBadge = "تایید نشده"
    )
    "hi" -> enStrings.copy(calcTitle = "निर्माण लागत कैलकुलेटर", tabCalc = "अनुमान", tabMarket = "बाज़ार", whoAreYou = "आप कौन हैं?")
    "zh" -> enStrings.copy(calcTitle = "房屋建造预算计算器", tabCalc = "预算", tabMarket = "建材市场", tabPlanner = "平面图", tabProfile = "我的", whoAreYou = "您的身份？")
    "de" -> enStrings.copy(calcTitle = "Hausbau-Kalkulator", tabCalc = "Smeta", tabMarket = "Markt", tabPlanner = "Plan", tabProfile = "Profil", whoAreYou = "Wer sind Sie?")
    "es" -> enStrings.copy(calcTitle = "Calculadora de Construcción", tabCalc = "Presupuesto", tabMarket = "Mercado", tabPlanner = "Plano", tabProfile = "Perfil", whoAreYou = "¿Quién eres?")
    else -> uzStrings
}

fun isRtlLanguage(code: String): Boolean = supportedLanguages.firstOrNull { it.code == code }?.rtl == true
