package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.MacroRepository
import com.example.domain.VideoFrameExtractor
import com.example.model.AspectMappingMode
import com.example.model.MacroScript
import com.example.model.MacroScriptWithSteps
import com.example.model.MacroStep
import com.example.model.ScreenOrientationMode
import com.example.model.StepActionType
import com.example.service.MacroEngineBridge
import com.example.service.MacroEngineState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VideoEditorState(
  val isOpen: Boolean = false,
  val script: MacroScript = MacroScript(name = "Kịch bản mới"),
  val steps: List<MacroStep> = emptyList(),
  val videoDurationMs: Long = 12_000L,
  val currentVideoPosMs: Long = 0L,
  val currentFrame: Bitmap? = null,
  val isLoadingFrame: Boolean = false,
  val videoLoadError: String? = null,
  val activeTool: StepActionType = StepActionType.TAP,
  val selectedStepIndex: Int? = null,
)

class MacroViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: MacroRepository =
    MacroRepository(AppDatabase.getInstance(application).macroDao())
  private val frameExtractor = VideoFrameExtractor(application)

  val scripts: StateFlow<List<MacroScriptWithSteps>> =
    repository.allScriptsWithSteps.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val engineState: StateFlow<MacroEngineState> = MacroEngineBridge.state

  private val _editorState = MutableStateFlow(VideoEditorState())
  val editorState: StateFlow<VideoEditorState> = _editorState.asStateFlow()

  private val _calibrationScriptId = MutableStateFlow<Long?>(null)
  val calibrationScriptId: StateFlow<Long?> = _calibrationScriptId.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private var frameDecodeJob: Job? = null

  init {
    viewModelScope.launch {
      repository.ensureDefaultPresetSeeded()
    }
    viewModelScope.launch {
      scripts.collect { list ->
        MacroEngineBridge.updateAvailableScripts(list)
        if (_calibrationScriptId.value == null && list.isNotEmpty()) {
          _calibrationScriptId.value = list.first().script.id
        }
      }
    }
  }

  fun consumeToast() {
    _toastMessage.value = null
  }

  fun showToast(message: String) {
    _toastMessage.value = message
  }

  fun selectActiveScript(item: MacroScriptWithSteps) {
    MacroEngineBridge.selectActiveScript(item)
    _calibrationScriptId.value = item.script.id
  }

  fun selectCalibrationScript(scriptId: Long) {
    _calibrationScriptId.value = scriptId
    scripts.value.find { it.script.id == scriptId }?.let { MacroEngineBridge.selectActiveScript(it) }
  }

  fun restoreScoutPreset() {
    viewModelScope.launch {
      val id = repository.restoreScoutPreset()
      _calibrationScriptId.value = id
      _toastMessage.value = "Đã khôi phục kịch bản mẫu Dò sương"
    }
  }

  fun saveQuickScoutCampPosition(
    accountName: String,
    campX: Float,
    campY: Float,
    sourceWidth: Int,
    sourceHeight: Int,
    scoutCount: Int = 1,
    useSeparateRowsPerScout: Boolean = true,
    existingScriptId: Long? = null,
  ) {
    viewModelScope.launch {
      val safeScouts = scoutCount.coerceIn(1, 3)
      val generated =
        com.example.data.ScoutPresetFactory.createScoutMacroForCampPosition(
          name = accountName.trim().ifEmpty { "Dò sương ($safeScouts trinh sát)" },
          campX = campX,
          campY = campY,
          sourceWidth = sourceWidth,
          sourceHeight = sourceHeight,
          scoutCount = safeScouts,
          useSeparateRowsPerScout = useSeparateRowsPerScout,
          existingId = existingScriptId ?: 0L,
          isPreset = true,
        )
      val savedId = repository.saveScriptWithSteps(generated.script, generated.steps)
      _calibrationScriptId.value = savedId
      repository.getScriptById(savedId)?.let { MacroEngineBridge.selectActiveScript(it) }
      _toastMessage.value =
        "Đã lưu vị trí Trại & tạo tự động cho $safeScouts trinh sát (${generated.steps.size} bước)!"
    }
  }

  fun deleteScript(scriptId: Long) {
    viewModelScope.launch {
      repository.deleteScript(scriptId)
      _toastMessage.value = "Đã xóa kịch bản"
    }
  }

  fun openBlankOrVideoEditor(uri: Uri? = null) {
    val newScript =
      MacroScript(
        name = if (uri != null) "Kịch bản từ video" else "Kịch bản thủ công mới",
        description = "Chạm hoặc vuốt trực tiếp lên khung hình để đánh dấu điểm thao tác.",
        videoUri = uri?.toString(),
        orientationMode = ScreenOrientationMode.LANDSCAPE,
      )
    _editorState.value =
      VideoEditorState(
        isOpen = true,
        script = newScript,
        steps = emptyList(),
        videoDurationMs = 12_000L,
        currentVideoPosMs = 0L,
      )
    if (uri != null) {
      attachVideoToEditor(uri)
    }
  }

  fun openExistingScriptEditor(item: MacroScriptWithSteps) {
    _editorState.value =
      VideoEditorState(
        isOpen = true,
        script = item.script,
        steps = item.steps,
        videoDurationMs = (item.steps.maxOfOrNull { it.videoTimestampMs } ?: 12_000L).coerceAtLeast(12_000L),
        currentVideoPosMs = 0L,
      )
    val uriStr = item.script.videoUri
    if (!uriStr.isNullOrBlank()) {
      runCatching { Uri.parse(uriStr) }.getOrNull()?.let { loadVideoMetadataAndFrame(it, 0L) }
    }
  }

  fun closeEditor() {
    frameDecodeJob?.cancel()
    _editorState.update { it.copy(isOpen = false, currentFrame = null) }
  }

  fun attachVideoToEditor(uri: Uri) {
    runCatching {
      getApplication<Application>()
        .contentResolver
        .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    _editorState.update {
      it.copy(
        script = it.script.copy(videoUri = uri.toString()),
        videoLoadError = null,
      )
    }
    loadVideoMetadataAndFrame(uri, 0L)
  }

  private fun loadVideoMetadataAndFrame(uri: Uri, targetTimeMs: Long) {
    viewModelScope.launch {
      _editorState.update { it.copy(isLoadingFrame = true, videoLoadError = null) }
      val meta = frameExtractor.extractMetadata(uri)
      if (meta == null) {
        _editorState.update {
          it.copy(
            isLoadingFrame = false,
            videoLoadError = "Không đọc được khung hình từ video này. Hãy thử chọn lại video MP4.",
          )
        }
        return@launch
      }
      _editorState.update { state ->
        state.copy(
          script =
            state.script.copy(
              sourceWidth = meta.width,
              sourceHeight = meta.height,
              orientationMode =
                if (meta.width >= meta.height) ScreenOrientationMode.LANDSCAPE
                else ScreenOrientationMode.PORTRAIT,
            ),
          videoDurationMs = meta.durationMs,
        )
      }
      seekVideoTo(targetTimeMs.coerceIn(0L, meta.durationMs))
    }
  }

  fun seekVideoTo(timeMs: Long) {
    val state = _editorState.value
    val clamped = timeMs.coerceIn(0L, state.videoDurationMs.coerceAtLeast(1000L))
    _editorState.update { it.copy(currentVideoPosMs = clamped) }

    val uriStr = state.script.videoUri ?: return
    val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return

    frameDecodeJob?.cancel()
    frameDecodeJob =
      viewModelScope.launch {
        _editorState.update { it.copy(isLoadingFrame = true) }
        val bitmap = frameExtractor.extractFrameAt(uri, clamped)
        _editorState.update {
          it.copy(
            currentFrame = bitmap ?: it.currentFrame,
            isLoadingFrame = false,
            videoLoadError =
              if (bitmap == null && it.currentFrame == null) "Không thể giải mã khung hình này."
              else null,
          )
        }
      }
  }

  fun stepVideoBy(deltaMs: Long) {
    seekVideoTo(_editorState.value.currentVideoPosMs + deltaMs)
  }

  fun setActiveTool(tool: StepActionType) {
    _editorState.update { it.copy(activeTool = tool) }
  }

  fun selectStepInEditor(index: Int?) {
    _editorState.update { it.copy(selectedStepIndex = index) }
  }

  fun addTapStep(normX: Float, normY: Float) {
    val state = _editorState.value
    val prevStep = state.steps.lastOrNull()
    val timestamp = state.currentVideoPosMs
    val computedDelay =
      if (prevStep == null) {
        400L
      } else {
        (timestamp - prevStep.videoTimestampMs).coerceIn(250L, 15_000L)
      }
    val nextIndex = state.steps.size
    val newStep =
      MacroStep(
        orderIndex = nextIndex,
        label = "Chạm điểm ${nextIndex + 1}",
        actionType = StepActionType.TAP,
        startX = normX.coerceIn(0f, 1f),
        startY = normY.coerceIn(0f, 1f),
        endX = normX.coerceIn(0f, 1f),
        endY = normY.coerceIn(0f, 1f),
        videoTimestampMs = timestamp,
        delayBeforeMs = computedDelay,
        durationMs = 70L,
      )
    _editorState.update {
      it.copy(steps = it.steps + newStep, selectedStepIndex = nextIndex)
    }
  }

  fun addSwipeStep(startX: Float, startY: Float, endX: Float, endY: Float) {
    val state = _editorState.value
    val prevStep = state.steps.lastOrNull()
    val timestamp = state.currentVideoPosMs
    val computedDelay =
      if (prevStep == null) {
        400L
      } else {
        (timestamp - prevStep.videoTimestampMs).coerceIn(250L, 15_000L)
      }
    val nextIndex = state.steps.size
    val newStep =
      MacroStep(
        orderIndex = nextIndex,
        label = "Vuốt bước ${nextIndex + 1}",
        actionType = StepActionType.SWIPE,
        startX = startX.coerceIn(0f, 1f),
        startY = startY.coerceIn(0f, 1f),
        endX = endX.coerceIn(0f, 1f),
        endY = endY.coerceIn(0f, 1f),
        videoTimestampMs = timestamp,
        delayBeforeMs = computedDelay,
        durationMs = 350L,
      )
    _editorState.update {
      it.copy(steps = it.steps + newStep, selectedStepIndex = nextIndex)
    }
  }

  fun updateStepInEditor(index: Int, updated: MacroStep) {
    _editorState.update { state ->
      if (index !in state.steps.indices) return@update state
      val mutable = state.steps.toMutableList()
      mutable[index] = updated.copy(orderIndex = index)
      state.copy(steps = mutable)
    }
  }

  fun deleteStepInEditor(index: Int) {
    _editorState.update { state ->
      if (index !in state.steps.indices) return@update state
      val mutable = state.steps.toMutableList()
      mutable.removeAt(index)
      val reindexed = mutable.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
      state.copy(steps = reindexed, selectedStepIndex = null)
    }
  }

  fun moveStepInEditor(index: Int, delta: Int) {
    _editorState.update { state ->
      val target = index + delta
      if (index !in state.steps.indices || target !in state.steps.indices) return@update state
      val mutable = state.steps.toMutableList()
      val item = mutable.removeAt(index)
      mutable.add(target, item)
      val reindexed = mutable.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
      state.copy(steps = reindexed, selectedStepIndex = target)
    }
  }

  fun updateEditorScript(transform: (MacroScript) -> MacroScript) {
    _editorState.update { it.copy(script = transform(it.script)) }
  }

  fun saveEditor() {
    val state = _editorState.value
    val cleanName = state.script.name.trim().ifEmpty { "Kịch bản RoK" }
    viewModelScope.launch {
      val savedId =
        repository.saveScriptWithSteps(
          script = state.script.copy(name = cleanName),
          steps = state.steps,
        )
      _calibrationScriptId.value = savedId
      _toastMessage.value = "Đã lưu kịch bản \"$cleanName\""
      closeEditor()
    }
  }

  fun updateCalibration(
    scriptId: Long,
    mappingMode: AspectMappingMode,
    orientationMode: ScreenOrientationMode,
    offsetX: Float,
    offsetY: Float,
    scaleX: Float,
    scaleY: Float,
    repeatCount: Int,
    loopIntervalMs: Long,
  ) {
    val current = scripts.value.find { it.script.id == scriptId } ?: return
    val updatedScript =
      current.script.copy(
        mappingMode = mappingMode,
        orientationMode = orientationMode,
        offsetXFraction = offsetX,
        offsetYFraction = offsetY,
        scaleX = scaleX,
        scaleY = scaleY,
        repeatCount = repeatCount,
        loopIntervalMs = loopIntervalMs,
      )
    viewModelScope.launch {
      repository.saveScriptWithSteps(updatedScript, current.steps)
    }
  }

  fun exportScriptToJson(item: MacroScriptWithSteps): String = repository.exportToJson(item)

  fun importScriptFromJson(jsonText: String) {
    viewModelScope.launch {
      runCatching { repository.importFromJson(jsonText) }
        .onSuccess { imported ->
          val savedId = repository.saveScriptWithSteps(imported.script, imported.steps)
          _calibrationScriptId.value = savedId
          _toastMessage.value = "Đã nhập kịch bản \"${imported.script.name}\""
        }
        .onFailure {
          _toastMessage.value = "Tệp JSON không hợp lệ hoặc sai định dạng."
        }
    }
  }
}
