package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PeaceBubble
import com.example.model.PopEffect
import com.example.model.RevealedWord
import com.example.model.StardustParticle
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DeepSlateInk
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PrimaryOcean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SoapBubbleCanvas(
    bubbles: List<PeaceBubble>,
    stardustParticles: List<StardustParticle>,
    popEffects: List<PopEffect>,
    revealedWords: List<RevealedWord>,
    focusedBubbleId: Long?,
    showWordsClearly: Boolean,
    reducedMotion: Boolean,
    isInteractive: Boolean,
    onCanvasSized: (widthPx: Float, heightPx: Float, density: Float) -> Unit,
    onPopBubble: (Long) -> Unit,
    onBubbleFocusChanged: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                onCanvasSized(size.width.toFloat(), size.height.toFloat(), density.density)
            }
            .then(
                if (isInteractive) {
                    Modifier.pointerInput(bubbles) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                // Process all newly pressed pointers simultaneously (multi-touch!)
                                if (event.type == PointerEventType.Press) {
                                    val poppedIds = mutableSetOf<Long>()
                                    event.changes.forEach { change ->
                                        if (change.changedToDown()) {
                                            val hitBubble = findTopmostHitBubble(
                                                bubbles = bubbles,
                                                tapPos = change.position,
                                                minHitRadiusPx = with(density) { 30.dp.toPx() },
                                                alreadyPopped = poppedIds,
                                            )
                                            if (hitBubble != null) {
                                                poppedIds.add(hitBubble.id)
                                                onPopBubble(hitBubble.id)
                                            }
                                            change.consume()
                                        }
                                    }
                                } else {
                                    // Consume move/scroll gestures inside playfield to prevent accidental page scrolling
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // 1. Programmatic Stardust Trails, Soap Bubbles, Ripples & Revealed Word Glows
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw soft semi-transparent stardust trails behind floating bubbles
            val stardustIntensity = if (isInteractive) 1f else 0.55f
            stardustParticles.forEach { mote ->
                drawStardustParticle(mote = mote, intensity = stardustIntensity)
            }

            // Draw pop ripples & shimmering particles
            popEffects.forEach { pop ->
                drawPopEffect(pop = pop, reducedMotion = reducedMotion)
            }

            // Draw translucent glow behind revealed words for guaranteed readability
            revealedWords.forEach { revealed ->
                val alpha = revealed.alpha
                if (alpha > 0.01f) {
                    val driftUpPx = if (reducedMotion) 0f else revealed.elapsedSeconds * 8.dp.toPx()
                    val center = Offset(revealed.xPx, revealed.yPx - driftUpPx)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f * alpha),
                                Color.White.copy(alpha = 0.32f * alpha),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = 74.dp.toPx(),
                        ),
                        center = center,
                        radius = 74.dp.toPx(),
                    )
                }
            }

            // Draw floating soap bubbles
            bubbles.forEach { bubble ->
                drawSoapBubble(
                    bubble = bubble,
                    isFocused = focusedBubbleId == bubble.id,
                    reducedMotion = reducedMotion,
                )
            }
        }

        // 2. Words inside floating bubbles (faint/blurred by default, clear when toggled)
        bubbles.forEach { bubble ->
            val bubbleAlpha = if (isInteractive) bubble.spawnFadeAlpha else bubble.spawnFadeAlpha * 0.45f
            if (bubbleAlpha > 0.02f) {
                val diameterDp = with(density) { (bubble.radiusPx * 2f).toDp() }
                val wordFontSize = with(density) {
                    (bubble.radiusPx * 0.28f).toSp().value.coerceIn(11f, 17f).sp
                }
                val textAlpha = if (showWordsClearly) 0.88f * bubbleAlpha else 0.26f * bubbleAlpha

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (bubble.xPx - bubble.radiusPx).roundToInt(),
                                y = (bubble.yPx - bubble.radiusPx).roundToInt(),
                            )
                        }
                        .size(diameterDp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bubble.word,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (showWordsClearly) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = wordFontSize,
                            letterSpacing = 0.2.sp,
                        ),
                        color = DeepSlateInk.copy(alpha = textAlpha),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .then(
                                if (!showWordsClearly && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(2.6.dp)
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }
        }

        // 3. Keyboard-focusable & TalkBack-accessible overlay targets for visible bubbles
        if (isInteractive) {
            val canvasHeightPx = with(density) { maxHeight.toPx() }
            val minTargetPx = with(density) { 56.dp.toPx() }

            bubbles
                .filter { it.yPx in 0f..canvasHeightPx }
                .forEach { bubble ->
                    val targetRadiusPx = maxOf(bubble.radiusPx, minTargetPx * 0.5f)
                    val targetSizeDp = with(density) { (targetRadiusPx * 2f).toDp() }
                    val cdText = if (showWordsClearly) {
                        stringResource(R.string.cd_bubble_clear, bubble.word)
                    } else {
                        stringResource(R.string.cd_bubble_hidden)
                    }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (bubble.xPx - targetRadiusPx).roundToInt(),
                                    y = (bubble.yPx - targetRadiusPx).roundToInt(),
                                )
                            }
                            .size(targetSizeDp)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    onBubbleFocusChanged(bubble.id)
                                } else if (focusedBubbleId == bubble.id) {
                                    onBubbleFocusChanged(null)
                                }
                            }
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown &&
                                    (keyEvent.key == Key.Enter ||
                                        keyEvent.key == Key.Spacebar ||
                                        keyEvent.key == Key.NumPadEnter)
                                ) {
                                    onPopBubble(bubble.id)
                                    true
                                } else {
                                    false
                                }
                            }
                            .focusable()
                            .semantics {
                                role = Role.Button
                                contentDescription = cdText
                                onClick {
                                    onPopBubble(bubble.id)
                                    true
                                }
                            }
                    )
                }
        }

        // 4. Revealed Words (clear, luminous typography for ~2s then gently dissolving)
        revealedWords.forEach { revealed ->
            val alpha = revealed.alpha
            if (alpha > 0.01f) {
                val driftUpPx = if (reducedMotion) 0f else with(density) { revealed.elapsedSeconds * 8.dp.toPx() }
                val boxWidthDp = 190.dp
                val boxHeightDp = 64.dp
                val halfW = with(density) { (boxWidthDp / 2).toPx() }
                val halfH = with(density) { (boxHeightDp / 2).toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (revealed.xPx - halfW).roundToInt(),
                                y = (revealed.yPx - driftUpPx - halfH).roundToInt(),
                            )
                        }
                        .size(width = boxWidthDp, height = boxHeightDp)
                        .alpha(alpha),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = revealed.word,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = CormorantGaramondFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 32.sp,
                            letterSpacing = 0.5.sp,
                        ),
                        color = DeepSlateInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun findTopmostHitBubble(
    bubbles: List<PeaceBubble>,
    tapPos: Offset,
    minHitRadiusPx: Float,
    alreadyPopped: Set<Long>,
): PeaceBubble? {
    for (i in bubbles.indices.reversed()) {
        val bubble = bubbles[i]
        if (bubble.id in alreadyPopped) continue
        val hitRadius = maxOf(bubble.radiusPx * 1.15f, minHitRadiusPx)
        val dist = hypot(tapPos.x - bubble.xPx, tapPos.y - bubble.yPx)
        if (dist <= hitRadius) {
            return bubble
        }
    }
    return null
}

