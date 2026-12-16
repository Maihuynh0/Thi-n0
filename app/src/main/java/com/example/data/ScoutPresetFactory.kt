package com.example.data

import com.example.model.AspectMappingMode
import com.example.model.MacroScript
import com.example.model.MacroScriptWithSteps
import com.example.model.MacroStep
import com.example.model.ScreenOrientationMode
import com.example.model.StepActionType

object ScoutPresetFactory {

  private val scoutExploreRowYs = listOf(0.512f, 0.655f, 0.795f)

  /**
   * Preset extracted directly from the user's "Thao tác dò sương" Rise of Kingdoms video
   * (12s landscape sequence: Scout Camp -> Spyglass -> Explore -> Fog Tile -> Confirm -> Send -> Home).
   */
  fun createFogScoutPreset(scoutCount: Int = 1): MacroScriptWithSteps =
    createScoutMacroForCampPosition(
      name = "Dò sương tự động (${scoutCount.coerceIn(1, 3)} trinh sát)",
      campX = 0.615f,
      campY = 0.445f,
      sourceWidth = 1280,
      sourceHeight = 590,
      scoutCount = scoutCount,
      useSeparateRowsPerScout = true,
      isPreset = true,
    )

  /**
   * Automatically generates the complete Fog Scouting workflow for 1..3 scouts around the user's
   * chosen Scout Camp position.
   */
  fun createScoutMacroForCampPosition(
    name: String,
    campX: Float,
    campY: Float,
    sourceWidth: Int,
    sourceHeight: Int,
    scoutCount: Int = 1,
    useSeparateRowsPerScout: Boolean = true,
    existingId: Long = 0L,
    isPreset: Boolean = true,
  ): MacroScriptWithSteps {
    val now = System.currentTimeMillis()
    val safeCampX = campX.coerceIn(0.05f, 0.95f)
    val safeCampY = campY.coerceIn(0.08f, 0.85f)
    val spyglassY = (safeCampY + 0.220f).coerceAtMost(0.89f)
    val safeScouts = scoutCount.coerceIn(1, 3)

    val script =
      MacroScript(
        id = existingId,
        name = name,
        description =
          String.format(
            "Tự động dò sương %d trinh sát từ Trại (%.0f%%, %.0f%%). Không cần thiết lập thêm.",
            safeScouts,
            safeCampX * 100f,
            safeCampY * 100f,
          ),
        videoUri = null,
        sourceWidth = sourceWidth.coerceAtLeast(1),
        sourceHeight = sourceHeight.coerceAtLeast(1),
        orientationMode = ScreenOrientationMode.LANDSCAPE,
        mappingMode = AspectMappingMode.STRETCH,
        offsetXFraction = 0f,
        offsetYFraction = 0f,
        scaleX = 1f,
        scaleY = 1f,
        repeatCount = 1,
        loopIntervalMs = 2000L,
        createdAt = now,
        updatedAt = now,
        isPreset = isPreset,
      )

    val steps = mutableListOf<MacroStep>()
    var order = 0
    for (scoutIdx in 0 until safeScouts) {
      val scoutNum = scoutIdx + 1
      val prefix = if (safeScouts > 1) "[TS$scoutNum] " else ""
      val exploreRowY =
        if (useSeparateRowsPerScout) {
          scoutExploreRowYs.getOrElse(scoutIdx) { scoutExploreRowYs.last() }
        } else {
          scoutExploreRowYs.first()
        }

      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Chạm Trại trinh sát",
          actionType = StepActionType.TAP,
          startX = safeCampX,
          startY = safeCampY,
          videoTimestampMs = 400L,
          delayBeforeMs = if (scoutIdx == 0) 400L else 900L,
          durationMs = 70L,
        )
      )
      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Mở biểu tượng Trinh sát",
          actionType = StepActionType.TAP,
          startX = safeCampX,
          startY = spyglassY,
          videoTimestampMs = 1100L,
          delayBeforeMs = 800L,
          durationMs = 70L,
        )
      )
      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Chạm nút Thăm dò (Dòng #$scoutNum)",
          actionType = StepActionType.TAP,
          startX = 0.708f,
          startY = exploreRowY,
          videoTimestampMs = 2300L,
          delayBeforeMs = 1100L,
          durationMs = 70L,
        )
      )
      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Chọn vùng sương trung tâm",
          actionType = StepActionType.TAP,
          startX = 0.500f,
          startY = 0.450f,
          videoTimestampMs = 5200L,
          delayBeforeMs = 1600L,
          durationMs = 70L,
        )
      )
      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Xác nhận Thăm dò ô sương",
          actionType = StepActionType.TAP,
          startX = 0.500f,
          startY = 0.785f,
          videoTimestampMs = 6000L,
          delayBeforeMs = 800L,
          durationMs = 70L,
        )
      )
      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Chạm nút Gửi trinh sát",
          actionType = StepActionType.TAP,
          startX = 0.762f,
          startY = 0.252f,
          videoTimestampMs = 7000L,
          delayBeforeMs = 1000L,
          durationMs = 70L,
        )
      )
      steps.add(
        MacroStep(
          orderIndex = order++,
          label = "${prefix}Về lại thành phố",
          actionType = StepActionType.TAP,
          startX = 0.052f,
          startY = 0.870f,
          videoTimestampMs = 10000L,
          delayBeforeMs = 2200L,
          durationMs = 70L,
        )
      )
    }

    return MacroScriptWithSteps(script = script, steps = steps)
  }
}
