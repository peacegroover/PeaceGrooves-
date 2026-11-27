package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PeaceStreakState
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DeepSlateInk
import com.example.ui.theme.MutedSlateInk
import com.example.ui.theme.PrimaryOcean
import com.example.ui.theme.SoftGlassBorder
import com.example.ui.theme.SoftGlassSurface

@Composable
fun WelcomeOverlay(
    dailyAffirmation: String,
    streakState: PeaceStreakState,
    reducedMotion: Boolean,
    onBegin: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top bar: daily heart streak in top-left corner, discreet settings button in top-right
        Box(modifier = Modifier.fillMaxWidth()) {
            DailyHeartBadge(
                streakState = streakState,
                reducedMotion = reducedMotion,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            Surface(
                shape = CircleShape,
                color = SoftGlassSurface,
                border = BorderStroke(1.dp, SoftGlassBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .minimumInteractiveComponentSize(),
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("welcome_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = DeepSlateInk,
                    )
                }
            }
        }

        // Scroll-safe spacious center column
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Daily Affirmation Header (changes every 24 hours)
            DailyAffirmationHeader(
                affirmation = dailyAffirmation,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
            )

            WelcomeBubbleEmblem(
                modifier = Modifier.size(78.dp),
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.brand_eyebrow).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 2.4.sp,
                ),
                color = MutedSlateInk,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = CormorantGaramondFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 46.sp,
                ),
                color = DeepSlateInk,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.welcome_tagline),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = CormorantGaramondFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 25.sp,
                ),
                color = MutedSlateInk,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(34.dp))

            Button(
                onClick = onBegin,
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryOcean,
                    contentColor = Color.White,
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 1.dp,
                ),
                contentPadding = PaddingValues(horizontal = 44.dp, vertical = 16.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("begin_button"),
            ) {
                Text(
                    text = stringResource(R.string.welcome_begin),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 17.sp,
                        letterSpacing = 0.6.sp,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Understated PeaceGrooves footer
        Text(
            text = stringResource(R.string.footer_brand),
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlateInk.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun DailyAffirmationHeader(
    affirmation: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SoftGlassSurface.copy(alpha = 0.76f),
        border = BorderStroke(1.dp, SoftGlassBorder),
        shadowElevation = 1.dp,
        modifier = modifier.testTag("daily_affirmation_header"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = PrimaryOcean,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.daily_affirmation_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = PrimaryOcean,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "“$affirmation”",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = CormorantGaramondFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                ),
                color = DeepSlateInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("daily_affirmation_text"),
            )
        }
    }
}

@Composable
private fun WelcomeBubbleEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.44f
        val c = Offset(size.width * 0.5f, size.height * 0.5f)

        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.14f),
                0.68f to Color.White.copy(alpha = 0.20f),
                0.90f to Color(0xFFB3E0FA).copy(alpha = 0.35f),
                1.0f to Color.White.copy(alpha = 0.65f),
                center = c,
                radius = r,
            ),
            radius = r,
            center = c,
        )

        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF9ED8FA).copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFFCBB8FA).copy(alpha = 0.80f),
                    Color(0xFFFAD1B6).copy(alpha = 0.80f),
                    Color(0xFFA7E8DF).copy(alpha = 0.85f),
                    Color(0xFF9ED8FA).copy(alpha = 0.85f),
                ),
                center = c,
            ),
            radius = r - 1.dp.toPx(),
            center = c,
            style = Stroke(width = 2.2.dp.toPx()),
        )

        val arcPad = r * 0.22f
        drawArc(
            color = Color.White.copy(alpha = 0.88f),
            startAngle = 204f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = Offset(c.x - r + arcPad, c.y - r + arcPad),
            size = Size((r - arcPad) * 2f, (r - arcPad) * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
