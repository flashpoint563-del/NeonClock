package com.garl1ck.neonclock.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garl1ck.neonclock.R
import com.garl1ck.neonclock.render.ClockTimeFormatter
import kotlin.math.roundToInt

private val BUILTIN_SWATCHES = listOf(
    "#FFFFFF", "#FF003C", "#FF5500", "#FFD700",
    "#00FF41", "#00F0FF", "#2695FF", "#BD00FF", "#FF007F"
)

@Composable
fun NeonColorPicker(
    title: String,
    hexColor: String,
    customColors: List<String>,
    onAddCustomColor: (String) -> Unit,
    onRemoveCustomColor: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onColorChangeFinished: () -> Unit,
    onTouching: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val parsedColor = remember(hexColor) {
        ClockTimeFormatter.parseColorSafe(hexColor, AndroidColor.RED)
    }

    var isHsvMode by remember { mutableStateOf(true) }
    var showHexDialog by remember { mutableStateOf(false) }

    val hsvArray = remember(hexColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(parsedColor, it) }
    }
    var hue by remember(hexColor) { mutableFloatStateOf(hsvArray[0]) }
    var saturation by remember(hexColor) { mutableFloatStateOf(hsvArray[1]) }
    var value by remember(hexColor) { mutableFloatStateOf(hsvArray[2]) }

    var r by remember(hexColor) { mutableFloatStateOf(AndroidColor.red(parsedColor).toFloat()) }
    var g by remember(hexColor) { mutableFloatStateOf(AndroidColor.green(parsedColor).toFloat()) }
    var b by remember(hexColor) { mutableFloatStateOf(AndroidColor.blue(parsedColor).toFloat()) }

    fun emitRgb() {
        val hex = String.format("#%02X%02X%02X", r.roundToInt(), g.roundToInt(), b.roundToInt())
        onColorChange(hex)
    }

    fun emitHsv() {
        val c = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        val hex = String.format("#%06X", 0xFFFFFF and c)
        onColorChange(hex)
    }

    if (showHexDialog) {
        var hexInput by remember(hexColor) { mutableStateOf(hexColor.removePrefix("#")) }
        val isValid = remember(hexInput) {
            hexInput.matches(Regex("^[0-9A-Fa-f]{6}$"))
        }
        AlertDialog(
            onDismissRequest = { showHexDialog = false },
            title = { Text(stringResource(R.string.color_hex_label)) },
            text = {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }.take(6)
                    },
                    prefix = { Text("#") },
                    singleLine = true,
                    isError = !isValid && hexInput.isNotEmpty(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (isValid) {
                            onColorChange("#${hexInput.uppercase()}")
                            onColorChangeFinished()
                            showHexDialog = false
                        }
                    })
                )
            },
            confirmButton = {
                TextButton(
                    enabled = isValid,
                    onClick = {
                        onColorChange("#${hexInput.uppercase()}")
                        onColorChangeFinished()
                        showHexDialog = false
                    }
                ) {
                    Text(stringResource(R.string.apply_preset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHexDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = isHsvMode,
                    onClick = { isHsvMode = !isHsvMode },
                    label = {
                        Text(
                            text = if (isHsvMode) stringResource(R.string.color_mode_hsv) else stringResource(R.string.color_mode_rgb),
                            fontSize = 11.sp
                        )
                    }
                )
                Surface(
                    color = Color(0xFF3A3A3C),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable { showHexDialog = true }
                ) {
                    Text(
                        text = hexColor.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(parsedColor))
                        .border(1.dp, Color.White, CircleShape)
                        .clickable { showHexDialog = true }
                )
            }
        }

        if (isHsvMode) {
            // 2D Saturation-Value plane
            val hueColor = remember(hue) {
                Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            saturation = (offset.x / size.width).coerceIn(0f, 1f)
                            value = (1f - offset.y / size.height).coerceIn(0f, 1f)
                            emitHsv()
                            onColorChangeFinished()
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onTouching(true) },
                            onDragEnd = {
                                onTouching(false)
                                onColorChangeFinished()
                            },
                            onDragCancel = { onTouching(false) }
                        ) { change, _ ->
                            change.consume()
                            saturation = (change.position.x / size.width).coerceIn(0f, 1f)
                            value = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                            emitHsv()
                        }
                    }
            ) {
                drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val selectorX = saturation * size.width
                val selectorY = (1f - value) * size.height
                drawCircle(
                    color = Color.Black,
                    radius = 8.dp.toPx(),
                    center = Offset(selectorX, selectorY),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(selectorX, selectorY),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            // Hue rainbow bar
            val hueStops = remember {
                listOf(
                    Color.Red, Color.Yellow, Color.Green,
                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            hue = ((offset.x / size.width).coerceIn(0f, 1f)) * 360f
                            emitHsv()
                            onColorChangeFinished()
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onTouching(true) },
                            onDragEnd = {
                                onTouching(false)
                                onColorChangeFinished()
                            },
                            onDragCancel = { onTouching(false) }
                        ) { change, _ ->
                            change.consume()
                            hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                            emitHsv()
                        }
                    }
            ) {
                drawRect(Brush.horizontalGradient(hueStops))
                val x = (hue / 360f) * size.width
                drawCircle(
                    color = Color.White,
                    radius = size.height * 0.45f,
                    center = Offset(x, size.height / 2f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        } else {
            InteractiveSlider(
                label = stringResource(R.string.color_red),
                value = r,
                valueRange = 0f..255f,
                unit = "",
                onValueChange = { r = it; emitRgb() },
                onValueChangeFinished = onColorChangeFinished,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.color_green),
                value = g,
                valueRange = 0f..255f,
                unit = "",
                onValueChange = { g = it; emitRgb() },
                onValueChangeFinished = onColorChangeFinished,
                onTouching = onTouching
            )
            InteractiveSlider(
                label = stringResource(R.string.color_blue),
                value = b,
                valueRange = 0f..255f,
                unit = "",
                onValueChange = { b = it; emitRgb() },
                onValueChangeFinished = onColorChangeFinished,
                onTouching = onTouching
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BUILTIN_SWATCHES.forEach { preset ->
                val swatchColor = Color(ClockTimeFormatter.parseColorSafe(preset, AndroidColor.WHITE))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            2.dp,
                            if (preset.equals(hexColor, ignoreCase = true)) Color.White else Color.Transparent,
                            CircleShape
                        )
                        .clickable {
                            onColorChange(preset)
                            onColorChangeFinished()
                        }
                )
            }

            if (customColors.isNotEmpty()) {
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.Gray))
            }

            customColors.forEach { custom ->
                val colorParsed = ClockTimeFormatter.parseColorSafe(custom, AndroidColor.BLACK)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(colorParsed))
                        .border(
                            2.dp,
                            if (custom.equals(hexColor, ignoreCase = true)) Color.White else Color.Transparent,
                            CircleShape
                        )
                        .pointerInput(custom) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                try {
                                    withTimeout(800L) {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.any { !it.pressed }) break
                                        }
                                    }
                                    onColorChange(custom)
                                    onColorChangeFinished()
                                } catch (_: PointerEventTimeoutCancellationException) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRemoveCustomColor(custom)
                                }
                            }
                        }
                )
            }

            if (customColors.size < 8) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.DarkGray)
                        .clickable { onAddCustomColor(hexColor) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_custom_color),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
