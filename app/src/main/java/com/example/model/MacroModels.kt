package com.example.model

enum class StepActionType {
  TAP,
  SWIPE,
}

enum class ScreenOrientationMode(val labelVi: String) {
  LANDSCAPE("Ngang (Game)"),
  PORTRAIT("Dọc"),
  AUTO("Tự động"),
}

enum class AspectMappingMode(val labelVi: String, val descriptionVi: String) {
  STRETCH(
    labelVi = "Co giãn toàn màn hình",
    descriptionVi = "Khớp theo % chiều rộng và chiều cao màn hình đích.",
  ),
  ASPECT_FIT(
    labelVi = "Giữ tỉ lệ video (Fit)",
    descriptionVi = "Giữ nguyên tỉ lệ khung hình video gốc, căn giữa màn hình.",
  ),
  ASPECT_FILL(
    labelVi = "Phủ đầy màn hình (Crop)",
    descriptionVi = "Phóng vừa cạnh dài của màn hình theo tỉ lệ gốc.",
  ),
}

data class MacroStep(
  val id: Long = 0L,
  val scriptId: Long = 0L,
  val orderIndex: Int,
  val label: String,
  val actionType: StepActionType = StepActionType.TAP,
  val startX: Float,
  val startY: Float,
  val endX: Float = startX,
  val endY: Float = startY,
  val videoTimestampMs: Long = 0L,
  val delayBeforeMs: Long = 600L,
  val durationMs: Long = 70L,
)

data class MacroScript(
  val id: Long = 0L,
  val name: String,
  val description: String = "",
  val videoUri: String? = null,
  val sourceWidth: Int = 1920,
  val sourceHeight: Int = 1080,
  val orientationMode: ScreenOrientationMode = ScreenOrientationMode.LANDSCAPE,
  val mappingMode: AspectMappingMode = AspectMappingMode.STRETCH,
  val offsetXFraction: Float = 0f,
  val offsetYFraction: Float = 0f,
  val scaleX: Float = 1f,
  val scaleY: Float = 1f,
  val repeatCount: Int = 1,
  val loopIntervalMs: Long = 2000L,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isPreset: Boolean = false,
)

data class MacroScriptWithSteps(
  val script: MacroScript,
  val steps: List<MacroStep>,
) {
  val totalEstimatedDurationMs: Long
    get() = steps.sumOf { it.delayBeforeMs + it.durationMs }
}
