package com.smajenterprise.incognitoaway.feature.onboarding.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.core.ui.components.Shield
import com.smajenterprise.incognitoaway.core.ui.components.shieldPath
import com.smajenterprise.incognitoaway.feature.dashboard.domain.SetupSteps

/** Just inside the outline that [Shield] draws. */
private val InnerShield = GenericShape { size, _ ->
    val inset = size.width * 0.1f
    addPath(shieldPath(Rect(inset, inset, size.width - inset, size.height - inset)))
}

/** The logo's shield in three bands, for sites, incognito tabs and uninstall protection. Each lights up when its step is done. */
@Composable
fun ProgressShield(steps: SetupSteps, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val edge by animateColorAsState(if (steps.complete) colors.primary else colors.outline, tween(FILL_MILLIS), label = "edge")
    Shield(
        edge = edge,
        modifier = modifier.clearAndSetSemantics { contentDescription = "${SetupSteps.TOTAL - steps.remaining} of ${SetupSteps.TOTAL} protections on" }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().clip(InnerShield),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Band(Icons.Default.Language, steps.webFilter, weight = 0.36f, iconBias = 0.3f)
            Band(Icons.Default.VisibilityOff, steps.incognito, weight = 0.27f)
            Band(Icons.Default.Lock, steps.guard, weight = 0.37f, iconBias = -0.45f)
        }
    }
}

@Composable
private fun ColumnScope.Band(icon: ImageVector, on: Boolean, weight: Float, iconBias: Float = 0f) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (on) colors.primary else colors.primaryContainer, tween(FILL_MILLIS), label = "band")
    val ink by animateColorAsState(if (on) colors.onPrimary else colors.onSurfaceVariant, tween(FILL_MILLIS), label = "icon")
    Box(
        modifier = Modifier.weight(weight).fillMaxWidth().background(fill),
        contentAlignment = BiasAlignment(0f, iconBias)
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.fillMaxHeight(ICON_HEIGHT / weight))
    }
}

/** As a share of the shield's height. */
private const val ICON_HEIGHT = 0.15f
private const val FILL_MILLIS = 500
