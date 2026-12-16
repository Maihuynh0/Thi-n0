package com.example.domain

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.model.AspectMappingMode
import com.example.model.MacroScript
import com.example.model.MacroStep
import kotlin.math.max
import kotlin.math.min

data class MappedPoint(val x: Float, val y: Float)

data class MappedStepGesture(
  val start: MappedPoint,
  val end: MappedPoint,
  val delayBeforeMs: Long,
  val durationMs: Long,
)

data class ScreenBounds(val widthPx: Int, val heightPx: Int) {
  val aspectRatio: Float
    get() = if (heightPx > 0) widthPx.toFloat() / heightPx.toFloat() else 16f / 9f
}

object CoordinateMapper {

  fun mapNormalizedPoint(
    normX: Float,
    normY: Float,
    sourceWidth: Int,
    sourceHeight: Int,
    targetWidth: Int,
    targetHeight: Int,
    mappingMode: AspectMappingMode,
    offsetXFraction: Float = 0f,
    offsetYFraction: Float = 0f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
  ): MappedPoint {
    val safeTargetW = max(1, targetWidth).toFloat()
    val safeTargetH = max(1, targetHeight).toFloat()
    val safeSourceW = max(1, sourceWidth).toFloat()
    val safeSourceH = max(1, sourceHeight).toFloat()

    // Apply user scale around center (0.5, 0.5) and fine offset
    val adjustedX = ((normX - 0.5f) * scaleX) + 0.5f + offsetXFraction
    val adjustedY = ((normY - 0.5f) * scaleY) + 0.5f + offsetYFraction

    val (rawX, rawY) =
      when (mappingMode) {
        AspectMappingMode.STRETCH -> {
          adjustedX * safeTargetW to adjustedY * safeTargetH
        }
        AspectMappingMode.ASPECT_FIT -> {
          val scale = min(safeTargetW / safeSourceW, safeTargetH / safeSourceH)
          val contentW = safeSourceW * scale
          val contentH = safeSourceH * scale
          val padX = (safeTargetW - contentW) / 2f
          val padY = (safeTargetH - contentH) / 2f
          (padX + adjustedX * contentW) to (padY + adjustedY * contentH)
        }
        AspectMappingMode.ASPECT_FILL -> {
          val scale = max(safeTargetW / safeSourceW, safeTargetH / safeSourceH)
          val contentW = safeSourceW * scale
          val contentH = safeSourceH * scale
          val padX = (safeTargetW - contentW) / 2f
          val padY = (safeTargetH - contentH) / 2f
          (padX + adjustedX * contentW) to (padY + adjustedY * contentH)
        }
      }

    return MappedPoint(
      x = rawX.coerceIn(1f, max(1f, safeTargetW - 1f)),
      y = rawY.coerceIn(1f, max(1f, safeTargetH - 1f)),
    )
  }

  fun mapStep(script: MacroScript, step: MacroStep, targetBounds: ScreenBounds): MappedStepGesture {
    val start =
      mapNormalizedPoint(
        normX = step.startX,
        normY = step.startY,
        sourceWidth = script.sourceWidth,
        sourceHeight = script.sourceHeight,
        targetWidth = targetBounds.widthPx,
        targetHeight = targetBounds.heightPx,
        mappingMode = script.mappingMode,
        offsetXFraction = script.offsetXFraction,
        offsetYFraction = script.offsetYFraction,
        scaleX = script.scaleX,
        scaleY = script.scaleY,
      )
    val end =
      mapNormalizedPoint(
        normX = step.endX,
        normY = step.endY,
        sourceWidth = script.sourceWidth,
        sourceHeight = script.sourceHeight,
        targetWidth = targetBounds.widthPx,
        targetHeight = targetBounds.heightPx,
        mappingMode = script.mappingMode,
        offsetXFraction = script.offsetXFraction,
        offsetYFraction = script.offsetYFraction,
        scaleX = script.scaleX,
        scaleY = script.scaleY,
      )
    return MappedStepGesture(
      start = start,
      end = end,
      delayBeforeMs = step.delayBeforeMs,
      durationMs = step.durationMs,
    )
  }

  @Suppress("DEPRECATION")
  fun getRealScreenBounds(context: Context): ScreenBounds {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = wm.currentWindowMetrics.bounds
      ScreenBounds(bounds.width().coerceAtLeast(1), bounds.height().coerceAtLeast(1))
    } else {
      val metrics = DisplayMetrics()
      wm.defaultDisplay.getRealMetrics(metrics)
      ScreenBounds(metrics.widthPixels.coerceAtLeast(1), metrics.heightPixels.coerceAtLeast(1))
    }
  }
}
