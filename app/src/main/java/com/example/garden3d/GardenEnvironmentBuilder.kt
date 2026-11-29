package com.example.garden3d

import com.example.models.Season
import kotlin.math.*
import kotlin.random.Random

object GardenEnvironmentBuilder {

  fun buildTerrainMesh(season: Season, gridResolution: Int): MeshData {
    val builder = MeshBuilder(gridResolution * gridResolution * 60)
    val half = 28f
    val step = (half * 2f) / gridResolution

    // Precompute smooth grid vertices (position, smooth normal, color)
    val n = gridResolution + 1
    val posX = FloatArray(n * n)
    val posY = FloatArray(n * n)
    val posZ = FloatArray(n * n)
    val norX = FloatArray(n * n)
    val norY = FloatArray(n * n)
    val norZ = FloatArray(n * n)
    val colR = FloatArray(n * n)
    val colG = FloatArray(n * n)
    val colB = FloatArray(n * n)

    for (ix in 0 until n) {
      val x = -half + ix * step
      for (iz in 0 until n) {
        val z = -half + iz * step
        val idx = ix * n + iz
        val y = GardenTerrain.heightAt(x, z)
        val (nx, ny, nz) = GardenTerrain.normalAt(x, z)
        val (r, g, b) = GardenTerrain.terrainColorAt(x, y, z, season)
        posX[idx] = x; posY[idx] = y; posZ[idx] = z
        norX[idx] = nx; norY[idx] = ny; norZ[idx] = nz
        colR[idx] = r; colG[idx] = g; colB[idx] = b
      }
    }

    fun emit(idx: Int) {
      builder.addVertex(
        posX[idx], posY[idx], posZ[idx],
        norX[idx], norY[idx], norZ[idx],
        colR[idx], colG[idx], colB[idx],
        0f,
      )
    }

    for (ix in 0 until gridResolution) {
      for (iz in 0 until gridResolution) {
        val i00 = ix * n + iz
        val i10 = (ix + 1) * n + iz
        val i11 = (ix + 1) * n + (iz + 1)
        val i01 = ix * n + (iz + 1)
        emit(i00); emit(i01); emit(i11)
        emit(i00); emit(i11); emit(i10)
      }
    }
    return builder.build()
  }

