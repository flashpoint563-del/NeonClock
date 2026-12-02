package com.garl1ck.neonclock.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.garl1ck.neonclock.render.FontRegistry

@Composable
fun NeonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF34C759),
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFF39393D)
        )
    )
}

@Composable
fun NeonElementAppearanceSettings(
    fontStyle: Int,
    onFontStyleChange: (Int) -> Unit,
    size: Float,
    sizeRange: ClosedFloatingPointRange<Float>,
    onSizeChange: (Float) -> Unit,
    letterSpacing: Float,
    onLetterSpacingChange: (Float) -> Unit,
    textColorLabel: String,
    textColor: String,
    onTextColorChange: (String) -> Unit,
    glowInherit: Boolean,
    onGlowInheritChange: (Boolean) -> Unit,
    glowColorLabel: String,
    glowColor: String,
    onGlowColorChange: (String) -> Unit,
    enableGradient: Boolean,
    onEnableGradientChange: (Boolean) -> Unit,
    gradientColorEnd: String,
    onGradientColorEndChange: (String) -> Unit,
    gradientDirection: Int,
    onGradientDirectionChange: (Int) -> Unit,
    glowGradient: Boolean,
    onGlowGradientChange: (Boolean) -> Unit,
    outerGlowIntensity: Float,
    onOuterGlowIntensityChange: (Float) -> Unit,
    outerGlowSize: Float,
    onOuterGlowSizeChange: (Float) -> Unit,
    innerGlow: Boolean,
    onInnerGlowChange: (Boolean) -> Unit,
    innerGlowIntensity: Float,
    onInnerGlowIntensityChange: (Float) -> Unit,
    customColors: List<String>,
    onAddCustomColor: (String) -> Unit,
    onRemoveCustomColor: (String) -> Unit,
    onSave: () -> Unit,
    onTouching: (Boolean) -> Unit,
    onCenterAlign: (() -> Unit)? = null
) {
    if (onCenterAlign != null) {
        OutlinedButton(
            onClick = onCenterAlign,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(stringResource(R.string.center_align), fontSize = 12.sp)
        }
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
                selected = fontStyle == index,
                onClick = { onFontStyleChange(index) },
                label = { Text(name, fontSize = 12.sp) }
            )
        }
    }

    InteractiveSlider(
        label = stringResource(R.string.size),
        value = size,
        valueRange = sizeRange,
        unit = "vw",
        onValueChange = onSizeChange,
        onValueChangeFinished = onSave,
        onTouching = onTouching
    )

    InteractiveSlider(
        label = stringResource(R.string.letter_spacing_title),
        value = letterSpacing,
        valueRange = -0.15f..0.50f,
        unit = "",
        onValueChange = onLetterSpacingChange,
        onValueChangeFinished = onSave,
        onTouching = onTouching
    )

    NeonColorPicker(
        title = textColorLabel,
        hexColor = textColor,
        customColors = customColors,
        onAddCustomColor = onAddCustomColor,
        onRemoveCustomColor = onRemoveCustomColor,
        onColorChange = onTextColorChange,
        onColorChangeFinished = onSave,
        onTouching = onTouching
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = glowInherit, onCheckedChange = onGlowInheritChange)
        Text(stringResource(R.string.glow_inherit), fontSize = 13.sp)
    }

    if (!glowInherit) {
        NeonColorPicker(
            title = glowColorLabel,
            hexColor = glowColor,
            customColors = customColors,
            onAddCustomColor = onAddCustomColor,
            onRemoveCustomColor = onRemoveCustomColor,
            onColorChange = onGlowColorChange,
            onColorChangeFinished = onSave,
            onTouching = onTouching
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.gradient_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        NeonSwitch(checked = enableGradient, onCheckedChange = onEnableGradientChange)
    }

    if (enableGradient) {
        NeonColorPicker(
            title = stringResource(R.string.gradient_end_color),
            hexColor = gradientColorEnd,
            customColors = customColors,
            onAddCustomColor = onAddCustomColor,
            onRemoveCustomColor = onRemoveCustomColor,
            onColorChange = onGradientColorEndChange,
            onColorChangeFinished = onSave,
            onTouching = onTouching
        )

        Text(
            text = stringResource(R.string.gradient_direction_title),
            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val dirs = listOf(
                stringResource(R.string.gradient_dir_diag),
                stringResource(R.string.gradient_dir_horiz),
                stringResource(R.string.gradient_dir_vert)
            )
            dirs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = gradientDirection == idx,
                    onClick = { onGradientDirectionChange(idx) },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = glowGradient, onCheckedChange = onGlowGradientChange)
            Text(stringResource(R.string.glow_gradient_title), fontSize = 13.sp)
        }
    }

    InteractiveSlider(
        label = stringResource(R.string.outer_glow_intensity),
        value = outerGlowIntensity,
        valueRange = 0f..100f,
        unit = "%",
        onValueChange = onOuterGlowIntensityChange,
        onValueChangeFinished = onSave,
        onTouching = onTouching
    )

    InteractiveSlider(
        label = stringResource(R.string.outer_glow_size),
        value = outerGlowSize,
        valueRange = 0f..200f,
        unit = "%",
        onValueChange = onOuterGlowSizeChange,
        onValueChangeFinished = onSave,
        onTouching = onTouching
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = innerGlow, onCheckedChange = onInnerGlowChange)
        Text(stringResource(R.string.inner_glow_title), fontSize = 13.sp)
    }

    if (innerGlow) {
        InteractiveSlider(
            label = stringResource(R.string.inner_glow_intensity),
            value = innerGlowIntensity,
            valueRange = 0f..100f,
            unit = "%",
            onValueChange = onInnerGlowIntensityChange,
            onValueChangeFinished = onSave,
            onTouching = onTouching
        )
    }
}
