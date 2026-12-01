package com.grimfox.manager.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Entrance for top-level cards: a quiet rise + fade, staggered by [index] so a screen's
 * cards arrive one after another instead of popping in together. Fires once per
 * composition; state changes inside [content] animate on their own afterwards.
 */
@Composable
fun AnimateIn(
    index: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val delay = (index * 45).coerceAtMost(360)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(340, delayMillis = delay, easing = EaseOutCubic)) +
                slideInVertically(tween(340, delayMillis = delay, easing = EaseOutCubic)) { it / 12 }
    ) {
        content()
    }
}