  /**
   * Subdivided animated water surface:
   * - Curved winding stream with lateral depth gradient (shallow bright edge -> deeper teal center)
   * - Multi-ring pond with shallow shoreline foam-hint -> deep sapphire-teal basin
   * - sway attribute encodes edge proximity (0.15 at center -> 1.0 at shoreline) for gentle ripple fade.
   */
  fun buildWaterMesh(season: Season): MeshData {
    val builder = MeshBuilder(6500)
    val y = GardenTerrain.WATER_LEVEL
    val winterIce = season == Season.WINTER

    val deepCol = if (winterIce) Triple(0.42f, 0.62f, 0.74f) else Triple(0.08f, 0.36f, 0.52f)
    val shallowCol = if (winterIce) Triple(0.68f, 0.80f, 0.88f) else Triple(0.24f, 0.64f, 0.74f)

    // River ribbon from z = -27.5 to 27.5 with 6 lateral subdivisions
    val segments = 68
    val latSteps = 6
    val halfW = 1.72f
    for (i in 0 until segments) {
      val z0 = -27.5f + i * (55f / segments)
      val z1 = -27.5f + (i + 1) * (55f / segments)
      val cx0 = GardenTerrain.streamCenterX(z0)
      val cx1 = GardenTerrain.streamCenterX(z1)

      for (j in 0 until latSteps) {
        val f0 = (j.toFloat() / latSteps) * 2f - 1f
        val f1 = ((j + 1).toFloat() / latSteps) * 2f - 1f
        val e0 = abs(f0)
        val e1 = abs(f1)

        val x00 = cx0 + f0 * halfW
        val x01 = cx0 + f1 * halfW
        val x10 = cx1 + f0 * halfW
        val x11 = cx1 + f1 * halfW

        val r0 = lerp(deepCol.first, shallowCol.first, e0 * e0)
        val g0 = lerp(deepCol.second, shallowCol.second, e0 * e0)
        val b0 = lerp(deepCol.third, shallowCol.third, e0 * e0)

        val r1 = lerp(deepCol.first, shallowCol.first, e1 * e1)
        val g1 = lerp(deepCol.second, shallowCol.second, e1 * e1)
        val b1 = lerp(deepCol.third, shallowCol.third, e1 * e1)

        val sw0 = 0.25f + 0.75f * (1f - e0)
        val sw1 = 0.25f + 0.75f * (1f - e1)

        builder.addVertex(x00, y, z0, 0f, 1f, 0f, r0, g0, b0, sw0)
        builder.addVertex(x01, y, z0, 0f, 1f, 0f, r1, g1, b1, sw1)
        builder.addVertex(x11, y, z1, 0f, 1f, 0f, r1, g1, b1, sw1)

        builder.addVertex(x00, y, z0, 0f, 1f, 0f, r0, g0, b0, sw0)
        builder.addVertex(x11, y, z1, 0f, 1f, 0f, r1, g1, b1, sw1)
        builder.addVertex(x10, y, z1, 0f, 1f, 0f, r0, g0, b0, sw0)
      }
    }

    // Subdivided concentric pond at (5.2, 3.5)
    val px = GardenTerrain.POND_CENTER_X
    val pz = GardenTerrain.POND_CENTER_Z
    val maxR = 3.35f
    val rings = 5
    val sectors = 28
    for (ring in 0 until rings) {
      val t0 = ring.toFloat() / rings
      val t1 = (ring + 1).toFloat() / rings
      val rad0 = t0 * maxR
      val rad1 = t1 * maxR
      val r0 = lerp(deepCol.first, shallowCol.first, t0 * t0)
      val g0 = lerp(deepCol.second, shallowCol.second, t0 * t0)
      val b0 = lerp(deepCol.third, shallowCol.third, t0 * t0)
      val r1 = lerp(deepCol.first, shallowCol.first, t1 * t1)
      val g1 = lerp(deepCol.second, shallowCol.second, t1 * t1)
      val b1 = lerp(deepCol.third, shallowCol.third, t1 * t1)
      val sw0 = 0.3f + 0.7f * (1f - t0)
      val sw1 = 0.3f + 0.7f * (1f - t1)

      for (s in 0 until sectors) {
        val a0 = (s.toFloat() / sectors) * 2f * PI.toFloat()
        val a1 = ((s + 1).toFloat() / sectors) * 2f * PI.toFloat()
        val c0 = cos(a0); val s0 = sin(a0)
        val c1 = cos(a1); val s1 = sin(a1)

        val x00 = px + c0 * rad0; val z00 = pz + s0 * rad0
        val x01 = px + c1 * rad0; val z01 = pz + s1 * rad0
        val x10 = px + c0 * rad1; val z10 = pz + s0 * rad1
        val x11 = px + c1 * rad1; val z11 = pz + s1 * rad1

        if (ring == 0) {
          builder.addVertex(px, y + 0.01f, pz, 0f, 1f, 0f, r0, g0, b0, sw0)
          builder.addVertex(x10, y + 0.01f, z10, 0f, 1f, 0f, r1, g1, b1, sw1)
          builder.addVertex(x11, y + 0.01f, z11, 0f, 1f, 0f, r1, g1, b1, sw1)
        } else {
          builder.addVertex(x00, y + 0.01f, z00, 0f, 1f, 0f, r0, g0, b0, sw0)
          builder.addVertex(x10, y + 0.01f, z10, 0f, 1f, 0f, r1, g1, b1, sw1)
          builder.addVertex(x11, y + 0.01f, z11, 0f, 1f, 0f, r1, g1, b1, sw1)

          builder.addVertex(x00, y + 0.01f, z00, 0f, 1f, 0f, r0, g0, b0, sw0)
          builder.addVertex(x11, y + 0.01f, z11, 0f, 1f, 0f, r1, g1, b1, sw1)
          builder.addVertex(x01, y + 0.01f, z01, 0f, 1f, 0f, r0, g0, b0, sw0)
        }
      }
    }

    return builder.build()
  }

