package com.smajenterprise.incognitoaway.feature.protection.domain

import android.content.Context

/** Google Play build: Strict (Device Owner) doesn't exist, so everything behaves as at Basic. */
class DeviceOwnerManager(context: Context) : ProtectionPolicies(context) {
    companion object {
        fun isStrictSupported(): Boolean = false
    }
}
