package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmbientSoundscape
import com.example.model.BubbleSpeed
import com.example.model.PeaceSettings
import com.example.model.PeaceThemeStyle
import com.example.ui.theme.DeepSlateInk
import com.example.ui.theme.MutedSlateInk
import com.example.ui.theme.PrimaryOcean
import com.example.ui.theme.PrimaryOceanContainer
import com.example.ui.theme.SheetBackground
import com.example.ui.theme.SheetSurfaceVariant
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: PeaceSettings,
    systemReducedMotion: Boolean,
    onDismiss: () -> Unit,
    onBubbleTonesChanged: (Boolean) -> Unit,
    onBubbleToneVolumeChanged: (Float) -> Unit,
    onAmbientSoundChanged: (Boolean) -> Unit,
    onAmbientVolumeChanged: (Float) -> Unit,
    onAmbientSoundscapeChanged: (AmbientSoundscape) -> Unit,
    onBubbleSpeedChanged: (BubbleSpeed) -> Unit,
    onShowWordsClearlyChanged: (Boolean) -> Unit,
    onReducedMotionChanged: (Boolean) -> Unit,
    onHapticFeedbackChanged: (Boolean) -> Unit,
    onThemeStyleChanged: (PeaceThemeStyle) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBackground,
        contentColor = DeepSlateInk,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepSlateInk,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_settings),
                        tint = MutedSlateInk,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Theme Section
            Text(
                text = stringResource(R.string.settings_section_appearance).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = PrimaryOcean,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SheetSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = PrimaryOcean,
                        )
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepSlateInk,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PeaceThemeStyle.entries.forEach { themeOption ->
                            val isSelected = settings.themeStyle == themeOption
                            val previewColors = pastelPaletteFor(themeOption).take(3)
                            val labelText = stringResource(themeOption.labelRes)

                            Surface(
                                onClick = { onThemeStyleChanged(themeOption) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) PrimaryOceanContainer else SheetBackground,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) PrimaryOcean else DeepSlateInk.copy(alpha = 0.12f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = isSelected
                                    }
                                    .testTag("theme_option_${themeOption.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(colors = previewColors)
                                            )
                                    )
                                    Text(
                                        text = labelText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = DeepSlateInk,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sound Section
            Text(
                text = stringResource(R.string.settings_section_sound).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = PrimaryOcean,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SheetSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingToggleRow(
                        icon = Icons.Outlined.MusicNote,
                        title = stringResource(R.string.settings_bubble_tones_title),
                        subtitle = stringResource(R.string.settings_bubble_tones_desc),
                        checked = settings.bubbleTonesEnabled,
                        onCheckedChange = onBubbleTonesChanged,
                        switchTestTag = "bubble_tones_switch",
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    VolumeSliderRow(
                        label = stringResource(R.string.settings_pop_volume),
                        value = settings.bubbleToneVolume,
                        enabled = settings.bubbleTonesEnabled,
                        onValueChange = onBubbleToneVolumeChanged,
                        testTag = "bubble_tone_volume_slider",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = DeepSlateInk.copy(alpha = 0.08f),
                    )

                    SettingToggleRow(
                        icon = Icons.Outlined.Waves,
                        title = stringResource(R.string.settings_ambient_sound_title),
                        subtitle = stringResource(R.string.settings_ambient_sound_desc),
                        checked = settings.ambientSoundEnabled,
                        onCheckedChange = onAmbientSoundChanged,
                        switchTestTag = "ambient_sound_switch",
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    VolumeSliderRow(
                        label = stringResource(R.string.settings_ambient_volume),
                        value = settings.ambientVolume,
                        enabled = settings.ambientSoundEnabled,
                        onValueChange = onAmbientVolumeChanged,
                        testTag = "ambient_volume_slider",
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 36.dp)
                            .alpha(if (settings.ambientSoundEnabled) 1f else 0.55f),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_ambient_soundscape_type),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeepSlateInk,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AmbientSoundscape.entries.forEach { soundscapeOption ->
                                val selected = settings.ambientSoundscape == soundscapeOption
                                FilterChip(
                                    selected = selected,
                                    onClick = { onAmbientSoundscapeChanged(soundscapeOption) },
                                    label = {
                                        Text(
                                            text = stringResource(soundscapeOption.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimaryOceanContainer,
                                        selectedLabelColor = DeepSlateInk,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("soundscape_chip_${soundscapeOption.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Motion & Comfort Section
            Text(
                text = stringResource(R.string.settings_section_motion).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = PrimaryOcean,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SheetSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = null,
                            tint = PrimaryOcean,
                        )
                        Text(
                            text = stringResource(R.string.settings_bubble_speed),
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepSlateInk,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BubbleSpeed.entries.forEach { speedOption ->
                            val selected = settings.bubbleSpeed == speedOption
                            FilterChip(
                                selected = selected,
                                onClick = { onBubbleSpeedChanged(speedOption) },
                                label = {
                                    Text(
                                        text = stringResource(speedOption.labelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryOceanContainer,
                                    selectedLabelColor = DeepSlateInk,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("speed_chip_${speedOption.name.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = DeepSlateInk.copy(alpha = 0.08f),
                    )

                    SettingToggleRow(
                        icon = Icons.Outlined.Visibility,
                        title = stringResource(R.string.settings_show_words_title),
                        subtitle = stringResource(R.string.settings_show_words_desc),
                        checked = settings.showWordsClearly,
                        onCheckedChange = onShowWordsClearlyChanged,
                        switchTestTag = "show_words_clearly_switch",
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = DeepSlateInk.copy(alpha = 0.08f),
                    )

                    SettingToggleRow(
                        icon = Icons.Outlined.Spa,
                        title = stringResource(R.string.settings_reduced_motion_title),
                        subtitle = stringResource(R.string.settings_reduced_motion_desc),
                        checked = settings.reducedMotion,
                        onCheckedChange = onReducedMotionChanged,
                        switchTestTag = "reduced_motion_switch",
                    )

                    if (systemReducedMotion) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_system_reduced_motion),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryOcean,
                            modifier = Modifier.padding(start = 36.dp),
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = DeepSlateInk.copy(alpha = 0.08f),
                    )

                    SettingToggleRow(
                        icon = Icons.Outlined.Vibration,
                        title = stringResource(R.string.settings_haptic_feedback_title),
                        subtitle = stringResource(R.string.settings_haptic_feedback_desc),
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onHapticFeedbackChanged,
                        switchTestTag = "haptic_feedback_switch",
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryOcean,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DeepSlateInk,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlateInk,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SheetBackground,
                checkedTrackColor = PrimaryOcean,
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(switchTestTag),
        )
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    val pct = (value * 100f).roundToInt()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 36.dp)
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = DeepSlateInk,
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSlateInk,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = PrimaryOcean,
                activeTrackColor = PrimaryOcean,
                inactiveTrackColor = PrimaryOcean.copy(alpha = 0.20f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "$label $pct percent" }
                .testTag(testTag),
        )
    }
}
