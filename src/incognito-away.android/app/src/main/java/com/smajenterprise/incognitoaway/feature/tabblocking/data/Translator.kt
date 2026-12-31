package com.smajenterprise.incognitoaway.feature.tabblocking.data

import android.util.Log
import java.util.Locale

/**
 * Created by samja on 07-Sep-17.
 */
abstract class Translator {
    fun checkSentenceContainsWord(sentence: String?): Boolean {
        try {
            if (checkSentenceContainedInList(sentence, this.wordInEnglish!!)) {
                return true
            }

            if (checkSentenceContainedInList(sentence, this.wordInNonEnglishRomanText!!)) {
                return true
            }

            if (checkSentenceContainedInList(sentence, this.wordInNonEnglishNonRomanText!!)) {
                return true
            }
        } catch (e: Exception) {
            Log.d("APP_LOG", "Exception on checking word " + sentence + " E: " + e.message)
            return true //if get an error, play it safe, and say it was an error
        }

        return false
    }

    private fun checkSentenceContainedInList(
        sentence: String?,
        list: MutableList<String?>
    ): Boolean {
        if (sentence != null) {
            for (translatedWord in list) {
                if (translatedWord != null) {
                    if (sentence.lowercase(Locale.getDefault()).contains(
                            translatedWord.lowercase(
                                Locale.getDefault()
                            )
                        )
                    ) {
                        return true
                    }
                }
            }
        }

        return false
    }

    protected abstract val wordInEnglish: MutableList<String?>?

    protected abstract val wordInNonEnglishRomanText: MutableList<String?>?

    protected abstract val wordInNonEnglishNonRomanText: MutableList<String?>?
}
