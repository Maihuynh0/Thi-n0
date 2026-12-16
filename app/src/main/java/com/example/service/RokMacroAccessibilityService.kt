package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.res.Configuration
import android.graphics.Path
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.data.AppDatabase
import com.example.data.MacroRepository
import com.example.data.ScoutPresetFactory
import com.example.domain.CoordinateMapper
import com.example.model.StepActionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class RokMacroAccessibilityService : AccessibilityService(), MacroServiceController {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var playbackJob: Job? = null
  private var overlayManager: FloatingOverlayManager? = null
  private val repository: MacroRepository by lazy {
    MacroRepository(AppDatabase.getInstance(applicationContext).macroDao())
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    val wm = getSystemService(WINDOW_SERVICE) as WindowManager
    overlayManager =
      FloatingOverlayManager(
        context = this,
        windowManager = wm,
        onPlayPauseClick = {
          if (MacroEngineBridge.state.value.playbackStatus == PlaybackStatus.RUNNING) {
            pausePlayback()
          } else {
            startOrResumePlayback()
          }
        },
        onStopClick = { stopPlayback() },
        onTogglePreviewClick = {
          setCalibrationPreviewVisible(!MacroEngineBridge.state.value.isCalibrationPreviewVisible)
        },
        onOpenScoutPickerClick = {
          val active = MacroEngineBridge.state.value.activeScript
          val inferredScouts = ((active?.steps?.size ?: 7) / 7).coerceIn(1, 3)
          startScoutCampPicker(
            targetScriptId = active?.script?.id,
            accountName = active?.script?.name ?: "Dò sương tự động",
            scoutCount = inferredScouts,
            useSeparateRowsPerScout = true,
          )
        },
        onCycleScriptClick = { MacroEngineBridge.cycleNextScript() },
        onCloseOverlayClick = { hideOverlay() },
      )
    MacroEngineBridge.attachController(this)
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // No window content scraping needed; gesture replay is user-triggered.
  }

  override fun onInterrupt() {
    stopPlayback()
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    refreshOverlayViews()
  }

  override fun onDestroy() {
    stopPlayback()
    overlayManager?.destroyAll()
    overlayManager = null
    MacroEngineBridge.detachController()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun showOverlay() {
    MacroEngineBridge.updateState { it.copy(isOverlayVisible = true) }
    overlayManager?.showControlBar(MacroEngineBridge.state.value)
  }

  override fun hideOverlay() {
    MacroEngineBridge.updateState { it.copy(isOverlayVisible = false) }
    overlayManager?.hideControlBar()
  }

  override fun setCalibrationPreviewVisible(visible: Boolean) {
    MacroEngineBridge.updateState { it.copy(isCalibrationPreviewVisible = visible) }
    val state = MacroEngineBridge.state.value
    if (visible) {
      overlayManager?.showPreviewCanvas(state)
    } else if (state.playbackStatus != PlaybackStatus.RUNNING) {
      overlayManager?.hidePreviewCanvas()
    }
    overlayManager?.updateControlBar(state)
  }

  override fun startScoutCampPicker(
    targetScriptId: Long?,
    accountName: String,
    scoutCount: Int,
    useSeparateRowsPerScout: Boolean,
  ) {
    val active = MacroEngineBridge.state.value.activeScript
    val initialX = active?.steps?.firstOrNull()?.startX ?: 0.615f
    val initialY = active?.steps?.firstOrNull()?.startY ?: 0.445f

    MacroEngineBridge.updateState { it.copy(isScoutPickerVisible = true) }
    overlayManager?.showScoutCampPicker(
      initialCampX = initialX,
      initialCampY = initialY,
      initialScoutCount = scoutCount,
      onConfirmCampPosition = { normX, normY, confirmedScoutCount ->
        MacroEngineBridge.updateState { it.copy(isScoutPickerVisible = false) }
        serviceScope.launch {
          val bounds = CoordinateMapper.getRealScreenBounds(this@RokMacroAccessibilityService)
          val generated =
            ScoutPresetFactory.createScoutMacroForCampPosition(
              name = accountName.ifBlank { "Dò sương ($confirmedScoutCount trinh sát)" },
              campX = normX,
              campY = normY,
              sourceWidth = bounds.widthPx,
              sourceHeight = bounds.heightPx,
              scoutCount = confirmedScoutCount,
              useSeparateRowsPerScout = useSeparateRowsPerScout,
              existingId = targetScriptId ?: 0L,
              isPreset = true,
            )
          val savedId =
            withContext(Dispatchers.IO) {
              repository.saveScriptWithSteps(generated.script, generated.steps)
            }
          val saved =
            withContext(Dispatchers.IO) { repository.getScriptById(savedId) } ?: generated
          MacroEngineBridge.selectActiveScript(saved)
          MacroEngineBridge.updateState {
            it.copy(
              statusMessage =
                "Đã lưu vị trí Trại & tạo tự động cho $confirmedScoutCount trinh sát (${saved.steps.size} bước)!",
            )
          }
          showOverlay()
        }
      },
      onCancel = {
        MacroEngineBridge.updateState { it.copy(isScoutPickerVisible = false) }
      },
    )
  }

  override fun refreshOverlayViews() {
    val state = MacroEngineBridge.state.value
    if (state.isOverlayVisible) {
      overlayManager?.updateControlBar(state)
    }
    if (state.isCalibrationPreviewVisible || state.playbackStatus == PlaybackStatus.RUNNING) {
      overlayManager?.updatePreviewCanvas(state)
    }
  }

  override fun startOrResumePlayback() {
    val active = MacroEngineBridge.state.value.activeScript
    if (active == null || active.steps.isEmpty()) {
      MacroEngineBridge.updateState {
        it.copy(statusMessage = "Kịch bản chưa có bước thao tác nào để chạy")
      }
      return
    }

    if (MacroEngineBridge.state.value.playbackStatus == PlaybackStatus.RUNNING) return

    val wasPaused = MacroEngineBridge.state.value.playbackStatus == PlaybackStatus.PAUSED
    val resumeLoop = if (wasPaused) MacroEngineBridge.state.value.currentLoop.coerceAtLeast(1) else 1
    val resumeStep =
      if (wasPaused) MacroEngineBridge.state.value.currentStepIndex.coerceAtLeast(0) else 0

    MacroEngineBridge.updateState {
      it.copy(
        playbackStatus = PlaybackStatus.RUNNING,
        totalLoops = active.script.repeatCount,
        currentLoop = resumeLoop,
        currentStepIndex = resumeStep,
        statusMessage = "Đang chạy: ${active.script.name}",
      )
    }

    overlayManager?.showPreviewCanvas(MacroEngineBridge.state.value)
    overlayManager?.updateControlBar(MacroEngineBridge.state.value)

    playbackJob?.cancel()
    playbackJob =
      serviceScope.launch {
        val targetRepeat = active.script.repeatCount
        var loopIndex = resumeLoop
        var startStep = resumeStep

        while (targetRepeat == 0 || loopIndex <= targetRepeat) {
          val steps = active.steps
          for (stepIdx in startStep until steps.size) {
            val step = steps[stepIdx]
            MacroEngineBridge.updateState {
              it.copy(currentLoop = loopIndex, currentStepIndex = stepIdx)
            }
            refreshOverlayViews()

            delay(step.delayBeforeMs.coerceAtLeast(50L))

            val bounds = CoordinateMapper.getRealScreenBounds(this@RokMacroAccessibilityService)
            val mapped = CoordinateMapper.mapStep(active.script, step, bounds)
            val gestureDuration =
              if (step.actionType == StepActionType.SWIPE) {
                mapped.durationMs.coerceIn(150L, 4000L)
              } else {
                mapped.durationMs.coerceIn(50L, 1000L)
              }

            val path =
              Path().apply {
                moveTo(mapped.start.x, mapped.start.y)
                if (step.actionType == StepActionType.SWIPE) {
                  lineTo(mapped.end.x, mapped.end.y)
                }
              }

            val stroke = GestureDescription.StrokeDescription(path, 0L, gestureDuration)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGestureAndAwait(gesture)
          }

          startStep = 0
          if (targetRepeat != 0 && loopIndex >= targetRepeat) {
            break
          }
          loopIndex++
          delay(active.script.loopIntervalMs.coerceAtLeast(200L))
        }

        MacroEngineBridge.updateState {
          it.copy(
            playbackStatus = PlaybackStatus.IDLE,
            currentStepIndex = -1,
            currentLoop = 0,
            statusMessage = "Hoàn tất kịch bản ${active.script.name}",
          )
        }
        if (!MacroEngineBridge.state.value.isCalibrationPreviewVisible) {
          overlayManager?.hidePreviewCanvas()
        }
        refreshOverlayViews()
      }
  }

  override fun pausePlayback() {
    playbackJob?.cancel()
    playbackJob = null
    MacroEngineBridge.updateState {
      it.copy(playbackStatus = PlaybackStatus.PAUSED, statusMessage = "Đã tạm dừng kịch bản")
    }
    refreshOverlayViews()
  }

  override fun stopPlayback() {
    playbackJob?.cancel()
    playbackJob = null
    MacroEngineBridge.updateState {
      it.copy(
        playbackStatus = PlaybackStatus.IDLE,
        currentStepIndex = -1,
        currentLoop = 0,
        statusMessage = "Đã dừng kịch bản",
      )
    }
    if (!MacroEngineBridge.state.value.isCalibrationPreviewVisible) {
      overlayManager?.hidePreviewCanvas()
    }
    refreshOverlayViews()
  }

  private suspend fun dispatchGestureAndAwait(gesture: GestureDescription): Boolean =
    suspendCancellableCoroutine { cont ->
      val callback =
        object : GestureResultCallback() {
          override fun onCompleted(gestureDescription: GestureDescription?) {
            if (cont.isActive) cont.resume(true)
          }

          override fun onCancelled(gestureDescription: GestureDescription?) {
            if (cont.isActive) cont.resume(false)
          }
        }
      val dispatched = dispatchGesture(gesture, callback, null)
      if (!dispatched && cont.isActive) {
        cont.resume(false)
      }
    }
}
