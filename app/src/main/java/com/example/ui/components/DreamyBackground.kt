package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.model.PeaceThemeStyle
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PastelRoseMist
import com.example.ui.theme.PastelSkyBlue
import com.example.ui.theme.PastelSoftTeal
import com.example.ui.theme.PastelWarmPeach
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun pastelPaletteFor(themeStyle: PeaceThemeStyle): List<Color> = when (themeStyle) {
    PeaceThemeStyle.MORNING_DEW -> listOf(
        PastelSkyBlue,
        PastelLavender,
        PastelSoftTeal,
        PastelWarmPeach,
        PastelRoseMist,
    )
    PeaceThemeStyle.SUNSET_GLOW -> listOf(
        Color(0xFFFCD8C3), // Warm peach
        Color(0xFFFBE9CA), // Golden apricot mist
        Color(0xFFF6CDE0), // Soft rose pink
        Color(0xFFE7D9F6), // Dusk lavender
        Color(0xFFFAD3C0), // Coral whisper
    )
    PeaceThemeStyle.TWILIGHT_CALM -> listOf(
        Color(0xFFCAD6F6), // Twilight periwinkle
        Color(0xFFDFD4F6), // Mist violet
        Color(0xFFC5E2EA), // Calm seafoam dusk
        Color(0xFFECD8EE), // Pale mauve
        Color(0xFFD6E4FA), // Moonlit sky
    )
}

@Composable
fun DreamyBackground(
    themeStyle: PeaceThemeStyle,
    isPaused: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPaused, reducedMotion) {
        if (isPaused || reducedMotion) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + dt * 0.045f) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val targetPalette = pastelPaletteFor(themeStyle)
    val c0 by animateColorAsState(targetPalette[0], tween(750), label = "bg_c0")
    val c1 by animateColorAsState(targetPalette[1], tween(750), label = "bg_c1")
    val c2 by animateColorAsState(targetPalette[2], tween(750), label = "bg_c2")
    val c3 by animateColorAsState(targetPalette[3], tween(750), label = "bg_c3")
    val c4 by animateColorAsState(targetPalette[4], tween(750), label = "bg_c4")

    Canvas(modifier = modifier.fillMaxSize()) {
        val angle = phase * 2f * PI.toFloat()
        val t1 = (0.5f + 0.5f * sin(angle))
        val t2 = (0.5f + 0.5f * cos(angle * 0.85f + 1.2f))
        val t3 = (0.5f + 0.5f * sin(angle * 0.7f + 2.5f))

        val topColor = lerp(c0, c1, t1)
        val midColor = lerp(c2, c3, t2)
        val bottomColor = lerp(c3, c0, t3)

        // Base slowly shifting linear gradient
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(topColor, midColor, bottomColor),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            )
        )

        // Soft drifting pastel aurora washes
        val glow1Center = Offset(
            x = size.width * (0.28f + 0.16f * cos(angle)),
            y = size.height * (0.25f + 0.12f * sin(angle * 1.1f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(c1, c3, t2).copy(alpha = 0.58f),
                    Color.Transparent,
                ),
                center = glow1Center,
                radius = size.maxDimension * 0.65f,
            ),
            center = glow1Center,
            radius = size.maxDimension * 0.65f,
        )

        val glow2Center = Offset(
            x = size.width * (0.74f + 0.14f * sin(angle * 0.9f)),
            y = size.height * (0.72f + 0.14f * cos(angle)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(c2, c0, t1).copy(alpha = 0.55f),
                    Color.Transparent,
                ),
                center = glow2Center,
                radius = size.maxDimension * 0.62f,
            ),
            center = glow2Center,
            radius = size.maxDimension * 0.62f,
        )

        val glow3Center = Offset(
            x = size.width * (0.50f + 0.18f * sin(angle + 2.1f)),
            y = size.height * (0.48f + 0.15f * cos(angle * 0.75f + 0.8f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c4.copy(alpha = 0.36f),
                    Color.Transparent,
                ),
                center = glow3Center,
                radius = size.maxDimension * 0.50f,
            ),
            center = glow3Center,
            radius = size.maxDimension * 0.50f,
        )
    }
}
