package com.smajenterprise.incognitoaway.feature.help.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.OutlinedButton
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
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.app.navigation.openTab
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.EmptyState
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.theme.KeepItBlockedTheme
import com.smajenterprise.incognitoaway.feature.activitylog.ui.LogViewActivity
import com.smajenterprise.incognitoaway.feature.help.domain.Faq
import com.smajenterprise.incognitoaway.feature.help.domain.FaqGroup
import com.smajenterprise.incognitoaway.feature.help.domain.FaqLink
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import com.smajenterprise.incognitoaway.feature.settings.ui.SettingsActivity
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.TabBlockingActivity
import com.smajenterprise.incognitoaway.feature.webfilter.ui.ContentFilterActivity

class HelpActivity : ScreenActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val groups = buildFaqGroups()

        setContent {
            KeepItBlockedTheme {
                AppScaffold(activity = this, title = "Help & FAQ", snackbarHostState = snackbarHostState) {
                    HelpScreen(groups)
                }
            }
        }
    }

    private fun buildFaqGroups(): List<FaqGroup> {
        val home = tabLink("Open Home", TopLevelDestination.HOME)
        val incognito = FaqLink("Open Incognito tabs") { it.startActivity(Intent(it, TabBlockingActivity::class.java)) }
        val webFilter = FaqLink("Open Web filter") { it.startActivity(Intent(it, ContentFilterActivity::class.java)) }
        val blockList = tabLink("Open Block list", TopLevelDestination.BLOCK_LIST)
        val lock = tabLink("Open Lock", TopLevelDestination.LOCK)
        val activity = FaqLink("Open Activity") { it.startActivity(Intent(it, LogViewActivity::class.java)) }
        val settings = FaqLink("Open Settings") { it.startActivity(Intent(it, SettingsActivity::class.java)) }

        return listOfNotNull(
            FaqGroup(
                "Something isn't working", listOf(
                    faq(R.string.app_still_not_work_question, R.string.app_still_not_work_answer, home, incognito),
                    faq(R.string.filter_restart_question, R.string.filter_restart_answer, webFilter),
                    faq(R.string.forgot_password_question, R.string.forgot_password_answer),
                    faq(R.string.hidden_icon_question, R.string.hidden_icon_answer, settings)
                )
            ),
            FaqGroup(
                "Browsers and activity", listOf(
                    faq(R.string.supported_browsers_question, R.string.supported_browsers_answer, blockList),
                    faq(R.string.additional_browsers_question, R.string.additional_browsers_answer, blockList),
                    faq(R.string.activity_logging_question, R.string.activity_logging_answer, activity)
                )
            ),
            FaqGroup(
                "Blocking sites and apps", listOf(
                    faq(R.string.block_sites_apps_question, R.string.block_sites_apps_answer, blockList),
                    faq(R.string.other_vpn_question, R.string.other_vpn_answer)
                )
            ),
            FaqGroup(
                "Keeping protection on", listOf(
                    faq(R.string.make_app_impenetrable_question, R.string.make_app_impenetrable_answer, lock, settings),
                    faq(R.string.delay_token_question, R.string.delay_token_answer, lock),
                    faq(R.string.partner_alerts_question, R.string.partner_alerts_answer, lock)
                )
            ),
            StrictFeature.faqs(this).takeIf { it.isNotEmpty() }?.let { FaqGroup("Strict protection", it) },
            FaqGroup(
                "Privacy and permissions", listOf(
                    faq(R.string.why_notification_access_question, R.string.why_notification_access_answer),
                    faq(R.string.privacy_question, R.string.privacy_answer, activity),
                    faq(R.string.accessibility_access_question, R.string.accessibility_access_answer)
                )
            )
        )
    }

    private fun faq(@StringRes question: Int, @StringRes answer: Int, vararg links: FaqLink) =
        Faq(getString(question), getString(answer), links.toList())

    private fun tabLink(label: String, to: TopLevelDestination) = FaqLink(label) { openTab(it, to) }

    @Composable
    private fun HelpScreen(groups: List<FaqGroup>) {
        var query by rememberSaveable { mutableStateOf("") }
        val results = remember(query) {
            if (query.isBlank()) groups
            else groups.map { group ->
                FaqGroup(group.title, group.items.filter { it.question.contains(query, ignoreCase = true) || it.answer.contains(query, ignoreCase = true) })
            }.filter { it.items.isNotEmpty() }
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

            results.forEach { group ->
                item(key = "group-${group.title}") { SectionHeader(group.title) }
                items(group.items, key = { it.question }) { faq -> FaqItem(faq, highlight = query.isNotBlank()) }
            }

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

    @OptIn(ExperimentalLayoutApi::class)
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
                    Text(faq.question, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
                }
                if (open) {
                    Text(
                        faq.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.sm)
                    )
                    if (faq.links.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.padding(top = Spacing.sm)) {
                            faq.links.forEach { link -> OutlinedButton(onClick = { link.open(this@HelpActivity) }) { Text(link.label) } }
                        }
                    }
                }
            }
        }
    }
}
