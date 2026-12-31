package com.smajenterprise.incognitoaway.feature.changelock.domain

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/** Creates and checks [DelayToken]s for this phone. The signing key is kept in Android's Keystore and can't be read. */
class DelayTokens(
    private val context: Context,
    private val clock: () -> DelayToken.Clock = { systemClock(context) }
) {
    /** Android's ID for this phone. It's different for every app developer, and never leaves the phone except inside the token. */
    @SuppressLint("HardwareIds")
    private val deviceId: String =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()

    /** Otherwise the 3 days could be skipped by changing the date. */
    val clockIsAutomatic: Boolean
        get() = Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 0) == 1

    /** Null if the phone's clock is set by hand. */
    fun create(): String? = if (clockIsAutomatic) DelayToken.create(deviceId, clock(), ::sign) else null

    fun check(token: String): DelayToken.Result =
        if (clockIsAutomatic) DelayToken.check(token, deviceId, clock(), ::sign) else DelayToken.Result.ClockNotAutomatic

    private fun sign(data: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run { init(key()); doFinal(data) }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KEYSTORE).run {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN).build())
            generateKey()
        }
    }

    companion object {
        private const val KEYSTORE = "AndroidKeyStore"
        /** Changing this makes every token people are waiting on stop working. */
        private const val KEY_ALIAS = "delay_token"

        fun systemClock(context: Context) = DelayToken.Clock(
            wall = System.currentTimeMillis(),
            elapsed = SystemClock.elapsedRealtime(),
            // Added in Android 7; -1 before that.
            bootCount = Settings.Global.getInt(context.contentResolver, "boot_count", -1)
        )
    }
}