  /**
   * Multi-layered forest-covered foothills + distant alpine peaks with snow caps.
   */
  fun buildMountainRingMesh(season: Season): MeshData {
    val builder = MeshBuilder(6000)

    val (forestR, forestG, forestB) = when (season) {
      Season.SPRING -> Triple(0.20f, 0.44f, 0.28f)
      Season.SUMMER -> Triple(0.16f, 0.38f, 0.24f)
      Season.AUTUMN -> Triple(0.46f, 0.34f, 0.20f)
      Season.WINTER -> Triple(0.55f, 0.64f, 0.72f)
    }
    val (rockR, rockG, rockB) = when (season) {
      Season.SPRING -> Triple(0.38f, 0.46f, 0.50f)
      Season.SUMMER -> Triple(0.36f, 0.44f, 0.48f)
      Season.AUTUMN -> Triple(0.44f, 0.40f, 0.42f)
      Season.WINTER -> Triple(0.68f, 0.76f, 0.84f)
    }
    val capR = if (season == Season.SUMMER) 0.72f else 0.90f
    val capG = if (season == Season.SUMMER) 0.77f else 0.93f
    val capB = if (season == Season.SUMMER) 0.82f else 0.98f

    // Layer 1: Forested foothill ridge (R = 26..36)
    val foothills = 40
    val footInner = 26.5f
    val footPeakR = 32.5f
    for (i in 0 until foothills) {
      val a0 = (i.toFloat() / foothills) * 2f * PI.toFloat()
      val aMid = ((i + 0.5f) / foothills) * 2f * PI.toFloat()
      val a1 = ((i + 1).toFloat() / foothills) * 2f * PI.toFloat()
      val h = 3.2f + 2.2f * (sin(i * 1.9f) * 0.5f + 0.5f)
      val x0 = cos(a0) * footInner; val z0 = sin(a0) * footInner
      val x1 = cos(a1) * footInner; val z1 = sin(a1) * footInner
      val xp = cos(aMid) * footPeakR; val zp = sin(aMid) * footPeakR
      builder.addTriangleColor(
        x0, -0.5f, z0, forestR * 0.85f, forestG * 0.85f, forestB * 0.85f,
        x1, -0.5f, z1, forestR * 0.85f, forestG * 0.85f, forestB * 0.85f,
        xp, h, zp, forestR * 1.1f, forestG * 1.1f, forestB * 1.1f,
      )
      // Back slope down so no gaps when orbiting
      val xo = cos(aMid) * 42f; val zo = sin(aMid) * 42f
      builder.addTriangleColor(
        x1, -0.5f, z1, forestR * 0.85f, forestG * 0.85f, forestB * 0.85f,
        xo, -1.0f, zo, forestR * 0.8f, forestG * 0.8f, forestB * 0.8f,
        xp, h, zp, forestR * 1.1f, forestG * 1.1f, forestB * 1.1f,
      )
    }

    // Layer 2: Distant high mountain range (R = 34..56) with mid-ridge and snowy/hazy summits
    val peaks = 34
    val innerR = 34f
    val ridgeR = 45f
    for (i in 0 until peaks) {
      val a0 = (i.toFloat() / peaks) * 2f * PI.toFloat()
      val aMid = ((i + 0.5f) / peaks) * 2f * PI.toFloat()
      val a1 = ((i + 1).toFloat() / peaks) * 2f * PI.toFloat()
      val peakH = 8.5f + 6.8f * abs(sin(i * 1.45f + 0.4f))
      val shoulderH = peakH * 0.62f

      val x0 = cos(a0) * innerR; val z0 = sin(a0) * innerR
      val x1 = cos(a1) * innerR; val z1 = sin(a1) * innerR
      val xm0 = lerp(x0, cos(aMid) * ridgeR, 0.58f)
      val zm0 = lerp(z0, sin(aMid) * ridgeR, 0.58f)
      val xm1 = lerp(x1, cos(aMid) * ridgeR, 0.58f)
      val zm1 = lerp(z1, sin(aMid) * ridgeR, 0.58f)
      val xp = cos(aMid) * ridgeR; val zp = sin(aMid) * ridgeR

      // Lower forested/rocky skirt
      builder.addTriangleColor(
        x0, -1.0f, z0, forestR, forestG, forestB,
        x1, -1.0f, z1, forestR, forestG, forestB,
        xm1, shoulderH, zm1, rockR, rockG, rockB,
      )
      builder.addTriangleColor(
        x0, -1.0f, z0, forestR, forestG, forestB,
        xm1, shoulderH, zm1, rockR, rockG, rockB,
        xm0, shoulderH, zm0, rockR, rockG, rockB,
      )
      // Upper rocky-to-snow summit
      val showSnow = peakH > 10.6f || season == Season.WINTER
      val topR = if (showSnow) capR else rockR * 1.15f
      val topG = if (showSnow) capG else rockG * 1.15f
      val topB = if (showSnow) capB else rockB * 1.18f
      builder.addTriangleColor(
        xm0, shoulderH, zm0, rockR, rockG, rockB,
        xm1, shoulderH, zm1, rockR, rockG, rockB,
        xp, peakH, zp, topR, topG, topB,
      )
    }

    return builder.build()
  }

