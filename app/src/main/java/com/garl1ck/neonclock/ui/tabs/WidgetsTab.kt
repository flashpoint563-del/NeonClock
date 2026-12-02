package com.garl1ck.neonclock.ui.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.garl1ck.neonclock.render.FontRegistry
import com.garl1ck.neonclock.ui.components.InteractiveSlider
import com.garl1ck.neonclock.ui.components.NeonColorPicker
import com.garl1ck.neonclock.ui.components.NeonSwitch

@Composable
fun WidgetsTab(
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
        // 1. Battery Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.battery_title),
                style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
            )
            NeonSwitch(
                checked = config.showBattery,
                onCheckedChange = { onCommitUpdate(config.copy(showBattery = it)) }
            )
        }

        if (config.showBattery) {
            OutlinedButton(
                onClick = { onCommitUpdate(config.copy(batteryX = 50f)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.center_align), fontSize = 12.sp)
            }

            Text(
                text = stringResource(R.string.battery_style_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val styles = listOf(
                    stringResource(R.string.battery_style_text),
                    stringResource(R.string.battery_style_bar),
                    stringResource(R.string.battery_style_both)
                )
                styles.forEachIndexed { index, label ->
                    FilterChip(
                        selected = config.batteryStyle == index,
                        onClick = { onCommitUpdate(config.copy(batteryStyle = index)) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            InteractiveSlider(
                label = stringResource(R.string.size),
                value = config.batterySize,
                valueRange = 2f..20f,
                unit = "vw",
                onValueChange = { onLiveUpdate(config.copy(batterySize = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )

            NeonColorPicker(
                title = stringResource(R.string.battery_color_title),
                hexColor = config.batteryColor,
                customColors = customColors,
                onAddCustomColor = onAddCustomColor,
                onRemoveCustomColor = onRemoveCustomColor,
                onColorChange = { onLiveUpdate(config.copy(batteryColor = it)) },
                onColorChangeFinished = onSave,
                onTouching = onTouching
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = config.batteryLowWarning,
                    onCheckedChange = { onCommitUpdate(config.copy(batteryLowWarning = it)) }
                )
                Text(stringResource(R.string.battery_low_warning), fontSize = 13.sp)
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

        // 2. Custom Neon Text Sign
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.custom_text_title),
                style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
            )
            NeonSwitch(
                checked = config.showCustomText,
                onCheckedChange = { onCommitUpdate(config.copy(showCustomText = it)) }
            )
        }

        if (config.showCustomText) {
            OutlinedTextField(
                value = config.customText,
                onValueChange = {
                    val limited = it.take(32)
                    onCommitUpdate(config.copy(customText = limited))
                },
                label = { Text(stringResource(R.string.custom_text_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { onCommitUpdate(config.copy(customTextX = 50f)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.center_align), fontSize = 12.sp)
            }

            Text(
                text = stringResource(R.string.font_style_title),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FontRegistry.fontNames.forEachIndexed { index, name ->
                    FilterChip(
                        selected = config.customTextFontStyle == index,
                        onClick = { onCommitUpdate(config.copy(customTextFontStyle = index)) },
                        label = { Text(name, fontSize = 12.sp) }
                    )
                }
            }

            InteractiveSlider(
                label = stringResource(R.string.size),
                value = config.customTextSize,
                valueRange = 2f..30f,
                unit = "vw",
                onValueChange = { onLiveUpdate(config.copy(customTextSize = it)) },
                onValueChangeFinished = onSave,
                onTouching = onTouching
            )

            NeonColorPicker(
                title = stringResource(R.string.custom_text_color),
                hexColor = config.customTextColor,
                customColors = customColors,
                onAddCustomColor = onAddCustomColor,
                onRemoveCustomColor = onRemoveCustomColor,
                onColorChange = { onLiveUpdate(config.copy(customTextColor = it)) },
                onColorChangeFinished = onSave,
                onTouching = onTouching
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = config.customTextGlowInherit,
                    onCheckedChange = { onCommitUpdate(config.copy(customTextGlowInherit = it)) }
                )
                Text(stringResource(R.string.glow_inherit), fontSize = 13.sp, fontWeight = FontWeight.Normal)
            }

            if (!config.customTextGlowInherit) {
                NeonColorPicker(
                    title = stringResource(R.string.custom_text_glow_color),
                    hexColor = config.customTextGlowColor,
                    customColors = customColors,
                    onAddCustomColor = onAddCustomColor,
                    onRemoveCustomColor = onRemoveCustomColor,
                    onColorChange = { onLiveUpdate(config.copy(customTextGlowColor = it)) },
                    onColorChangeFinished = onSave,
                    onTouching = onTouching
                )
            }
        }
    }
}
