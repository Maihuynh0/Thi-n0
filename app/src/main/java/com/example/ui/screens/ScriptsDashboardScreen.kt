package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CoordinateMapper
import com.example.model.MacroScriptWithSteps
import com.example.service.MacroEngineState
import com.example.service.PlaybackStatus
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberMarker
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CoralDim
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptsDashboardScreen(
  scripts: List<MacroScriptWithSteps>,
  engineState: MacroEngineState,
  onOpenAccessibilitySettings: () -> Unit,
  onToggleOverlay: () -> Unit,
  onPickScoutCampOnGame: (accountName: String, scoutCount: Int, useSeparateRows: Boolean) -> Unit,
  onSaveInAppScoutCamp: (
    accountName: String,
    campX: Float,
    campY: Float,
    width: Int,
    height: Int,
    scoutCount: Int,
    useSeparateRows: Boolean,
  ) -> Unit,
  onPickVideoForNewScript: () -> Unit,
  onCreateBlankScript: () -> Unit,
  onImportJson: () -> Unit,
  onRestoreScoutPreset: () -> Unit,
  onRunOrStopScript: (MacroScriptWithSteps) -> Unit,
  onEditScript: (MacroScriptWithSteps) -> Unit,
  onCalibrateScript: (MacroScriptWithSteps) -> Unit,
  onExportScript: (MacroScriptWithSteps) -> Unit,
  onDeleteScript: (MacroScriptWithSteps) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val screenBounds = CoordinateMapper.getRealScreenBounds(context)
  var showInAppScoutPicker by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        ServiceStatusBannerCard(
          engineState = engineState,
          screenWidthPx = screenBounds.widthPx,
          screenHeightPx = screenBounds.heightPx,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
          onToggleOverlay = onToggleOverlay,
        )
      }

      item {
        QuickScoutCampSetupCard(
          isServiceConnected = engineState.isServiceConnected,
          onPickOnGame = { accountName, scoutCount, separateRows ->
            onPickScoutCampOnGame(accountName, scoutCount, separateRows)
          },
          onPickInApp = { showInAppScoutPicker = true },
        )
      }

      item {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onPickVideoForNewScript,
            modifier = Modifier.testTag("create_from_video_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = EmeraldAccent,
                contentColor = ObsidianBg,
              ),
          ) {
            Icon(
              imageVector = Icons.Default.VideoLibrary,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tạo từ video")
          }

          OutlinedButton(
            onClick = onCreateBlankScript,
            modifier = Modifier.testTag("create_manual_button"),
            border = BorderStroke(1.dp, ObsidianOutline),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tạo trống")
          }

          OutlinedButton(
            onClick = onImportJson,
            modifier = Modifier.testTag("import_json_button"),
            border = BorderStroke(1.dp, ObsidianOutline),
          ) {
            Icon(
              imageVector = Icons.Default.UploadFile,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Nhập JSON")
          }

          OutlinedButton(
            onClick = onRestoreScoutPreset,
            modifier = Modifier.testTag("restore_scout_preset_button"),
            border = BorderStroke(1.dp, ObsidianOutline),
          ) {
            Icon(
              imageVector = Icons.Default.Restore,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Mẫu Dò sương")
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Kịch bản thao tác (${scripts.size})",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          if (engineState.playbackStatus == PlaybackStatus.RUNNING) {
            Surface(
              color = EmeraldDim,
              shape = RoundedCornerShape(20.dp),
              border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
            ) {
              Text(
                text = "Đang chạy bước ${engineState.currentStepIndex + 1}",
                style = MonoSmallStyle,
                color = EmeraldAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      if (scripts.isEmpty()) {
        item {
          EmptyScriptsCard(
            onPickVideo = onPickVideoForNewScript,
            onRestorePreset = onRestoreScoutPreset,
          )
        }
      } else {
        items(scripts, key = { it.script.id }) { item ->
          val isSelected = engineState.activeScript?.script?.id == item.script.id
          val isRunningThis =
            isSelected && engineState.playbackStatus == PlaybackStatus.RUNNING

          MacroScriptCard(
            item = item,
            isActive = isSelected,
            isRunning = isRunningThis,
            onRunOrStop = { onRunOrStopScript(item) },
            onEdit = { onEditScript(item) },
            onCalibrate = { onCalibrateScript(item) },
            onExport = { onExportScript(item) },
            onDelete = { onDeleteScript(item) },
          )
        }
      }
    }
  }

  if (showInAppScoutPicker) {
    val landscapeW = max(screenBounds.widthPx, screenBounds.heightPx)
    val landscapeH = min(screenBounds.widthPx, screenBounds.heightPx)
    QuickScoutCampPickerDialog(
      landscapeWidth = landscapeW,
      landscapeHeight = landscapeH,
      onDismiss = { showInAppScoutPicker = false },
      onConfirm = { name, cx, cy, count, separateRows ->
        showInAppScoutPicker = false
        onSaveInAppScoutCamp(name, cx, cy, landscapeW, landscapeH, count, separateRows)
      },
    )
  }
}

@Composable
private fun QuickScoutCampSetupCard(
  isServiceConnected: Boolean,
  onPickOnGame: (accountName: String, scoutCount: Int, useSeparateRows: Boolean) -> Unit,
  onPickInApp: () -> Unit,
) {
  var accountLabel by remember { mutableStateOf("Dò sương - Tài khoản của tôi") }
  var scoutCount by remember { mutableStateOf(2) }
  var useSeparateRows by remember { mutableStateOf(true) }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f)),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.MyLocation,
          contentDescription = null,
          tint = EmeraldAccent,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "Chọn nhanh Trại trinh sát & Số lượng trinh sát",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
      }

      Text(
        text =
          "Chọn số lượng trinh sát (1–3) và chạm đúng vị trí Trại trinh sát của tài khoản rồi lưu — toàn bộ thao tác sẽ tự động hóa mà không cần thiết lập thêm.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      OutlinedTextField(
        value = accountLabel,
        onValueChange = { accountLabel = it },
        label = { Text("Tên tài khoản / kịch bản") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("scout_account_name_input"),
      )

      Text(
        text = "Số lượng trinh sát chạy tự động",
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(1, 2, 3).forEach { count ->
          FilterChip(
            selected = scoutCount == count,
            onClick = { scoutCount = count },
            label = { Text("$count Trinh sát") },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = EmeraldDim,
                selectedLabelColor = EmeraldAccent,
              ),
            modifier = Modifier.weight(1f).testTag("scout_count_chip_$count"),
          )
        }
      }

      if (scoutCount > 1) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Bấm lần lượt dòng #1 → #$scoutCount",
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
            Text(
              text =
                if (useSeparateRows) "Phù hợp khi mỗi trinh sát nằm cố định một hàng (A/B/C)"
                else "Luôn bấm hàng đầu tiên khi trinh sát rảnh tự đẩy lên trên",
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary,
            )
          }
          Switch(
            checked = useSeparateRows,
            onCheckedChange = { useSeparateRows = it },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = EmeraldAccent,
              ),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { onPickOnGame(accountLabel, scoutCount, useSeparateRows) },
          modifier = Modifier.weight(1f).testTag("pick_scout_camp_on_game_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = EmeraldAccent,
              contentColor = ObsidianBg,
            ),
        ) {
          Icon(
            imageVector = Icons.Default.MyLocation,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isServiceConnected) "Chọn trên Game" else "Bật để chọn trên Game")
        }

        OutlinedButton(
          onClick = onPickInApp,
          modifier = Modifier.weight(1f).testTag("pick_scout_camp_in_app_button"),
          border = BorderStroke(1.dp, AmberMarker.copy(alpha = 0.6f)),
        ) {
          Text("Chọn trên khung", color = AmberMarker)
        }
      }
    }
  }
}