  /**
   * Unit Sky Dome centered at origin (scaled & translated to camera position in shader).
   * Vertex color stores normalized height factor (0 = horizon, 1 = zenith) in R.
   */
  fun buildSkyDomeMesh(): MeshData {
    val rings = 10
    val sectors = 24
    val builder = MeshBuilder(rings * sectors * 60)
    val radius = 78f
    for (i in 0 until rings) {
      val phi0 = (i.toFloat() / rings) * (PI.toFloat() * 0.58f) - 0.08f
      val phi1 = ((i + 1).toFloat() / rings) * (PI.toFloat() * 0.58f) - 0.08f
      val y0 = sin(phi0) * radius; val r0 = cos(phi0) * radius
      val y1 = sin(phi1) * radius; val r1 = cos(phi1) * radius
      val h0 = ((sin(phi0) + 0.08f) / 1.08f).coerceIn(0f, 1f)
      val h1 = ((sin(phi1) + 0.08f) / 1.08f).coerceIn(0f, 1f)

      for (j in 0 until sectors) {
        val a0 = (j.toFloat() / sectors) * 2f * PI.toFloat()
        val a1 = ((j + 1).toFloat() / sectors) * 2f * PI.toFloat()
        val x00 = cos(a0) * r0; val z00 = sin(a0) * r0
        val x01 = cos(a1) * r0; val z01 = sin(a1) * r0
        val x10 = cos(a0) * r1; val z10 = sin(a0) * r1
        val x11 = cos(a1) * r1; val z11 = sin(a1) * r1

        builder.addVertex(x00, y0, z00, 0f, 1f, 0f, h0, 0f, 0f, 0f)
        builder.addVertex(x10, y1, z10, 0f, 1f, 0f, h1, 0f, 0f, 0f)
        builder.addVertex(x11, y1, z11, 0f, 1f, 0f, h1, 0f, 0f, 0f)

        builder.addVertex(x00, y0, z00, 0f, 1f, 0f, h0, 0f, 0f, 0f)
        builder.addVertex(x11, y1, z11, 0f, 1f, 0f, h1, 0f, 0f, 0f)
        builder.addVertex(x01, y0, z01, 0f, 1f, 0f, h0, 0f, 0f, 0f)
      }
    }
    return builder.build()
  }

  /**
   * Soft multi-puff 3D cloud cluster.
   */
  fun buildCloudClusterMesh(seed: Int = 77): MeshData {
    val b = MeshBuilder(1800)
    val rng = Random(seed)
    b.addOrganicCluster(0f, 0f, 0f, 1.85f, 0.72f, 1.15f, 4, 7, 0.96f, 0.97f, 0.99f, 0f, seed, 0.14f)
    b.addOrganicCluster(-1.25f, -0.15f, 0.18f, 1.15f, 0.56f, 0.92f, 3, 6, 0.92f, 0.94f, 0.97f, 0f, seed + 1, 0.14f)
    b.addOrganicCluster(1.30f, -0.10f, -0.15f, 1.25f, 0.60f, 0.95f, 3, 6, 0.94f, 0.95f, 0.98f, 0f, seed + 2, 0.14f)
    if (rng.nextBoolean()) {
      b.addOrganicCluster(0.35f, 0.34f, 0.10f, 1.05f, 0.58f, 0.85f, 3, 6, 0.99f, 0.99f, 1.0f, 0f, seed + 3, 0.12f)
    }
    return b.build()
  }

  fun buildCelestialOrbMesh(r: Float, g: Float, bl: Float): MeshData {
    val b = MeshBuilder(800)
    b.addOrganicCluster(0f, 0f, 0f, 1.0f, 1.0f, 1.0f, 5, 10, r, g, bl, 0f, 9, 0.0f)
    return b.build()
  }

