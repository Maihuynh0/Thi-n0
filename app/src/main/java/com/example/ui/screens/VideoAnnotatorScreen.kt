package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MacroStep
import com.example.model.StepActionType
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberMarker
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.VideoEditorState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoAnnotatorScreen(
  editorState: VideoEditorState,
  onBack: () -> Unit,
  onSave: () -> Unit,
  onPickVideo: () -> Unit,
  onSeekVideo: (Long) -> Unit,
  onStepVideo: (Long) -> Unit,
  onToolChange: (StepActionType) -> Unit,
  onAddTap: (Float, Float) -> Unit,
  onAddSwipe: (Float, Float, Float, Float) -> Unit,
  onSelectStep: (Int?) -> Unit,
  onUpdateStep: (Int, MacroStep) -> Unit,
  onDeleteStep: (Int) -> Unit,
  onMoveStep: (Int, Int) -> Unit,
  onScriptNameChange: (String) -> Unit,
  onRepeatCountChange: (Int) -> Unit,
) {
  BackHandler(onBack = onBack)

  var editingStepPair by remember { mutableStateOf<Pair<Int, MacroStep>?>(null) }

  Scaffold(
    containerColor = ObsidianBg,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Chấm tọa độ trên video",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Quay lại",
              tint = TextPrimary,
            )
          }
        },
        actions = {
          Button(
            onClick = onSave,
            modifier = Modifier.padding(end = 10.dp).testTag("editor_save_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = EmeraldAccent,
                contentColor = ObsidianBg,
              ),
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Lưu")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = editorState.script.name,
              onValueChange = onScriptNameChange,
              label = { Text("Tên kịch bản") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("script_name_input"),
            )

            OutlinedButton(
              onClick = onPickVideo,
              modifier = Modifier.height(56.dp).testTag("editor_pick_video_button"),
              border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
            ) {
              Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                tint = EmeraldAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (editorState.script.videoUri == null) "Chọn video" else "Đổi video")
            }
          }
        }

        item {
          VideoFrameCanvasBox(
            editorState = editorState,
            onAddTap = onAddTap,
            onAddSwipe = onAddSwipe,
          )
        }

        item {
          VideoTimelineAndToolsCard(
            editorState = editorState,
            onSeekVideo = onSeekVideo,
            onStepVideo = onStepVideo,
            onToolChange = onToolChange,
            onRepeatCountChange = onRepeatCountChange,
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Danh sách bước (${editorState.steps.size})",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = "Chạm vào bước để sửa chi tiết",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }

        if (editorState.steps.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              border = BorderStroke(1.dp, ObsidianOutline),
            ) {
              Text(
                text =
                  "Chưa có điểm nào. Hãy chọn công cụ Chạm hoặc Vuốt rồi chạm trực tiếp lên khung hình phía trên để đặt điểm #1.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          itemsIndexed(editorState.steps) { index, step ->
            StepEditorRowCard(
              index = index,
              step = step,
              totalCount = editorState.steps.size,
              isSelected = editorState.selectedStepIndex == index,
              onSelect = { onSelectStep(index) },
              onEdit = { editingStepPair = index to step },
              onMoveUp = { onMoveStep(index, -1) },
              onMoveDown = { onMoveStep(index, 1) },
              onDelete = { onDeleteStep(index) },
            )
          }
        }
      }
    }
  }

  editingStepPair?.let { (idx, step) ->
    EditStepDialog(
      step = step,
      stepNumber = idx + 1,
      onDismiss = { editingStepPair = null },
      onConfirm = { updated ->
        onUpdateStep(idx, updated)
        editingStepPair = null
      },
    )
  }
}

