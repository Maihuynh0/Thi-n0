package com.example.service

import com.example.model.MacroScriptWithSteps
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class PlaybackStatus {
  IDLE,
  RUNNING,
  PAUSED,
}

data class MacroEngineState(
  val isServiceConnected: Boolean = false,
  val isOverlayVisible: Boolean = false,
  val isCalibrationPreviewVisible: Boolean = false,
  val isScoutPickerVisible: Boolean = false,
  val playbackStatus: PlaybackStatus = PlaybackStatus.IDLE,
  val activeScript: MacroScriptWithSteps? = null,
  val availableScripts: List<MacroScriptWithSteps> = emptyList(),
  val currentStepIndex: Int = -1,
  val currentLoop: Int = 0,
  val totalLoops: Int = 1,
  val statusMessage: String? = null,
)

interface MacroServiceController {
  fun showOverlay()

  fun hideOverlay()

  fun setCalibrationPreviewVisible(visible: Boolean)

  fun startScoutCampPicker(
    targetScriptId: Long?,
    accountName: String,
    scoutCount: Int,
    useSeparateRowsPerScout: Boolean,
  )

  fun startOrResumePlayback()

  fun pausePlayback()

  fun stopPlayback()

  fun refreshOverlayViews()
}

object MacroEngineBridge {
  private val _state = MutableStateFlow(MacroEngineState())
  val state: StateFlow<MacroEngineState> = _state.asStateFlow()

  @Volatile private var controller: MacroServiceController? = null

  fun attachController(serviceController: MacroServiceController) {
    controller = serviceController
    _state.update { it.copy(isServiceConnected = true, statusMessage = "Dịch vụ Trợ năng đã sẵn sàng") }
  }

  fun detachController() {
    controller = null
    _state.update {
      it.copy(
        isServiceConnected = false,
        isOverlayVisible = false,
        isCalibrationPreviewVisible = false,
        isScoutPickerVisible = false,
        playbackStatus = PlaybackStatus.IDLE,
        currentStepIndex = -1,
        currentLoop = 0,
        statusMessage = "Dịch vụ Trợ năng đã ngắt kết nối",
      )
    }
  }

  fun updateAvailableScripts(scripts: List<MacroScriptWithSteps>) {
    _state.update { current ->
      val updatedActive =
        current.activeScript?.let { active -> scripts.find { it.script.id == active.script.id } }
          ?: scripts.firstOrNull()
      current.copy(
        availableScripts = scripts,
        activeScript = updatedActive,
        totalLoops = updatedActive?.script?.repeatCount ?: 1,
      )
    }
    controller?.refreshOverlayViews()
  }

  fun selectActiveScript(script: MacroScriptWithSteps) {
    _state.update {
      it.copy(
        activeScript = script,
        totalLoops = script.script.repeatCount,
        currentStepIndex = -1,
        currentLoop = 0,
      )
    }
    controller?.refreshOverlayViews()
  }

  fun cycleNextScript() {
    val current = _state.value
    val list = current.availableScripts
    if (list.isEmpty()) return
    val idx = list.indexOfFirst { it.script.id == current.activeScript?.script?.id }
    val next = list[(idx + 1) % list.size]
    selectActiveScript(next)
  }

  fun requestToggleOverlay() {
    val c = controller ?: return
    if (_state.value.isOverlayVisible) {
      c.hideOverlay()
    } else {
      c.showOverlay()
    }
  }

  fun requestShowOverlay() {
    controller?.showOverlay()
  }

  fun requestHideOverlay() {
    controller?.hideOverlay()
  }

  fun requestStartScoutCampPicker(
    targetScriptId: Long? = null,
    accountName: String = "Dò sương",
    scoutCount: Int = 1,
    useSeparateRowsPerScout: Boolean = true,
  ) {
    controller?.startScoutCampPicker(
      targetScriptId,
      accountName,
      scoutCount.coerceIn(1, 3),
      useSeparateRowsPerScout,
    )
  }

  fun requestToggleCalibrationPreview() {
    val c = controller ?: return
    c.setCalibrationPreviewVisible(!_state.value.isCalibrationPreviewVisible)
  }

  fun requestSetCalibrationPreview(visible: Boolean) {
    controller?.setCalibrationPreviewVisible(visible)
  }

  fun requestStartOrResume() {
    controller?.startOrResumePlayback()
  }

  fun requestPause() {
    controller?.pausePlayback()
  }

  fun requestStop() {
    controller?.stopPlayback()
  }

  internal fun updateState(transform: (MacroEngineState) -> MacroEngineState) {
    _state.update(transform)
  }
}
