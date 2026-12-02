package com.garl1ck.neonclock.ui.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garl1ck.neonclock.R
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.ui.components.NeonElementAppearanceSettings
import com.garl1ck.neonclock.ui.components.NeonSwitch

@Composable
fun TimeTab(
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.time_title),
                style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
            )
            NeonSwitch(
                checked = config.showTime,
                onCheckedChange = { onCommitUpdate(config.copy(showTime = it)) }
            )
        }

        if (config.showTime) {
            Text(
                text = stringResource(R.string.colon_style_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val colonLabels = listOf(
                    stringResource(R.string.colon_normal),
                    stringResource(R.string.colon_blinking),
                    stringResource(R.string.colon_dots),
                    stringResource(R.string.colon_dash),
                    stringResource(R.string.colon_hidden)
                )
                colonLabels.forEachIndexed { index, labelText ->
                    FilterChip(
                        selected = config.colonStyle == index,
                        onClick = { onCommitUpdate(config.copy(colonStyle = index)) },
                        label = { Text(labelText, fontSize = 12.sp) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.format_24h), fontSize = 13.sp)
                NeonSwitch(
                    checked = config.is24Hour,
                    onCheckedChange = { onCommitUpdate(config.copy(is24Hour = it)) }
                )
            }

            if (!config.is24Hour) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = config.showAmPm,
                        onCheckedChange = { onCommitUpdate(config.copy(showAmPm = it)) }
                    )
                    Text(stringResource(R.string.show_ampm), fontSize = 13.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = config.showSeconds,
                    onCheckedChange = { onCommitUpdate(config.copy(showSeconds = it)) }
                )
                Text(stringResource(R.string.show_seconds), fontSize = 13.sp)
            }

            NeonElementAppearanceSettings(
                fontStyle = config.timeFontStyle,
                onFontStyleChange = { onCommitUpdate(config.copy(timeFontStyle = it)) },
                size = config.timeSize,
                sizeRange = 2f..60f,
                onSizeChange = { onLiveUpdate(config.copy(timeSize = it)) },
                letterSpacing = config.timeLetterSpacing,
                onLetterSpacingChange = { onLiveUpdate(config.copy(timeLetterSpacing = it)) },
                textColorLabel = stringResource(R.string.time_text_color),
                textColor = config.timeTextColor,
                onTextColorChange = { onLiveUpdate(config.copy(timeTextColor = it)) },
                glowInherit = config.timeGlowInherit,
                onGlowInheritChange = { onCommitUpdate(config.copy(timeGlowInherit = it)) },
                glowColorLabel = stringResource(R.string.time_glow_color),
                glowColor = config.timeGlowColor,
                onGlowColorChange = { onLiveUpdate(config.copy(timeGlowColor = it)) },
                enableGradient = config.timeEnableGradient,
                onEnableGradientChange = { onCommitUpdate(config.copy(timeEnableGradient = it)) },
                gradientColorEnd = config.timeGradientColorEnd,
                onGradientColorEndChange = { onLiveUpdate(config.copy(timeGradientColorEnd = it)) },
                gradientDirection = config.timeGradientDirection,
                onGradientDirectionChange = { onCommitUpdate(config.copy(timeGradientDirection = it)) },
                glowGradient = config.timeGlowGradient,
                onGlowGradientChange = { onCommitUpdate(config.copy(timeGlowGradient = it)) },
                outerGlowIntensity = config.timeOuterGlowIntensity,
                onOuterGlowIntensityChange = { onLiveUpdate(config.copy(timeOuterGlowIntensity = it)) },
                outerGlowSize = config.timeOuterGlowSize,
                onOuterGlowSizeChange = { onLiveUpdate(config.copy(timeOuterGlowSize = it)) },
                innerGlow = config.timeInnerGlow,
                onInnerGlowChange = { onCommitUpdate(config.copy(timeInnerGlow = it)) },
                innerGlowIntensity = config.timeInnerGlowIntensity,
                onInnerGlowIntensityChange = { onLiveUpdate(config.copy(timeInnerGlowIntensity = it)) },
                customColors = customColors,
                onAddCustomColor = onAddCustomColor,
                onRemoveCustomColor = onRemoveCustomColor,
                onSave = onSave,
                onTouching = onTouching,
                onCenterAlign = { onCommitUpdate(config.copy(timeX = 50f)) }
            )
        }
    }
}
