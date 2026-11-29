package com.example.garden3d

import com.example.models.GoalSpecies
import com.example.models.GraphicsProfile
import com.example.models.GrowthStage
import com.example.models.Season

/**
 * Facade delegating terrain, water, sky, mountain, flora, and wildlife mesh construction
 * to modular builders under [com.example.garden3d].
 */
object GardenMeshBuilder {

  fun buildTerrainMesh(season: Season, gridResolution: Int): MeshData =
    GardenEnvironmentBuilder.buildTerrainMesh(season, gridResolution)

  fun buildWaterMesh(season: Season = Season.SPRING): MeshData =
    GardenEnvironmentBuilder.buildWaterMesh(season)

  fun buildMountainRingMesh(season: Season): MeshData =
    GardenEnvironmentBuilder.buildMountainRingMesh(season)

  fun buildSkyDomeMesh(): MeshData =
    GardenEnvironmentBuilder.buildSkyDomeMesh()

  fun buildCloudClusterMesh(seed: Int = 77): MeshData =
    GardenEnvironmentBuilder.buildCloudClusterMesh(seed)

  fun buildCelestialOrbMesh(r: Float, g: Float, b: Float): MeshData =
    GardenEnvironmentBuilder.buildCelestialOrbMesh(r, g, b)

  fun buildEnvironmentPropsMesh(
    season: Season,
    profile: GraphicsProfile,
    memoryStoneCount: Int,
  ): MeshData =
    GardenFloraBuilder.buildEnvironmentPropsMesh(season, profile, memoryStoneCount)

  fun buildGoalPlantMesh(
    species: GoalSpecies,
    stage: GrowthStage,
    season: Season,
    seed: Int,
    progressPercent: Float = 50f,
  ): MeshData =
    GardenFloraBuilder.buildGoalPlantMesh(species, stage, season, seed, progressPercent)

  fun buildBirdMesh(): MeshData = GardenEnvironmentBuilder.buildBirdMesh()

  fun buildButterflyMesh(): MeshData = GardenEnvironmentBuilder.buildButterflyMesh()

  fun buildFishMesh(): MeshData = GardenEnvironmentBuilder.buildFishMesh()
}