  /**
   * Articulated 3D Songbird mesh (body, breast, head, beak, fanned tail, flapping wings).
   */
  fun buildBirdMesh(): MeshData {
    val b = MeshBuilder(900)
    // Streamlined torso
    b.addOrganicCluster(0f, 0f, 0f, 0.11f, 0.085f, 0.18f, 3, 6, 0.26f, 0.44f, 0.66f, 0f, 1, 0.06f)
    // Warm songbird breast
    b.addOrganicCluster(0f, -0.025f, 0.04f, 0.085f, 0.065f, 0.12f, 3, 5, 0.88f, 0.56f, 0.34f, 0f, 4, 0.05f)
    // Head
    b.addOrganicCluster(0f, 0.075f, 0.15f, 0.065f, 0.062f, 0.068f, 3, 6, 0.24f, 0.40f, 0.62f, 0f, 2, 0.05f)
    // Beak
    b.addTriangle(-0.02f, 0.07f, 0.21f, 0.02f, 0.07f, 0.21f, 0f, 0.065f, 0.29f, 0.96f, 0.74f, 0.22f)
    // Fanned Tail
    b.addTriangle(-0.06f, 0.01f, -0.15f, 0.06f, 0.01f, -0.15f, 0f, 0.04f, -0.32f, 0.18f, 0.28f, 0.44f)
    // Left & Right broad swept wings (sway = 1.0 drives wing flap in vertex shader)
    b.addTriangle(-0.06f, 0.02f, 0.07f, -0.06f, 0.02f, -0.08f, -0.38f, 0.10f, -0.03f, 0.34f, 0.54f, 0.76f, 0f, 0f, 1.0f)
    b.addTriangle(-0.22f, 0.06f, 0.02f, -0.22f, 0.06f, -0.06f, -0.44f, 0.11f, -0.10f, 0.28f, 0.46f, 0.68f, 0.5f, 0.5f, 1.0f)
    b.addTriangle(0.06f, 0.02f, -0.08f, 0.06f, 0.02f, 0.07f, 0.38f, 0.10f, -0.03f, 0.34f, 0.54f, 0.76f, 0f, 0f, 1.0f)
    b.addTriangle(0.22f, 0.06f, -0.06f, 0.22f, 0.06f, 0.02f, 0.44f, 0.11f, -0.10f, 0.28f, 0.46f, 0.68f, 0.5f, 0.5f, 1.0f)
    return b.build()
  }

  /**
   * Articulated 3D Butterfly mesh (body + forewings + hindwings).
   */
  fun buildButterflyMesh(): MeshData {
    val b = MeshBuilder(420)
    b.addTaperedSegment(0f, 0f, -0.07f, 0.012f, 0f, 0f, 0.07f, 0.012f, 4, 0.18f, 0.14f, 0.12f)
    // Forewings
    b.addTriangle(0f, 0f, 0.06f, 0f, 0f, -0.01f, -0.16f, 0.06f, 0.06f, 0.98f, 0.64f, 0.22f, 0f, 0f, 1.0f)
    b.addTriangle(0f, 0f, -0.01f, 0f, 0f, 0.06f, 0.16f, 0.06f, 0.06f, 0.98f, 0.64f, 0.22f, 0f, 0f, 1.0f)
    // Hindwings
    b.addTriangle(0f, 0f, 0.0f, 0f, 0f, -0.06f, -0.12f, 0.04f, -0.08f, 0.94f, 0.46f, 0.26f, 0f, 0f, 0.9f)
    b.addTriangle(0f, 0f, -0.06f, 0f, 0f, 0.0f, 0.12f, 0.04f, -0.08f, 0.94f, 0.46f, 0.26f, 0f, 0f, 0.9f)
    return b.build()
  }

  /**
   * Articulated 3D Koi / Pond Fish mesh (body + dorsal ridge + wagging tail fin).
   */
  fun buildFishMesh(): MeshData {
    val b = MeshBuilder(420)
    b.addOrganicCluster(0f, 0f, 0f, 0.055f, 0.062f, 0.16f, 3, 6, 0.94f, 0.46f, 0.20f, 0f, 5, 0.08f)
    b.addOrganicCluster(0f, 0.03f, 0.03f, 0.035f, 0.04f, 0.08f, 2, 5, 0.98f, 0.94f, 0.88f, 0f, 6, 0.05f)
    // Tail fin (sway = 0.8 drives gentle side-to-side swim motion!)
    b.addTriangle(0f, 0.045f, -0.14f, 0f, -0.045f, -0.14f, 0f, 0f, -0.27f, 0.98f, 0.72f, 0.36f, 0f, 0f, 0.8f)
    return b.build()
  }

  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
