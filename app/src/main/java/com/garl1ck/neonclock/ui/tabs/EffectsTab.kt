package com.garl1ck.neonclock.ui.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garl1ck.neonclock.R
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.ui.components.InteractiveSlider
import com.garl1ck.neonclock.ui.components.NeonColorPicker
import com.garl1ck.neonclock.ui.components.NeonSwitch

@Composable
fun EffectsTab(
    config: ClockConfig,
    customColors: List<String>,
    onLiveUpdate: (ClockConfig) -> Unit,
    onCommitUpdate: (ClockConfig) -> Unit,
    onSave: () -> Unit,
    onAddCustomColor: (String) -> Unit,
    onRemoveCustomColor: (String) -> Unit,
    onTouching: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.effects_title),
            style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
        )

        // 1. Glass Tube
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.glass_tube_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            NeonSwitch(
                checked = config.enableGlassTube,
                onCheckedChange = { onCommitUpdate(config.copy(enableGlassTube = it)) }
            )
        }
        if (config.enableGlassTube) {
            InteractiveSlider(
                label = stringResource(R.string.glass_tube_alpha),
                value = config.glassTubeAlpha,
                valueRange = 10f..100f,
                unit = "%",
                onValueChange = { onLiveUpdate(config.copy(glassTubeAlpha = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.glass_tube_size_title),
                value = config.glassTubeSize,
                valueRange = 1f..10f,
                unit = "dp",
                onValueChange = { onLiveUpdate(config.copy(glassTubeSize = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
        }

        // 2. Neon Flickering
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.flicker_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            NeonSwitch(
                checked = config.enableFlicker,
                onCheckedChange = { onCommitUpdate(config.copy(enableFlicker = it)) }
            )
        }
        if (config.enableFlicker) {
            Text(
                text = stringResource(R.string.flicker_mode_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modes = listOf(
                    stringResource(R.string.flicker_mode_fault),
                    stringResource(R.string.flicker_mode_breath),
                    stringResource(R.string.flicker_mode_broken)
                )
                modes.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = config.flickerMode == idx,
                        onClick = { onCommitUpdate(config.copy(flickerMode = idx)) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            InteractiveSlider(
                label = stringResource(R.string.flicker_intensity),
                value = config.flickerIntensity,
                valueRange = 5f..100f,
                unit = "%",
                onValueChange = { onLiveUpdate(config.copy(flickerIntensity = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.flicker_speed),
                value = config.flickerSpeed,
                valueRange = 1f..10f,
                unit = "",
                onValueChange = { onLiveUpdate(config.copy(flickerSpeed = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
            Text(
                text = stringResource(R.string.flicker_fps_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 60).forEach { fps ->
                    FilterChip(
                        selected = config.flickerFps == fps,
                        onClick = { onCommitUpdate(config.copy(flickerFps = fps)) },
                        label = { Text("$fps FPS", fontSize = 12.sp) }
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // 3. 3D Drop Shadow
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.drop_shadow_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            NeonSwitch(
                checked = config.enableDropShadow,
                onCheckedChange = { onCommitUpdate(config.copy(enableDropShadow = it)) }
            )
        }
        if (config.enableDropShadow) {
            InteractiveSlider(
                label = stringResource(R.string.drop_shadow_alpha),
                value = config.dropShadowAlpha,
                valueRange = 10f..100f,
                unit = "%",
                onValueChange = { onLiveUpdate(config.copy(dropShadowAlpha = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.drop_shadow_offset),
                value = config.dropShadowOffset,
                valueRange = 1f..16f,
                unit = "dp",
                onValueChange = { onLiveUpdate(config.copy(dropShadowOffset = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
        }

        // 4. Neon Sign Frame / Backplate
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.frame_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            NeonSwitch(
                checked = config.enableFrame,
                onCheckedChange = { onCommitUpdate(config.copy(enableFrame = it)) }
            )
        }
        if (config.enableFrame) {
            Text(
                text = stringResource(R.string.frame_style_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val frameStyles = listOf(
                    stringResource(R.string.frame_style_rounded),
                    stringResource(R.string.frame_style_pill),
                    stringResource(R.string.frame_style_double),
                    stringResource(R.string.frame_style_backplate)
                )
                frameStyles.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = config.frameStyle == idx,
                        onClick = { onCommitUpdate(config.copy(frameStyle = idx)) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
            if (config.frameStyle != 3) {
                NeonColorPicker(
                    title = stringResource(R.string.frame_color_title),
                    hexColor = config.frameColor,
                    customColors = customColors,
                    onAddCustomColor = onAddCustomColor,
                    onRemoveCustomColor = onRemoveCustomColor,
                    onColorChange = { onLiveUpdate(config.copy(frameColor = it)) },
                    onColorChangeFinished = onSave,
                    onTouching = onTouching
                )
            }
            InteractiveSlider(
                label = stringResource(R.string.frame_backplate_alpha),
                value = config.frameBackplateAlpha,
                valueRange = 0f..90f,
                unit = "%",
                onValueChange = { onLiveUpdate(config.copy(frameBackplateAlpha = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.frame_padding),
                value = config.framePadding,
                valueRange = 8f..64f,
                unit = "dp",
                onValueChange = { onLiveUpdate(config.copy(framePadding = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
        }

        // 5. Ambient Wall Glow
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ambient_glow_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            NeonSwitch(
                checked = config.enableAmbientGlow,
                onCheckedChange = { onCommitUpdate(config.copy(enableAmbientGlow = it)) }
            )
        }
        if (config.enableAmbientGlow) {
            InteractiveSlider(
                label = stringResource(R.string.ambient_glow_alpha),
                value = config.ambientGlowAlpha,
                valueRange = 5f..80f,
                unit = "%",
                onValueChange = { onLiveUpdate(config.copy(ambientGlowAlpha = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.ambient_glow_radius),
                value = config.ambientGlowRadius,
                valueRange = 50f..250f,
                unit = "%",
                onValueChange = { onLiveUpdate(config.copy(ambientGlowRadius = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )
        }
    }
}
