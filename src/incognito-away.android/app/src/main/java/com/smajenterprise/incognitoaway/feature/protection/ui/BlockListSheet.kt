package com.smajenterprise.incognitoaway.feature.protection.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Lets the user pick how much to block, or enter their own DNS-over-TLS host. Each tier is a DNS filter with a
 * fixed set of categories, so tiers can't be combined. [onConfirm] receives a validated hostname.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockListSheet(title: String, currentHost: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val current = DnsProvider.forHost(currentHost)
    var selected by remember { mutableStateOf(current) }
    var customInput by remember { mutableStateOf(if (current == DnsProvider.CUSTOM) currentHost else "") }
    var showErrors by remember { mutableStateOf(false) }

    val parsed = remember(customInput) { DnsProvider.parseCustom(customInput) }
    val customHost = parsed.getOrNull()
    val resultHost = if (selected == DnsProvider.CUSTOM) customHost else selected.host
    val unfiltered = selected == DnsProvider.CUSTOM && customHost != null && DnsProvider.isKnownUnfiltered(customHost)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    // The hostname field is below the options, so bring it into view when it appears.
    if (selected == DnsProvider.CUSTOM) {
        LaunchedEffect(Unit) {
            snapshotFlow { scroll.maxValue }.collectLatest { scroll.animateScrollTo(it) }
        }
    }

    fun confirm() {
        showErrors = true
        if (resultHost != null && !unfiltered) {
            scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onConfirm(resultHost) }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false) // keeps the button below in view
                    .verticalScroll(scroll)
                    .padding(horizontal = Spacing.lg)
            ) {
                Column(modifier = Modifier.padding(horizontal = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text(
                        "Choose what to block in every app, on Wi-Fi and mobile data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.padding(top = Spacing.md).selectableGroup()) {
                    val select: (DnsProvider) -> Unit = { selected = it; showErrors = false }
                    val (tiers, others) = DnsProvider.entries.partition { it.isTier }
                    tiers.forEach { Option(it, it == selected, select) }
                    SectionHeader("Other options", Modifier.padding(start = Spacing.xs))
                    others.forEach { Option(it, it == selected, select) }
                }

                if (selected == DnsProvider.CUSTOM) {
                    val error = when {
                        unfiltered -> "$customHost doesn't filter anything. Choose a filtering server."
                        showErrors || customInput.length > 3 -> parsed.exceptionOrNull()?.message
                        else -> null
                    }
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it; showErrors = false },
                        label = { Text("Server hostname") },
                        placeholder = { Text("abc123.dns.nextdns.io") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = {
                            Text(
                                error ?: if (customHost != null && customHost != customInput.trim().lowercase())
                                    "Will use $customHost"
                                else "A DNS-over-TLS hostname. NextDNS and Control D links are converted for you."
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { confirm() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.sm)
                    )
                    InfoBanner(
                        icon = Icons.Default.Warning,
                        title = "Make sure it filters",
                        message = "A custom server replaces the adult filter. If it doesn't block adult sites, they won't be blocked.",
                        tone = Tone.WARNING,
                        modifier = Modifier.padding(top = Spacing.sm)
                    )
                }
            }
            Button(
                onClick = ::confirm,
                enabled = resultHost != null && !unfiltered,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.lg)
                    .heightIn(min = 52.dp)
            ) { Text("Use this block list") }
        }
    }
}

@Composable
private fun Option(provider: DnsProvider, selected: Boolean, onSelect: (DnsProvider) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(provider) })
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.Top
    ) {
        val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        val quiet = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant
        RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(provider.tier, style = MaterialTheme.typography.titleMedium, color = content)
            Text(provider.summary, style = MaterialTheme.typography.bodyMedium, color = quiet)
            if (provider.isTier) {
                Text(
                    "By ${provider.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = quiet,
                    modifier = Modifier.padding(top = Spacing.xs)
                )
            }
        }
    }
}
