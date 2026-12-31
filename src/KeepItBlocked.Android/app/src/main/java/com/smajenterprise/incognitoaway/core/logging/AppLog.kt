package com.smajenterprise.incognitoaway.core.logging

import android.util.Log

/**
 * Created by samja on 09-Sep-17.
 */
object AppLog {
    private const val SHOULD_LOG = true

    fun i(tag: String?, string: String) {
        if (SHOULD_LOG) Log.i(tag, string)
    }

    fun e(tag: String?, string: String) {
        if (SHOULD_LOG) Log.e(tag, string)
    }

    fun d(tag: String?, string: String) {
        if (SHOULD_LOG) Log.d(tag, string)
    }

    fun v(tag: String?, string: String) {
        if (SHOULD_LOG) Log.v(tag, string)
    }

    fun w(tag: String?, string: String) {
        if (SHOULD_LOG) Log.w(tag, string)
    }
}