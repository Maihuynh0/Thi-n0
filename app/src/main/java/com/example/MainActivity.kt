package com.example

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MacroScriptWithSteps
import com.example.service.MacroEngineBridge
import com.example.service.PlaybackStatus
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.ScriptsDashboardScreen
import com.example.ui.screens.VideoAnnotatorScreen
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RokMacroTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MacroViewModel

private enum class MainTab(val label: String, val icon: ImageVector, val testTag: String) {
  SCRIPTS("Kịch bản", Icons.Default.PlaylistPlay, "tab_scripts"),
  CALIBRATION("Căn chỉnh", Icons.Default.CenterFocusStrong, "tab_calibration"),
  GUIDE("Hướng dẫn", Icons.Default.HelpOutline, "tab_guide"),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RokMacroTheme {
        RokMacroApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RokMacroApp(macroViewModel: MacroViewModel = viewModel()) {
  val context = LocalContext.current
  val scripts by macroViewModel.scripts.collectAsStateWithLifecycle()
  val engineState by macroViewModel.engineState.collectAsStateWithLifecycle()
  val editorState by macroViewModel.editorState.collectAsStateWithLifecycle()
  val calibrationScriptId by macroViewModel.calibrationScriptId.collectAsStateWithLifecycle()
  val toastMessage by macroViewModel.toastMessage.collectAsStateWithLifecycle()

  var currentTab by rememberSaveable { mutableStateOf(MainTab.SCRIPTS) }
  var pendingExportScript by remember { mutableStateOf<MacroScriptWithSteps?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(toastMessage) {
    val msg = toastMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    macroViewModel.consumeToast()
  }

  // Android Photo Picker (Zero-permission video selection)
  val newVideoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        macroViewModel.openBlankOrVideoEditor(uri)
      }
    }

  val attachVideoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        macroViewModel.attachVideoToEditor(uri)
      }
    }

  val importJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val text =
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
          }.getOrNull()
        if (!text.isNullOrBlank()) {
          macroViewModel.importScriptFromJson(text)
        } else {
          macroViewModel.showToast("Không đọc được tệp JSON đã chọn.")
        }
      }
    }

  val exportJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      val target = pendingExportScript
      if (uri != null && target != null) {
        val json = macroViewModel.exportScriptToJson(target)
        val ok =
          runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            true
          }.getOrDefault(false)
        macroViewModel.showToast(
          if (ok) "Đã xuất kịch bản ra JSON" else "Không thể ghi tệp JSON"
        )
      }
      pendingExportScript = null
    }

  val openAccessibilitySettings = {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }

  if (editorState.isOpen) {
    VideoAnnotatorScreen(
      editorState = editorState,
      onBack = { macroViewModel.closeEditor() },
      onSave = { macroViewModel.saveEditor() },
      onPickVideo = {
        attachVideoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
      },
      onSeekVideo = { macroViewModel.seekVideoTo(it) },
      onStepVideo = { macroViewModel.stepVideoBy(it) },
      onToolChange = { macroViewModel.setActiveTool(it) },
      onAddTap = { x, y -> macroViewModel.addTapStep(x, y) },
      onAddSwipe = { x1, y1, x2, y2 -> macroViewModel.addSwipeStep(x1, y1, x2, y2) },
      onSelectStep = { macroViewModel.selectStepInEditor(it) },
      onUpdateStep = { idx, step -> macroViewModel.updateStepInEditor(idx, step) },
      onDeleteStep = { macroViewModel.deleteStepInEditor(it) },
      onMoveStep = { idx, delta -> macroViewModel.moveStepInEditor(idx, delta) },
      onScriptNameChange = { name -> macroViewModel.updateEditorScript { it.copy(name = name) } },
      onRepeatCountChange = { count ->
        macroViewModel.updateEditorScript { it.copy(repeatCount = count) }
      },
    )
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = ObsidianBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "RoK Macro",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface),
        )
      },
      floatingActionButton = {
        if (currentTab == MainTab.SCRIPTS) {
          FloatingActionButton(
            onClick = {
              newVideoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
              )
            },
            containerColor = EmeraldAccent,
            contentColor = ObsidianBg,
            modifier = Modifier.testTag("fab_new_video_macro"),
          ) {
            Icon(
              imageVector = Icons.Default.VideoLibrary,
              contentDescription = "Tạo kịch bản từ video",
            )
          }
        }
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(containerColor = ObsidianSurface) {
            MainTab.entries.forEach { tab ->
              NavigationBarItem(
                selected = currentTab == tab,
                onClick = { currentTab = tab },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldAccent,
                    selectedTextColor = EmeraldAccent,
                    indicatorColor = EmeraldDim,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          NavigationRail(containerColor = ObsidianSurface) {
            MainTab.entries.forEach { tab ->
              NavigationRailItem(
                selected = currentTab == tab,
                onClick = { currentTab = tab },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = EmeraldAccent,
                    selectedTextColor = EmeraldAccent,
                    indicatorColor = EmeraldDim,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (currentTab) {
            MainTab.SCRIPTS -> {
              ScriptsDashboardScreen(
                scripts = scripts,
                engineState = engineState,
                onOpenAccessibilitySettings = openAccessibilitySettings,
                onToggleOverlay = { MacroEngineBridge.requestToggleOverlay() },
                onPickScoutCampOnGame = { accountName, scoutCount, useSeparateRows ->
                  if (!engineState.isServiceConnected) {
                    macroViewModel.showToast(
                      "Hãy bật Dịch vụ Trợ năng cho RoK Macro trước khi chọn trên game."
                    )
                    openAccessibilitySettings()
                  } else {
                    MacroEngineBridge.requestStartScoutCampPicker(
                      targetScriptId = null,
                      accountName = accountName,
                      scoutCount = scoutCount,
                      useSeparateRowsPerScout = useSeparateRows,
                    )
                    macroViewModel.showToast(
                      "Đã mở vòng ngắm ($scoutCount trinh sát). Hãy chuyển sang Rise of Kingdoms để chạm chọn Trại và Lưu!"
                    )
                  }
                },
                onSaveInAppScoutCamp = { accountName, campX, campY, width, height, scoutCount, useSeparateRows ->
                  macroViewModel.saveQuickScoutCampPosition(
                    accountName = accountName,
                    campX = campX,
                    campY = campY,
                    sourceWidth = width,
                    sourceHeight = height,
                    scoutCount = scoutCount,
                    useSeparateRowsPerScout = useSeparateRows,
                  )
                },
                onPickVideoForNewScript = {
                  newVideoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                  )
                },
                onCreateBlankScript = { macroViewModel.openBlankOrVideoEditor(null) },
                onImportJson = {
                  importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                },
                onRestoreScoutPreset = { macroViewModel.restoreScoutPreset() },
                onRunOrStopScript = { item ->
                  if (!engineState.isServiceConnected) {
                    macroViewModel.showToast(
                      "Hãy bật Dịch vụ Trợ năng cho RoK Macro trước khi chạy."
                    )
                    openAccessibilitySettings()
                  } else {
                    val isRunningThis =
                      engineState.activeScript?.script?.id == item.script.id &&
                        engineState.playbackStatus == PlaybackStatus.RUNNING
                    if (isRunningThis) {
                      MacroEngineBridge.requestStop()
                    } else {
                      macroViewModel.selectActiveScript(item)
                      MacroEngineBridge.requestShowOverlay()
                      MacroEngineBridge.requestStartOrResume()
                    }
                  }
                },
                onEditScript = { item -> macroViewModel.openExistingScriptEditor(item) },
                onCalibrateScript = { item ->
                  macroViewModel.selectCalibrationScript(item.script.id)
                  currentTab = MainTab.CALIBRATION
                },
                onExportScript = { item ->
                  pendingExportScript = item
                  val safeName =
                    item.script.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "rok_macro" }
                  exportJsonLauncher.launch("$safeName.json")
                },
                onDeleteScript = { item -> macroViewModel.deleteScript(item.script.id) },
              )
            }

            MainTab.CALIBRATION -> {
              CalibrationScreen(
                scripts = scripts,
                selectedScriptId = calibrationScriptId,
                engineState = engineState,
                onSelectScript = { macroViewModel.selectCalibrationScript(it) },
                onUpdateCalibration = { id, mapMode, orient, ox, oy, sx, sy, repeat, interval ->
                  macroViewModel.updateCalibration(
                    id,
                    mapMode,
                    orient,
                    ox,
                    oy,
                    sx,
                    sy,
                    repeat,
                    interval,
                  )
                },
                onToggleLiveScreenPreview = { MacroEngineBridge.requestToggleCalibrationPreview() },
                onOpenAccessibilitySettings = openAccessibilitySettings,
              )
            }

            MainTab.GUIDE -> {
              GuideScreen(
                isServiceConnected = engineState.isServiceConnected,
                onOpenAccessibilitySettings = openAccessibilitySettings,
              )
            }
          }
        }
      }
    }
  }
}
