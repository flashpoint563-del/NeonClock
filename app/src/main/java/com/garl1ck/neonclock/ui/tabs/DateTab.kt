package com.garl1ck.neonclock.ui.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
fun DateTab(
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
                text = stringResource(R.string.date_title),
                style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
            )
            NeonSwitch(
                checked = config.showDate,
                onCheckedChange = { onCommitUpdate(config.copy(showDate = it)) }
            )
        }

        if (config.showDate) {
            Button(
                onClick = { onCommitUpdate(config.syncingDateStyleFromTime()) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.sync_from_time), fontSize = 12.sp)
            }

            Text(
                text = stringResource(R.string.date_format_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val dateFormats = listOf(
                    stringResource(R.string.date_fmt_day_weekday),
                    stringResource(R.string.date_fmt_day_month_weekday),
                    stringResource(R.string.date_fmt_numeric),
                    stringResource(R.string.date_fmt_iso)
                )
                dateFormats.forEachIndexed { index, label ->
                    FilterChip(
                        selected = config.dateFormat == index,
                        onClick = { onCommitUpdate(config.copy(dateFormat = index)) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            NeonElementAppearanceSettings(
                fontStyle = config.dateFontStyle,
                onFontStyleChange = { onCommitUpdate(config.copy(dateFontStyle = it)) },
                size = config.dateSize,
                sizeRange = 1f..35f,
                onSizeChange = { onLiveUpdate(config.copy(dateSize = it)) },
                letterSpacing = config.dateLetterSpacing,
                onLetterSpacingChange = { onLiveUpdate(config.copy(dateLetterSpacing = it)) },
                textColorLabel = stringResource(R.string.date_text_color),
                textColor = config.dateTextColor,
                onTextColorChange = { onLiveUpdate(config.copy(dateTextColor = it)) },
                glowInherit = config.dateGlowInherit,
                onGlowInheritChange = { onCommitUpdate(config.copy(dateGlowInherit = it)) },
                glowColorLabel = stringResource(R.string.date_glow_color),
                glowColor = config.dateGlowColor,
                onGlowColorChange = { onLiveUpdate(config.copy(dateGlowColor = it)) },
                enableGradient = config.dateEnableGradient,
                onEnableGradientChange = { onCommitUpdate(config.copy(dateEnableGradient = it)) },
                gradientColorEnd = config.dateGradientColorEnd,
                onGradientColorEndChange = { onLiveUpdate(config.copy(dateGradientColorEnd = it)) },
                gradientDirection = config.dateGradientDirection,
                onGradientDirectionChange = { onCommitUpdate(config.copy(dateGradientDirection = it)) },
                glowGradient = config.dateGlowGradient,
                onGlowGradientChange = { onCommitUpdate(config.copy(dateGlowGradient = it)) },
                outerGlowIntensity = config.dateOuterGlowIntensity,
                onOuterGlowIntensityChange = { onLiveUpdate(config.copy(dateOuterGlowIntensity = it)) },
                outerGlowSize = config.dateOuterGlowSize,
                onOuterGlowSizeChange = { onLiveUpdate(config.copy(dateOuterGlowSize = it)) },
                innerGlow = config.dateInnerGlow,
                onInnerGlowChange = { onCommitUpdate(config.copy(dateInnerGlow = it)) },
                innerGlowIntensity = config.dateInnerGlowIntensity,
                onInnerGlowIntensityChange = { onLiveUpdate(config.copy(dateInnerGlowIntensity = it)) },
                customColors = customColors,
                onAddCustomColor = onAddCustomColor,
                onRemoveCustomColor = onRemoveCustomColor,
                onSave = onSave,
                onTouching = onTouching,
                onCenterAlign = { onCommitUpdate(config.copy(dateX = 50f)) }
            )
        }
    }
}
