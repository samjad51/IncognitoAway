package com.smajenterprise.incognitoaway.feature.tabblocking.domain

import com.smajenterprise.incognitoaway.feature.tabblocking.data.IncognitoWordTranslator
import com.smajenterprise.incognitoaway.feature.tabblocking.data.PrivateWordTranslator
import com.smajenterprise.incognitoaway.feature.tabblocking.data.Translator
import java.util.Locale

/**
 * Created by samja on 21-Oct-17.
 */
class IncognitoTabNotificationValidator(private val notification: NotificationHolder) {
    val isIncognitoTabOpenNotification: Boolean
        get() {
            if (notification.isNotificationFromChrome) {
                return checkChromeConditions()
            }
            if (notification.isNotificationFromEdge) {
                return checkMicrosoftEdgeConditions()
            }
            if (notification.isNotificationFromChromium) {
                return checkChromeConditions()
            }

            return false
        }

    /**
     * Checks whether or not that a notification is an incognito open one
     * A notification is Incognito Open if:
     * It's a type of Chrome notification
     * Notification title contains Chrome
     * Notification text has the words "close" and "incognito"
     *
     * @return if this is an incognito notification
     */
    private fun checkChromeConditions(): Boolean {
        val lowerCaseNotificationText =
            notification.text.lowercase(Locale.getDefault()) //get this notifications text
        if (Locale.getDefault().getISO3Language().lowercase(Locale.getDefault())
                .contains("en")
        )  //if its an english type language on the device
        {
            return lowerCaseNotificationText.contains("close") && lowerCaseNotificationText.contains(
                "incognito"
            ) //return true if the notification contains the terms, close and incognito
        } else { //check non english languages
            val incognitoTranslator: Translator = IncognitoWordTranslator()
            return incognitoTranslator.checkSentenceContainsWord(lowerCaseNotificationText)
        }
    }

    private fun checkMicrosoftEdgeConditions(): Boolean {
        val lowerCaseNotificationText = notification.text.lowercase(Locale.getDefault())
        if (Locale.getDefault().getISO3Language().lowercase(Locale.getDefault())
                .contains("en")
        )  //if english language on device
        {
            //return true if the notification contains the terms, close and incognito
            return lowerCaseNotificationText.contains("close") && lowerCaseNotificationText.contains(
                "private"
            )
        } else {
            //check non english languages
            val incognitoTranslator: Translator = PrivateWordTranslator()
            return incognitoTranslator.checkSentenceContainsWord(lowerCaseNotificationText)
        }
    }
}