@Composable
private fun VideoFrameCanvasBox(
  editorState: VideoEditorState,
  onAddTap: (Float, Float) -> Unit,
  onAddSwipe: (Float, Float, Float, Float) -> Unit,
) {
  val srcW = editorState.script.sourceWidth.coerceAtLeast(1)
  val srcH = editorState.script.sourceHeight.coerceAtLeast(1)
  val aspect = (srcW.toFloat() / srcH.toFloat()).coerceIn(0.45f, 2.5f)
  val textMeasurer = rememberTextMeasurer()

  var dragStartNorm by remember { mutableStateOf<Offset?>(null) }
  var dragEndNorm by remember { mutableStateOf<Offset?>(null) }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f)),
    colors = CardDefaults.cardColors(containerColor = Color.Black),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .aspectRatio(aspect)
          .clip(RoundedCornerShape(16.dp))
          .testTag("video_annotation_canvas")
          .pointerInput(editorState.activeTool, editorState.currentVideoPosMs, editorState.steps.size) {
            if (editorState.activeTool == StepActionType.TAP) {
              detectTapGestures { offset ->
                val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                onAddTap(nx, ny)
              }
            } else {
              detectDragGestures(
                onDragStart = { offset ->
                  val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                  dragStartNorm = Offset(nx, ny)
                  dragEndNorm = Offset(nx, ny)
                },
                onDrag = { change, _ ->
                  change.consume()
                  val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val ny = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                  dragEndNorm = Offset(nx, ny)
                },
                onDragEnd = {
                  val s = dragStartNorm
                  val e = dragEndNorm
                  if (s != null && e != null) {
                    onAddSwipe(s.x, s.y, e.x, e.y)
                  }
                  dragStartNorm = null
                  dragEndNorm = null
                },
                onDragCancel = {
                  dragStartNorm = null
                  dragEndNorm = null
                },
              )
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      val frameBitmap = editorState.currentFrame
      if (frameBitmap != null) {
        Image(
          bitmap = frameBitmap.asImageBitmap(),
          contentDescription = "Khung hình video để chấm tọa độ",
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        // Blueprint dark tactical grid when editing a preset or before loading a video
        Canvas(modifier = Modifier.fillMaxSize().background(ObsidianSurface)) {
          val cols = 8
          val rows = 4
          val gridColor = ObsidianOutline.copy(alpha = 0.55f)
          for (c in 1 until cols) {
            val x = size.width * c / cols
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
          }
          for (r in 1 until rows) {
            val y = size.height * r / rows
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
          }
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          Text(
            text = "Khung tọa độ ${srcW}×${srcH}",
            style = MonoSmallStyle,
            color = TextSecondary,
          )
          Text(
            text = "Chạm trực tiếp vào đây để thêm điểm hoặc bấm \"Chọn video\"",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }

      // Overlay all existing markers + active drag vector
      Canvas(modifier = Modifier.fillMaxSize()) {
        editorState.steps.forEachIndexed { idx, step ->
          val sx = step.startX * size.width
          val sy = step.startY * size.height
          val isSelected = editorState.selectedStepIndex == idx
          val ringColor = if (isSelected) EmeraldAccent else AmberMarker

          if (step.actionType == StepActionType.SWIPE) {
            val ex = step.endX * size.width
            val ey = step.endY * size.height
            drawLine(
              color = ringColor,
              start = Offset(sx, sy),
              end = Offset(ex, ey),
              strokeWidth = 5f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            )
            drawCircle(color = ringColor.copy(alpha = 0.65f), radius = 12f, center = Offset(ex, ey))
          }

          drawCircle(
            color = ringColor.copy(alpha = 0.35f),
            radius = if (isSelected) 28f else 22f,
            center = Offset(sx, sy),
          )
          drawCircle(
            color = ringColor,
            radius = if (isSelected) 28f else 22f,
            center = Offset(sx, sy),
            style = Stroke(width = 4f),
          )

          val labelResult =
            textMeasurer.measure(
              text = "${idx + 1}",
              style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
          drawText(
            textLayoutResult = labelResult,
            topLeft =
              Offset(
                sx - labelResult.size.width / 2f,
                sy - labelResult.size.height / 2f,
              ),
          )
        }

        val dStart = dragStartNorm
        val dEnd = dragEndNorm
        if (dStart != null && dEnd != null) {
          val p1 = Offset(dStart.x * size.width, dStart.y * size.height)
          val p2 = Offset(dEnd.x * size.width, dEnd.y * size.height)
          drawLine(color = EmeraldAccent, start = p1, end = p2, strokeWidth = 6f)
          drawCircle(color = EmeraldAccent, radius = 16f, center = p1)
          drawCircle(color = AmberMarker, radius = 14f, center = p2)
        }
      }

      if (editorState.isLoadingFrame) {
        Surface(
          color = ObsidianBg.copy(alpha = 0.75f),
          shape = CircleShape,
        ) {
          CircularProgressIndicator(
            color = EmeraldAccent,
            modifier = Modifier.padding(10.dp).size(26.dp),
            strokeWidth = 2.5.dp,
          )
        }
      }
    }
  }
}

@Composable
private fun VideoTimelineAndToolsCard(
  editorState: VideoEditorState,
  onSeekVideo: (Long) -> Unit,
  onStepVideo: (Long) -> Unit,
  onToolChange: (StepActionType) -> Unit,
  onRepeatCountChange: (Int) -> Unit,
) {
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
      if (editorState.videoLoadError != null) {
        Text(
          text = editorState.videoLoadError,
          style = MaterialTheme.typography.bodyMedium,
          color = CoralDanger,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Mốc khung hình: ${formatMs(editorState.currentVideoPosMs)} / ${formatMs(editorState.videoDurationMs)}",
          style = MonoSmallStyle,
          color = EmeraldAccent,
        )
        Text(
          text = "${editorState.script.sourceWidth}×${editorState.script.sourceHeight}",
          style = MonoSmallStyle,
          color = TextSecondary,
        )
      }

      Slider(
        value = editorState.currentVideoPosMs.toFloat(),
        onValueChange = { onSeekVideo(it.toLong()) },
        valueRange = 0f..editorState.videoDurationMs.coerceAtLeast(1000L).toFloat(),
        colors =
          SliderDefaults.colors(
            thumbColor = EmeraldAccent,
            activeTrackColor = EmeraldAccent,
            inactiveTrackColor = ObsidianOutline,
          ),
        modifier = Modifier.testTag("video_timeline_slider"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(-500L to "-0.5s", -100L to "-0.1s", 100L to "+0.1s", 500L to "+0.5s").forEach {
          (delta, label) ->
          OutlinedButton(
            onClick = { onStepVideo(delta) },
            modifier = Modifier.weight(1f).height(48.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            border = BorderStroke(1.dp, ObsidianOutline),
          ) {
            Text(text = label, style = MonoSmallStyle, color = TextPrimary)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = editorState.activeTool == StepActionType.TAP,
          onClick = { onToolChange(StepActionType.TAP) },
          label = { Text("Chạm (Tap)") },
          leadingIcon = {
            Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = EmeraldDim,
              selectedLabelColor = EmeraldAccent,
              selectedLeadingIconColor = EmeraldAccent,
            ),
          modifier = Modifier.height(48.dp).testTag("tool_tap_chip"),
        )

        FilterChip(
          selected = editorState.activeTool == StepActionType.SWIPE,
          onClick = { onToolChange(StepActionType.SWIPE) },
          label = { Text("Vuốt (Swipe)") },
          leadingIcon = {
            Icon(Icons.Default.Gesture, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = AmberDim,
              selectedLabelColor = AmberMarker,
              selectedLeadingIconColor = AmberMarker,
            ),
          modifier = Modifier.height(48.dp).testTag("tool_swipe_chip"),
        )

        Spacer(modifier = Modifier.weight(1f))

        val currentRepeat = editorState.script.repeatCount
        OutlinedButton(
          onClick = {
            val next =
              when (currentRepeat) {
                1 -> 3
                3 -> 5
                5 -> 0
                else -> 1
              }
            onRepeatCountChange(next)
          },
          modifier = Modifier.height(48.dp),
          border = BorderStroke(1.dp, ObsidianOutline),
        ) {
          Text(
            text = if (currentRepeat == 0) "Lặp: ∞" else "Lặp: ${currentRepeat}x",
            style = MonoSmallStyle,
            color = TextPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun StepEditorRowCard(
  index: Int,
  step: MacroStep,
  totalCount: Int,
  isSelected: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = {
          onSelect()
          onEdit()
        })
        .testTag("editor_step_row_$index"),
    shape = RoundedCornerShape(14.dp),
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isSelected) EmeraldAccent else ObsidianOutline,
      ),
    colors =
      CardDefaults.cardColors(
        containerColor = if (isSelected) ObsidianSurfaceElevated else ObsidianSurface,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(if (step.actionType == StepActionType.TAP) EmeraldDim else AmberDim)
            .border(
              1.dp,
              if (step.actionType == StepActionType.TAP) EmeraldAccent else AmberMarker,
              CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${index + 1}",
          style = MonoSmallStyle,
          color = if (step.actionType == StepActionType.TAP) EmeraldAccent else AmberMarker,
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = step.label,
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
        )
        val coordText =
          if (step.actionType == StepActionType.TAP) {
            String.format("(%0.3f, %0.3f) • trễ %dms", step.startX, step.startY, step.delayBeforeMs)
          } else {
            String.format(
              "(%.2f,%.2f)→(%.2f,%.2f) • %dms",
              step.startX,
              step.startY,
              step.endX,
              step.endY,
              step.delayBeforeMs,
            )
          }
        Text(text = coordText, style = MonoSmallStyle, color = TextSecondary)
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (index > 0) {
          IconButton(onClick = onMoveUp) {
            Icon(
              Icons.Default.ArrowUpward,
              contentDescription = "Đưa lên",
              tint = TextSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        if (index < totalCount - 1) {
          IconButton(onClick = onMoveDown) {
            Icon(
              Icons.Default.ArrowDownward,
              contentDescription = "Đưa xuống",
              tint = TextSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        IconButton(onClick = onEdit) {
          Icon(
            Icons.Default.Edit,
            contentDescription = "Sửa bước",
            tint = EmeraldAccent,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onDelete) {
          Icon(
            Icons.Default.Delete,
            contentDescription = "Xóa bước",
            tint = CoralDanger,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EditStepDialog(
  step: MacroStep,
  stepNumber: Int,
  onDismiss: () -> Unit,
  onConfirm: (MacroStep) -> Unit,
) {
  var label by remember { mutableStateOf(step.label) }
  var delayStr by remember { mutableStateOf(step.delayBeforeMs.toString()) }
  var durationStr by remember { mutableStateOf(step.durationMs.toString()) }
  var startXStr by remember { mutableStateOf(String.format("%.3f", step.startX)) }
  var startYStr by remember { mutableStateOf(String.format("%.3f", step.startY)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("Chỉnh sửa bước #$stepNumber", color = TextPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Tên thao tác") },
          singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = delayStr,
            onValueChange = { delayStr = it.filter { ch -> ch.isDigit() } },
            label = { Text("Độ trễ trước (ms)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = durationStr,
            onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
            label = { Text("Giữ/Vuốt (ms)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = startXStr,
            onValueChange = { startXStr = it },
            label = { Text("Tọa độ X (0..1)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = startYStr,
            onValueChange = { startYStr = it },
            label = { Text("Tọa độ Y (0..1)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val sx = startXStr.replace(',', '.').toFloatOrNull()?.coerceIn(0f, 1f) ?: step.startX
          val sy = startYStr.replace(',', '.').toFloatOrNull()?.coerceIn(0f, 1f) ?: step.startY
          onConfirm(
            step.copy(
              label = label.trim().ifEmpty { "Bước $stepNumber" },
              delayBeforeMs = (delayStr.toLongOrNull() ?: step.delayBeforeMs).coerceIn(50L, 60_000L),
              durationMs = (durationStr.toLongOrNull() ?: step.durationMs).coerceIn(40L, 5000L),
              startX = sx,
              startY = sy,
            )
          )
        },
        colors =
          ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = ObsidianBg),
      ) {
        Text("Áp dụng")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Hủy", color = TextSecondary) }
    },
  )
}

private fun formatMs(ms: Long): String {
  val totalSec = ms / 1000
  val mins = totalSec / 60
  val secs = totalSec % 60
  val tenths = (ms % 1000) / 100
  return String.format("%02d:%02d.%d", mins, secs, tenths)
}
