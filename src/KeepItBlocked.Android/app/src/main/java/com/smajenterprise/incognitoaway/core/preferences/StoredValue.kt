package com.smajenterprise.incognitoaway.core.preferences

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** A setting saved under the name of the property it backs, so renaming the property loses what was saved. */
internal class StoredValue<T>(
    private val preferences: SharedPreferences,
    private val read: SharedPreferences.(key: String) -> T,
    private val write: SharedPreferences.Editor.(key: String, value: T) -> Unit
) : ReadWriteProperty<Any?, T> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T = preferences.read(property.name)

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        preferences.edit { write(property.name, value) }
    }
}

internal fun SharedPreferences.boolean(default: Boolean = false) =
    StoredValue(this, { getBoolean(it, default) }, { key, value -> putBoolean(key, value) })

internal fun SharedPreferences.long() =
    StoredValue(this, { getLong(it, 0) }, { key, value -> putLong(key, value) })

internal fun SharedPreferences.string(default: String = "") =
    StoredValue(this, { getString(it, null) ?: default }, { key, value -> putString(key, value) })

internal fun SharedPreferences.stringSet() =
    StoredValue(this, { getStringSet(it, null).orEmpty().toSet() }, { key, value -> putStringSet(key, value.toSet()) })

/** Saved by name, so renaming a constant loses what was saved. */
internal inline fun <reified E : Enum<E>> SharedPreferences.enum(default: E) =
    StoredValue(
        this,
        { key -> getString(key, null).let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default },
        { key, value -> putString(key, value.name) }
    )

/** Entries whose value [decode] can't read are left out. */
internal fun <V : Any> SharedPreferences.map(encode: (V) -> String, decode: (String) -> V?) =
    StoredValue<Map<String, V>>(
        this,
        { key ->
            getStringSet(key, null).orEmpty().mapNotNull { entry ->
                decode(entry.substringAfterLast('='))?.let { entry.substringBeforeLast('=') to it }
            }.toMap()
        },
        { key, value -> putStringSet(key, value.map { "${it.key}=${encode(it.value)}" }.toSet()) }
    )
