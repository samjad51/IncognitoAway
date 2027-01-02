package com.smajenterprise.incognitoaway.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smajenterprise.incognitoaway.core.ui.theme.AppTheme
import com.smajenterprise.incognitoaway.core.ui.theme.ToneColors
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Design tokens
// ---------------------------------------------------------------------------------------------

object Spacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp

    /** Standard padding for scrolling screen content. */
    val screen = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)
}

enum class Tone { GOOD, WARNING, CRITICAL, NEUTRAL }

@Composable
fun Tone.colors(): ToneColors = when (this) {
    Tone.GOOD -> AppTheme.status.good
    Tone.WARNING -> AppTheme.status.warning
    Tone.CRITICAL -> AppTheme.status.critical
    Tone.NEUTRAL -> AppTheme.status.neutral
}

/** The content of a screen that scrolls. */
@Composable
fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        content = content
    )
}

// ---------------------------------------------------------------------------------------------
// Status
// ---------------------------------------------------------------------------------------------

/** The outline of the logo's shield, filling [bounds]. */
fun shieldPath(bounds: Rect): Path {
    fun x(v: Float) = bounds.left + v * bounds.width
    fun y(v: Float) = bounds.top + v * bounds.height
    return Path().apply {
        moveTo(x(0.5f), y(0f))
        cubicTo(x(0.42f), y(0.06f), x(0.22f), y(0.08f), x(0.04f), y(0.046f))
        cubicTo(x(-0.011f), y(0.22f), x(-0.006f), y(0.387f), x(0.035f), y(0.521f))
        cubicTo(x(0.13f), y(0.79f), x(0.31f), y(0.948f), x(0.5f), y(1f))
        cubicTo(x(0.69f), y(0.948f), x(0.87f), y(0.79f), x(0.965f), y(0.521f))
        cubicTo(x(1.006f), y(0.387f), x(1.011f), y(0.22f), x(0.96f), y(0.046f))
        cubicTo(x(0.78f), y(0.08f), x(0.58f), y(0.06f), x(0.5f), y(0f))
        close()
    }
}

/** The logo's shield, with [edge] as its outline. [content] is centred inside. */
@Composable
fun Shield(edge: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    Box(
        modifier = modifier
            .aspectRatio(998f / 1195f)
            .drawWithCache {
                val stroke = size.width * 0.06f
                // Inset by half the stroke (more at the points, where the outline reaches further).
                val left = stroke * 0.6f
                val top = stroke * 0.8f
                val path = shieldPath(Rect(left, top, size.width - left, size.height - top))
                onDrawBehind {
                    drawPath(path, edge.copy(alpha = 0.14f))
                    drawPath(path, edge, style = Stroke(stroke, join = StrokeJoin.Round))
                }
            },
        contentAlignment = BiasAlignment(0f, -0.12f) // the shield narrows, so its visual centre is higher
    ) { content() }
}

/**
 * Status panel at the top of a screen. The shield's edge shows the state: cyan when protected, amber or red when not.
 *
 * @param count shown in the shield instead of [icon].
 */
@Composable
fun StatusHero(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    description: String,
    tone: Tone,
    modifier: Modifier = Modifier,
    count: Int? = null,
    action: (@Composable RowScope.() -> Unit)? = null
) {
    val container by animateColorAsState(tone.colors().hero, tween(400), label = "hero")
    val edge by animateColorAsState(tone.colors().edge, tween(400), label = "heroEdge")
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = container, contentColor = Color.White) {
        Column(modifier = Modifier.padding(Spacing.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(eyebrow, style = MaterialTheme.typography.labelLarge, color = edge)
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        title,
                        style = if (title.length > 20) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Shield(edge, Modifier.width(76.dp)) {
                    if (count != null) Text("$count", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.clearAndSetSemantics {})
                    else Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(Spacing.md))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            if (action != null) {
                Spacer(Modifier.height(Spacing.lg))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), content = action)
            }
        }
    }
}

/** Button for use inside [StatusHero]. Use [secondary] for the less likely choice. */
@Composable
fun HeroButton(label: String, secondary: Boolean = false, onClick: () -> Unit) {
    if (secondary) {
        TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) { Text(label) }
    } else {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F1D22))
        ) { Text(label) }
    }
}

