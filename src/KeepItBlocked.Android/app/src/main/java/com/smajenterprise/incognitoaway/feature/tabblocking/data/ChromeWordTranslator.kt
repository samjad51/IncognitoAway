package com.smajenterprise.incognitoaway.feature.tabblocking.data

import java.util.LinkedList

/**
 * Created by samja on 07-Sep-17.
 */
class ChromeWordTranslator : Translator() {
    override val wordInEnglish: MutableList<String?> get() {
        val list: MutableList<String?> = LinkedList<String?>()
        list.add("chrome")
        return list
    }

    override val wordInNonEnglishRomanText: MutableList<String?> get() {
        val list: MutableList<String?> = LinkedList<String?>()
        list.add("chroom")
        list.add("xrom")
        list.add("hrom")
        list.add("crom")
        list.add("chrome")
        list.add("crome")
        list.add("krom")
        list.add("chrom")
        list.add("cromo")
        list.add("kroom")
        list.add("kromi")
        list.add("chromas")
        list.add("hroms")
        list.add("Tuhinga")
        list.add("cromada")
        return list
    }

    override val wordInNonEnglishNonRomanText: MutableList<String?> get() {
        val list: MutableList<String?> = LinkedList<String?>()
        list.add("كروم")
        list.add("хром")
        list.add("ক্রৌমিয়াম")
        list.add("χρώμιο")
        list.add("کروم")
        list.add("ક્રોમ")
        list.add("क्रोम")
        list.add("króm")
        list.add("քրոմ")
        list.add("כרום")
        list.add("クロム")
        list.add("ქრომი")
        list.add("ಕ್ರೋಮ್")
        list.add("크롬")
        list.add("ക്രോം")
        list.add("ਕਰੋਮ")
        list.add("ක්රෝමියම්")
        list.add("chróm")
        list.add("குரோம்")
        list.add("క్రోమ్")
        list.add("โครเมียม")
        list.add("קראָום")
        list.add("铬")
        list.add("鉻")
        return list
    }
}
