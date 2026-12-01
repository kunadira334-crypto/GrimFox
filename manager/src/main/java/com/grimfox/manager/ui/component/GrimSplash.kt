package com.grimfox.manager.ui.component

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grimfox.manager.BuildConfig
import com.grimfox.manager.R
import kotlinx.coroutines.delay

/**
 * Cold-start splash: the original wolf badge springs in over a breathing palette glow, the wordmark
 * follows, then the caller fades the overlay away. ~1.5 s — present, never in the way.
 */
@Composable
fun GrimSplashOverlay(onDone: () -> Unit) {
    var start by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        start = true
        delay(1500)
        onDone()
    }

    val scale by animateFloatAsState(
        targetValue = if (start) 1f else 0.55f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "splashScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (start) 1f else 0f,
        animationSpec = tween(420),
        label = "splashLogoAlpha"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (start) 1f else 0f,
        animationSpec = tween(420, delayMillis = 260),
        label = "splashTextAlpha"
    )
    val glowPulse = rememberInfiniteTransition(label = "splashGlow")
    val glow by glowPulse.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = EaseInOutSine),
            RepeatMode.Reverse
        ),
        label = "splashGlowAlpha"
    )

    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        // Breathing palette halo behind the badge.
        Box(
            modifier = Modifier
                .size(240.dp)
                .graphicsLayer { alpha = glow * 0.38f }
                .background(
                    Brush.radialGradient(
                        listOf(colors.primary.copy(alpha = 0.55f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = logoAlpha
                    }
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "GrimFox",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
                modifier = Modifier.graphicsLayer { alpha = textAlpha }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { alpha = textAlpha * 0.85f }
            )
        }
    }
}