/** Dot and short state, e.g. "On". Only states that need attention get a filled background, so they stand out in a list. */
@Composable
fun StatusPill(text: String, tone: Tone, modifier: Modifier = Modifier) {
    val colors = tone.colors()
    val attention = tone == Tone.WARNING || tone == Tone.CRITICAL
    Row(
        modifier = modifier
            .then(if (attention) Modifier.background(colors.container, CircleShape).padding(horizontal = 10.dp, vertical = Spacing.xs) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(8.dp).background(colors.accent, CircleShape))
        Text(
            text = text.lowercase().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelLarge,
            color = if (attention) colors.onContainer else colors.accent
        )
    }
}

/** State at the end of a row whose summary already explains it: a tick, a warning sign, or [offLabel] if it's just not in use. */
@Composable
fun StatusMark(tone: Tone, offLabel: String = "Off") {
    when (tone) {
        Tone.GOOD -> Icon(Icons.Default.Check, contentDescription = "Working", tint = tone.colors().accent)
        Tone.WARNING, Tone.CRITICAL -> Icon(Icons.Default.Warning, contentDescription = "Needs attention", tint = tone.colors().accent)
        Tone.NEUTRAL -> Text(offLabel, style = MaterialTheme.typography.labelLarge, color = tone.colors().accent)
    }
}

/** Dot + label used in compact status lists. */
@Composable
fun StatusDot(tone: Tone, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(10.dp).background(tone.colors().accent, CircleShape))
}

// ---------------------------------------------------------------------------------------------
// Banners
// ---------------------------------------------------------------------------------------------

/** Inline message with an optional action, used instead of stacked pop-up dialogs. */
@Composable
fun InfoBanner(
    icon: ImageVector,
    title: String,
    message: String,
    tone: Tone = Tone.NEUTRAL,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    onDismiss: (() -> Unit)? = null
) {
    val colors = tone.colors()
    // Suggestions look like any other card. Only problems are coloured in.
    val neutral = tone == Tone.NEUTRAL
    val container = if (neutral) MaterialTheme.colorScheme.surfaceContainerLow else colors.container
    val content = if (neutral) MaterialTheme.colorScheme.onSurface else colors.onContainer
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    ) {
        Row(modifier = Modifier.padding(start = Spacing.lg, top = Spacing.lg, bottom = Spacing.sm, end = if (onDismiss != null) Spacing.xs else Spacing.lg)) {
            Icon(
                icon, contentDescription = null, modifier = Modifier.size(24.dp),
                tint = if (neutral) MaterialTheme.colorScheme.primary else colors.accent
            )
            Spacer(Modifier.width(Spacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    message, style = MaterialTheme.typography.bodyMedium,
                    color = if (neutral) MaterialTheme.colorScheme.onSurfaceVariant else content
                )
                if (actionLabel != null && onAction != null) {
                    val labelColor = if (neutral) MaterialTheme.colorScheme.primary else content
                    Row(modifier = Modifier.offset(x = (-12).dp)) { // lines the label up with the text
                        TextButton(onClick = onAction) { Text(actionLabel, color = labelColor) }
                        if (secondaryLabel != null) TextButton(onClick = onSecondary) { Text(secondaryLabel, color = labelColor) }
                    }
                } else {
                    Spacer(Modifier.height(Spacing.sm))
                }
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss")
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Lists and settings
// ---------------------------------------------------------------------------------------------

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(start = Spacing.xs, top = Spacing.lg, bottom = Spacing.xs)
            .semantics { heading() }
    )
}

/** A rounded group of rows, separated by dividers. */
@Composable
fun SettingsGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(content = content)
    }
}

/** Starts level with the row's text. Pass 72.dp for rows that lead with a 40.dp image or [IconBadge]. */
@Composable
fun GroupDivider(inset: Dp = 56.dp) {
    HorizontalDivider(modifier = Modifier.padding(start = inset), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary, container: Color = MaterialTheme.colorScheme.primaryContainer) {
    Surface(shape = MaterialTheme.shapes.small, color = container, contentColor = tint) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(Spacing.sm).size(24.dp))
    }
}

