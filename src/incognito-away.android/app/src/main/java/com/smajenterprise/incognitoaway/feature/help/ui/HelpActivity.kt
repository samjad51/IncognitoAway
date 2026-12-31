package com.smajenterprise.incognitoaway.feature.help.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.EmptyState
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.help.domain.Faq
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature

class HelpActivity : ScreenActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val faqs = buildFaqList()

        setContent {
            IncognitoAwayTheme {
                AppScaffold(activity = this, title = "Help & FAQ", snackbarHostState = snackbarHostState) {
                    HelpScreen(faqs)
                }
            }
        }
    }

    private fun buildFaqList(): List<Faq> {
        val res = resources
        return listOf(
            Faq(res.getString(R.string.why_notification_access_question), res.getString(R.string.why_notification_access_answer)),
            Faq(res.getString(R.string.privacy_question), res.getString(R.string.privacy_answer)),
            Faq(res.getString(R.string.delay_token_question), res.getString(R.string.delay_token_answer)),
            Faq(res.getString(R.string.activity_logging_question), res.getString(R.string.activity_logging_answer)),
            Faq(res.getString(R.string.supported_browsers_question), res.getString(R.string.supported_browsers_answer)),
            Faq(res.getString(R.string.additional_browsers_question), res.getString(R.string.additional_browsers_answer)),
            Faq(res.getString(R.string.make_app_impenetrable_question), res.getString(R.string.make_app_impenetrable_answer)),
            Faq(res.getString(R.string.block_sites_apps_question), res.getString(R.string.block_sites_apps_answer)),
            Faq(res.getString(R.string.accessibility_access_question), res.getString(R.string.accessibility_access_answer)),
            Faq(res.getString(R.string.filter_restart_question), res.getString(R.string.filter_restart_answer)),
            *StrictFeature.faqs(this).toTypedArray(),
            Faq(res.getString(R.string.app_still_not_work_question), res.getString(R.string.app_still_not_work_answer))
        )
    }

    @Composable
    private fun HelpScreen(faqs: List<Faq>) {
        var query by rememberSaveable { mutableStateOf("") }
        val results = remember(query) {
            if (query.isBlank()) faqs
            else faqs.filter {
                (it.question ?: "").contains(query, ignoreCase = true) || (it.answer ?: "").contains(query, ignoreCase = true)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = Spacing.screen,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search help") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear search") }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Spacing.sm)
                )
            }

            if (results.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.SearchOff,
                        title = "No answers found",
                        message = "Try different words, or email us and we'll help."
                    )
                }
            }

            items(results, key = { it.question ?: "" }) { faq -> FaqItem(faq, highlight = query.isNotBlank()) }

            item {
                SectionHeader("Still need help?")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Email,
                        title = "Email the developer",
                        summary = "We usually reply within a few days",
                        onClick = {
                            if (!Links.emailDeveloper(this@HelpActivity, "Help: ${AppConstants.APP_NAME}")) showMessage("No email app found")
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun FaqItem(faq: Faq, highlight: Boolean) {
        var expanded by rememberSaveable(faq.question) { mutableStateOf(false) }
        val open = expanded || highlight
        val rotation by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                    .padding(Spacing.lg)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(faq.question ?: "", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
                }
                if (open) {
                    Text(
                        faq.answer ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.sm)
                    )
                }
            }
        }
    }
}
