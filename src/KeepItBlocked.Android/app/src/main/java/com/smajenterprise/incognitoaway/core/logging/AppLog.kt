package com.smajenterprise.incognitoaway.core.logging

import android.util.Log
import com.smajenterprise.incognitoaway.BuildConfig

/**
 * Writes to Android's log. [d] and [i] do nothing in release builds. Never log the content of notifications, and
 * only mention sites or apps in [d] and [i].
 */
object AppLog {
    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) Log.d(tag, message)
    }

    fun i(tag: String, message: String) {
        if (BuildConfig.DEBUG) Log.i(tag, message)
    }

    fun w(tag: String, message: String) {
        Log.w(tag, message)
    }

    fun e(tag: String, message: String) {
        Log.e(tag, message)
    }
}