@Composable
private fun QuickScoutCampPickerDialog(
  landscapeWidth: Int,
  landscapeHeight: Int,
  onDismiss: () -> Unit,
  onConfirm: (
    accountName: String,
    campX: Float,
    campY: Float,
    scoutCount: Int,
    useSeparateRows: Boolean,
  ) -> Unit,
) {
  var accountName by remember { mutableStateOf("Dò sương - Tài khoản mới") }
  var scoutCount by remember { mutableStateOf(2) }
  var useSeparateRows by remember { mutableStateOf(true) }
  var campX by remember { mutableFloatStateOf(0.615f) }
  var campY by remember { mutableFloatStateOf(0.445f) }
  val textMeasurer = rememberTextMeasurer()
  val aspect = (landscapeWidth.toFloat() / landscapeHeight.toFloat()).coerceIn(1.2f, 2.4f)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = "Chạm vị trí Trại trinh sát",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = accountName,
          onValueChange = { accountName = it },
          label = { Text("Tên kịch bản cho tài khoản") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(1, 2, 3).forEach { count ->
            FilterChip(
              selected = scoutCount == count,
              onClick = { scoutCount = count },
              label = { Text("$count TS") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = EmeraldDim,
                  selectedLabelColor = EmeraldAccent,
                ),
              modifier = Modifier.weight(1f),
            )
          }
        }

        Text(
          text = "Chạm lên vùng màn hình ngang tương ứng vị trí Trại trinh sát trong thành phố của bạn:",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(aspect)
              .clip(RoundedCornerShape(12.dp))
              .background(ObsidianBg)
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  campX = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                  campY = (offset.y / size.height.toFloat()).coerceIn(0.08f, 0.85f)
                }
              }
              .testTag("in_app_scout_camp_canvas")
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            for (c in 1..5) {
              val x = size.width * c / 6f
              drawLine(ObsidianOutline.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, size.height))
            }
            for (r in 1..3) {
              val y = size.height * r / 4f
              drawLine(ObsidianOutline.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y))
            }

            val cx = campX * size.width
            val cy = campY * size.height
            val spyY = ((campY + 0.220f).coerceAtMost(0.89f)) * size.height

            drawLine(
              color = AmberMarker.copy(alpha = 0.85f),
              start = Offset(cx, cy + 20f),
              end = Offset(cx, spyY - 14f),
              strokeWidth = 3f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
            )
            drawCircle(
              color = AmberMarker.copy(alpha = 0.28f),
              radius = 14f,
              center = Offset(cx, spyY),
            )
            drawCircle(
              color = AmberMarker,
              radius = 14f,
              center = Offset(cx, spyY),
              style = Stroke(width = 2.5f),
            )

            drawCircle(
              color = EmeraldAccent.copy(alpha = 0.3f),
              radius = 22f,
              center = Offset(cx, cy),
            )
            drawCircle(
              color = EmeraldAccent,
              radius = 22f,
              center = Offset(cx, cy),
              style = Stroke(width = 3.5f),
            )

            val label =
              textMeasurer.measure(
                text = "Trại",
                style =
                  TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold),
              )
            drawText(
              label,
              topLeft = Offset(cx - label.size.width / 2f, cy - label.size.height / 2f),
            )
          }
        }

        Text(
          text =
            String.format(
              "Trại: (%.1f%%, %.1f%%) -> Tự động %d trinh sát (%d bước)",
              campX * 100f,
              campY * 100f,
              scoutCount,
              scoutCount * 7,
            ),
          style = MonoSmallStyle,
          color = EmeraldAccent,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(accountName, campX, campY, scoutCount, useSeparateRows) },
        modifier = Modifier.testTag("confirm_in_app_scout_camp_button"),
        colors =
          ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = ObsidianBg),
      ) {
        Text("Lưu & Tự động hóa")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Hủy", color = TextSecondary) }
    },
  )
}

