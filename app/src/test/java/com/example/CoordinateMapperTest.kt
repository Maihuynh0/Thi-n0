package com.example

import com.example.data.ScoutPresetFactory
import com.example.domain.CoordinateMapper
import com.example.model.AspectMappingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateMapperTest {

  @Test
  fun stretchMappingMapsCenterAndEdgesCorrectly() {
    val center =
      CoordinateMapper.mapNormalizedPoint(
        normX = 0.5f,
        normY = 0.5f,
        sourceWidth = 1280,
        sourceHeight = 590,
        targetWidth = 2400,
        targetHeight = 1080,
        mappingMode = AspectMappingMode.STRETCH,
      )
    assertEquals(1200f, center.x, 1f)
    assertEquals(540f, center.y, 1f)
  }

  @Test
  fun aspectFitPreservesSourceRatioWithLetterboxing() {
    val topLeft =
      CoordinateMapper.mapNormalizedPoint(
        normX = 0f,
        normY = 0f,
        sourceWidth = 1600,
        sourceHeight = 900,
        targetWidth = 2400,
        targetHeight = 900,
        mappingMode = AspectMappingMode.ASPECT_FIT,
      )
    // Content width is 1600 inside 2400 -> left pad is 400
    assertEquals(400f, topLeft.x, 1f)
    assertEquals(1f, topLeft.y, 1f) // clamped to >= 1f
  }

  @Test
  fun scoutPresetFromCustomCampPositionGeneratesAllSevenSteps() {
    val macro =
      ScoutPresetFactory.createScoutMacroForCampPosition(
        name = "Acc Farm 1",
        campX = 0.35f,
        campY = 0.50f,
        sourceWidth = 2400,
        sourceHeight = 1080,
      )
    assertEquals(7, macro.steps.size)
    assertEquals(0.35f, macro.steps[0].startX, 0.001f)
    assertEquals(0.50f, macro.steps[0].startY, 0.001f)
    // Spyglass icon auto-positioned directly below Scout Camp
    assertEquals(0.35f, macro.steps[1].startX, 0.001f)
    assertTrue(macro.steps[1].startY > macro.steps[0].startY)
  }

  @Test
  fun multiScoutPresetGeneratesDistinctRowsForThreeScouts() {
    val macro =
      ScoutPresetFactory.createScoutMacroForCampPosition(
        name = "3 Trinh sát",
        campX = 0.42f,
        campY = 0.48f,
        sourceWidth = 2400,
        sourceHeight = 1080,
        scoutCount = 3,
        useSeparateRowsPerScout = true,
      )
    assertEquals(21, macro.steps.size)
    // Explore button Y for Scout 1, 2, 3
    assertEquals(0.512f, macro.steps[2].startY, 0.001f)
    assertEquals(0.655f, macro.steps[9].startY, 0.001f)
    assertEquals(0.795f, macro.steps[16].startY, 0.001f)
  }
}
