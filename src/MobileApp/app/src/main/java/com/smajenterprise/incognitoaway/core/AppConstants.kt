package com.smajenterprise.incognitoaway.core

import com.smajenterprise.incognitoaway.BuildConfig

/**
 * Created by samja on 14-May-17.
 */
object AppConstants {
    const val APP_NAME: String = "Keep It Blocked"
    const val APP_VERSION: String = "1.09"
    val APP_VERSION_TEXT: String = "version " + APP_VERSION
    const val DEV_EMAIL: String = "smajenterprise@gmail.com"
    const val DEV_WEBSITE: String = "http://www.smajenterprise.com"
    const val APP_PLAYSTORE_URL: String =
        "https://play.google.com/store/apps/details?id=com.smajenterprise.incognitoaway"
    const val WEBSITE: String = "https://keepitblocked.com"
    /** Sends an unlock code to the accountability partner. */
    const val REQUEST_UNLOCK_CODE_WEBSITE: String = "$WEBSITE/request-unlock-code"
    const val UNLOCK_KEYS_URL: String = "${BuildConfig.API_BASE_URL}/unlock-codes/keys"
    /** Play flavour only: explains Strict mode, which that build doesn't have. */
    const val STRICT_MODE_WEBSITE: String =
        "https://keepitblocked.com/strict-mode?ei=com.smajenterprise.incognitoaway"
    const val IA_PASSWORD_RECOVERY_WEBSITE: String =
        "http://www.smajenterprise.com/apps/incognitoaway/recover"
    // Private DNS (DNS-over-TLS) host locked in at the Strict protection level
    const val DEVICE_OWNER_DNS_HOST: String = "adult-filter-dns.cleanbrowsing.org"

    const val IA_HELP_WEBSITE: String = "http://www.smajenterprise.com/apps/incognitoaway/help"

    val CHROME_PACKAGE_NAMES: Array<String?> = arrayOf<String?>(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary"
    )

    val EDGE_PACKAGE_NAMES: Array<String?> = arrayOf<String?>(
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.microsoft.edge"
    )

    //These are the packages for Chrome clone browsers (browsers based on the Chromium project), for which Tab Blocking is possible
    val CHROMIUM_PACKAGE_NAMES: Array<String?> = arrayOf<String?>(
        "org.iron.srware",
        "com.ecosia.android",
        "com.mokee.yubrowser",
        "fyi.start.web.browser",
    )

    const val APP_CONFIG_FILE_NAME: String = "appConfig.csv"
    const val SEPARATOR: String = ","

    const val TIME_FORMAT: String = "HH:mm"

    const val SECRET_CODE_TO_LAUNCH_APP: String = "*#*#20017#*#*"
    const val URL_TO_LAUNCH_APP: String = "www.smajenterprise.com/apps/incognitoaway/launch"

    val INCOGNITO_IN_SUPPORTED_ROMAN_LANGUAGES: Array<String?> = arrayOf<String?>(
        "incognito",
        "gizli",
        "inkognito",
        "ezkutuko",
        "tuntemattomana",
        "enkoyito",
        "penyamaran",
        "skekkja",
        "inkogno",
        "brez",
        "daahsoon",
        "inkonjito",
        "rusiah",
        "tebdili",
        "bojuboju",
        "fermer" //FRA
    )

    val INCOGNITO_IN_SUPPORTED_NON_ROMAN_LANGUAGES: Array<String?> = arrayOf<String?>(
        "danh",
        "incògnit",
        "incógnito",
        "інкогніта",
        "инкогнито",
        "ছদ্মবেশী",
        "ινκόγκνιτο",
        "છુપા",
        "गुप्त",
        "inkognitó",
        "ինկոգնիտո",
        " גלישה בסתר",
        "シークレット",
        "ინკოგნიტო",
        "អនាមិក",
        "ಅಜ್ಞಾತ",
        "가명",
        "ບໍ່ລະບຸນາມ",
        "ആൾമാറാട്ടം",
        "нууц үг",
        "ရုပ်ဖျက်",
        "ਗੁਮਨਾਮ",
        "නොපැමිණියේය",
        "инцогнито",
        "மறைநிலை",
        "అజ్ఞాత",
        "ไม่ระบุนาม",
        "анонімний",
        "خفیہ",
        "تستر",
        "ناشناس",
        "پوشیدگی",  //URDU
        "ינקאָגניטאָ",
        "匿名"
    )
}
