package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowserNotificationTest {
    private fun type(text: String, language: String = "en", pkg: String = CHROME, group: String = "") =
        BrowserNotification(pkg, "", text, group, 0).type(language)

    @Test
    fun detectsIncognitoTabsInEnglish() {
        assertEquals(Type.INCOGNITO_TAB, type("Close all Incognito tabs"))
        assertEquals(Type.INCOGNITO_TAB, type("Close all incognito tabs", pkg = "com.ecosia.android"))
        assertEquals(Type.INCOGNITO_TAB, type("Close all Private tabs", pkg = BRAVE))
        assertNull(type("Close all private tabs"))
        assertNull(type("Close all incognito tabs", pkg = BRAVE))
        assertNull(type("What is incognito mode?"))
    }

    @Test
    fun detectsIncognitoTabsInOtherLanguages() {
        mapOf(
            "fr" to "Fermer tous les onglets de navigation privée",
            "ru" to "Закрыть все вкладки инкогнито",
            "de" to "Alle Inkognito-Tabs schließen",
            "tr" to "TÜM GIZLI SEKMELERI KAPAT",
            "cs" to "Zavřít všechny anonymní karty",
            "ja" to "シークレット タブをすべて閉じる",
            "iw" to "סגירת כל הכרטיסיות של גלישה בסתר"
        ).forEach { (language, text) -> assertEquals(language, Type.INCOGNITO_TAB, type(text, language)) }
        assertEquals(Type.INCOGNITO_TAB, type("Alle privaten Tabs schließen", "de", BRAVE))
        assertNull(type("Neue Nachricht", "de"))
    }

    /** Its three-letter code, ben, contains "en". */
    @Test
    fun bengaliIsNotTreatedAsEnglish() {
        assertEquals(Type.INCOGNITO_TAB, type("সব ছদ্মবেশী ট্যাব বন্ধ করুন", "bn"))
        assertEquals(Type.INCOGNITO_TAB, type("সব ব্যক্তিগত ট্যাব বন্ধ করুন", "bn", BRAVE))
    }

    @Test
    fun detectsDownloadsAndMediaByTheirGroup() {
        assertEquals(Type.DOWNLOAD, type("Download complete", group = "0|com.android.chrome|g:Downloads"))
        assertNull(type("Downloading… 50%", group = "Downloads"))
        assertNull(type("Download complete"))
        assertEquals(Type.MULTIMEDIA, type("www.youtube.com", group = "MediaPlayback"))
        assertNull(type("www.youtube.com", group = "Sites"))
    }

    private companion object {
        const val CHROME = "com.android.chrome"
        const val BRAVE = "com.brave.browser"
    }
}
