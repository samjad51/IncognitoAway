package com.smajenterprise.incognitoaway.core.preferences

import android.content.Context
import android.util.Log
import com.smajenterprise.incognitoaway.core.AppConstants
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.util.Arrays
import java.util.Scanner

/**
 * Created by samja on 21-May-17.
 */
@Deprecated("")
class LegacyAppConfig(private val context: Context) {
    var isMonitoringActivated: Boolean = true
    var password: String = "1234"
    var isShowMsgOnIncognitoClose: Boolean = false
    var msgOnIncognitoClose: String? = ""

    init {
        readAppConfigFile()
    }


    fun save() {
        val output = toFormatForFile()
        try {
            val fileOutput = File(context.getFilesDir(), AppConstants.APP_CONFIG_FILE_NAME)
            val fOut = FileOutputStream(fileOutput, false)
            fOut.write(output.toByteArray())
            fOut.close()
        } catch (e: IOException) {
            e.printStackTrace()
            Log.i("APP_LOG", "IOException while saving app config. " + e.message)
        }
    }


    /**
     * ACTIVATED (true/false)
     * PASSWORD
     * SHOW NOTIFICATION DELETED TOAST(true/false), NOTIFICATION DELETED TOAST (MSG)
     */
    private fun readAppConfigFile() {
        val appConfigFile = File(context.getFilesDir(), AppConstants.APP_CONFIG_FILE_NAME)
        try {
            val scanner = Scanner(appConfigFile)
            this.isMonitoringActivated = scanner.nextLine().toBoolean()
            this.password = scanner.nextLine()

            val incognitoCloseNotificationPrefs: Array<String?> =
                scanner.nextLine().split(AppConstants.SEPARATOR.toRegex())
                    .dropLastWhile { it.isEmpty() }
                    .toTypedArray() //get the next line, split based on the ","
            this.isShowMsgOnIncognitoClose =
                incognitoCloseNotificationPrefs[0].toBoolean() //first part will be a true/false
            if (this.isShowMsgOnIncognitoClose)  //if should show a message, then:
            {
                //Why are we doing all this? Just in case the error message contains a "," (ie: the separator)
                val msgToShowComponents =
                    Arrays.asList<String?>(*incognitoCloseNotificationPrefs) //turn the broken line of the file to a list
                msgToShowComponents.removeAt(0) //remove the first entry in the list (ie: the true/false as to if to show msg on incognito close)
                msgToShowComponents.toTypedArray().contentToString().replace(
                    "\\[|\\]|,|\\s".toRegex(),
                    ""
                ) //convert the list to an array, then print the array
                //normally Arrays.toString will be like [1,2,3], etc. The replace al will remove any of that
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace()
            Log.i("APP_LOG", "FileNotFoundException while parsing app config. " + e.message)
        }
    }

    private fun toFormatForFile(): String {
        var toFormat = ""
        toFormat += this.isMonitoringActivated
        toFormat += this.password
        toFormat += this.isShowMsgOnIncognitoClose.toString() + AppConstants.SEPARATOR + this.msgOnIncognitoClose
        return toFormat
    }
}
