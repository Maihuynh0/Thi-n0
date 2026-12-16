package com.example.data

import com.example.model.AspectMappingMode
import com.example.model.MacroScript
import com.example.model.MacroScriptWithSteps
import com.example.model.MacroStep
import com.example.model.ScreenOrientationMode
import com.example.model.StepActionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class MacroRepository(private val macroDao: MacroDao) {
  val allScriptsWithSteps: Flow<List<MacroScriptWithSteps>> =
    macroDao.observeAllScriptsWithSteps().map { list -> list.map { it.toDomain() } }

  suspend fun ensureDefaultPresetSeeded() {
    if (macroDao.getScriptCount() == 0) {
      val preset = ScoutPresetFactory.createFogScoutPreset()
      saveScriptWithSteps(preset.script, preset.steps)
    }
  }

  suspend fun restoreScoutPreset(): Long {
    val preset = ScoutPresetFactory.createFogScoutPreset()
    return saveScriptWithSteps(preset.script, preset.steps)
  }

  suspend fun getScriptById(id: Long): MacroScriptWithSteps? =
    macroDao.getScriptWithStepsById(id)?.toDomain()

  suspend fun saveScriptWithSteps(script: MacroScript, steps: List<MacroStep>): Long {
    val updated = script.copy(updatedAt = System.currentTimeMillis())
    return macroDao.upsertScriptWithSteps(
      script = updated.toEntity(),
      steps = steps.mapIndexed { idx, s -> s.copy(orderIndex = idx).toEntity() },
    )
  }

  suspend fun deleteScript(scriptId: Long) {
    macroDao.deleteScriptById(scriptId)
  }

  fun exportToJson(item: MacroScriptWithSteps): String {
    val root = JSONObject()
    val s = item.script
    root.put("version", 1)
    root.put("name", s.name)
    root.put("description", s.description)
    root.put("sourceWidth", s.sourceWidth)
    root.put("sourceHeight", s.sourceHeight)
    root.put("orientationMode", s.orientationMode.name)
    root.put("mappingMode", s.mappingMode.name)
    root.put("offsetXFraction", s.offsetXFraction.toDouble())
    root.put("offsetYFraction", s.offsetYFraction.toDouble())
    root.put("scaleX", s.scaleX.toDouble())
    root.put("scaleY", s.scaleY.toDouble())
    root.put("repeatCount", s.repeatCount)
    root.put("loopIntervalMs", s.loopIntervalMs)

    val stepsArray = JSONArray()
    item.steps.forEachIndexed { idx, step ->
      val obj = JSONObject()
      obj.put("orderIndex", idx)
      obj.put("label", step.label)
      obj.put("actionType", step.actionType.name)
      obj.put("startX", step.startX.toDouble())
      obj.put("startY", step.startY.toDouble())
      obj.put("endX", step.endX.toDouble())
      obj.put("endY", step.endY.toDouble())
      obj.put("videoTimestampMs", step.videoTimestampMs)
      obj.put("delayBeforeMs", step.delayBeforeMs)
      obj.put("durationMs", step.durationMs)
      stepsArray.put(obj)
    }
    root.put("steps", stepsArray)
    return root.toString(2)
  }

  fun importFromJson(jsonText: String): MacroScriptWithSteps {
    val root = JSONObject(jsonText)
    val now = System.currentTimeMillis()
    val script =
      MacroScript(
        name = root.optString("name", "Kịch bản nhập từ JSON"),
        description = root.optString("description", ""),
        videoUri = null,
        sourceWidth = root.optInt("sourceWidth", 1920).coerceAtLeast(1),
        sourceHeight = root.optInt("sourceHeight", 1080).coerceAtLeast(1),
        orientationMode =
          runCatching { ScreenOrientationMode.valueOf(root.optString("orientationMode")) }
            .getOrDefault(ScreenOrientationMode.LANDSCAPE),
        mappingMode =
          runCatching { AspectMappingMode.valueOf(root.optString("mappingMode")) }
            .getOrDefault(AspectMappingMode.STRETCH),
        offsetXFraction = root.optDouble("offsetXFraction", 0.0).toFloat(),
        offsetYFraction = root.optDouble("offsetYFraction", 0.0).toFloat(),
        scaleX = root.optDouble("scaleX", 1.0).toFloat().coerceIn(0.5f, 1.5f),
        scaleY = root.optDouble("scaleY", 1.0).toFloat().coerceIn(0.5f, 1.5f),
        repeatCount = root.optInt("repeatCount", 1).coerceIn(0, 999),
        loopIntervalMs = root.optLong("loopIntervalMs", 2000L).coerceAtLeast(200L),
        createdAt = now,
        updatedAt = now,
        isPreset = false,
      )
    val stepsJson = root.optJSONArray("steps") ?: JSONArray()
    val steps = buildList {
      for (i in 0 until stepsJson.length()) {
        val obj = stepsJson.getJSONObject(i)
        val sx = obj.optDouble("startX", 0.5).toFloat().coerceIn(0f, 1f)
        val sy = obj.optDouble("startY", 0.5).toFloat().coerceIn(0f, 1f)
        add(
          MacroStep(
            orderIndex = i,
            label = obj.optString("label", "Bước ${i + 1}"),
            actionType =
              runCatching { StepActionType.valueOf(obj.optString("actionType")) }
                .getOrDefault(StepActionType.TAP),
            startX = sx,
            startY = sy,
            endX = obj.optDouble("endX", sx.toDouble()).toFloat().coerceIn(0f, 1f),
            endY = obj.optDouble("endY", sy.toDouble()).toFloat().coerceIn(0f, 1f),
            videoTimestampMs = obj.optLong("videoTimestampMs", 0L).coerceAtLeast(0L),
            delayBeforeMs = obj.optLong("delayBeforeMs", 600L).coerceAtLeast(50L),
            durationMs = obj.optLong("durationMs", 70L).coerceIn(30L, 5000L),
          )
        )
      }
    }
    return MacroScriptWithSteps(script = script, steps = steps)
  }
}
