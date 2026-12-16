package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CoordinateMapper
import com.example.domain.ScreenBounds
import com.example.model.AspectMappingMode
import com.example.model.MacroScriptWithSteps
import com.example.model.ScreenOrientationMode
import com.example.model.StepActionType
import com.example.service.MacroEngineState
import com.example.ui.theme.AmberMarker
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

@Composable
fun CalibrationScreen(
  scripts: List<MacroScriptWithSteps>,
  selectedScriptId: Long?,
  engineState: MacroEngineState,
  onSelectScript: (Long) -> Unit,
  onUpdateCalibration: (
    scriptId: Long,
    mappingMode: AspectMappingMode,
    orientationMode: ScreenOrientationMode,
    offsetX: Float,
    offsetY: Float,
    scaleX: Float,
    scaleY: Float,
    repeatCount: Int,
    loopIntervalMs: Long,
  ) -> Unit,
  onToggleLiveScreenPreview: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val currentBounds = CoordinateMapper.getRealScreenBounds(context)
  val selectedItem = scripts.find { it.script.id == selectedScriptId } ?: scripts.firstOrNull()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (scripts.isEmpty() || selectedItem == null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, ObsidianOutline),
          ) {
            Text(
              text = "Hãy tạo hoặc khôi phục một kịch bản ở tab Kịch bản trước khi căn chỉnh tỉ lệ.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
        return@LazyColumn
      }

      val s = selectedItem.script
      val targetBoundsForOrientation =
        when (s.orientationMode) {
          ScreenOrientationMode.LANDSCAPE ->
            ScreenBounds(
              max(currentBounds.widthPx, currentBounds.heightPx),
              min(currentBounds.widthPx, currentBounds.heightPx),
            )
          ScreenOrientationMode.PORTRAIT ->
            ScreenBounds(
              min(currentBounds.widthPx, currentBounds.heightPx),
              max(currentBounds.widthPx, currentBounds.heightPx),
            )
          ScreenOrientationMode.AUTO -> currentBounds
        }

      item {
        Text(
          text = "Chọn kịch bản cần căn chỉnh",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          scripts.forEach { item ->
            FilterChip(
              selected = item.script.id == s.id,
              onClick = { onSelectScript(item.script.id) },
              label = { Text(item.script.name) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = EmeraldDim,
                  selectedLabelColor = EmeraldAccent,
                ),
              modifier = Modifier.testTag("calibration_script_chip_${item.script.id}"),
            )
          }
        }
      }

      item {
        CalibrationSimulationPreviewCard(
          item = selectedItem,
          targetBounds = targetBoundsForOrientation,
          engineState = engineState,
          onToggleLivePreview = onToggleLiveScreenPreview,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        )
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ObsidianOutline),
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Chế độ quy đổi tỉ lệ màn hình",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text =
                "Video gốc: ${s.sourceWidth}×${s.sourceHeight} • Màn hình đích (${s.orientationMode.labelVi}): ${targetBoundsForOrientation.widthPx}×${targetBoundsForOrientation.heightPx}",
              style = MonoSmallStyle,
              color = EmeraldAccent,
            )

            AspectMappingMode.entries.forEach { mode ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      onUpdateCalibration(
                        s.id,
                        mode,
                        s.orientationMode,
                        s.offsetXFraction,
                        s.offsetYFraction,
                        s.scaleX,
                        s.scaleY,
                        s.repeatCount,
                        s.loopIntervalMs,
                      )
                    }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(
                  selected = s.mappingMode == mode,
                  onClick = {
                    onUpdateCalibration(
                      s.id,
                      mode,
                      s.orientationMode,
                      s.offsetXFraction,
                      s.offsetYFraction,
                      s.scaleX,
                      s.scaleY,
                      s.repeatCount,
                      s.loopIntervalMs,
                    )
                  },
                  colors = RadioButtonDefaults.colors(selectedColor = EmeraldAccent),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(mode.labelVi, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                  Text(
                    mode.descriptionVi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                  )
                }
              }
            }
          }
        }
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ObsidianOutline),
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Tinh chỉnh lệch viền / tai thỏ",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              OutlinedButton(
                onClick = {
                  onUpdateCalibration(
                    s.id,
                    s.mappingMode,
                    s.orientationMode,
                    0f,
                    0f,
                    1f,
                    1f,
                    s.repeatCount,
                    s.loopIntervalMs,
                  )
                },
                border = BorderStroke(1.dp, ObsidianOutline),
              ) {
                Icon(
                  Icons.Default.RestartAlt,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Mặc định")
              }
            }

            CalibrationSliderRow(
              label = "Dịch ngang (Offset X)",
              valueText = String.format("%+.1f%%", s.offsetXFraction * 100f),
              value = s.offsetXFraction,
              range = -0.15f..0.15f,
              onValueChange = {
                onUpdateCalibration(
                  s.id,
                  s.mappingMode,
                  s.orientationMode,
                  it,
                  s.offsetYFraction,
                  s.scaleX,
                  s.scaleY,
                  s.repeatCount,
                  s.loopIntervalMs,
                )
              },
            )

            CalibrationSliderRow(
              label = "Dịch dọc (Offset Y)",
              valueText = String.format("%+.1f%%", s.offsetYFraction * 100f),
              value = s.offsetYFraction,
              range = -0.15f..0.15f,
              onValueChange = {
                onUpdateCalibration(
                  s.id,
                  s.mappingMode,
                  s.orientationMode,
                  s.offsetXFraction,
                  it,
                  s.scaleX,
                  s.scaleY,
                  s.repeatCount,
                  s.loopIntervalMs,
                )
              },
            )

            CalibrationSliderRow(
              label = "Co giãn ngang (Scale X)",
              valueText = String.format("%.0f%%", s.scaleX * 100f),
              value = s.scaleX,
              range = 0.80f..1.20f,
              onValueChange = {
                onUpdateCalibration(
                  s.id,
                  s.mappingMode,
                  s.orientationMode,
                  s.offsetXFraction,
                  s.offsetYFraction,
                  it,
                  s.scaleY,
                  s.repeatCount,
                  s.loopIntervalMs,
                )
              },
            )

            CalibrationSliderRow(
              label = "Co giãn dọc (Scale Y)",
              valueText = String.format("%.0f%%", s.scaleY * 100f),
              value = s.scaleY,
              range = 0.80f..1.20f,
              onValueChange = {
                onUpdateCalibration(
                  s.id,
                  s.mappingMode,
                  s.orientationMode,
                  s.offsetXFraction,
                  s.offsetYFraction,
                  s.scaleX,
                  it,
                  s.repeatCount,
                  s.loopIntervalMs,
                )
              },
            )

            Text(
              text = "Lặp lại khi chạy",
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(1 to "1 lần", 3 to "3 lần", 5 to "5 lần", 0 to "Vô hạn").forEach {
                (count, label) ->
                FilterChip(
                  selected = s.repeatCount == count,
                  onClick = {
                    onUpdateCalibration(
                      s.id,
                      s.mappingMode,
                      s.orientationMode,
                      s.offsetXFraction,
                      s.offsetYFraction,
                      s.scaleX,
                      s.scaleY,
                      count,
                      s.loopIntervalMs,
                    )
                  },
                  label = { Text(label) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = EmeraldDim,
                      selectedLabelColor = EmeraldAccent,
                    ),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CalibrationSimulationPreviewCard(
  item: MacroScriptWithSteps,
  targetBounds: ScreenBounds,
  engineState: MacroEngineState,
  onToggleLivePreview: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
) {
  val textMeasurer = rememberTextMeasurer()
  val previewAspect = (targetBounds.widthPx.toFloat() / targetBounds.heightPx.toFloat()).coerceIn(0.45f, 2.5f)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f)),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Default.CenterFocusStrong,
            contentDescription = null,
            tint = EmeraldAccent,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Mô phỏng vị trí trên màn hình thật",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(previewAspect)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg)
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val scaleFactorX = size.width / targetBounds.widthPx.toFloat()
          val scaleFactorY = size.height / targetBounds.heightPx.toFloat()

          // Grid lines
          for (i in 1..5) {
            val x = size.width * i / 6f
            val y = size.height * i / 6f
            drawLine(ObsidianOutline.copy(alpha = 0.4f), Offset(x, 0f), Offset(x, size.height))
            drawLine(ObsidianOutline.copy(alpha = 0.4f), Offset(0f, y), Offset(size.width, y))
          }

          item.steps.forEachIndexed { idx, step ->
            val mapped = CoordinateMapper.mapStep(item.script, step, targetBounds)
            val px = mapped.start.x * scaleFactorX
            val py = mapped.start.y * scaleFactorY
            if (step.actionType == StepActionType.SWIPE) {
              val ex = mapped.end.x * scaleFactorX
              val ey = mapped.end.y * scaleFactorY
              drawLine(AmberMarker, Offset(px, py), Offset(ex, ey), strokeWidth = 4f)
            }
            drawCircle(
              color = AmberMarker.copy(alpha = 0.35f),
              radius = 18f,
              center = Offset(px, py),
            )
            drawCircle(
              color = AmberMarker,
              radius = 18f,
              center = Offset(px, py),
              style = Stroke(width = 3f),
            )
            val layout =
              textMeasurer.measure(
                text = "${idx + 1}",
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold),
              )
            drawText(
              layout,
              topLeft = Offset(px - layout.size.width / 2f, py - layout.size.height / 2f),
            )
          }
        }
      }

      if (engineState.isServiceConnected) {
        Button(
          onClick = onToggleLivePreview,
          modifier = Modifier.fillMaxWidth().testTag("toggle_live_calibration_overlay"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (engineState.isCalibrationPreviewVisible) AmberMarker else EmeraldAccent,
              contentColor = ObsidianBg,
            ),
        ) {
          Icon(
            imageVector =
              if (engineState.isCalibrationPreviewVisible) Icons.Default.VisibilityOff
              else Icons.Default.Visibility,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (engineState.isCalibrationPreviewVisible) "Ẩn điểm xem thử trên màn hình"
            else "Xem thử điểm trực tiếp trên màn hình",
            fontWeight = FontWeight.Bold,
          )
        }
      } else {
        OutlinedButton(
          onClick = onOpenAccessibilitySettings,
          modifier = Modifier.fillMaxWidth(),
          border = BorderStroke(1.dp, AmberMarker),
        ) {
          Text("Bật Trợ năng để xem thử trực tiếp đè lên game", color = AmberMarker)
        }
      }
    }
  }
}

@Composable
private fun CalibrationSliderRow(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
      Text(valueText, style = MonoSmallStyle, color = EmeraldAccent)
    }
    Slider(
      value = value.coerceIn(range.start, range.endInclusive),
      onValueChange = onValueChange,
      valueRange = range,
      colors =
        SliderDefaults.colors(
          thumbColor = EmeraldAccent,
          activeTrackColor = EmeraldAccent,
          inactiveTrackColor = ObsidianOutline,
        ),
    )
  }
}
