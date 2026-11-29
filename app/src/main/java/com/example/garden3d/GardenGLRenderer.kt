package com.example.garden3d

import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log
import com.example.models.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.*
import kotlin.random.Random

class GardenGLRenderer(
  private val onRenderFailure: () -> Unit,
  private val onRequestRender: () -> Unit,
) {

  private data class GpuMesh(val vboId: Int, val vertexCount: Int)

  private data class PlantRenderMesh(
    val node: GardenPlantNode,
    val gpuMesh: GpuMesh,
  )

  private data class WeatherParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var speedY: Float,
    var driftX: Float,
  )

  // Camera state (volatile for touch thread -> GL thread)
  @Volatile var targetYaw = 0.65f
  @Volatile var targetPitch = 0.44f
  @Volatile var targetDistance = 14.5f
  @Volatile var targetPanX = 0f
  @Volatile var targetPanZ = 0f

  private var curYaw = 0.65f
  private var curPitch = 0.44f
  private var curDistance = 14.5f
  private var curPanX = 0f
  private var curPanZ = 0f

  @Volatile var viewportWidth = 1080
  @Volatile var viewportHeight = 1920
  @Volatile var selectedGoalId: Long? = null

  private val matrixLock = Any()
  private val viewMatrix = FloatArray(16)
  private val projMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private val vpSnapshot = FloatArray(16)
  private val modelMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)

  private var sceneState = GardenSceneState()
  private var pendingSceneState: GardenSceneState? = null
  private var dirtyStaticScene = true
  private var dirtyPlants = true

  // Programs & Uniforms
  private var worldProgram = 0
  private var uMvpLoc = -1
  private var uModelLoc = -1
  private var uCameraPosLoc = -1
  private var uSunDirLoc = -1
  private var uSunColorLoc = -1
  private var uAmbSkyColorLoc = -1
  private var uAmbGroundColorLoc = -1
  private var uSkyHorizonLoc = -1
  private var uFogColorLoc = -1
  private var uFogDensityLoc = -1
  private var uTimeLoc = -1
  private var uWindStrengthLoc = -1
  private var uAnimModeLoc = -1
  private var uAnimPhaseLoc = -1
  private var uWaterModeLoc = -1
  private var uHighlightLoc = -1
  private var uHighlightColorLoc = -1
  private var uUnlitMixLoc = -1
  private var uAlphaLoc = -1

  private var skyProgram = 0
  private var sMvpLoc = -1
  private var sSkyZenithLoc = -1
  private var sSkyHorizonLoc = -1
  private var sSunDirLoc = -1
  private var sSunColorLoc = -1
  private var sSunAlphaLoc = -1

  private var particleProgram = 0
  private var pVpLoc = -1
  private var pColorLoc = -1
  private var pPointSizeLoc = -1
  private var pShapeModeLoc = -1

  // GPU VBO Meshes
  private var skyDomeMesh: GpuMesh? = null
  private var sunOrbMesh: GpuMesh? = null
  private var moonOrbMesh: GpuMesh? = null
  private var cloudMeshA: GpuMesh? = null
  private var cloudMeshB: GpuMesh? = null
  private var terrainMesh: GpuMesh? = null
  private var waterMesh: GpuMesh? = null
  private var mountainMesh: GpuMesh? = null
  private var propsMesh: GpuMesh? = null
  private var birdMesh: GpuMesh? = null
  private var butterflyMesh: GpuMesh? = null
  private var fishMesh: GpuMesh? = null
  private var plantMeshes: List<PlantRenderMesh> = emptyList()

  // Weather, Fireflies & Night Stars
  private val particles = ArrayList<WeatherParticle>(260)
  private var particleBuffer: FloatBuffer? = null
  private var particleVboId = 0

  private var starBuffer: FloatBuffer? = null
  private var starVboId = 0
  private val starCount = 110

  private var startTimeNanos = System.nanoTime()
  private var lastFrameNanos = System.nanoTime()
  private var loggedFrameError = false

  @Synchronized
  fun updateSceneState(newState: GardenSceneState) {
    if (newState.season != sceneState.season ||
      newState.graphicsProfile != sceneState.graphicsProfile ||
      newState.memoryMarkerCount != sceneState.memoryMarkerCount
    ) {
      dirtyStaticScene = true
    }
    if (newState.plants != sceneState.plants || newState.season != sceneState.season) {
      dirtyPlants = true
    }
    pendingSceneState = newState
    onRequestRender()
  }

  fun resetCamera() {
    targetYaw = 0.65f
    targetPitch = 0.44f
    targetDistance = 14.5f
    targetPanX = 0f
    targetPanZ = 0f
    onRequestRender()
  }

  fun focusOn(x: Float, z: Float) {
    targetPanX = x.coerceIn(-14.5f, 14.5f)
    targetPanZ = z.coerceIn(-14.5f, 14.5f)
    targetDistance = 7.4f
    targetPitch = 0.36f
    onRequestRender()
  }

  fun orbitBy(deltaYaw: Float, deltaPitch: Float) {
    targetYaw += deltaYaw
    targetPitch = (targetPitch + deltaPitch).coerceIn(0.18f, 1.22f)
    onRequestRender()
  }

  fun zoomBy(scaleFactor: Float) {
    targetDistance = (targetDistance / scaleFactor).coerceIn(4.5f, 25f)
    onRequestRender()
  }

  fun panBy(dxScreen: Float, dyScreen: Float) {
    val speed = curDistance * 0.0018f
    val sinY = sin(curYaw)
    val cosY = cos(curYaw)
    targetPanX = (targetPanX - (cosY * dxScreen + sinY * dyScreen) * speed).coerceIn(-14.5f, 14.5f)
    targetPanZ = (targetPanZ - (-sinY * dxScreen + cosY * dyScreen) * speed).coerceIn(-14.5f, 14.5f)
    onRequestRender()
  }

  fun isCameraSettled(): Boolean =
    abs(targetYaw - curYaw) < 0.002f &&
      abs(targetPitch - curPitch) < 0.002f &&
      abs(targetDistance - curDistance) < 0.01f &&
      abs(targetPanX - curPanX) < 0.01f &&
      abs(targetPanZ - curPanZ) < 0.01f

  fun isCalmWeather(): Boolean = when (sceneState.weatherMode) {
    WeatherMode.CLEAR, WeatherMode.CLOUDY, WeatherMode.FOG -> true
    else -> false
  }

  fun pickPlantAt(screenX: Float, screenY: Float): GardenPlantNode? {
    val plants = sceneState.plants
    if (plants.isEmpty()) return null

    val vpCopy = FloatArray(16)
    synchronized(matrixLock) {
      System.arraycopy(vpSnapshot, 0, vpCopy, 0, 16)
    }
    val vw = viewportWidth.coerceAtLeast(1)
    val vh = viewportHeight.coerceAtLeast(1)
    val inVec = FloatArray(4)
    val outVec = FloatArray(4)

    var bestNode: GardenPlantNode? = null
    var bestDist = 115f

    for (plant in plants) {
      val baseY = GardenTerrain.heightAt(plant.worldX, plant.worldZ)
      val treeCenterOffset = when (plant.growthStage) {
        GrowthStage.SEED -> 0.2f
        GrowthStage.SPROUT -> 0.45f
        GrowthStage.YOUNG_PLANT -> 0.7f
        GrowthStage.SAPLING -> 1.1f
        GrowthStage.DEVELOPING_TREE -> 1.5f
        else -> 1.85f
      }
      inVec[0] = plant.worldX
      inVec[1] = baseY + treeCenterOffset
      inVec[2] = plant.worldZ
      inVec[3] = 1f
      Matrix.multiplyMV(outVec, 0, vpCopy, 0, inVec, 0)
      if (outVec[3] <= 0.1f) continue
      val ndcX = outVec[0] / outVec[3]
      val ndcY = outVec[1] / outVec[3]
      val px = (ndcX + 1f) * 0.5f * vw
      val py = (1f - ndcY) * 0.5f * vh
      val d = hypot(px - screenX, py - screenY)
      if (d < bestDist) {
        bestDist = d
        bestNode = plant
      }
    }
    return bestNode
  }

  fun onSurfaceCreated() {
    try {
      releaseGlResources()
      loggedFrameError = false

      val version = GLES20.glGetString(GLES20.GL_VERSION) ?: "unknown"
      val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "unknown"
      val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "unknown"
      val glsl = GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION) ?: "unknown"
      val fragHighp = GardenShaders.isFragmentHighpSupported()
      Log.i(TAG, "GL Surface Created | Version=$version | Vendor=$vendor | Renderer=$renderer | GLSL=$glsl | fragHighp=$fragHighp")

      GLES20.glEnable(GLES20.GL_DEPTH_TEST)
      GLES20.glDepthFunc(GLES20.GL_LEQUAL)
      GLES20.glDisable(GLES20.GL_CULL_FACE)
      GLES20.glEnable(GLES20.GL_BLEND)
      GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

      worldProgram = GardenShaders.createProgram(
        name = "WorldShader",
        vsSource = GardenShaders.worldVertexShader(fragHighp),
        fsSource = GardenShaders.worldFragmentShader(fragHighp),
        attribBindings = listOf(0 to "aPos", 1 to "aNormal", 2 to "aColor", 3 to "aSway"),
      )
      skyProgram = GardenShaders.createProgram(
        name = "SkyShader",
        vsSource = GardenShaders.SKY_VERTEX_SHADER,
        fsSource = GardenShaders.SKY_FRAGMENT_SHADER,
        attribBindings = listOf(0 to "aPos", 2 to "aColor"),
      )
      particleProgram = GardenShaders.createProgram(
        name = "ParticleShader",
        vsSource = GardenShaders.PARTICLE_VERTEX_SHADER,
        fsSource = GardenShaders.PARTICLE_FRAGMENT_SHADER,
        attribBindings = listOf(0 to "aPos"),
      )

      if (worldProgram == 0 || skyProgram == 0 || particleProgram == 0) {
        Log.e(TAG, "Shader program initialization failed (world=$worldProgram, sky=$skyProgram, particle=$particleProgram)")
        onRenderFailure()
        return
      }

      cacheUniformLocations()

      skyDomeMesh = uploadMeshToVbo("SkyDome", GardenMeshBuilder.buildSkyDomeMesh())
      sunOrbMesh = uploadMeshToVbo("SunOrb", GardenMeshBuilder.buildCelestialOrbMesh(1.0f, 0.94f, 0.72f))
      moonOrbMesh = uploadMeshToVbo("MoonOrb", GardenMeshBuilder.buildCelestialOrbMesh(0.88f, 0.92f, 1.0f))
      cloudMeshA = uploadMeshToVbo("CloudA", GardenMeshBuilder.buildCloudClusterMesh(77))
      cloudMeshB = uploadMeshToVbo("CloudB", GardenMeshBuilder.buildCloudClusterMesh(131))
      birdMesh = uploadMeshToVbo("Bird", GardenMeshBuilder.buildBirdMesh())
      butterflyMesh = uploadMeshToVbo("Butterfly", GardenMeshBuilder.buildButterflyMesh())
      fishMesh = uploadMeshToVbo("Fish", GardenMeshBuilder.buildFishMesh())

      initParticles()
      initStarfield()
      dirtyStaticScene = true
      dirtyPlants = true

      Log.i(TAG, "Core GL programs & base VBOs ready")
    } catch (t: Throwable) {
      Log.e(TAG, "Exception in onSurfaceCreated", t)
      onRenderFailure()
    }
  }

  private fun cacheUniformLocations() {
    uMvpLoc = GLES20.glGetUniformLocation(worldProgram, "uMvp")
    uModelLoc = GLES20.glGetUniformLocation(worldProgram, "uModel")
    uCameraPosLoc = GLES20.glGetUniformLocation(worldProgram, "uCameraPos")
    uSunDirLoc = GLES20.glGetUniformLocation(worldProgram, "uSunDir")
    uSunColorLoc = GLES20.glGetUniformLocation(worldProgram, "uSunColor")
    uAmbSkyColorLoc = GLES20.glGetUniformLocation(worldProgram, "uAmbSkyColor")
    uAmbGroundColorLoc = GLES20.glGetUniformLocation(worldProgram, "uAmbGroundColor")
    uSkyHorizonLoc = GLES20.glGetUniformLocation(worldProgram, "uSkyHorizon")
    uFogColorLoc = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
    uFogDensityLoc = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
    uTimeLoc = GLES20.glGetUniformLocation(worldProgram, "uTime")
    uWindStrengthLoc = GLES20.glGetUniformLocation(worldProgram, "uWindStrength")
    uAnimModeLoc = GLES20.glGetUniformLocation(worldProgram, "uAnimMode")
    uAnimPhaseLoc = GLES20.glGetUniformLocation(worldProgram, "uAnimPhase")
    uWaterModeLoc = GLES20.glGetUniformLocation(worldProgram, "uWaterMode")
    uHighlightLoc = GLES20.glGetUniformLocation(worldProgram, "uHighlight")
    uHighlightColorLoc = GLES20.glGetUniformLocation(worldProgram, "uHighlightColor")
    uUnlitMixLoc = GLES20.glGetUniformLocation(worldProgram, "uUnlitMix")
    uAlphaLoc = GLES20.glGetUniformLocation(worldProgram, "uAlpha")

    sMvpLoc = GLES20.glGetUniformLocation(skyProgram, "uMvp")
    sSkyZenithLoc = GLES20.glGetUniformLocation(skyProgram, "uSkyZenith")
    sSkyHorizonLoc = GLES20.glGetUniformLocation(skyProgram, "uSkyHorizon")
    sSunDirLoc = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
    sSunColorLoc = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
    sSunAlphaLoc = GLES20.glGetUniformLocation(skyProgram, "uSunAlpha")

    pVpLoc = GLES20.glGetUniformLocation(particleProgram, "uVp")
    pColorLoc = GLES20.glGetUniformLocation(particleProgram, "uColor")
    pPointSizeLoc = GLES20.glGetUniformLocation(particleProgram, "uPointSize")
    pShapeModeLoc = GLES20.glGetUniformLocation(particleProgram, "uShapeMode")
  }

  fun onSurfaceChanged(width: Int, height: Int) {
    viewportWidth = width.coerceAtLeast(1)
    viewportHeight = height.coerceAtLeast(1)
    GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
    Matrix.perspectiveM(projMatrix, 0, 46f, aspect, 0.4f, 160f)
    Log.i(TAG, "SurfaceChanged: ${viewportWidth}x${viewportHeight} (aspect=$aspect)")
  }

  fun onDrawFrame() {
    if (worldProgram == 0) return

    val nowNanos = System.nanoTime()
    val dt = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.1f)
    lastFrameNanos = nowNanos
    val timeSec = (nowNanos - startTimeNanos) / 1_000_000_000f

    synchronized(this) {
      pendingSceneState?.let {
        sceneState = it
        pendingSceneState = null
      }
    }

    if (dirtyStaticScene) {
      dirtyStaticScene = false
      rebuildStaticEnvironment()
    }
    if (dirtyPlants) {
      dirtyPlants = false
      rebuildPlantMeshes()
    }

    // Smooth camera damping with terrain collision safety
    val lerp = if (sceneState.reducedMotion) 0.55f else (dt * 7.8f).coerceIn(0.08f, 0.35f)
    curYaw += (targetYaw - curYaw) * lerp
    curPitch += (targetPitch - curPitch) * lerp
    curDistance += (targetDistance - curDistance) * lerp
    curPanX += (targetPanX - curPanX) * lerp
    curPanZ += (targetPanZ - curPanZ) * lerp

    val camX = curPanX + cos(curPitch) * sin(curYaw) * curDistance
    val camZ = curPanZ + cos(curPitch) * cos(curYaw) * curDistance
    val minCamY = GardenTerrain.heightAt(camX, camZ) + 0.65f
    val targetCenterY = GardenTerrain.heightAt(curPanX, curPanZ) + 0.95f
    val camY = max(targetCenterY + 0.35f + sin(curPitch) * curDistance, minCamY)

    Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, curPanX, targetCenterY, curPanZ, 0f, 1f, 0f)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    synchronized(matrixLock) {
      System.arraycopy(vpMatrix, 0, vpSnapshot, 0, 16)
    }

    val atm = GardenAtmosphere.compute(
      normalizedHour = sceneState.normalizedHour,
      season = sceneState.season,
      weather = sceneState.weatherMode,
      themeId = sceneState.effectiveThemeId,
    )
    GLES20.glClearColor(atm.horizonR, atm.horizonG, atm.horizonB, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    // 1. Sky Dome, Stars, Sun & Moon (behind depth buffer)
    drawSkyAndCelestials(camX, camY, camZ, atm, timeSec)

    // 2. World Shader Setup
    GLES20.glUseProgram(worldProgram)
    GLES20.glUniform3f(uCameraPosLoc, camX, camY, camZ)
    GLES20.glUniform3f(uSunDirLoc, atm.sunX, atm.sunY, atm.sunZ)
    GLES20.glUniform3f(uSunColorLoc, atm.sunR, atm.sunG, atm.sunB)
    GLES20.glUniform3f(uAmbSkyColorLoc, atm.ambSkyR, atm.ambSkyG, atm.ambSkyB)
    GLES20.glUniform3f(uAmbGroundColorLoc, atm.ambGroundR, atm.ambGroundG, atm.ambGroundB)
    GLES20.glUniform3f(uSkyHorizonLoc, atm.horizonR, atm.horizonG, atm.horizonB)
    GLES20.glUniform3f(uFogColorLoc, atm.fogR, atm.fogG, atm.fogB)
    GLES20.glUniform1f(uFogDensityLoc, atm.fogDensity)
    val animTime = if (sceneState.reducedMotion) 0f else timeSec
    GLES20.glUniform1f(uTimeLoc, animTime)
    val wind = if (sceneState.reducedMotion) 0f else when (sceneState.weatherMode) {
      WeatherMode.WINDY -> 2.1f
      WeatherMode.HEAVY_RAIN -> 1.5f
      WeatherMode.LIGHT_RAIN, WeatherMode.SNOW -> 0.9f
      else -> 0.55f
    }
    GLES20.glUniform1f(uWindStrengthLoc, wind)
    GLES20.glUniform1f(uAnimModeLoc, 0f)
    GLES20.glUniform1f(uAnimPhaseLoc, 0f)
    GLES20.glUniform1f(uWaterModeLoc, 0f)
    GLES20.glUniform1f(uHighlightLoc, 0f)
    GLES20.glUniform3f(uHighlightColorLoc, atm.highlightR, atm.highlightG, atm.highlightB)
    GLES20.glUniform1f(uUnlitMixLoc, 0f)
    GLES20.glUniform1f(uAlphaLoc, 1f)

    // 3. Drifting 3D Clouds
    drawClouds(animTime, atm)

    // 4. Mountains, Terrain, Props & Goal Trees
    Matrix.setIdentityM(modelMatrix, 0)
    mountainMesh?.let { drawGpuMesh(it) }
    terrainMesh?.let { drawGpuMesh(it) }
    propsMesh?.let { drawGpuMesh(it) }

    for (pm in plantMeshes) {
      val py = GardenTerrain.heightAt(pm.node.worldX, pm.node.worldZ) - 0.04f
      Matrix.setIdentityM(modelMatrix, 0)
      Matrix.translateM(modelMatrix, 0, pm.node.worldX, py, pm.node.worldZ)
      val isSelected = selectedGoalId == pm.node.goalId
      val pulse = if (isSelected) 0.24f + 0.08f * sin(timeSec * 4.5f) else 0f
      GLES20.glUniform1f(uHighlightLoc, pulse)
      GLES20.glUniform1f(uAnimPhaseLoc, pm.node.goalId * 0.7f)
      drawGpuMesh(pm.gpuMesh)
    }
    GLES20.glUniform1f(uHighlightLoc, 0f)
    GLES20.glUniform1f(uAnimPhaseLoc, 0f)

    // 5. Wildlife (Birds, Butterflies, Pond Fish)
    drawWildlife(animTime)

    // 6. Translucent Animated Water (stream + pond)
    GLES20.glDepthMask(false)
    GLES20.glUniform1f(uAnimModeLoc, 3f)
    GLES20.glUniform1f(uWaterModeLoc, 1f)
    Matrix.setIdentityM(modelMatrix, 0)
    waterMesh?.let { drawGpuMesh(it) }
    GLES20.glUniform1f(uWaterModeLoc, 0f)
    GLES20.glUniform1f(uAnimModeLoc, 0f)

    // 7. Weather, Seasonal Petals/Leaves & Dusk Fireflies
    if (!sceneState.reducedMotion) {
      drawWeatherParticles(dt, animTime, atm)
    }
    GLES20.glDepthMask(true)

    if (!loggedFrameError) {
      val err = GardenShaders.checkGlError("onDrawFrame")
      if (err != GLES20.GL_NO_ERROR) loggedFrameError = true
    }
  }

  private fun rebuildStaticEnvironment() {
    val gridRes = when (sceneState.graphicsProfile) {
      GraphicsProfile.LOW -> 34
      GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> 52
      GraphicsProfile.HIGH -> 70
    }
    deleteGpuMesh(terrainMesh)
    deleteGpuMesh(mountainMesh)
    deleteGpuMesh(propsMesh)
    deleteGpuMesh(waterMesh)

    terrainMesh = uploadMeshToVbo("Terrain", GardenMeshBuilder.buildTerrainMesh(sceneState.season, gridRes))
    mountainMesh = uploadMeshToVbo("Mountains", GardenMeshBuilder.buildMountainRingMesh(sceneState.season))
    propsMesh = uploadMeshToVbo(
      "Props",
      GardenMeshBuilder.buildEnvironmentPropsMesh(
        sceneState.season,
        sceneState.graphicsProfile,
        sceneState.memoryMarkerCount,
      ),
    )
    waterMesh = uploadMeshToVbo("Water", GardenMeshBuilder.buildWaterMesh(sceneState.season))

    Log.i(
      TAG,
      "Rebuilt environment: season=${sceneState.season}, profile=${sceneState.graphicsProfile}, " +
        "terrainVerts=${terrainMesh?.vertexCount}, mountainVerts=${mountainMesh?.vertexCount}, " +
        "propsVerts=${propsMesh?.vertexCount}, waterVerts=${waterMesh?.vertexCount}",
    )
  }

  private fun rebuildPlantMeshes() {
    plantMeshes.forEach { deleteGpuMesh(it.gpuMesh) }
    plantMeshes = sceneState.plants.map { node ->
      val mesh = GardenMeshBuilder.buildGoalPlantMesh(
        species = node.species,
        stage = node.growthStage,
        season = sceneState.season,
        seed = node.goalId.toInt() * 31,
        progressPercent = node.progressPercent,
      )
      PlantRenderMesh(node, uploadMeshToVbo("Plant_${node.goalId}", mesh))
    }
    Log.i(TAG, "Rebuilt ${plantMeshes.size} goal plant VBO meshes")
  }

  private fun drawSkyAndCelestials(
    camX: Float, camY: Float, camZ: Float,
    atm: AtmosphereState,
    timeSec: Float,
  ) {
    GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    GLES20.glDepthMask(false)

    // Sky dome centered on camera
    skyDomeMesh?.let { dome ->
      GLES20.glUseProgram(skyProgram)
      Matrix.setIdentityM(modelMatrix, 0)
      Matrix.translateM(modelMatrix, 0, camX, camY - 3.5f, camZ)
      Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
      GLES20.glUniformMatrix4fv(sMvpLoc, 1, false, mvpMatrix, 0)
      GLES20.glUniform3f(sSkyZenithLoc, atm.zenithR, atm.zenithG, atm.zenithB)
      GLES20.glUniform3f(sSkyHorizonLoc, atm.horizonR, atm.horizonG, atm.horizonB)
      GLES20.glUniform3f(sSunDirLoc, atm.sunX, atm.sunY, atm.sunZ)
      GLES20.glUniform3f(sSunColorLoc, atm.sunR, atm.sunG, atm.sunB)
      GLES20.glUniform1f(sSunAlphaLoc, atm.sunAlpha)

      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dome.vboId)
      GLES20.glEnableVertexAttribArray(0)
      GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 0)
      GLES20.glEnableVertexAttribArray(2)
      GLES20.glVertexAttribPointer(2, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 24)
      GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, dome.vertexCount)
      GLES20.glDisableVertexAttribArray(0)
      GLES20.glDisableVertexAttribArray(2)
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    // Night Starfield
    if (atm.starAlpha > 0.03f && starVboId != 0) {
      GLES20.glUseProgram(particleProgram)
      Matrix.setIdentityM(modelMatrix, 0)
      Matrix.translateM(modelMatrix, 0, camX, camY, camZ)
      Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
      GLES20.glUniformMatrix4fv(pVpLoc, 1, false, mvpMatrix, 0)
      val twinkle = 0.82f + 0.18f * sin(timeSec * 1.9f)
      GLES20.glUniform4f(pColorLoc, 0.94f, 0.96f, 1.0f, atm.starAlpha * twinkle)
      GLES20.glUniform1f(pPointSizeLoc, 4.5f)
      GLES20.glUniform1f(pShapeModeLoc, 0f)

      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, starVboId)
      GLES20.glEnableVertexAttribArray(0)
      GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, 12, 0)
      GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)
      GLES20.glDisableVertexAttribArray(0)
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    // Sun & Moon Orbs using worldProgram in unlit sky mode
    if (atm.sunAlpha > 0.04f || atm.moonAlpha > 0.04f) {
      GLES20.glUseProgram(worldProgram)
      GLES20.glUniform3f(uCameraPosLoc, camX, camY, camZ)
      GLES20.glUniform3f(uSunDirLoc, atm.sunX, atm.sunY, atm.sunZ)
      GLES20.glUniform3f(uSunColorLoc, atm.sunR, atm.sunG, atm.sunB)
      GLES20.glUniform3f(uAmbSkyColorLoc, 1f, 1f, 1f)
      GLES20.glUniform3f(uAmbGroundColorLoc, 1f, 1f, 1f)
      GLES20.glUniform3f(uFogColorLoc, atm.fogR, atm.fogG, atm.fogB)
      GLES20.glUniform1f(uFogDensityLoc, 0f)
      GLES20.glUniform1f(uWaterModeLoc, 0f)
      GLES20.glUniform1f(uAnimModeLoc, 0f)
      GLES20.glUniform1f(uHighlightLoc, 0f)
      GLES20.glUniform1f(uUnlitMixLoc, 1f)

      if (atm.sunAlpha > 0.04f) {
        sunOrbMesh?.let { orb ->
          GLES20.glUniform1f(uAlphaLoc, atm.sunAlpha)
          Matrix.setIdentityM(modelMatrix, 0)
          Matrix.translateM(modelMatrix, 0, camX + atm.sunX * 62f, camY + atm.sunY * 62f, camZ + atm.sunZ * 62f)
          Matrix.scaleM(modelMatrix, 0, 2.5f, 2.5f, 2.5f)
          drawGpuMesh(orb)
        }
      }
      if (atm.moonAlpha > 0.05f) {
        moonOrbMesh?.let { orb ->
          GLES20.glUniform1f(uAlphaLoc, atm.moonAlpha)
          Matrix.setIdentityM(modelMatrix, 0)
          Matrix.translateM(modelMatrix, 0, camX - atm.sunX * 56f, camY + max(atm.sunY, 0.35f) * 52f, camZ - atm.sunZ * 56f)
          Matrix.scaleM(modelMatrix, 0, 1.85f, 1.85f, 1.85f)
          drawGpuMesh(orb)
        }
      }
      GLES20.glUniform1f(uUnlitMixLoc, 0f)
      GLES20.glUniform1f(uAlphaLoc, 1f)
    }

    GLES20.glDepthMask(true)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
  }

  private fun drawClouds(animTime: Float, atm: AtmosphereState) {
    val baseCount = when (sceneState.graphicsProfile) {
      GraphicsProfile.LOW -> 5
      GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> 9
      GraphicsProfile.HIGH -> 13
    }
    val cloudCount = when (sceneState.weatherMode) {
      WeatherMode.CLOUDY, WeatherMode.LIGHT_RAIN, WeatherMode.HEAVY_RAIN, WeatherMode.SNOW -> baseCount + 4
      else -> baseCount
    }
    GLES20.glUniform1f(uUnlitMixLoc, 0.05f)
    GLES20.glUniform1f(uAlphaLoc, atm.cloudAlpha)
    GLES20.glUniform3f(uSunColorLoc, atm.cloudR, atm.cloudG, atm.cloudB)

    for (i in 0 until cloudCount) {
      val mesh = if (i % 2 == 0) cloudMeshA else cloudMeshB
      mesh?.let {
        val driftSpeed = if (sceneState.weatherMode == WeatherMode.WINDY) 0.55f else 0.18f
        val xRaw = ((i * 9.7f + animTime * driftSpeed) % 72f) - 36f
        val z = -26f + ((i * 11.3f) % 52f)
        val y = 13.5f + (i % 4) * 1.4f
        val sc = 1.05f + (i % 3) * 0.42f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, xRaw, y, z)
        Matrix.scaleM(modelMatrix, 0, sc * 1.25f, sc * 0.85f, sc)
        drawGpuMesh(it)
      }
    }

    GLES20.glUniform3f(uSunColorLoc, atm.sunR, atm.sunG, atm.sunB)
    GLES20.glUniform1f(uUnlitMixLoc, 0f)
    GLES20.glUniform1f(uAlphaLoc, 1f)
  }

  private fun drawWildlife(animTime: Float) {
    val birdCount = when (sceneState.graphicsProfile) {
      GraphicsProfile.LOW -> 2
      GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> 4
      GraphicsProfile.HIGH -> 7
    }
    GLES20.glUniform1f(uAnimModeLoc, 1f)
    birdMesh?.let { mesh ->
      for (i in 0 until birdCount) {
        val phase = animTime * (0.34f + i * 0.045f) + i * 1.45f
        val radius = 5.5f + (i % 3) * 3.8f
        val bx = cos(phase) * radius
        val bz = sin(phase) * radius
        val by = 4.2f + sin(phase * 2.1f) * 0.72f + (i % 2) * 1.05f
        val headingDeg = ((-phase * 180f / PI.toFloat()) + 180f)
        GLES20.glUniform1f(uAnimPhaseLoc, i * 1.1f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bx, by, bz)
        Matrix.rotateM(modelMatrix, 0, headingDeg, 0f, 1f, 0f)
        drawGpuMesh(mesh)
      }
    }

    if (sceneState.season != Season.WINTER && sceneState.weatherMode != WeatherMode.HEAVY_RAIN) {
      val butterflyCount = when (sceneState.graphicsProfile) {
        GraphicsProfile.LOW -> 2
        GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> 5
        GraphicsProfile.HIGH -> 9
      }
      butterflyMesh?.let { mesh ->
        for (i in 0 until butterflyCount) {
          val phase = animTime * 0.92f + i * 2.15f
          val cx = (i - butterflyCount * 0.5f) * 2.2f + sin(phase) * 1.5f
          val cz = cos(phase * 0.72f) * 3.4f
          val cy = GardenTerrain.heightAt(cx, cz) + 0.78f + sin(phase * 3.2f) * 0.28f
          GLES20.glUniform1f(uAnimPhaseLoc, i * 1.7f)
          Matrix.setIdentityM(modelMatrix, 0)
          Matrix.translateM(modelMatrix, 0, cx, cy, cz)
          Matrix.rotateM(modelMatrix, 0, (-phase * 57.3f), 0f, 1f, 0f)
          drawGpuMesh(mesh)
        }
      }
    }

    // Pond Fish swimming gracefully in pond
    GLES20.glUniform1f(uAnimModeLoc, 2f)
    fishMesh?.let { mesh ->
      val fishCount = if (sceneState.graphicsProfile == GraphicsProfile.LOW) 2 else 5
      for (i in 0 until fishCount) {
        val phase = animTime * (0.52f + i * 0.05f) + i * 1.3f
        val r = 1.1f + (i % 3) * 0.48f
        val fx = GardenTerrain.POND_CENTER_X + cos(phase) * r
        val fz = GardenTerrain.POND_CENTER_Z + sin(phase) * r * 0.85f
        val fy = GardenTerrain.WATER_LEVEL - 0.14f
        GLES20.glUniform1f(uAnimPhaseLoc, i * 1.5f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, fx, fy, fz)
        Matrix.rotateM(modelMatrix, 0, (-phase * 57.3f) + 180f, 0f, 1f, 0f)
        drawGpuMesh(mesh)
      }
    }
    GLES20.glUniform1f(uAnimModeLoc, 0f)
    GLES20.glUniform1f(uAnimPhaseLoc, 0f)
  }

  private fun initParticles() {
    particles.clear()
    val rng = Random(123)
    repeat(260) {
      particles.add(
        WeatherParticle(
          x = (rng.nextFloat() - 0.5f) * 34f,
          y = rng.nextFloat() * 14f,
          z = (rng.nextFloat() - 0.5f) * 34f,
          speedY = 1.2f + rng.nextFloat() * 2.1f,
          driftX = (rng.nextFloat() - 0.5f) * 0.9f,
        ),
      )
    }
    val bb = ByteBuffer.allocateDirect(particles.size * 3 * 4).order(ByteOrder.nativeOrder())
    particleBuffer = bb.asFloatBuffer()
    val vbo = IntArray(1)
    GLES20.glGenBuffers(1, vbo, 0)
    particleVboId = vbo[0]
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, particleVboId)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, particles.size * 12, null, GLES20.GL_DYNAMIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun initStarfield() {
    val rng = Random(909)
    val bb = ByteBuffer.allocateDirect(starCount * 3 * 4).order(ByteOrder.nativeOrder())
    val fb = bb.asFloatBuffer()
    repeat(starCount) {
      val theta = rng.nextFloat() * 2f * PI.toFloat()
      val phi = 0.14f + rng.nextFloat() * (PI.toFloat() * 0.40f)
      val r = 68f
      fb.put(cos(phi) * cos(theta) * r)
      fb.put(sin(phi) * r)
      fb.put(cos(phi) * sin(theta) * r)
    }
    fb.position(0)
    starBuffer = fb
    val vbo = IntArray(1)
    GLES20.glGenBuffers(1, vbo, 0)
    starVboId = vbo[0]
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, starVboId)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, starCount * 12, fb, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun drawWeatherParticles(dt: Float, animTime: Float, atm: AtmosphereState) {
    val isRain = sceneState.weatherMode == WeatherMode.LIGHT_RAIN || sceneState.weatherMode == WeatherMode.HEAVY_RAIN
    val isFireflies = !isRain && atm.lanternGlow > 0.35f &&
      (sceneState.season == Season.SPRING || sceneState.season == Season.SUMMER)

    val baseCount = when {
      sceneState.weatherMode == WeatherMode.HEAVY_RAIN -> 250
      sceneState.weatherMode == WeatherMode.LIGHT_RAIN -> 130
      sceneState.weatherMode == WeatherMode.SNOW -> 180
      isFireflies -> 52
      sceneState.season == Season.SPRING -> 55
      sceneState.season == Season.AUTUMN -> 65
      sceneState.season == Season.WINTER -> 85
      else -> 0
    }
    val activeCount = when (sceneState.graphicsProfile) {
      GraphicsProfile.LOW -> baseCount / 2
      GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> (baseCount * 4) / 5
      GraphicsProfile.HIGH -> baseCount
    }
    if (activeCount <= 0 || particleVboId == 0) return

    val fb = particleBuffer ?: return
    fb.clear()

    val speedMul = when {
      isRain -> 6.2f
      isFireflies -> -0.18f // Gently floats up/hovering
      else -> 0.85f
    }
    val windMul = if (sceneState.weatherMode == WeatherMode.WINDY) 3.4f else if (isRain) 1.6f else 1.0f

    for (i in 0 until activeCount) {
      val p = particles[i]
      if (isFireflies) {
        val baseH = GardenTerrain.heightAt(p.x, p.z) + 0.6f + (i % 5) * 0.35f
        p.x += sin(animTime * 1.4f + i) * 0.008f
        p.y = baseH + sin(animTime * 2.2f + i) * 0.25f
      } else {
        p.y -= p.speedY * speedMul * dt
        p.x += p.driftX * dt * windMul
        if (p.y < -0.5f) p.y = 13.5f
        if (p.x > 17f) p.x = -17f
        if (p.x < -17f) p.x = 17f
      }
      fb.put(p.x)
      fb.put(p.y)
      fb.put(p.z)
    }
    fb.position(0)

    GLES20.glUseProgram(particleProgram)
    GLES20.glUniformMatrix4fv(pVpLoc, 1, false, vpMatrix, 0)
    when {
      isRain -> {
        GLES20.glUniform4f(pColorLoc, 0.72f, 0.86f, 0.98f, 0.68f)
        GLES20.glUniform1f(pPointSizeLoc, 14f)
        GLES20.glUniform1f(pShapeModeLoc, 1.0f)
      }
      isFireflies -> {
        GLES20.glUniform4f(pColorLoc, 0.98f, 0.92f, 0.45f, 0.88f)
        GLES20.glUniform1f(pPointSizeLoc, 10f)
        GLES20.glUniform1f(pShapeModeLoc, 0.0f)
      }
      sceneState.weatherMode == WeatherMode.SNOW || sceneState.season == Season.WINTER -> {
        GLES20.glUniform4f(pColorLoc, 0.96f, 0.98f, 1.0f, 0.90f)
        GLES20.glUniform1f(pPointSizeLoc, 11f)
        GLES20.glUniform1f(pShapeModeLoc, 0.0f)
      }
      sceneState.season == Season.SPRING -> {
        GLES20.glUniform4f(pColorLoc, 1.0f, 0.76f, 0.86f, 0.88f)
        GLES20.glUniform1f(pPointSizeLoc, 12f)
        GLES20.glUniform1f(pShapeModeLoc, 2.0f)
      }
      else -> {
        GLES20.glUniform4f(pColorLoc, 0.92f, 0.54f, 0.18f, 0.88f)
        GLES20.glUniform1f(pPointSizeLoc, 13f)
        GLES20.glUniform1f(pShapeModeLoc, 2.0f)
      }
    }

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, particleVboId)
    GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, activeCount * 12, fb)
    GLES20.glEnableVertexAttribArray(0)
    GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, 12, 0)
    GLES20.glDrawArrays(GLES20.GL_POINTS, 0, activeCount)
    GLES20.glDisableVertexAttribArray(0)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun drawGpuMesh(gpuMesh: GpuMesh) {
    if (gpuMesh.vboId == 0 || gpuMesh.vertexCount <= 0) return
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gpuMesh.vboId)
    GLES20.glEnableVertexAttribArray(0)
    GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 0)

    GLES20.glEnableVertexAttribArray(1)
    GLES20.glVertexAttribPointer(1, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 12)

    GLES20.glEnableVertexAttribArray(2)
    GLES20.glVertexAttribPointer(2, 3, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 24)

    GLES20.glEnableVertexAttribArray(3)
    GLES20.glVertexAttribPointer(3, 1, GLES20.GL_FLOAT, false, MeshData.STRIDE_BYTES, 36)

    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, gpuMesh.vertexCount)

    GLES20.glDisableVertexAttribArray(0)
    GLES20.glDisableVertexAttribArray(1)
    GLES20.glDisableVertexAttribArray(2)
    GLES20.glDisableVertexAttribArray(3)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun uploadMeshToVbo(label: String, mesh: MeshData): GpuMesh {
    val vbo = IntArray(1)
    GLES20.glGenBuffers(1, vbo, 0)
    val id = vbo[0]
    if (id == 0) {
      Log.e(TAG, "[$label] glGenBuffers failed: glError=${GLES20.glGetError()}")
      return GpuMesh(0, 0)
    }
    mesh.vertexBuffer.position(0)
    val byteSize = mesh.vertexCount * MeshData.STRIDE_BYTES
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, byteSize, mesh.vertexBuffer, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    return GpuMesh(id, mesh.vertexCount)
  }

  private fun deleteGpuMesh(mesh: GpuMesh?) {
    if (mesh != null && mesh.vboId != 0) {
      GLES20.glDeleteBuffers(1, intArrayOf(mesh.vboId), 0)
    }
  }

  fun releaseGlResources() {
    deleteGpuMesh(skyDomeMesh); skyDomeMesh = null
    deleteGpuMesh(sunOrbMesh); sunOrbMesh = null
    deleteGpuMesh(moonOrbMesh); moonOrbMesh = null
    deleteGpuMesh(cloudMeshA); cloudMeshA = null
    deleteGpuMesh(cloudMeshB); cloudMeshB = null
    deleteGpuMesh(terrainMesh); terrainMesh = null
    deleteGpuMesh(waterMesh); waterMesh = null
    deleteGpuMesh(mountainMesh); mountainMesh = null
    deleteGpuMesh(propsMesh); propsMesh = null
    deleteGpuMesh(birdMesh); birdMesh = null
    deleteGpuMesh(butterflyMesh); butterflyMesh = null
    deleteGpuMesh(fishMesh); fishMesh = null
    plantMeshes.forEach { deleteGpuMesh(it.gpuMesh) }
    plantMeshes = emptyList()

    if (particleVboId != 0) {
      GLES20.glDeleteBuffers(1, intArrayOf(particleVboId), 0)
      particleVboId = 0
    }
    if (starVboId != 0) {
      GLES20.glDeleteBuffers(1, intArrayOf(starVboId), 0)
      starVboId = 0
    }
    if (worldProgram != 0) {
      GLES20.glDeleteProgram(worldProgram)
      worldProgram = 0
    }
    if (skyProgram != 0) {
      GLES20.glDeleteProgram(skyProgram)
      skyProgram = 0
    }
    if (particleProgram != 0) {
      GLES20.glDeleteProgram(particleProgram)
      particleProgram = 0
    }
  }

  companion object {
    private const val TAG = GardenShaders.TAG
  }
}
