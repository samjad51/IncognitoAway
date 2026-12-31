package com.smajenterprise.incognitoaway.feature.tabblocking.data

import java.util.LinkedList

/**
 * Created by samja on 07-Sep-17.
 */
class IncognitoWordTranslator : Translator() {
    override val wordInEnglish: MutableList<String?> get() {
        val list: MutableList<String?> = LinkedList<String?>()
        list.add("incognito")
        return list
    }

    override val wordInNonEnglishRomanText: MutableList<String?> get() {
        val list: MutableList<String?> = LinkedList<String?>()
        for (s in INCOGNITO_IN_SUPPORTED_ROMAN_LANGUAGES) {
            list.add(s)
        }
        return list
    }

    override val wordInNonEnglishNonRomanText: MutableList<String?> get() {
        val list: MutableList<String?> = LinkedList<String?>()
        for (s in INCOGNITO_IN_SUPPORTED_NON_ROMAN_LANGUAGES) {
            list.add(s)
        }
        return list
    }

    companion object {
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
            "匿名",
            "關閉所有無痕式分頁",  //close incognito tabs - CHINESE TRADITIONAL
            "关闭所有隐身标签页",  //close incognito tabs - CHINESE SIMPLIFIED
            "모든 시크릿 탭 닫기",  //close incognito tabs - some other language
            "ሁሉንም ማንነት የማያሳውቅ ትሮችን ይዝጉ",  //all below entries are saying close incognito tabs in full - multi language - ones not superceded by above
            "إغلاق كافة علامات تبويب التصفح المتخفي",  //close incognito tabs - arabic
            "Zavřít všechny anonymní karty",
            "Κλείσιμο όλων των καρτελών ανώνυμης περιήγησης",
            "Fermer tous les onglets de navigation privée",
            "Zatvori sve anonimne kartice",
            "모든 시크릿 탭 닫기",
            "Fechar todas as guias anônimas",
            "Fechar todos os separadores de navegação anónima",
            "Затвори све картице без архивирања",
            "Funga vichupo vyote fiche",
            "ปิดแท็บไม่ระบุตัวตนทั้งหมด",
            "Закрити всі анонімні вікна"
        )
    }
}
