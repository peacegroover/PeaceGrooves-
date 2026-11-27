package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PeaceStreakState
import com.example.ui.theme.DeepSlateInk
import com.example.ui.theme.SoftGlassBorder
import com.example.ui.theme.SoftGlassSurface
import kotlin.math.roundToInt

private val HeartRoseTop = Color(0xFFF6A8B8)
private val HeartRoseBottom = Color(0xFFE06E87)
private val HeartOutlineInk = Color(0xFFC55D75)

@Composable
fun DailyHeartBadge(
    streakState: PeaceStreakState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val targetFill = streakState.heartFillProgress
    val animatedFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (reducedMotion) Spring.StiffnessHigh else Spring.StiffnessLow,
        ),
        label = "heart_fill",
    )
    val fillPct = (targetFill * 100f).roundToInt()
    val accessibilityDesc = stringResource(R.string.cd_daily_streak, streakState.streakDays, fillPct)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SoftGlassSurface,
        border = BorderStroke(1.dp, SoftGlassBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 42.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityDesc
            }
            .testTag("daily_heart_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            FillingHeartIcon(
                fillProgress = animatedFill,
                modifier = Modifier
                    .size(20.dp)
                    .testTag("daily_heart_icon"),
            )

            Text(
                text = streakState.streakDays.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = DeepSlateInk,
                modifier = Modifier.testTag("daily_streak_count"),
            )
        }
    }
}

@Composable
private fun FillingHeartIcon(
    fillProgress: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val heartPath = Path().apply {
            moveTo(w * 0.50f, h * 0.88f)
            cubicTo(
                w * 0.14f, h * 0.64f,
                w * 0.04f, h * 0.36f,
                w * 0.22f, h * 0.20f,
            )
            cubicTo(
                w * 0.34f, h * 0.10f,
                w * 0.46f, h * 0.18f,
                w * 0.50f, h * 0.28f,
            )
            cubicTo(
                w * 0.54f, h * 0.18f,
                w * 0.66f, h * 0.10f,
                w * 0.78f, h * 0.20f,
            )
            cubicTo(
                w * 0.96f, h * 0.36f,
                w * 0.86f, h * 0.64f,
                w * 0.50f, h * 0.88f,
            )
            close()
        }

        // Soft translucent base tint inside heart
        drawPath(
            path = heartPath,
            color = HeartRoseTop.copy(alpha = 0.14f),
        )

        // Liquid pastel fill rising from bottom as user plays each day
        val clamped = fillProgress.coerceIn(0f, 1f)
        if (clamped > 0.005f) {
            val fillTopY = h * (0.90f - clamped * 0.78f)
            clipPath(heartPath) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(HeartRoseTop, HeartRoseBottom),
                        startY = fillTopY,
                        endY = h,
                    ),
                    topLeft = Offset(0f, fillTopY),
                    size = androidx.compose.ui.geometry.Size(w, h - fillTopY),
                )
            }
        }

        // Crisp delicate heart outline
        drawPath(
            path = heartPath,
            color = HeartOutlineInk,
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