@Composable
private fun ServiceStatusBannerCard(
  engineState: MacroEngineState,
  screenWidthPx: Int,
  screenHeightPx: Int,
  onOpenAccessibilitySettings: () -> Unit,
  onToggleOverlay: () -> Unit,
) {
  val connected = engineState.isServiceConnected
  val gradientColors =
    if (connected) {
      listOf(EmeraldDim.copy(alpha = 0.65f), ObsidianSurface)
    } else {
      listOf(AmberDim.copy(alpha = 0.65f), ObsidianSurface)
    }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    border =
      BorderStroke(
        width = 1.dp,
        color = if (connected) EmeraldAccent.copy(alpha = 0.45f) else AmberMarker.copy(alpha = 0.45f),
      ),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(gradientColors))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(12.dp)
                .clip(CircleShape)
                .background(if (connected) EmeraldAccent else AmberMarker)
          )
          Column {
            Text(
              text = if (connected) "Dịch vụ Trợ năng: Đã bật" else "Dịch vụ Trợ năng: Chưa bật",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = "Màn hình hiện tại: ${screenWidthPx}×${screenHeightPx} px",
              style = MonoSmallStyle,
              color = TextSecondary,
            )
          }
        }
      }

      Text(
        text =
          if (connected) {
            "Sẵn sàng phát lại thao tác chạm/vuốt vào Rise of Kingdoms qua nút điều khiển nổi."
          } else {
            "Cần bật RoK Macro trong Cài đặt Trợ năng để ứng dụng có thể chạm thay bạn và hiện nút nổi."
          },
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!connected) {
          Button(
            onClick = onOpenAccessibilitySettings,
            modifier = Modifier.weight(1f).testTag("open_accessibility_settings_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = AmberMarker,
                contentColor = ObsidianBg,
              ),
          ) {
            Icon(
              imageVector = Icons.Default.AccessibilityNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Mở cài đặt Trợ năng")
          }
        } else {
          Button(
            onClick = onToggleOverlay,
            modifier = Modifier.weight(1f).testTag("toggle_overlay_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor =
                  if (engineState.isOverlayVisible) ObsidianSurfaceElevated else EmeraldAccent,
                contentColor =
                  if (engineState.isOverlayVisible) TextPrimary else ObsidianBg,
              ),
          ) {
            Icon(
              imageVector = Icons.Default.Layers,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (engineState.isOverlayVisible) "Ẩn nút nổi" else "Hiện nút nổi trên game")
          }
        }
      }
    }
  }
}

