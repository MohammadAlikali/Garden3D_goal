package com.example

import com.example.garden3d.*
import com.example.models.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Garden3DSceneTest {

  private fun assertValidMesh(mesh: MeshData, label: String) {
    assertTrue("$label must have positive vertexCount", mesh.vertexCount > 0)
    assertEquals("$label vertexCount must be multiple of 3", 0, mesh.vertexCount % 3)
    val buf = mesh.vertexBuffer
    buf.position(0)
    val totalFloats = mesh.vertexCount * MeshData.FLOATS_PER_VERTEX
    assertTrue("$label buffer capacity mismatch", buf.capacity() >= totalFloats)
    for (i in 0 until totalFloats) {
      val v = buf.get(i)
      assertFalse("$label contains NaN at $i", v.isNaN())
      assertFalse("$label contains Infinite at $i", v.isInfinite())
    }
  }

  @Test
  fun `all 8 species x 7 stages x 4 seasons produce valid non-empty meshes`() {
    for (species in GoalSpecies.entries) {
      for (stage in GrowthStage.entries) {
        for (season in Season.entries) {
          val mesh = GardenMeshBuilder.buildGoalPlantMesh(
            species = species,
            stage = stage,
            season = season,
            seed = species.ordinal * 37 + stage.level,
            progressPercent = 50f,
          )
          assertValidMesh(mesh, "${species.name}-${stage.name}-${season.name}")
        }
      }
    }
  }

  @Test
  fun `environment meshes and graphics profiles scale cleanly`() {
    val lowProps = GardenMeshBuilder.buildEnvironmentPropsMesh(Season.SPRING, GraphicsProfile.LOW, 6)
    val medProps = GardenMeshBuilder.buildEnvironmentPropsMesh(Season.SPRING, GraphicsProfile.MEDIUM, 6)
    val highProps = GardenMeshBuilder.buildEnvironmentPropsMesh(Season.SPRING, GraphicsProfile.HIGH, 6)

    assertValidMesh(lowProps, "lowProps")
    assertValidMesh(medProps, "medProps")
    assertValidMesh(highProps, "highProps")
    assertTrue("MEDIUM props should exceed LOW props", medProps.vertexCount > lowProps.vertexCount)
    assertTrue("HIGH props should exceed MEDIUM props", highProps.vertexCount > medProps.vertexCount)

    for (season in Season.entries) {
      assertValidMesh(GardenMeshBuilder.buildTerrainMesh(season, 24), "terrain-$season")
      assertValidMesh(GardenMeshBuilder.buildWaterMesh(season), "water-$season")
      assertValidMesh(GardenMeshBuilder.buildMountainRingMesh(season), "mountains-$season")
    }
    assertValidMesh(GardenMeshBuilder.buildSkyDomeMesh(), "skyDome")
    assertValidMesh(GardenMeshBuilder.buildCloudClusterMesh(), "cloud")
    assertValidMesh(GardenMeshBuilder.buildBirdMesh(), "bird")
    assertValidMesh(GardenMeshBuilder.buildButterflyMesh(), "butterfly")
    assertValidMesh(GardenMeshBuilder.buildFishMesh(), "fish")
  }

  @Test
  fun `terrain stream and pond sit below water level with unit normals`() {
    val streamY = GardenTerrain.heightAt(GardenTerrain.streamCenterX(0f), 0f)
    val pondY = GardenTerrain.heightAt(GardenTerrain.POND_CENTER_X, GardenTerrain.POND_CENTER_Z)
    assertTrue("Stream center ($streamY) should be below water level", streamY < GardenTerrain.WATER_LEVEL)
    assertTrue("Pond center ($pondY) should be below water level", pondY < GardenTerrain.WATER_LEVEL)

    val (nx, ny, nz) = GardenTerrain.normalAt(-8f, -6f)
    val len = sqrt(nx * nx + ny * ny + nz * nz)
    assertEquals(1f, len, 0.01f)
    assertTrue("Terrain normal Y should point upward", ny > 0.5f)
  }

  @Test
  fun `atmosphere stays bounded across all hours seasons weather and all 8 themes`() {
    for (themeId in AppThemeId.entries) {
      for (hour in listOf(0f, 5.5f, 12.5f, 17.75f, 22.5f)) {
        for (season in Season.entries) {
          for (weather in WeatherMode.entries) {
            val atm = GardenAtmosphere.compute(hour, season, weather, themeId)
            assertTrue(atm.zenithR in 0f..1f && atm.zenithG in 0f..1f && atm.zenithB in 0f..1f)
            assertTrue(atm.horizonR in 0f..1f && atm.horizonG in 0f..1f && atm.horizonB in 0f..1f)
            assertTrue(atm.fogR in 0f..1f && atm.fogG in 0f..1f && atm.fogB in 0f..1f)
            assertTrue(atm.highlightR in 0f..1f && atm.highlightG in 0f..1f && atm.highlightB in 0f..1f)
            assertTrue(atm.fogDensity > 0f)
          }
        }
      }
    }
    val nightClear = GardenAtmosphere.compute(22.5f, Season.SUMMER, WeatherMode.CLEAR, AppThemeId.MIDNIGHT_GARDEN)
    val noonClear = GardenAtmosphere.compute(12.5f, Season.SUMMER, WeatherMode.CLEAR, AppThemeId.MORNING_MIST)
    assertTrue("Night clear should show stars", nightClear.starAlpha > 0.5f)
    assertEquals("Noon should hide stars", 0f, noonClear.starAlpha, 0.01f)
    assertTrue("Night should glow lanterns", nightClear.lanternGlow > 0.7f)
  }

  @Test
  fun `renderer camera bounds stay safe under extreme gestures`() {
    val renderer = GardenGLRenderer(onRenderFailure = {}, onRequestRender = {})
    renderer.orbitBy(10f, 10f)
    assertTrue(renderer.targetPitch <= 1.22f)
    renderer.orbitBy(0f, -20f)
    assertTrue(renderer.targetPitch >= 0.18f)
    renderer.zoomBy(100f)
    assertTrue(renderer.targetDistance >= 4.5f)
    renderer.zoomBy(0.001f)
    assertTrue(renderer.targetDistance <= 25f)
    renderer.panBy(50000f, 50000f)
    assertTrue(renderer.targetPanX in -14.5f..14.5f)
    assertTrue(renderer.targetPanZ in -14.5f..14.5f)
    renderer.resetCamera()
    assertEquals(14.5f, renderer.targetDistance, 0.01f)
  }

  @Test
  fun `world vertex and fragment shaders match uTime precision qualifier`() {
    for (highp in listOf(true, false)) {
      val vs = GardenShaders.worldVertexShader(highp)
      val fs = GardenShaders.worldFragmentShader(highp)
      val expectedDecl = if (highp) "uniform highp float uTime;" else "uniform mediump float uTime;"
      assertTrue("VS missing $expectedDecl", vs.contains(expectedDecl))
      assertTrue("FS missing $expectedDecl", fs.contains(expectedDecl))
    }
  }
}
