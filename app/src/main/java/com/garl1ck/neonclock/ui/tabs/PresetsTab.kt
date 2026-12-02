package com.garl1ck.neonclock.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garl1ck.neonclock.R
import com.garl1ck.neonclock.model.ClockPreset
import com.garl1ck.neonclock.render.ClockTimeFormatter
import com.garl1ck.neonclock.render.FontRegistry

@Composable
fun PresetsTab(
    presetsList: List<ClockPreset>,
    onApplyPreset: (ClockPreset) -> Unit,
    onDeletePreset: (ClockPreset) -> Unit,
    onOpenSavePresetDialog: () -> Unit,
    onRandomizeStyle: () -> Unit,
    onExportPresets: () -> Unit,
    onSharePresets: () -> Unit,
    onExportPresetsFile: () -> Unit,
    onImportPresetsFile: () -> Unit,
    onImportPresets: (String) -> Unit
) {
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(stringResource(R.string.import_presets)) },
            text = {
                OutlinedTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    label = { Text(stringResource(R.string.import_presets_hint)) },
                    minLines = 3,
                    maxLines = 6
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportPresets(importJsonText)
                        importJsonText = ""
                        showImportDialog = false
                    }
                ) {
                    Text(stringResource(R.string.apply_preset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.presets_title),
                style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onRandomizeStyle,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_auto_awesome),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.randomize_style), fontSize = 12.sp)
                }
                Button(
                    onClick = onOpenSavePresetDialog,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.save_preset), fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onExportPresets,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.export_presets), fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.import_presets), fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onSharePresets,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share_presets), modifier = Modifier.size(15.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onExportPresetsFile,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.export_file), fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onImportPresetsFile,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.import_file), fontSize = 11.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            presetsList.forEach { preset ->
                val textCol = remember(preset.timeTextColor) {
                    Color(ClockTimeFormatter.parseColorSafe(preset.timeTextColor, android.graphics.Color.WHITE))
                }
                val glowCol = remember(preset.timeGlowColor, preset.timeGlowInherit, textCol) {
                    if (preset.timeGlowInherit) textCol
                    else Color(ClockTimeFormatter.parseColorSafe(preset.timeGlowColor, android.graphics.Color.RED))
                }
                val gradEndCol = remember(preset.timeGradientColorEnd) {
                    Color(ClockTimeFormatter.parseColorSafe(preset.timeGradientColorEnd, android.graphics.Color.CYAN))
                }
                val dateGlowCol = remember(preset.dateGlowColor) {
                    Color(ClockTimeFormatter.parseColorSafe(preset.dateGlowColor, android.graphics.Color.CYAN))
                }
                val fontFamily = remember(preset.timeFontStyle) {
                    FontFamily(FontRegistry.getTypeface(context, preset.timeFontStyle))
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onApplyPreset(preset) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Live neon mini-preview tile
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A0A0E))
                                .border(
                                    width = 1.dp,
                                    color = if (preset.enableFrame) Color(ClockTimeFormatter.parseColorSafe(preset.frameColor, android.graphics.Color.CYAN)).copy(alpha = 0.8f)
                                    else glowCol.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val timeShadow = Shadow(
                                    color = glowCol,
                                    offset = Offset.Zero,
                                    blurRadius = 14f
                                )
                                val timePreviewStyle = if (preset.timeEnableGradient) {
                                    TextStyle(
                                        fontFamily = fontFamily,
                                        fontSize = 18.sp,
                                        brush = Brush.linearGradient(listOf(textCol, gradEndCol)),
                                        shadow = timeShadow
                                    )
                                } else {
                                    TextStyle(
                                        fontFamily = fontFamily,
                                        fontSize = 18.sp,
                                        color = textCol,
                                        shadow = timeShadow
                                    )
                                }
                                Text(
                                    text = "12:34",
                                    style = timePreviewStyle
                                )
                                Text(
                                    text = "24 WED",
                                    style = TextStyle(
                                        fontSize = 7.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                        shadow = Shadow(
                                            color = dateGlowCol,
                                            offset = Offset.Zero,
                                            blurRadius = 8f
                                        )
                                    )
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                if (preset.isBuiltIn) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        painter = painterResource(R.drawable.ic_auto_awesome),
                                        contentDescription = null,
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { onApplyPreset(preset) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(stringResource(R.string.apply_preset), fontSize = 12.sp)
                            }
                            if (!preset.isBuiltIn) {
                                IconButton(onClick = { onDeletePreset(preset) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete_preset),
                                        tint = Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