private fun DrawScope.drawSoapBubble(
    bubble: PeaceBubble,
    isFocused: Boolean,
    reducedMotion: Boolean,
) {
    val alpha = bubble.spawnFadeAlpha.coerceIn(0f, 1f)
    if (alpha <= 0.01f) return

    val wobble = if (reducedMotion) 0f else sin(bubble.wobblePhase + bubble.ageSeconds * 1.9f) * 0.028f
    val scaleX = 1f + wobble
    val scaleY = 1f - wobble
    val center = Offset(bubble.xPx, bubble.yPx)
    val r = bubble.radiusPx

    withTransform({
        scale(scaleX = scaleX, scaleY = scaleY, pivot = center)
    }) {
        // 1. Translucent airy center with Fresnel rim tint
        val iridescentColorA = iridescentPastel(bubble.huePhase)
        val iridescentColorB = iridescentPastel((bubble.huePhase + 0.35f) % 1f)
        val iridescentColorC = iridescentPastel((bubble.huePhase + 0.68f) % 1f)

        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.05f * alpha),
                0.62f to Color.White.copy(alpha = 0.10f * alpha),
                0.86f to iridescentColorA.copy(alpha = 0.24f * alpha),
                1.0f to Color.White.copy(alpha = 0.42f * alpha),
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )

        // 2. Subtle rotating rainbow iridescent rim
        val rotationDeg = bubble.huePhase * 360f
        withTransform({
            rotate(degrees = rotationDeg, pivot = center)
        }) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        iridescentColorA.copy(alpha = 0.62f * alpha),
                        Color.White.copy(alpha = 0.72f * alpha),
                        iridescentColorB.copy(alpha = 0.58f * alpha),
                        iridescentColorC.copy(alpha = 0.58f * alpha),
                        Color.White.copy(alpha = 0.68f * alpha),
                        iridescentColorA.copy(alpha = 0.62f * alpha),
                    ),
                    center = center,
                ),
                radius = r - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 2.0.dp.toPx()),
            )
        }

        // 3. Soft internal rainbow crescent near bottom-right bounce
        val bounceCenter = Offset(center.x + r * 0.22f, center.y + r * 0.24f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    iridescentColorB.copy(alpha = 0.24f * alpha),
                    Color.Transparent,
                ),
                center = bounceCenter,
                radius = r * 0.58f,
            ),
            radius = r * 0.58f,
            center = bounceCenter,
        )

        // 4. Delicate curved top-left specular highlight
        val arcPadding = r * 0.20f
        drawArc(
            color = Color.White.copy(alpha = 0.78f * alpha),
            startAngle = 202f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = Offset(center.x - r + arcPadding, center.y - r + arcPadding),
            size = Size((r - arcPadding) * 2f, (r - arcPadding) * 2f),
            style = Stroke(width = (r * 0.085f).coerceIn(2.dp.toPx(), 4.5.dp.toPx()), cap = StrokeCap.Round),
        )

        // 5. Small secondary specular dot
        drawCircle(
            color = Color.White.copy(alpha = 0.72f * alpha),
            radius = (r * 0.055f).coerceIn(1.8.dp.toPx(), 3.8.dp.toPx()),
            center = Offset(center.x - r * 0.42f, center.y - r * 0.16f),
        )
    }

    // Accessible keyboard focus indicator ring
    if (isFocused) {
        drawCircle(
            color = PrimaryOcean.copy(alpha = 0.85f),
            radius = r + 5.dp.toPx(),
            center = center,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

private fun DrawScope.drawPopEffect(
    pop: PopEffect,
    reducedMotion: Boolean,
) {
    val t = (pop.elapsedSeconds / pop.durationSeconds).coerceIn(0f, 1f)
    val easeOut = 1f - (1f - t) * (1f - t) * (1f - t)
    val fadeAlpha = (1f - t) * (1f - t)
    val center = Offset(pop.xPx, pop.yPx)

    val ringColor = iridescentPastel(pop.huePhase)

    // Primary expanding soft ripple
    val ring1Radius = pop.startRadiusPx * (0.95f + easeOut * (if (reducedMotion) 0.45f else 0.75f))
    drawCircle(
        color = Color.White.copy(alpha = 0.62f * fadeAlpha),
        radius = ring1Radius,
        center = center,
        style = Stroke(width = (2.4.dp.toPx() * (1f - t * 0.6f)).coerceAtLeast(0.8f)),
    )

    // Secondary delicate tinted ripple
    if (!reducedMotion) {
        val ring2Radius = pop.startRadiusPx * (0.85f + easeOut * 1.05f)
        drawCircle(
            color = ringColor.copy(alpha = 0.48f * fadeAlpha),
            radius = ring2Radius,
            center = center,
            style = Stroke(width = (1.6.dp.toPx() * (1f - t * 0.5f)).coerceAtLeast(0.6f)),
        )
    }

    // Subtle shimmering particles drifting outward
    val distScale = if (reducedMotion) 0.45f else 1f
    pop.particles.forEach { particle ->
        val travel = particle.speedPx * easeOut * distScale + pop.startRadiusPx * 0.55f
        val px = center.x + cos(particle.angleRad) * travel
        val py = center.y + sin(particle.angleRad) * travel
        val pColor = iridescentPastel((pop.huePhase + particle.hueOffset) % 1f)
        val pRadius = particle.radiusPx * (1f - t * 0.45f)

        drawCircle(
            color = pColor.copy(alpha = 0.70f * fadeAlpha),
            radius = pRadius,
            center = Offset(px, py),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f * fadeAlpha),
            radius = pRadius * 0.48f,
            center = Offset(px, py),
        )
    }
}

private fun DrawScope.drawStardustParticle(
    mote: StardustParticle,
    intensity: Float,
) {
    val progress = (mote.elapsedSeconds / mote.lifetimeSeconds).coerceIn(0f, 1f)
    val fadeIn = (mote.elapsedSeconds / 0.25f).coerceIn(0f, 1f)
    val fadeOut = (1f - progress) * (1f - progress)
    val twinkle = 0.72f + 0.28f * sin(mote.twinklePhase + mote.elapsedSeconds * 5.2f)
    val alpha = (fadeIn * fadeOut * twinkle * intensity).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return

    val center = Offset(mote.xPx, mote.yPx)
    val tint = iridescentPastel(mote.huePhase)

    // Soft outer pastel aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                tint.copy(alpha = 0.28f * alpha),
                Color.Transparent,
            ),
            center = center,
            radius = mote.radiusPx * 2.8f,
        ),
        radius = mote.radiusPx * 2.8f,
        center = center,
    )

    // Semi-transparent pastel mote
    drawCircle(
        color = tint.copy(alpha = 0.48f * alpha),
        radius = mote.radiusPx,
        center = center,
    )

    // Soft luminous white pinpoint center
    drawCircle(
        color = Color.White.copy(alpha = 0.62f * alpha),
        radius = mote.radiusPx * 0.45f,
        center = center,
    )
}

private fun iridescentPastel(phase: Float): Color {
    val stops = listOf(
        Color(0xFF9ED8FA), // Soft sky
        Color(0xFFCBB8FA), // Soft lavender
        Color(0xFFF6BFE0), // Rose pearl
        Color(0xFFFAD1B6), // Warm peach
        Color(0xFFA7E8DF), // Soft teal
    )
    val scaled = (phase.coerceIn(0f, 1f) * stops.size) % stops.size
    val idx = scaled.toInt()
    val next = (idx + 1) % stops.size
    val frac = scaled - idx
    val c1 = stops[idx]
    val c2 = stops[next]
    return Color(
        red = c1.red + (c2.red - c1.red) * frac,
        green = c1.green + (c2.green - c1.green) * frac,
        blue = c1.blue + (c2.blue - c1.blue) * frac,
        alpha = 1f,
    )
}
