package com.smajenterprise.incognitoaway.feature.tabblocking.data

/** What browsers call incognito in their notifications, in every language we know of. */
object IncognitoWords {
    /** Chrome, and browsers that use its wording. Some languages are matched by the whole "close all incognito tabs" label. */
    val INCOGNITO = setOf(
        "incognito", "gizli", "inkognito", "ezkutuko", "tuntemattomana", "enkoyito", "penyamaran", "skekkja", "inkogno",
        "brez", "daahsoon", "inkonjito", "rusiah", "tebdili", "bojuboju", "fermer", "danh", "incògnit", "incógnito",
        "інкогніта", "инкогнито", "ছদ্মবেশী", "ινκόγκνιτο", "છુપા", "गुप्त", "inkognitó", "ինկոգնիտո", "גלישה בסתר",
        "シークレット", "ინკოგნიტო", "អនាមិក", "ಅಜ್ಞಾತ", "가명", "ບໍ່ລະບຸນາມ", "ആൾമാറാട്ടം", "нууц үг", "ရုပ်ဖျက်", "ਗੁਮਨਾਮ",
        "නොපැමිණියේය", "инцогнито", "மறைநிலை", "అజ్ఞాత", "ไม่ระบุนาม", "анонімний", "خفیہ", "تستر", "ناشناس", "پوشیدگی",
        "ינקאָגניטאָ", "匿名", "關閉所有無痕式分頁", "关闭所有隐身标签页", "모든 시크릿 탭 닫기", "ሁሉንም ማንነት የማያሳውቅ ትሮችን ይዝጉ",
        "إغلاق كافة علامات تبويب التصفح المتخفي", "Zavřít všechny anonymní karty",
        "Κλείσιμο όλων των καρτελών ανώνυμης περιήγησης", "Fermer tous les onglets de navigation privée",
        "Zatvori sve anonimne kartice", "Fechar todas as guias anônimas", "Fechar todos os separadores de navegação anónima",
        "Затвори све картице без архивирања", "Funga vichupo vyote fiche", "ปิดแท็บไม่ระบุตัวตนทั้งหมด",
        "Закрити всі анонімні вікна"
    )

    /** Edge and Brave, which say "private" instead. */
    val PRIVATE = setOf(
        "private", "privaat", "privatno", "privat", "pribado", "preifat", "privado", "privaatne", "pribatuak", "yksityinen",
        "privatna", "prive", "pribadi", "nzuzo", "privato", "privatus", "manokana", "peribadi", "zapadera", "prywatny",
        "zasebno", "sephiring", "swasta", "xususiy", "eyimfihlo", "نشر", "Şəxsi", "прыватны", "частен", "ব্যক্তিগত",
        "soukromé", "Privatgelände", "ιδιωτικός", "خصوصی", "privé", "príobháideach", "ખાનગી", "masu zaman kansu", "निजी",
        "magán", "մասնավոր", "einkaaðila", "פְּרָטִי", "プライベート", "კერძო", "жеке", "ឯកជន", "ಖಾಸಗಿ", "은밀한", "ສ່ວນບຸກຄົນ",
        "Privāts", "tūmataiti", "приватен", "സ്വകാര്യമാണ്", "хувийн", "खासगी", "ကိုယ်ပိုင်", "ਪ੍ਰਾਈਵੇਟ", "частный",
        "පුද්ගලික", "súkromné", "gaar ahaan", "приватни", "தனியார்", "ప్రైవేట్", "хусусӣ", "เอกชน", "özel", "приватний",
        "نجی", "riêng tư", "פּריוואַט", "ikọkọ", "私人的"
    )
}
