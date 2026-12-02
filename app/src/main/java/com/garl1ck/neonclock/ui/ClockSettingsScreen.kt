package com.garl1ck.neonclock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garl1ck.neonclock.R
import com.garl1ck.neonclock.data.BackgroundRepository
import com.garl1ck.neonclock.data.ClockConfigRepository
import com.garl1ck.neonclock.data.PresetRepository
import com.garl1ck.neonclock.model.ClockConfig
import com.garl1ck.neonclock.render.ClockTimeFormatter
import com.garl1ck.neonclock.ui.components.ImageCropDialog
import com.garl1ck.neonclock.ui.components.NeonClockPreviewCanvas
import com.garl1ck.neonclock.ui.tabs.BackgroundTab
import com.garl1ck.neonclock.ui.tabs.DateTab
import com.garl1ck.neonclock.ui.tabs.DesktopTab
import com.garl1ck.neonclock.ui.tabs.EffectsTab
import com.garl1ck.neonclock.ui.tabs.PresetsTab
import com.garl1ck.neonclock.ui.tabs.TimeTab
import com.garl1ck.neonclock.ui.tabs.WidgetsTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private fun createLocalizedContext(baseContext: Context, langCode: String): Context {
    if (langCode == "system") return baseContext
    val locale = Locale.forLanguageTag(langCode)
    val config = Configuration(baseContext.resources.configuration)
    config.setLocale(locale)
    return baseContext.createConfigurationContext(config)
}

@Composable
fun ClockSettingsScreen(
    prefs: SharedPreferences,
    onSetWallpaper: () -> Unit
) {
    val baseContext = LocalContext.current
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(ClockConfigRepository.load(prefs)) }
    val effectiveLang = remember(config.appLanguage) {
        ClockTimeFormatter.resolveLanguage(config.appLanguage)
    }
    val localizedContext = remember(baseContext, config.appLanguage) {
        createLocalizedContext(baseContext, config.appLanguage)
    }
    val layoutDirection = if (effectiveLang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides layoutDirection
    ) {
        ClockSettingsContent(
            baseContext = baseContext,
            localizedContext = localizedContext,
            prefs = prefs,
            config = config,
            effectiveLang = effectiveLang,
            onLiveUpdate = { config = it },
            onCommitUpdate = { updated ->
                config = updated
                ClockConfigRepository.save(prefs, updated)
            },
            onSave = { ClockConfigRepository.save(prefs, config) },
            onSetWallpaper = onSetWallpaper,
            onRunIo = { block -> scope.launch { block() } }
        )
    }
}