/** What [SettingsRow], [SwitchRow] and [RadioRow] have in common. [modifier] is what makes the row tappable. */
@Composable
private fun RowLayout(
    modifier: Modifier,
    title: String,
    summary: String?,
    enabled: Boolean = true,
    leading: @Composable (Modifier) -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().then(modifier).padding(horizontal = Spacing.lg, vertical = Spacing.md + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        val fade = Modifier.alpha(if (enabled) 1f else 0.5f) // not the summary, which may say why it's disabled
        leading(fade.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = fade)
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

/**
 * A tappable row with a leading icon, title, optional summary and optional trailing content.
 * When no trailing content is given and the row is clickable, a chevron is shown.
 */
@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) = RowLayout(
    modifier = if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier,
    title = title,
    summary = summary,
    enabled = enabled,
    leading = { Icon(icon, contentDescription = null, modifier = it, tint = iconTint) },
    trailing = {
        when {
            trailing != null -> trailing()
            onClick != null -> Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
)

/** A row whose whole surface toggles a switch (large touch target, announced as a switch). */
@Composable
fun SwitchRow(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) = RowLayout(
    modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
    title = title,
    summary = summary,
    enabled = enabled,
    leading = { Icon(icon, contentDescription = null, modifier = it, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) }
)

/** A button under a [SwitchRow], lined up with its text. */
@Composable
fun TileButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(start = 44.dp, bottom = Spacing.sm)) { Text(label) }
}

/** One choice in a [SettingsGroup] where only one can be picked. */
@Composable
fun RadioRow(title: String, summary: String, selected: Boolean, onClick: () -> Unit) = RowLayout(
    modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    title = title,
    summary = summary,
    leading = { RadioButton(selected = selected, onClick = null, modifier = it) }
)

/** A small note about the rows above it. */
@Composable
fun Footnote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = Spacing.lg)
    )
}

/** Plain switch row without an icon, used inside dialogs. */
@Composable
fun SheetSwitch(label: String, checked: Boolean, summary: String? = null, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = Spacing.lg)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(Spacing.xl).size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        action?.invoke()
    }
}

// ---------------------------------------------------------------------------------------------
// Inputs and dialogs
// ---------------------------------------------------------------------------------------------

@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
) {
    var visible by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onImeAction() }, onNext = { focus.moveFocus(FocusDirection.Down) }), // past the button in this field
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password"
                )
            }
        },
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * The app's standard way to ask something: a bottom sheet with a title, [content] and one main action. The
 * content scrolls if it's tall, and the buttons stay in view above the keyboard.
 *
 * @param dismissLabel null leaves out the second button.
 * @param removeLabel a button that takes the sheet's subject away, shown in place of the second button.
 * @param dismissible false means only the buttons close it, for things that can't be shown again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String? = "Cancel",
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    dismissible: Boolean = true,
    removeLabel: String? = null,
    onRemove: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { dismissible || it != SheetValue.Hidden }
    )
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = if (dismissible) { { BottomSheetDefaults.DragHandle() } } else null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissible)
    ) {
        Column(modifier = Modifier.imePadding().padding(top = if (dismissible) 0.dp else Spacing.xl)) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                content()
            }
            Column(modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Button(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    colors = if (destructive) ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
                    else ButtonDefaults.buttonColors(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text(confirmLabel) }
                if (removeLabel != null) {
                    TextButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(removeLabel) }
                } else if (dismissLabel != null) {
                    TextButton(
                        onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(dismissLabel) }
                }
            }
        }
    }
}

/** One choice in a list where several can be picked. */
@Composable
fun SheetCheck(title: String, summary: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) = SheetChoice(
    modifier = Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
    title = title,
    summary = summary
) { Checkbox(checked = checked, onCheckedChange = null) }

/** One choice in a list where only one can be picked. */
@Composable
fun SheetOption(title: String, summary: String? = null, selected: Boolean, onClick: () -> Unit) = SheetChoice(
    modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    title = title,
    summary = summary
) { RadioButton(selected = selected, onClick = null) }

@Composable
private fun SheetChoice(modifier: Modifier, title: String, summary: String?, control: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().then(modifier).padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        control()
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = false,
    dismissLabel: String = "Cancel",
    emailWarning: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AppSheet(title, confirmLabel, onConfirm, onDismiss, dismissLabel = dismissLabel, destructive = destructive) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
        emailWarning?.let { EmailWarning(it) }
    }
}

/** Stands out in a sheet, to say that someone will be emailed if the change goes ahead. */
@Composable
fun EmailWarning(text: String) {
    val colors = Tone.WARNING.colors()
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = colors.container, contentColor = colors.onContainer) {
        Row(modifier = Modifier.padding(Spacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Icon(Icons.Default.Email, contentDescription = null, tint = colors.accent, modifier = Modifier.size(24.dp))
            Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** One numbered step of a guide to Android's settings. */
@Composable
fun GuideStep(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Text("$number", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
