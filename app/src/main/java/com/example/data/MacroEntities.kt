package com.example.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.model.AspectMappingMode
import com.example.model.MacroScript
import com.example.model.MacroScriptWithSteps
import com.example.model.MacroStep
import com.example.model.ScreenOrientationMode
import com.example.model.StepActionType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "macro_scripts")
data class MacroScriptEntity(
  @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val description: String,
  val videoUri: String?,
  val sourceWidth: Int,
  val sourceHeight: Int,
  val orientationMode: String,
  val mappingMode: String,
  val offsetXFraction: Float,
  val offsetYFraction: Float,
  val scaleX: Float,
  val scaleY: Float,
  val repeatCount: Int,
  val loopIntervalMs: Long,
  val createdAt: Long,
  val updatedAt: Long,
  val isPreset: Boolean,
)

@Entity(
  tableName = "macro_steps",
  foreignKeys =
    [
      ForeignKey(
        entity = MacroScriptEntity::class,
        parentColumns = ["id"],
        childColumns = ["scriptId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("scriptId")],
)
data class MacroStepEntity(
  @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val scriptId: Long,
  val orderIndex: Int,
  val label: String,
  val actionType: String,
  val startX: Float,
  val startY: Float,
  val endX: Float,
  val endY: Float,
  val videoTimestampMs: Long,
  val delayBeforeMs: Long,
  val durationMs: Long,
)

data class MacroScriptWithStepsRelation(
  @Embedded val script: MacroScriptEntity,
  @Relation(parentColumn = "id", entityColumn = "scriptId")
  val steps: List<MacroStepEntity>,
)

fun MacroScriptEntity.toDomain(): MacroScript =
  MacroScript(
    id = id,
    name = name,
    description = description,
    videoUri = videoUri,
    sourceWidth = sourceWidth,
    sourceHeight = sourceHeight,
    orientationMode =
      runCatching { ScreenOrientationMode.valueOf(orientationMode) }
        .getOrDefault(ScreenOrientationMode.LANDSCAPE),
    mappingMode =
      runCatching { AspectMappingMode.valueOf(mappingMode) }
        .getOrDefault(AspectMappingMode.STRETCH),
    offsetXFraction = offsetXFraction,
    offsetYFraction = offsetYFraction,
    scaleX = scaleX,
    scaleY = scaleY,
    repeatCount = repeatCount,
    loopIntervalMs = loopIntervalMs,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPreset = isPreset,
  )

fun MacroScript.toEntity(): MacroScriptEntity =
  MacroScriptEntity(
    id = id,
    name = name,
    description = description,
    videoUri = videoUri,
    sourceWidth = sourceWidth,
    sourceHeight = sourceHeight,
    orientationMode = orientationMode.name,
    mappingMode = mappingMode.name,
    offsetXFraction = offsetXFraction,
    offsetYFraction = offsetYFraction,
    scaleX = scaleX,
    scaleY = scaleY,
    repeatCount = repeatCount,
    loopIntervalMs = loopIntervalMs,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPreset = isPreset,
  )

fun MacroStepEntity.toDomain(): MacroStep =
  MacroStep(
    id = id,
    scriptId = scriptId,
    orderIndex = orderIndex,
    label = label,
    actionType =
      runCatching { StepActionType.valueOf(actionType) }.getOrDefault(StepActionType.TAP),
    startX = startX,
    startY = startY,
    endX = endX,
    endY = endY,
    videoTimestampMs = videoTimestampMs,
    delayBeforeMs = delayBeforeMs,
    durationMs = durationMs,
  )

fun MacroStep.toEntity(scriptIdOverride: Long = scriptId): MacroStepEntity =
  MacroStepEntity(
    id = id,
    scriptId = scriptIdOverride,
    orderIndex = orderIndex,
    label = label,
    actionType = actionType.name,
    startX = startX,
    startY = startY,
    endX = endX,
    endY = endY,
    videoTimestampMs = videoTimestampMs,
    delayBeforeMs = delayBeforeMs,
    durationMs = durationMs,
  )

fun MacroScriptWithStepsRelation.toDomain(): MacroScriptWithSteps =
  MacroScriptWithSteps(
    script = script.toDomain(),
    steps = steps.sortedBy { it.orderIndex }.map { it.toDomain() },
  )

@Dao
interface MacroDao {
  @Transaction
  @Query("SELECT * FROM macro_scripts ORDER BY updatedAt DESC")
  fun observeAllScriptsWithSteps(): Flow<List<MacroScriptWithStepsRelation>>

  @Transaction
  @Query("SELECT * FROM macro_scripts WHERE id = :id LIMIT 1")
  suspend fun getScriptWithStepsById(id: Long): MacroScriptWithStepsRelation?

  @Query("SELECT COUNT(*) FROM macro_scripts")
  suspend fun getScriptCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScript(script: MacroScriptEntity): Long

  @Update suspend fun updateScript(script: MacroScriptEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSteps(steps: List<MacroStepEntity>)

  @Query("DELETE FROM macro_steps WHERE scriptId = :scriptId")
  suspend fun deleteStepsForScript(scriptId: Long)

  @Query("DELETE FROM macro_scripts WHERE id = :scriptId")
  suspend fun deleteScriptById(scriptId: Long)

  @Transaction
  suspend fun upsertScriptWithSteps(
    script: MacroScriptEntity,
    steps: List<MacroStepEntity>,
  ): Long {
    val scriptId =
      if (script.id == 0L) {
        insertScript(script)
      } else {
        updateScript(script)
        script.id
      }
    deleteStepsForScript(scriptId)
    if (steps.isNotEmpty()) {
      insertSteps(
        steps.mapIndexed { idx, step ->
          step.copy(id = 0L, scriptId = scriptId, orderIndex = idx)
        }
      )
    }
    return scriptId
  }
}