@Composable
private fun MacroScriptCard(
  item: MacroScriptWithSteps,
  isActive: Boolean,
  isRunning: Boolean,
  onRunOrStop: () -> Unit,
  onEdit: () -> Unit,
  onCalibrate: () -> Unit,
  onExport: () -> Unit,
  onDelete: () -> Unit,
) {
  val s = item.script
  val durationSec = item.totalEstimatedDurationMs / 1000.0
  val loopLabel = if (s.repeatCount == 0) "Lặp vô hạn" else "Lặp ${s.repeatCount} lần"

  Card(
    modifier = Modifier.fillMaxWidth().testTag("macro_script_card_${s.id}"),
    shape = RoundedCornerShape(18.dp),
    border =
      BorderStroke(
        width = if (isActive) 1.5.dp else 1.dp,
        color = if (isActive) EmeraldAccent.copy(alpha = 0.65f) else ObsidianOutline,
      ),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (s.isPreset) {
              Surface(
                color = AmberDim,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AmberMarker.copy(alpha = 0.5f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    tint = AmberMarker,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = "Mẫu RoK",
                    style = MonoSmallStyle,
                    color = AmberMarker,
                  )
                }
              }
            }
            Text(
              text = s.orientationMode.labelVi,
              style = MonoSmallStyle,
              color = TextSecondary,
            )
          }

          Text(
            text = s.name,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onExport,
            modifier = Modifier.testTag("export_script_${s.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.Download,
              contentDescription = "Xuất JSON",
              tint = TextSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_script_${s.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Xóa kịch bản",
              tint = CoralDanger,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      if (s.description.isNotBlank()) {
        Text(
          text = s.description,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StatChip(text = "${item.steps.size} bước")
        StatChip(text = String.format("~%.1fs", durationSec))
        StatChip(text = loopLabel)
        StatChip(text = "${s.sourceWidth}×${s.sourceHeight}")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onRunOrStop,
          modifier = Modifier.weight(1f).testTag("run_script_${s.id}"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = if (isRunning) CoralDim else EmeraldAccent,
              contentColor = if (isRunning) CoralDanger else ObsidianBg,
            ),
        ) {
          Icon(
            imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isRunning) "Dừng" else "Chạy",
            fontWeight = FontWeight.Bold,
          )
        }

        OutlinedButton(
          onClick = onEdit,
          modifier = Modifier.weight(1f).testTag("edit_script_${s.id}"),
          border = BorderStroke(1.dp, ObsidianOutline),
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Chấm điểm")
        }

        OutlinedButton(
          onClick = onCalibrate,
          modifier = Modifier.testTag("calibrate_script_${s.id}"),
          border = BorderStroke(1.dp, ObsidianOutline),
          contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = "Căn chỉnh tỉ lệ",
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun StatChip(text: String) {
  Surface(
    color = ObsidianSurfaceElevated,
    shape = RoundedCornerShape(8.dp),
  ) {
    Text(
      text = text,
      style = MonoSmallStyle,
      color = TextSecondary,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun EmptyScriptsCard(onPickVideo: () -> Unit, onRestorePreset: () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, ObsidianOutline),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.VideoLibrary,
        contentDescription = null,
        tint = EmeraldAccent,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = "Chưa có kịch bản nào",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      Text(
        text =
          "Chọn một video quay màn hình Rise of Kingdoms để chấm vị trí chạm, hoặc khôi phục mẫu Dò sương có sẵn.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onPickVideo,
          colors =
            ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = ObsidianBg),
        ) {
          Text("Chọn video")
        }
        OutlinedButton(onClick = onRestorePreset) {
          Text("Mẫu Dò sương")
        }
      }
    }
  }
}