@Composable
private fun ClockSettingsContent(
    baseContext: Context,
    localizedContext: Context,
    prefs: SharedPreferences,
    config: ClockConfig,
    effectiveLang: String,
    onLiveUpdate: (ClockConfig) -> Unit,
    onCommitUpdate: (ClockConfig) -> Unit,
    onSave: () -> Unit,
    onSetWallpaper: () -> Unit,
    onRunIo: (suspend () -> Unit) -> Unit
) {
    var isDraggingText by remember { mutableStateOf(false) }
    var isTouchingAnySlider by remember { mutableStateOf(false) }
    var isManualPreviewActive by remember { mutableStateOf(false) }

    var presetsList by remember { mutableStateOf(PresetRepository.loadPresets(prefs)) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    var customColors by remember { mutableStateOf(ClockConfigRepository.loadCustomColors(prefs)) }

    var bgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val bgImageBitmap = remember(bgBitmap) { bgBitmap?.asImageBitmap() }
    var hasCustomBg by remember { mutableStateOf(BackgroundRepository.hasCustomBackground(baseContext)) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            BackgroundRepository.loadCurrentBackground(baseContext)
        }
        bgBitmap = loaded
    }

    var screenshotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val screenshotImageBitmap = remember(screenshotBitmap) { screenshotBitmap?.asImageBitmap() }
    var showScreenshotOverlay by remember { mutableStateOf(true) }
    var imageToCrop by remember { mutableStateOf<Bitmap?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            onRunIo {
                val decoded = withContext(Dispatchers.IO) {
                    BackgroundRepository.decodeUriForDisplay(baseContext, it)
                }
                if (decoded != null) {
                    imageToCrop = decoded
                }
            }
        }
    }

    val screenshotLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            onRunIo {
                val decoded = withContext(Dispatchers.IO) {
                    BackgroundRepository.decodeUriForDisplay(baseContext, it)
                }
                if (decoded != null) {
                    val prev = screenshotBitmap
                    screenshotBitmap = decoded
                    showScreenshotOverlay = true
                    if (prev != null && !prev.isRecycled) prev.recycle()
                }
            }
        }
    }

    val exportJsonString: () -> String = {
        val userPresets = presetsList.filter { !it.isBuiltIn }
        PresetRepository.serializePresetsToJson(userPresets.ifEmpty { presetsList })
    }

    val importJsonString: (String) -> Unit = { rawJson ->
        try {
            val imported = PresetRepository.parsePresetsJson(rawJson, skipBuiltIn = false)
            if (imported.isEmpty()) {
                Toast.makeText(
                    localizedContext,
                    localizedContext.getString(R.string.presets_import_error),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val updated = presetsList + imported
                presetsList = updated
                PresetRepository.saveUserPresets(prefs, updated)
                Toast.makeText(
                    localizedContext,
                    localizedContext.getString(R.string.presets_imported, imported.size),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Exception) {
            Toast.makeText(
                localizedContext,
                localizedContext.getString(R.string.presets_import_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            val json = exportJsonString()
            onRunIo {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        baseContext.contentResolver.openOutputStream(it)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) {
                    Toast.makeText(
                        localizedContext,
                        localizedContext.getString(R.string.presets_saved_file),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            onRunIo {
                val content = withContext(Dispatchers.IO) {
                    try {
                        baseContext.contentResolver.openInputStream(it)?.bufferedReader(Charsets.UTF_8)?.use { r ->
                            r.readText()
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (content != null) {
                    importJsonString(content)
                } else {
                    Toast.makeText(
                        localizedContext,
                        localizedContext.getString(R.string.presets_import_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    if (showSavePresetDialog) {
        val defaultName = stringResource(R.string.preset_default_name, presetsList.size + 1)
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text(stringResource(R.string.save_preset)) },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text(stringResource(R.string.preset_name_prompt)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = newPresetName.ifBlank { defaultName }
                        val newPreset = config.toPreset(
                            id = "user_${System.currentTimeMillis()}",
                            name = name
                        )
                        val updated = presetsList + newPreset
                        presetsList = updated
                        PresetRepository.saveUserPresets(prefs, updated)
                        newPresetName = ""
                        showSavePresetDialog = false
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    imageToCrop?.let { srcBitmap ->
        ImageCropDialog(
            sourceBitmap = srcBitmap,
            onDismiss = {
                if (!srcBitmap.isRecycled) srcBitmap.recycle()
                imageToCrop = null
            },
            onConfirm = { croppedBitmap ->
                onRunIo {
                    withContext(Dispatchers.IO) {
                        BackgroundRepository.saveCustomBackground(baseContext, prefs, croppedBitmap)
                    }
                    val oldBg = bgBitmap
                    bgBitmap = croppedBitmap
                    hasCustomBg = true
                    if (oldBg != null && oldBg !== croppedBitmap && !oldBg.isRecycled) {
                        oldBg.recycle()
                    }
                    if (!srcBitmap.isRecycled) srcBitmap.recycle()
                    imageToCrop = null
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (screenshotImageBitmap != null && showScreenshotOverlay) {
            Image(
                bitmap = screenshotImageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (bgImageBitmap != null) {
            Image(
                bitmap = bgImageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        NeonClockPreviewCanvas(
            config = config,
            effectiveLang = effectiveLang,
            isManualPreviewActive = isManualPreviewActive,
            onToggleManualPreview = { isManualPreviewActive = !isManualPreviewActive },
            onShowSettings = { isManualPreviewActive = false },
            onDragStateChange = { dragging ->
                isDraggingText = dragging
                if (dragging) isManualPreviewActive = true
            },
            onConfigLiveChange = onLiveUpdate,
            onConfigCommit = onCommitUpdate
        )

        AnimatedVisibility(
            visible = isManualPreviewActive && !isDraggingText,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .clickable { isManualPreviewActive = false }
                    .pointerInput(Unit) {
                        var totalDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f }
                        ) { change, dragAmount ->
                            totalDy += dragAmount
                            if (totalDy < -24f) {
                                change.consume()
                                isManualPreviewActive = false
                            }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_visibility),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.show_settings_hint),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        val sheetAlpha by animateFloatAsState(
            targetValue = if (isTouchingAnySlider) 0.15f else 1f,
            label = "sheetAlpha"
        )
        val configuration = LocalConfiguration.current
        val screenHeightPx = with(LocalDensity.current) { configuration.screenHeightDp.dp.toPx() }
        val latestConfig by rememberUpdatedState(config)
        val latestOnLiveUpdate by rememberUpdatedState(onLiveUpdate)
        val latestOnCommitUpdate by rememberUpdatedState(onCommitUpdate)

        AnimatedVisibility(
            visible = !isManualPreviewActive && !isDraggingText,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(300, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(300, easing = FastOutSlowInEasing)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = sheetAlpha },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(config.sheetHeightFraction)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(Color(0xFF1C1C1E).copy(alpha = 0.96f))
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .pointerInput(screenHeightPx) {
                                    var startFraction = 0.45f
                                    var rawFraction = 0.45f
                                    var currentFraction = 0.45f
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            startFraction = latestConfig.sheetHeightFraction
                                            rawFraction = startFraction
                                            currentFraction = startFraction
                                        },
                                        onDragEnd = {
                                            if (rawFraction < 0.15f) {
                                                latestOnCommitUpdate(
                                                    latestConfig.copy(
                                                        sheetHeightFraction = startFraction.coerceIn(0.25f, 0.85f)
                                                    )
                                                )
                                                isManualPreviewActive = true
                                            } else {
                                                latestOnCommitUpdate(
                                                    latestConfig.copy(sheetHeightFraction = currentFraction)
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            latestOnCommitUpdate(
                                                latestConfig.copy(sheetHeightFraction = currentFraction)
                                            )
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val fractionChange = -(dragAmount / screenHeightPx.coerceAtLeast(1f))
                                        rawFraction = (rawFraction + fractionChange).coerceIn(0.05f, 0.85f)
                                        currentFraction = rawFraction.coerceIn(0.25f, 0.85f)
                                        latestOnLiveUpdate(
                                            latestConfig.copy(sheetHeightFraction = currentFraction)
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF5C5C5E))
                            )
                        }

                        var selectedTab by remember { mutableIntStateOf(0) }
                        val tabs = listOf(
                            stringResource(R.string.bg_title),
                            stringResource(R.string.time_title),
                            stringResource(R.string.date_title),
                            stringResource(R.string.extras_title),
                            stringResource(R.string.effects_title),
                            stringResource(R.string.presets_title),
                            stringResource(R.string.desktop_title)
                        )

                        ScrollableTabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            edgePadding = 16.dp,
                            divider = {}
                        ) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = {
                                        Text(
                                            text = title,
                                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                )
                            }
                        }

                        val addCustomColor: (String) -> Unit = { hex ->
                            if (customColors.size < 8 && !customColors.any { it.equals(hex, ignoreCase = true) }) {
                                val updated = customColors + hex
                                customColors = updated
                                ClockConfigRepository.saveCustomColors(prefs, updated)
                            }
                        }
                        val removeCustomColor: (String) -> Unit = { hex ->
                            val updated = customColors.filter { !it.equals(hex, ignoreCase = true) }
                            customColors = updated
                            ClockConfigRepository.saveCustomColors(prefs, updated)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            when (selectedTab) {
                                0 -> BackgroundTab(
                                    hasCustomBg = hasCustomBg,
                                    hasScreenshot = screenshotBitmap != null,
                                    showScreenshotOverlay = showScreenshotOverlay,
                                    onPickPhoto = { galleryLauncher.launch("image/*") },
                                    onResetBg = {
                                        onRunIo {
                                            val defaultBmp = withContext(Dispatchers.IO) {
                                                BackgroundRepository.resetCustomBackground(baseContext, prefs)
                                                BackgroundRepository.loadCurrentBackground(baseContext)
                                            }
                                            val old = bgBitmap
                                            bgBitmap = defaultBmp
                                            hasCustomBg = false
                                            if (old != null && old !== defaultBmp && !old.isRecycled) old.recycle()
                                        }
                                    },
                                    onPickScreenshot = { screenshotLauncher.launch("image/*") },
                                    onToggleScreenshotOverlay = { showScreenshotOverlay = it },
                                    onDeleteScreenshot = {
                                        val prev = screenshotBitmap
                                        screenshotBitmap = null
                                        if (prev != null && !prev.isRecycled) prev.recycle()
                                    }
                                )
                                1 -> TimeTab(
                                    config = config,
                                    customColors = customColors,
                                    onLiveUpdate = onLiveUpdate,
                                    onCommitUpdate = onCommitUpdate,
                                    onSave = onSave,
                                    onAddCustomColor = addCustomColor,
                                    onRemoveCustomColor = removeCustomColor,
                                    onTouching = { isTouchingAnySlider = it }
                                )
                                2 -> DateTab(
                                    config = config,
                                    customColors = customColors,
                                    onLiveUpdate = onLiveUpdate,
                                    onCommitUpdate = onCommitUpdate,
                                    onSave = onSave,
                                    onAddCustomColor = addCustomColor,
                                    onRemoveCustomColor = removeCustomColor,
                                    onTouching = { isTouchingAnySlider = it }
                                )
                                3 -> WidgetsTab(
                                    config = config,
                                    customColors = customColors,
                                    onLiveUpdate = onLiveUpdate,
                                    onCommitUpdate = onCommitUpdate,
                                    onSave = onSave,
                                    onAddCustomColor = addCustomColor,
                                    onRemoveCustomColor = removeCustomColor,
                                    onTouching = { isTouchingAnySlider = it }
                                )
                                4 -> EffectsTab(
                                    config = config,
                                    customColors = customColors,
                                    onLiveUpdate = onLiveUpdate,
                                    onCommitUpdate = onCommitUpdate,
                                    onSave = onSave,
                                    onAddCustomColor = addCustomColor,
                                    onRemoveCustomColor = removeCustomColor,
                                    onTouching = { isTouchingAnySlider = it }
                                )
                                5 -> PresetsTab(
                                    presetsList = presetsList,
                                    onApplyPreset = { preset ->
                                        onCommitUpdate(config.applyingPreset(preset))
                                    },
                                    onDeletePreset = { preset ->
                                        if (!preset.isBuiltIn) {
                                            val updated = presetsList.filter { it.id != preset.id }
                                            presetsList = updated
                                            PresetRepository.saveUserPresets(prefs, updated)
                                        }
                                    },
                                    onOpenSavePresetDialog = { showSavePresetDialog = true },
                                    onRandomizeStyle = {
                                        onCommitUpdate(PresetRepository.generateRandomConfig(config))
                                    },
                                    onExportPresets = {
                                        val json = exportJsonString()
                                        val clipboard = baseContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("NeonClock Presets", json))
                                        Toast.makeText(
                                            localizedContext,
                                            localizedContext.getString(R.string.presets_copied),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onSharePresets = {
                                        val json = exportJsonString()
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "NeonClock Presets")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        val chooser = Intent.createChooser(sendIntent, localizedContext.getString(R.string.share_presets))
                                        baseContext.startActivity(chooser)
                                    },
                                    onExportPresetsFile = {
                                        exportFileLauncher.launch("neonclock-presets.json")
                                    },
                                    onImportPresetsFile = {
                                        importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onImportPresets = importJsonString
                                )
                                6 -> DesktopTab(
                                    config = config,
                                    onCommitUpdate = onCommitUpdate,
                                    onResetAllSettings = {
                                        onCommitUpdate(ClockConfig(appLanguage = config.appLanguage))
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !isManualPreviewActive && !isDraggingText,
                            enter = fadeIn(tween(300)),
                            exit = fadeOut(tween(300)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .navigationBarsPadding()
                        ) {
                            Button(
                                onClick = onSetWallpaper,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_wallpaper),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.set_wallpaper),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
