package com.wonderplay.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Animate drawing, never measured dimensions or touch-target bounds. */
internal fun Modifier.appear(delayMs: Int = 0): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) progress.snapTo(1f)
        else { delay(delayMs.toLong()); progress.animateTo(1f, spring(dampingRatio = .68f, stiffness = 240f)) }
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 24.dp.toPx()
        scaleX = .97f + .03f * progress.value
        scaleY = scaleX
    }
}

internal fun Modifier.springClick(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val haptics = LocalWonderHaptics.current
    val scale by animateFloatAsState(if (pressed && !reduced) .96f else 1f,
        if (reduced) tween(0) else spring(dampingRatio = .5f, stiffness = 500f), label = "Card spring")
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, indication = null, role = Role.Button) { haptics.perform(HapticEvent.TAP); onClick() }
}

@Composable
internal fun MusicPanel(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable BoxScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(28.dp), color = color, tonalElevation = 0.dp) { Box(content = content) }
}
