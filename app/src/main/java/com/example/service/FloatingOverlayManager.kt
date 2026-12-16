package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.domain.CoordinateMapper
import com.example.model.StepActionType
import kotlin.math.abs
import kotlin.math.roundToInt

class FloatingOverlayManager(
  private val context: Context,
  private val windowManager: WindowManager,
  private val onPlayPauseClick: () -> Unit,
  private val onStopClick: () -> Unit,
  private val onTogglePreviewClick: () -> Unit,
  private val onOpenScoutPickerClick: () -> Unit,
  private val onCycleScriptClick: () -> Unit,
  private val onCloseOverlayClick: () -> Unit,
) {

  private var controlBarView: View? = null
  private var controlBarParams: WindowManager.LayoutParams? = null
  private var previewCanvasView: TargetPreviewOverlayView? = null
  private var scoutPickerContainer: View? = null

  private var scriptLabelView: TextView? = null
  private var playPauseButtonView: TextView? = null
  private var previewButtonView: TextView? = null

  private val density: Float
    get() = context.resources.displayMetrics.density

  private fun dp(value: Int): Int = (value * density).roundToInt()

  @SuppressLint("ClickableViewAccessibility")
  fun showControlBar(state: MacroEngineState) {
    if (controlBarView != null) {
      updateControlBar(state)
      return
    }

    val container =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(6), dp(8), dp(6))
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#E6141923"))
            cornerRadius = dp(24).toFloat()
            setStroke(dp(1), Color.parseColor("#4D00E5A3"))
          }
      }

    val dragHandle =
      TextView(context).apply {
        text = "⋮⋮"
        setTextColor(Color.parseColor("#8C98AD"))
        textSize = 15f
        setPadding(dp(8), dp(8), dp(8), dp(8))
      }

    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      )
        .apply {
          gravity = Gravity.TOP or Gravity.START
          x = dp(24)
          y = dp(96)
        }

    var initialX = 0
    var initialY = 0
    var initialTouchX = 0f
    var initialTouchY = 0f
    var moved = false

    dragHandle.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initialX = params.x
          initialY = params.y
          initialTouchX = event.rawX
          initialTouchY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - initialTouchX).roundToInt()
          val dy = (event.rawY - initialTouchY).roundToInt()
          if (abs(dx) > 6 || abs(dy) > 6) moved = true
          params.x = initialX + dx
          params.y = initialY + dy
          runCatching { windowManager.updateViewLayout(container, params) }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!moved) {
            onCycleScriptClick()
          }
          true
        }
        else -> false
      }
    }

    val scriptChip =
      TextView(context).apply {
        setTextColor(Color.parseColor("#F1F5F9"))
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        setPadding(dp(6), dp(8), dp(8), dp(8))
        setOnClickListener { onCycleScriptClick() }
      }
    scriptLabelView = scriptChip

    val playBtn =
      createOverlayPillButton(
        label = "▶",
        bgColor = "#2600E5A3",
        textColor = "#00E5A3",
        onClick = onPlayPauseClick,
      )
    playPauseButtonView = playBtn

    val stopBtn =
      createOverlayPillButton(
        label = "■",
        bgColor = "#26FF5A5F",
        textColor = "#FF5A5F",
        onClick = onStopClick,
      )

    val pickCampBtn =
      createOverlayPillButton(
        label = "⊕",
        bgColor = "#2600E5A3",
        textColor = "#00E5A3",
        onClick = onOpenScoutPickerClick,
      )

    val previewBtn =
      createOverlayPillButton(
        label = "◎",
        bgColor = "#26FFB020",
        textColor = "#FFB020",
        onClick = onTogglePreviewClick,
      )
    previewButtonView = previewBtn

    val closeBtn =
      createOverlayPillButton(
        label = "✕",
        bgColor = "#22FFFFFF",
        textColor = "#94A3B8",
        onClick = onCloseOverlayClick,
      )

    container.addView(dragHandle)
    container.addView(scriptChip)
    container.addView(playBtn)
    container.addView(spacerView(dp(6)))
    container.addView(stopBtn)
    container.addView(spacerView(dp(6)))
    container.addView(pickCampBtn)
    container.addView(spacerView(dp(6)))
    container.addView(previewBtn)
    container.addView(spacerView(dp(6)))
    container.addView(closeBtn)

    controlBarView = container
    controlBarParams = params

    runCatching { windowManager.addView(container, params) }
    updateControlBar(state)
  }

  @SuppressLint("ClickableViewAccessibility")
  fun showScoutCampPicker(
    initialCampX: Float,
    initialCampY: Float,
    initialScoutCount: Int,
    onConfirmCampPosition: (normX: Float, normY: Float, scoutCount: Int) -> Unit,
    onCancel: () -> Unit,
  ) {
    hideScoutCampPicker()

    var selectedNormX = initialCampX.coerceIn(0.05f, 0.95f)
    var selectedNormY = initialCampY.coerceIn(0.08f, 0.85f)
    var selectedScoutCount = initialScoutCount.coerceIn(1, 3)

    val root = FrameLayout(context)
    val pickerCanvas =
      ScoutPickerCanvasView(context).apply {
        setNormalizedTarget(selectedNormX, selectedNormY)
      }

    pickerCanvas.setOnTouchListener { view, event ->
      if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
        val w = view.width.coerceAtLeast(1).toFloat()
        val h = view.height.coerceAtLeast(1).toFloat()
        selectedNormX = (event.x / w).coerceIn(0.05f, 0.95f)
        selectedNormY = (event.y / h).coerceIn(0.08f, 0.85f)
        pickerCanvas.setNormalizedTarget(selectedNormX, selectedNormY)
        true
      } else {
        true
      }
    }

    val topPanel =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(8), dp(12), dp(8))
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#F0141923"))
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), Color.parseColor("#8000E5A3"))
          }
      }

    val promptText =
      TextView(context).apply {
        text = "Chạm vào Trại trinh sát"
        setTextColor(Color.parseColor("#F1F5F9"))
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, 0, dp(8), 0)
      }

    val scoutCountBtn =
      TextView(context).apply {
        text = "${selectedScoutCount} TS"
        setTextColor(Color.parseColor("#FFB020"))
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minHeight = dp(40)
        setPadding(dp(10), dp(6), dp(10), dp(6))
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#26FFB020"))
            cornerRadius = dp(12).toFloat()
          }
        setOnClickListener {
          selectedScoutCount = (selectedScoutCount % 3) + 1
          text = "${selectedScoutCount} TS"
        }
      }

    val confirmBtn =
      TextView(context).apply {
        text = "Lưu & Tự động"
        setTextColor(Color.parseColor("#0B0E14"))
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minHeight = dp(40)
        setPadding(dp(12), dp(6), dp(12), dp(6))
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#00E5A3"))
            cornerRadius = dp(12).toFloat()
          }
        setOnClickListener {
          hideScoutCampPicker()
          onConfirmCampPosition(selectedNormX, selectedNormY, selectedScoutCount)
        }
      }

    val cancelBtn =
      TextView(context).apply {
        text = "Hủy"
        setTextColor(Color.parseColor("#FF5A5F"))
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minHeight = dp(40)
        setPadding(dp(10), dp(6), dp(10), dp(6))
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#26FF5A5F"))
            cornerRadius = dp(12).toFloat()
          }
        setOnClickListener {
          hideScoutCampPicker()
          onCancel()
        }
      }

    topPanel.addView(promptText)
    topPanel.addView(scoutCountBtn)
    topPanel.addView(spacerView(dp(6)))
    topPanel.addView(confirmBtn)
    topPanel.addView(spacerView(dp(6)))
    topPanel.addView(cancelBtn)

    val topPanelParams =
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT,
        FrameLayout.LayoutParams.WRAP_CONTENT,
      )
        .apply {
          gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
          topMargin = dp(24)
        }

    root.addView(
      pickerCanvas,
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
      ),
    )
    root.addView(topPanel, topPanelParams)

    val windowParams =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
      )

    scoutPickerContainer = root
    runCatching { windowManager.addView(root, windowParams) }
  }

  fun hideScoutCampPicker() {
    scoutPickerContainer?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
    scoutPickerContainer = null
  }

  private fun createOverlayPillButton(
    label: String,
    bgColor: String,
    textColor: String,
    onClick: () -> Unit,
  ): TextView =
    TextView(context).apply {
      text = label
      setTextColor(Color.parseColor(textColor))
      textSize = 14f
      typeface = Typeface.DEFAULT_BOLD
      gravity = Gravity.CENTER
      minWidth = dp(40)
      minHeight = dp(40)
      setPadding(dp(8), dp(6), dp(8), dp(6))
      background =
        GradientDrawable().apply {
          setColor(Color.parseColor(bgColor))
          cornerRadius = dp(16).toFloat()
        }
      setOnClickListener { onClick() }
    }

  private fun spacerView(widthPx: Int): View =
    View(context).apply {
      layoutParams = LinearLayout.LayoutParams(widthPx, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

  fun updateControlBar(state: MacroEngineState) {
    val scriptName = state.activeScript?.script?.name ?: "Chưa có kịch bản"
    val shortName = if (scriptName.length > 14) scriptName.take(13) + "…" else scriptName
    val loopText =
      when {
        state.playbackStatus == PlaybackStatus.RUNNING -> {
          val total = if (state.totalLoops == 0) "∞" else state.totalLoops.toString()
          "• B${state.currentStepIndex + 1} (${state.currentLoop}/$total)"
        }
        state.playbackStatus == PlaybackStatus.PAUSED -> "• Tạm dừng"
        else -> ""
      }
    scriptLabelView?.text = "$shortName $loopText".trim()

    playPauseButtonView?.apply {
      text = if (state.playbackStatus == PlaybackStatus.RUNNING) "⏸" else "▶"
      val color = if (state.playbackStatus == PlaybackStatus.RUNNING) "#FFB020" else "#00E5A3"
      setTextColor(Color.parseColor(color))
    }

    previewButtonView?.apply {
      val active = state.isCalibrationPreviewVisible
      setTextColor(Color.parseColor(if (active) "#0B0E14" else "#FFB020"))
      background =
        GradientDrawable().apply {
          setColor(Color.parseColor(if (active) "#FFB020" else "#26FFB020"))
          cornerRadius = dp(16).toFloat()
        }
    }

    if (state.isCalibrationPreviewVisible || state.playbackStatus == PlaybackStatus.RUNNING) {
      updatePreviewCanvas(state)
    }
  }

  fun hideControlBar() {
    controlBarView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
    controlBarView = null
    controlBarParams = null
    scriptLabelView = null
    playPauseButtonView = null
    previewButtonView = null
  }

  fun showPreviewCanvas(state: MacroEngineState) {
    if (previewCanvasView == null) {
      val overlay = TargetPreviewOverlayView(context)
      val params =
        WindowManager.LayoutParams(
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
          PixelFormat.TRANSLUCENT,
        )
      previewCanvasView = overlay
      runCatching { windowManager.addView(overlay, params) }
    }
    updatePreviewCanvas(state)
  }

  fun updatePreviewCanvas(state: MacroEngineState) {
    previewCanvasView?.updateState(state)
  }

  fun hidePreviewCanvas() {
    previewCanvasView?.let { view -> runCatching { windowManager.removeViewImmediate(view) } }
    previewCanvasView = null
  }

  fun destroyAll() {
    hideScoutCampPicker()
    hidePreviewCanvas()
    hideControlBar()
  }

  private class ScoutPickerCanvasView(context: Context) : View(context) {
    private var normX = 0.615f
    private var normY = 0.445f

    private val dimPaint = Paint().apply { color = Color.parseColor("#550B0E14") }
    private val campRingPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.parseColor("#00E5A3")
      }
    private val campFillPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#4400E5A3")
      }
    private val spyRingPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.parseColor("#CCFFB020")
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
      }
    private val labelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
      }

    fun setNormalizedTarget(x: Float, y: Float) {
      normX = x
      normY = y
      invalidate()
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val w = width.toFloat()
      val h = height.toFloat()
      canvas.drawRect(0f, 0f, w, h, dimPaint)

      val cx = normX * w
      val cy = normY * h
      val spyY = ((normY + 0.220f).coerceAtMost(0.89f)) * h

      // Connector & auto Spyglass preview
      canvas.drawLine(cx, cy + 44f, cx, spyY - 28f, spyRingPaint)
      canvas.drawCircle(cx, spyY, 28f, spyRingPaint)
      labelPaint.textSize = 26f
      labelPaint.color = Color.parseColor("#FFB020")
      canvas.drawText("Nút Trinh sát (tự động)", cx, spyY + 54f, labelPaint)

      // Scout Camp crosshair
      canvas.drawCircle(cx, cy, 44f, campFillPaint)
      canvas.drawCircle(cx, cy, 44f, campRingPaint)
      canvas.drawLine(cx - 58f, cy, cx + 58f, cy, campRingPaint)
      canvas.drawLine(cx, cy - 58f, cx, cy + 58f, campRingPaint)

      labelPaint.textSize = 32f
      labelPaint.color = Color.parseColor("#00E5A3")
      canvas.drawText("Trại trinh sát", cx, cy - 60f, labelPaint)
    }
  }

  private class TargetPreviewOverlayView(context: Context) : View(context) {
    private var state: MacroEngineState = MacroEngineState()

    private val ringPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
      }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#CCFFB020")
        pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
      }
    private val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 32f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
      }

    fun updateState(newState: MacroEngineState) {
      state = newState
      invalidate()
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val active = state.activeScript ?: return
      val bounds = CoordinateMapper.getRealScreenBounds(context)
      val showAll = state.isCalibrationPreviewVisible
      val activeStepIdx = state.currentStepIndex

      active.steps.forEachIndexed { index, step ->
        val isActiveRunning =
          state.playbackStatus == PlaybackStatus.RUNNING && index == activeStepIdx
        if (!showAll && !isActiveRunning) return@forEachIndexed

        val mapped = CoordinateMapper.mapStep(active.script, step, bounds)
        val radius = if (isActiveRunning) 38f else 28f

        if (step.actionType == StepActionType.SWIPE) {
          canvas.drawLine(mapped.start.x, mapped.start.y, mapped.end.x, mapped.end.y, linePaint)
          fillPaint.color = Color.parseColor("#88FFB020")
          canvas.drawCircle(mapped.end.x, mapped.end.y, 16f, fillPaint)
        }

        fillPaint.color =
          if (isActiveRunning) Color.parseColor("#9900E5A3") else Color.parseColor("#66FFB020")
        ringPaint.color =
          if (isActiveRunning) Color.parseColor("#00E5A3") else Color.parseColor("#FFB020")

        canvas.drawCircle(mapped.start.x, mapped.start.y, radius, fillPaint)
        canvas.drawCircle(mapped.start.x, mapped.start.y, radius, ringPaint)

        val baseline = mapped.start.y - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText("${index + 1}", mapped.start.x, baseline, textPaint)
      }
    }
  }
}
