package com.smajenterprise.incognitoaway.feature.changelock.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.components.PasswordField
import com.smajenterprise.incognitoaway.feature.changelock.domain.AppPassword
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A new app password that's being entered. */
class NewPassword(private val app: Context, private val minLength: Int, private val scope: CoroutineScope, private val onSaved: () -> Unit) {
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    private var saving by mutableStateOf(false)

    val canSave: Boolean get() = password.isNotEmpty() && !saving

    /** Saves the password if it can be used, and otherwise shows why not. */
    fun save() {
        if (!canSave) return
        error = Authentication.newPasswordError(password, confirm, minLength)
        if (error != null) return
        saving = true
        scope.launch {
            withContext(Dispatchers.Default) { AppPassword.set(app, password) }
            saving = false
            onSaved()
        }
    }
}

@Composable
fun rememberNewPassword(minLength: Int, onSaved: () -> Unit): NewPassword {
    val app = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnSaved by rememberUpdatedState(onSaved)
    return remember { NewPassword(app, minLength, scope) { currentOnSaved() } }
}

@Composable
fun NewPasswordFields(state: NewPassword) {
    PasswordField(state.password, { state.password = it; state.error = null }, "New password", imeAction = ImeAction.Next)
    PasswordField(state.confirm, { state.confirm = it; state.error = null }, "Confirm password", error = state.error, onImeAction = state::save)
}
