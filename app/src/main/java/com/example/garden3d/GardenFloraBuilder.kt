package com.example.garden3d

import com.example.models.GoalSpecies
import com.example.models.GraphicsProfile
import com.example.models.GrowthStage
import com.example.models.Season
import kotlin.math.*
import kotlin.random.Random

object GardenFloraBuilder {

  private data class PropCounts(
    val grassCount: Int,
    val flowerCount: Int,
    val rockCount: Int,
    val bushCount: Int,
    val bgTrees: Int,
    val reedCount: Int,
    val fernCount: Int,
  )

  fun buildEnvironmentPropsMesh(
    season: Season,
    profile: GraphicsProfile,
    memoryStoneCount: Int,
  ): MeshData {
    val builder = MeshBuilder(24000)
    val rng = Random(42)

    val counts = when (profile) {
      GraphicsProfile.LOW -> PropCounts(75, 24, 14, 9, 10, 14, 10)
      GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> PropCounts(180, 62, 26, 18, 16, 28, 22)
      GraphicsProfile.HIGH -> PropCounts(320, 110, 38, 28, 24, 44, 36)
    }
    val (grassCount, flowerCount, rockCount, bushCount, bgTrees, reedCount, fernCount) = counts

    // Perimeter forest belt framing the valley
    for (i in 0 until bgTrees) {
      val angle = (i.toFloat() / bgTrees) * 2f * PI.toFloat() + 0.12f
      val r = 20.5f + rng.nextFloat() * 5.2f
      val tx = cos(angle) * r
      val tz = sin(angle) * r
      val ty = GardenTerrain.heightAt(tx, tz) - 0.12f
      val species = when (i % 5) {
        0, 3 -> GoalSpecies.PINE
        1 -> GoalSpecies.CEDAR
        2 -> GoalSpecies.OAK
        else -> GoalSpecies.BIRCH
      }
      val stage = if (i % 4 == 0) GrowthStage.DEVELOPING_TREE else GrowthStage.MATURE_TREE
      appendTreeGeometry(
        builder = builder,
        species = species,
        stage = stage,
        season = season,
        ox = tx, oy = ty, oz = tz,
        scale = 0.90f + rng.nextFloat() * 0.42f,
        seed = i + 100,
      )
    }

    // Natural boulders & wet shoreline pebbles
    for (i in 0 until rockCount) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val r = 2.8f + rng.nextFloat() * 18f
      val rx = cos(angle) * r
      val rz = sin(angle) * r
      val ry = GardenTerrain.heightAt(rx, rz)
      if (ry > GardenTerrain.WATER_LEVEL - 0.06f) {
        val sz = 0.16f + rng.nextFloat() * 0.34f
        val isWetShore = ry < GardenTerrain.WATER_LEVEL + 0.18f
        val shade = if (isWetShore) 0.34f + rng.nextFloat() * 0.10f else 0.46f + rng.nextFloat() * 0.14f
        builder.addOrganicCluster(
          rx, ry + sz * 0.38f, rz,
          sz * 1.25f, sz * 0.68f, sz * 1.05f,
          rings = 4, sectors = 6,
          cr = shade, cg = shade * 0.98f, cb = shade * 0.95f,
          sway = 0f, seed = 500 + i, bumpiness = 0.28f,
        )
        // Mossy/snowy cap on top of larger rocks
        if (sz > 0.28f && !isWetShore) {
          val (capR, capG, capB) = if (season == Season.WINTER) Triple(0.90f, 0.94f, 0.98f) else Triple(0.24f, 0.48f, 0.22f)
          builder.addOrganicCluster(
            rx, ry + sz * 0.72f, rz,
            sz * 0.78f, sz * 0.24f, sz * 0.68f,
            rings = 2, sectors = 5,
            cr = capR, cg = capG, cb = capB,
            sway = 0f, seed = 600 + i, bumpiness = 0.18f,
          )
        }
      }
    }

    // Waterside reeds & cattails along stream and pond edges
    for (i in 0 until reedCount) {
      val nearPond = i % 3 == 0
      val (rx, rz) = if (nearPond) {
        val a = (i.toFloat() / reedCount) * 2f * PI.toFloat() * 2.1f
        val rad = 3.15f + rng.nextFloat() * 0.55f
        (GardenTerrain.POND_CENTER_X + cos(a) * rad) to (GardenTerrain.POND_CENTER_Z + sin(a) * rad)
      } else {
        val z = -22f + rng.nextFloat() * 44f
        val side = if (i % 2 == 0) 1f else -1f
        val x = GardenTerrain.streamCenterX(z) + side * (1.65f + rng.nextFloat() * 0.65f)
        x to z
      }
      val ry = GardenTerrain.heightAt(rx, rz)
      if (ry > GardenTerrain.WATER_LEVEL - 0.12f && ry < GardenTerrain.WATER_LEVEL + 0.35f) {
        val (rr, rg, rb) = when (season) {
          Season.AUTUMN -> Triple(0.58f, 0.50f, 0.24f)
          Season.WINTER -> Triple(0.64f, 0.62f, 0.54f)
          else -> Triple(0.22f, 0.50f, 0.24f)
        }
        for (blade in 0..2) {
          val bx = rx + (blade - 1) * 0.08f
          val bz = rz + ((blade % 2) - 0.5f) * 0.08f
          val h = 0.45f + rng.nextFloat() * 0.35f
          builder.addTriangle(bx - 0.03f, ry, bz, bx + 0.03f, ry, bz, bx + 0.06f * (blade - 1), ry + h, bz + 0.04f, rr, rg, rb, 0f, 0f, 0.95f)
        }
        if (i % 4 == 0 && season != Season.WINTER) {
          builder.addTaperedSegment(rx, ry, rz, 0.014f, rx + 0.02f, ry + 0.72f, rz, 0.01f, 4, rr, rg, rb, 0f, 0.6f)
          builder.addTaperedSegment(rx + 0.02f, ry + 0.56f, rz, 0.035f, rx + 0.02f, ry + 0.70f, rz, 0.032f, 5, 0.42f, 0.24f, 0.14f, 0.45f, 0.6f)
        }
      }
    }

    // Woodland bushes & shrubs
    for (i in 0 until bushCount) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val r = 5.5f + rng.nextFloat() * 14.5f
      val bx = cos(angle) * r
      val bz = sin(angle) * r
      val by = GardenTerrain.heightAt(bx, bz)
      if (by > GardenTerrain.WATER_LEVEL + 0.24f) {
        val (fr, fg, fb) = when (season) {
          Season.SPRING -> Triple(0.26f, 0.62f, 0.30f)
          Season.SUMMER -> Triple(0.18f, 0.48f, 0.22f)
          Season.AUTUMN -> Triple(0.74f, 0.42f, 0.16f)
          Season.WINTER -> Triple(0.68f, 0.75f, 0.80f)
        }
        val sc = 0.42f + rng.nextFloat() * 0.34f
        builder.addOrganicCluster(bx, by + sc * 0.52f, bz, sc * 1.25f, sc * 0.82f, sc * 1.15f, 4, 6, fr, fg, fb, sway = 0.4f, seed = 900 + i)
      }
    }

    // Woodland ferns (fanning frond blades)
    if (season != Season.WINTER) {
      val (fr, fg, fb) = if (season == Season.AUTUMN) Triple(0.56f, 0.48f, 0.20f) else Triple(0.20f, 0.55f, 0.24f)
      for (i in 0 until fernCount) {
        val fx = (rng.nextFloat() - 0.5f) * 32f
        val fz = (rng.nextFloat() - 0.5f) * 32f
        val fy = GardenTerrain.heightAt(fx, fz)
        if (fy > GardenTerrain.WATER_LEVEL + 0.22f) {
          for (arm in 0 until 5) {
            val a = arm * (2f * PI.toFloat() / 5f) + i * 0.3f
            val tipX = fx + cos(a) * 0.36f
            val tipZ = fz + sin(a) * 0.36f
            val px = -sin(a) * 0.08f
            val pz = cos(a) * 0.08f
            builder.addTriangle(fx - px, fy + 0.04f, fz - pz, fx + px, fy + 0.04f, fz + pz, tipX, fy + 0.22f, tipZ, fr, fg, fb, 0f, 0f, 0.75f)
          }
        }
      }
    }

    // Multi-height swaying meadow grass tufts
    for (i in 0 until grassCount) {
      val gx = (rng.nextFloat() - 0.5f) * 34f
      val gz = (rng.nextFloat() - 0.5f) * 34f
      val gy = GardenTerrain.heightAt(gx, gz)
      if (gy > GardenTerrain.WATER_LEVEL + 0.16f) {
        val isTall = i % 4 == 0
        val gh = if (season == Season.WINTER) 0.14f else if (isTall) 0.42f + rng.nextFloat() * 0.22f else 0.22f + rng.nextFloat() * 0.16f
        val (gr, gg, gb) = when (season) {
          Season.SPRING -> Triple(0.26f, 0.64f, 0.24f)
          Season.SUMMER -> Triple(0.18f, 0.54f, 0.20f)
          Season.AUTUMN -> Triple(0.62f, 0.48f, 0.20f)
          Season.WINTER -> Triple(0.76f, 0.82f, 0.86f)
        }
        builder.addTriangle(gx - 0.07f, gy, gz, gx + 0.07f, gy, gz, gx + 0.03f, gy + gh, gz + 0.04f, gr, gg, gb, 0f, 0f, 0.95f)
        builder.addTriangle(gx, gy, gz - 0.07f, gx, gy, gz + 0.07f, gx - 0.03f, gy + gh * 0.88f, gz - 0.02f, gr * 0.92f, gg * 0.95f, gb, 0f, 0f, 0.95f)
      }
    }

    // Multi-petal wildflowers
    if (season != Season.WINTER) {
      val palette = listOf(
        Triple(0.96f, 0.44f, 0.56f),
        Triple(0.98f, 0.84f, 0.28f),
        Triple(0.66f, 0.54f, 0.94f),
        Triple(0.98f, 0.95f, 0.90f),
        Triple(0.96f, 0.62f, 0.28f),
      )
      for (i in 0 until flowerCount) {
        val fx = (rng.nextFloat() - 0.5f) * 30f
        val fz = (rng.nextFloat() - 0.5f) * 30f
        val fy = GardenTerrain.heightAt(fx, fz)
        if (fy > GardenTerrain.WATER_LEVEL + 0.20f) {
          val col = palette[i % palette.size]
          val h = 0.22f + rng.nextFloat() * 0.14f
          builder.addTaperedSegment(fx, fy, fz, 0.014f, fx, fy + h, fz, 0.009f, 3, 0.22f, 0.54f, 0.22f, 0f, 0.65f)
          // 4 petals + warm center
          for (p in 0 until 4) {
            val pa = p * (PI.toFloat() * 0.5f)
            val px = fx + cos(pa) * 0.075f
            val pz = fz + sin(pa) * 0.075f
            builder.addTriangle(fx, fy + h, fz, px - sin(pa) * 0.03f, fy + h + 0.02f, pz + cos(pa) * 0.03f, px + cos(pa) * 0.04f, fy + h + 0.03f, pz + sin(pa) * 0.04f, col.first, col.second, col.third, 0.7f, 0.85f, 0.9f)
          }
          builder.addOrganicCluster(fx, fy + h + 0.02f, fz, 0.04f, 0.03f, 0.04f, 2, 4, 0.98f, 0.85f, 0.25f, sway = 0.75f, seed = 1400 + i)
        }
      }
    }

    // Scattered fallen autumn leaves on ground
    if (season == Season.AUTUMN) {
      val leafCount = flowerCount + 30
      for (i in 0 until leafCount) {
        val lx = (rng.nextFloat() - 0.5f) * 30f
        val lz = (rng.nextFloat() - 0.5f) * 30f
        val ly = GardenTerrain.heightAt(lx, lz)
        if (ly > GardenTerrain.WATER_LEVEL + 0.16f) {
          val (lr, lg, lb) = when (i % 3) {
            0 -> Triple(0.86f, 0.30f, 0.14f)
            1 -> Triple(0.92f, 0.62f, 0.18f)
            else -> Triple(0.76f, 0.38f, 0.14f)
          }
          builder.addTriangle(lx - 0.07f, ly + 0.02f, lz, lx + 0.07f, ly + 0.02f, lz + 0.04f, lx, ly + 0.03f, lz - 0.07f, lr, lg, lb)
        }
      }
    }

    // Memory Path milestone stepping stones & glowing lantern posts
    val stoneCount = memoryStoneCount.coerceIn(0, 24)
    for (i in 0 until stoneCount) {
      val pz = -12f + i * 1.15f
      val px = GardenTerrain.pathCenterX(pz) + if (i % 2 == 0) -0.95f else 0.95f
      val py = GardenTerrain.heightAt(px, pz)
      builder.addTaperedSegment(px, py, pz, 0.14f, px, py + 0.36f, pz, 0.09f, 6, 0.44f, 0.44f, 0.46f)
      // Lantern housing & warm amber cap
      builder.addTaperedSegment(px, py + 0.36f, pz, 0.11f, px, py + 0.48f, pz, 0.11f, 6, 0.98f, 0.80f, 0.36f)
      builder.addTaperedSegment(px, py + 0.48f, pz, 0.15f, px, py + 0.56f, pz, 0.02f, 6, 0.34f, 0.34f, 0.38f)
    }

    return builder.build()
  }

  fun buildGoalPlantMesh(
    species: GoalSpecies,
    stage: GrowthStage,
    season: Season,
    seed: Int,
    progressPercent: Float = 50f,
  ): MeshData {
    val builder = MeshBuilder(4800)
    // Gentle organic progression boost within stage
    val stageExtra = 0.92f + (progressPercent.coerceIn(0f, 100f) / 100f) * 0.18f
    appendTreeGeometry(
      builder = builder,
      species = species,
      stage = stage,
      season = season,
      ox = 0f, oy = 0f, oz = 0f,
      scale = species.defaultHeightScale * stageExtra,
      seed = seed,
    )
    return builder.build()
  }

  fun appendTreeGeometry(
    builder: MeshBuilder,
    species: GoalSpecies,
    stage: GrowthStage,
    season: Season,
    ox: Float, oy: Float, oz: Float,
    scale: Float,
    seed: Int,
  ) {
    val (br, bg, bb) = barkColor(species)
    val (fr, fg, fb) = foliageColor(species, season)
    val isBareWinter = season == Season.WINTER && species != GoalSpecies.PINE && species != GoalSpecies.CEDAR

    when (stage) {
      GrowthStage.SEED -> {
        builder.addOrganicCluster(ox, oy + 0.07f, oz, 0.30f, 0.11f, 0.30f, 3, 6, 0.38f, 0.25f, 0.16f, 0f, seed)
        builder.addOrganicCluster(ox, oy + 0.21f, oz, 0.09f, 0.12f, 0.09f, 3, 5, 0.78f, 0.62f, 0.28f, 0.2f, seed + 1)
      }
      GrowthStage.SPROUT -> {
        builder.addOrganicCluster(ox, oy + 0.06f, oz, 0.25f, 0.09f, 0.25f, 3, 6, 0.38f, 0.25f, 0.16f, 0f, seed)
        builder.addTaperedSegment(ox, oy + 0.07f, oz, 0.032f, ox, oy + 0.50f, oz, 0.018f, 5, 0.30f, 0.62f, 0.28f, 0f, 0.45f)
        builder.addOrganicCluster(ox - 0.13f, oy + 0.49f, oz, 0.15f, 0.045f, 0.09f, 2, 5, 0.42f, 0.80f, 0.34f, 0.8f, seed + 2)
        builder.addOrganicCluster(ox + 0.13f, oy + 0.51f, oz, 0.15f, 0.045f, 0.09f, 2, 5, 0.42f, 0.80f, 0.34f, 0.8f, seed + 3)
      }
      GrowthStage.YOUNG_PLANT -> {
        builder.addTaperedSegment(ox, oy, oz, 0.065f, ox + 0.03f, oy + 1.05f, oz, 0.03f, 5, br, bg, bb, 0f, 0.2f)
        if (!isBareWinter) {
          for (k in 0..3) {
            val ang = k * 1.57f + 0.3f
            val lx = ox + cos(ang) * 0.28f
            val lz = oz + sin(ang) * 0.28f
            val ly = oy + 0.56f + k * 0.13f
            builder.addTaperedSegment(ox, ly - 0.14f, oz, 0.022f, lx, ly, lz, 0.01f, 4, br, bg, bb, 0.1f, 0.4f)
            builder.addOrganicCluster(lx, ly + 0.05f, lz, 0.24f, 0.13f, 0.24f, 3, 5, fr, fg, fb, 0.7f, seed + k)
          }
        }
      }
      GrowthStage.SAPLING -> {
        val h = 1.70f * scale
        builder.addTaperedSegment(ox, oy, oz, 0.12f, ox + 0.04f, oy + h * 0.68f, oz, 0.065f, 6, br, bg, bb)
        for (b in 0..3) {
          val ang = b * 1.57f + (seed % 5) * 0.3f
          val bx = ox + cos(ang) * 0.45f
          val bz = oz + sin(ang) * 0.45f
          val by = oy + h * (0.72f + (b % 2) * 0.24f)
          builder.addTaperedSegment(ox + 0.02f, oy + h * 0.52f, oz, 0.05f, bx, by, bz, 0.024f, 5, br, bg, bb, 0.05f, 0.3f)
          if (!isBareWinter) {
            builder.addOrganicCluster(bx, by + 0.12f, bz, 0.42f, 0.34f, 0.42f, 4, 6, fr, fg, fb, 0.65f, seed + b)
          }
        }
      }
      else -> {
        val stageMul = when (stage) {
          GrowthStage.DEVELOPING_TREE -> 0.78f
          GrowthStage.MATURE_TREE -> 1.0f
          GrowthStage.FLOWERING_TREE -> 1.14f
          else -> 1f
        } * scale

        when (species) {
          GoalSpecies.PINE -> buildPineTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, season, seed)
          GoalSpecies.CEDAR -> buildCedarTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, season, seed)
          GoalSpecies.WILLOW -> buildWillowTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, isBareWinter, seed)
          GoalSpecies.BIRCH -> buildBirchTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, isBareWinter, seed)
          GoalSpecies.OAK -> buildOakTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, isBareWinter, seed)
          GoalSpecies.MAPLE -> buildMapleTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, isBareWinter, seed)
          GoalSpecies.CHERRY_BLOSSOM -> buildCherryTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, isBareWinter, season, stage, seed)
          GoalSpecies.APPLE -> buildAppleTree(builder, ox, oy, oz, stageMul, br, bg, bb, fr, fg, fb, isBareWinter, season, stage, seed)
        }

        // Generic celebration blooms on FLOWERING_TREE for non-Cherry/Apple species
        if (!isBareWinter && stage == GrowthStage.FLOWERING_TREE && species != GoalSpecies.CHERRY_BLOSSOM && species != GoalSpecies.APPLE) {
          val (ar, ag, ab) = Triple(0.98f, 0.88f, 0.42f)
          val trunkH = 2.15f * stageMul
          for (f in 0 until 7) {
            val fa = f * 0.90f + seed * 0.1f
            val fx = ox + cos(fa) * 0.95f * stageMul
            val fz = oz + sin(fa) * 0.95f * stageMul
            val fy = oy + trunkH * (1.10f + (f % 3) * 0.16f)
            builder.addOrganicCluster(fx, fy, fz, 0.13f * stageMul, 0.13f * stageMul, 0.13f * stageMul, 3, 5, ar, ag, ab, 0.85f, seed + 300 + f)
          }
        }
      }
    }
  }

  private fun buildPineTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    season: Season, seed: Int,
  ) {
    val trunkH = 2.75f * s
    val trunkR = 0.21f * s
    b.addTaperedSegment(ox, oy - 0.06f, oz, trunkR * 1.4f, ox, oy + trunkH * 0.6f, oz, trunkR * 0.72f, 7, br, bg, bb)
    b.addTaperedSegment(ox, oy + trunkH * 0.6f, oz, trunkR * 0.72f, ox, oy + trunkH * 1.25f, oz, trunkR * 0.22f, 6, br, bg, bb)

    val tiers = 5
    for (t in 0 until tiers) {
      val frac = t.toFloat() / tiers
      val ty = oy + trunkH * (0.40f + frac * 0.82f)
      val tierR = (1.30f - frac * 0.84f) * s
      val tierH = (0.68f - frac * 0.22f) * s
      val clusters = 4
      for (c in 0 until clusters) {
        val a = c * (2f * PI.toFloat() / clusters) + t * 0.78f
        val cx = ox + cos(a) * tierR * 0.38f
        val cz = oz + sin(a) * tierR * 0.38f
        b.addTaperedSegment(ox, ty - 0.08f, oz, trunkR * 0.3f, cx, ty + 0.08f, cz, trunkR * 0.12f, 4, br, bg, bb)
        b.addOrganicCluster(cx, ty + 0.08f, cz, tierR * 0.78f, tierH * 0.62f, tierR * 0.78f, 4, 6, fr, fg, fb, 0.42f, seed + t * 10 + c)
        if (season == Season.WINTER) {
          b.addOrganicCluster(cx, ty + tierH * 0.32f, cz, tierR * 0.56f, tierH * 0.22f, tierR * 0.56f, 2, 5, 0.92f, 0.95f, 0.99f, 0.4f, seed + 400 + t * 10 + c)
        }
      }
    }
    b.addOrganicCluster(ox, oy + trunkH * 1.34f, oz, 0.44f * s, 0.66f * s, 0.44f * s, 4, 6, fr, fg, fb, 0.55f, seed + 99)
  }

  private fun buildCedarTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    season: Season, seed: Int,
  ) {
    val trunkH = 2.65f * s
    val trunkR = 0.25f * s
    b.addTaperedSegment(ox, oy - 0.06f, oz, trunkR * 1.55f, ox + 0.04f, oy + trunkH * 0.55f, oz, trunkR * 0.85f, 7, br, bg, bb)
    b.addTaperedSegment(ox + 0.04f, oy + trunkH * 0.55f, oz, trunkR * 0.85f, ox, oy + trunkH * 1.18f, oz, trunkR * 0.35f, 7, br, bg, bb)

    // Wide horizontal evergreen bough shelves
    val shelves = 4
    for (t in 0 until shelves) {
      val frac = t.toFloat() / shelves
      val ty = oy + trunkH * (0.48f + frac * 0.68f)
      val shelfR = (1.58f - frac * 0.85f) * s
      val pads = 5
      for (c in 0 until pads) {
        val a = c * (2f * PI.toFloat() / pads) + t * 0.62f
        val cx = ox + cos(a) * shelfR * 0.55f
        val cz = oz + sin(a) * shelfR * 0.55f
        b.addTaperedSegment(ox, ty - 0.05f, oz, trunkR * 0.36f, cx, ty, cz, trunkR * 0.14f, 4, br, bg, bb)
        b.addOrganicCluster(cx, ty + 0.06f, cz, shelfR * 0.68f, 0.28f * s, shelfR * 0.68f, 3, 6, fr, fg, fb, 0.35f, seed + t * 12 + c)
        if (season == Season.WINTER) {
          b.addOrganicCluster(cx, ty + 0.20f * s, cz, shelfR * 0.52f, 0.12f * s, shelfR * 0.52f, 2, 5, 0.91f, 0.95f, 0.99f, 0.35f, seed + 500 + c)
        }
      }
    }
    b.addOrganicCluster(ox, oy + trunkH * 1.24f, oz, 0.82f * s, 0.36f * s, 0.82f * s, 3, 6, fr, fg, fb, 0.45f, seed + 88)
  }

  private fun buildWillowTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    isBareWinter: Boolean, seed: Int,
  ) {
    val trunkH = 2.05f * s
    val trunkR = 0.24f * s
    b.addTaperedSegment(ox, oy - 0.05f, oz, trunkR * 1.45f, ox + 0.14f, oy + trunkH * 0.52f, oz - 0.05f, trunkR * 0.92f, 7, br, bg, bb)
    b.addTaperedSegment(ox + 0.14f, oy + trunkH * 0.52f, oz - 0.05f, trunkR * 0.92f, ox + 0.08f, oy + trunkH, oz + 0.02f, trunkR * 0.62f, 7, br, bg, bb)

    val branches = 6
    for (i in 0 until branches) {
      val a = i * (2f * PI.toFloat() / branches) + 0.25f
      val bx = ox + cos(a) * 1.28f * s
      val bz = oz + sin(a) * 1.28f * s
      val by = oy + trunkH * 1.18f
      b.addTaperedSegment(ox + 0.08f, oy + trunkH * 0.88f, oz, trunkR * 0.45f, bx, by, bz, trunkR * 0.16f, 5, br, bg, bb, 0f, 0.25f)
      if (!isBareWinter) {
        b.addOrganicCluster(bx, by + 0.06f * s, bz, 0.78f * s, 0.44f * s, 0.78f * s, 4, 6, fr, fg, fb, 0.6f, seed + i)
        for (w in 0..3) {
          val wa = a + (w - 1.5f) * 0.22f
          val wx = ox + cos(wa) * (1.12f + (w % 2) * 0.25f) * s
          val wz = oz + sin(wa) * (1.12f + (w % 2) * 0.25f) * s
          val drop = (1.35f + (w % 2) * 0.35f) * s
          b.addTaperedSegment(wx, by, wz, 0.075f * s, wx + 0.04f, by - drop, wz, 0.024f * s, 4, fr * 0.92f, fg * 1.06f, fb * 0.92f, 0.35f, 1.0f)
        }
      }
    }
    if (!isBareWinter) {
      b.addOrganicCluster(ox + 0.05f, oy + trunkH * 1.32f, oz, 0.95f * s, 0.56f * s, 0.95f * s, 4, 6, fr, fg, fb, 0.6f, seed + 77)
    }
  }

  private fun buildBirchTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    isBareWinter: Boolean, seed: Int,
  ) {
    // Graceful multi-stemmed silvery white trunks with dark lenticel bands
    val stems = 2
    for (st in 0 until stems) {
      val offX = if (st == 0) -0.14f * s else 0.16f * s
      val leanX = if (st == 0) -0.26f * s else 0.28f * s
      val leanZ = if (st == 0) 0.12f * s else -0.14f * s
      val h = (2.45f - st * 0.28f) * s
      val rBase = (0.14f - st * 0.02f) * s
      val midX = ox + offX + leanX * 0.45f
      val midZ = oz + leanZ * 0.45f
      val topX = ox + offX + leanX
      val topZ = oz + leanZ
      b.addTaperedSegment(ox + offX, oy - 0.04f, oz, rBase, midX, oy + h * 0.52f, midZ, rBase * 0.72f, 6, br, bg, bb)
      b.addTaperedSegment(midX, oy + h * 0.52f, midZ, rBase * 0.72f, topX, oy + h, topZ, rBase * 0.40f, 6, br, bg, bb)
      // Characteristic dark birch bark bands
      for (band in 0..2) {
        val bf = 0.25f + band * 0.26f
        val bx = ox + offX + leanX * bf
        val bz = oz + leanZ * bf
        val by = oy + h * bf
        b.addTaperedSegment(bx, by, bz, rBase * 0.88f, bx, by + 0.08f * s, bz, rBase * 0.86f, 6, 0.20f, 0.19f, 0.18f)
      }
      if (!isBareWinter) {
        for (c in 0..2) {
          val ca = c * 2.1f + st * 1.1f
          val cx = topX + cos(ca) * 0.52f * s
          val cz = topZ + sin(ca) * 0.52f * s
          val cy = oy + h * (0.94f + c * 0.12f)
          b.addTaperedSegment(topX, oy + h * 0.86f, topZ, rBase * 0.35f, cx, cy, cz, rBase * 0.12f, 4, br, bg, bb, 0f, 0.3f)
          b.addOrganicCluster(cx, cy + 0.10f * s, cz, 0.58f * s, 0.46f * s, 0.58f * s, 4, 6, fr, fg, fb, 0.72f, seed + st * 20 + c)
        }
      }
    }
  }

  private fun buildOakTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    isBareWinter: Boolean, seed: Int,
  ) {
    val trunkH = 2.0f * s
    val trunkR = 0.27f * s
    // Wide buttressed gnarled trunk
    b.addTaperedSegment(ox, oy - 0.06f, oz, trunkR * 1.6f, ox + 0.08f, oy + trunkH * 0.48f, oz - 0.04f, trunkR * 0.96f, 7, br, bg, bb)
    b.addTaperedSegment(ox + 0.08f, oy + trunkH * 0.48f, oz - 0.04f, trunkR * 0.96f, ox + 0.02f, oy + trunkH, oz + 0.02f, trunkR * 0.68f, 7, br, bg, bb)

    val boughs = 5
    for (i in 0 until boughs) {
      val a = i * (2f * PI.toFloat() / boughs) + (seed % 5) * 0.25f
      val mx = ox + cos(a) * 0.65f * s
      val mz = oz + sin(a) * 0.65f * s
      val my = oy + trunkH * 1.02f
      val bx = ox + cos(a + 0.18f) * 1.24f * s
      val bz = oz + sin(a + 0.18f) * 1.24f * s
      val by = oy + trunkH * (1.16f + (i % 2) * 0.14f)
      b.addTaperedSegment(ox + 0.04f, oy + trunkH * 0.82f, oz, trunkR * 0.52f, mx, my, mz, trunkR * 0.34f, 5, br, bg, bb)
      b.addTaperedSegment(mx, my, mz, trunkR * 0.34f, bx, by, bz, trunkR * 0.16f, 5, br, bg, bb, 0f, 0.2f)
      if (!isBareWinter) {
        b.addOrganicCluster(bx, by + 0.18f * s, bz, 0.98f * s, 0.70f * s, 0.98f * s, 4, 6, fr, fg, fb, 0.58f, seed + i * 9)
      }
    }
    if (!isBareWinter) {
      b.addOrganicCluster(ox, oy + trunkH * 1.44f, oz, 1.15f * s, 0.78f * s, 1.15f * s, 4, 7, fr * 1.05f, fg * 1.05f, fb * 1.05f, 0.65f, seed + 61)
    }
  }

  private fun buildMapleTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    isBareWinter: Boolean, seed: Int,
  ) {
    val trunkH = 2.25f * s
    val trunkR = 0.21f * s
    b.addTaperedSegment(ox, oy - 0.05f, oz, trunkR * 1.4f, ox - 0.03f, oy + trunkH * 0.5f, oz, trunkR * 0.88f, 7, br, bg, bb)
    b.addTaperedSegment(ox - 0.03f, oy + trunkH * 0.5f, oz, trunkR * 0.88f, ox, oy + trunkH, oz, trunkR * 0.55f, 7, br, bg, bb)

    // Graceful tiered V-forked canopy
    val branches = 6
    for (i in 0 until branches) {
      val a = i * (2f * PI.toFloat() / branches) + 0.15f
      val layerUp = if (i % 2 == 0) 0.24f else 0.02f
      val bx = ox + cos(a) * 0.95f * s
      val bz = oz + sin(a) * 0.95f * s
      val by = oy + trunkH * (1.08f + layerUp)
      b.addTaperedSegment(ox, oy + trunkH * 0.84f, oz, trunkR * 0.46f, bx, by, bz, trunkR * 0.16f, 5, br, bg, bb, 0f, 0.25f)
      if (!isBareWinter) {
        b.addOrganicCluster(bx, by + 0.18f * s, bz, 0.76f * s, 0.58f * s, 0.76f * s, 4, 6, fr, fg, fb, 0.68f, seed + i * 7)
      }
    }
    if (!isBareWinter) {
      b.addOrganicCluster(ox, oy + trunkH * 1.48f, oz, 0.88f * s, 0.78f * s, 0.88f * s, 4, 7, fr * 1.06f, fg * 1.04f, fb * 1.04f, 0.72f, seed + 53)
    }
  }

  private fun buildCherryTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    isBareWinter: Boolean, season: Season, stage: GrowthStage, seed: Int,
  ) {
    val trunkH = 1.85f * s
    val trunkR = 0.20f * s
    b.addTaperedSegment(ox, oy - 0.05f, oz, trunkR * 1.45f, ox + 0.12f, oy + trunkH * 0.52f, oz + 0.06f, trunkR * 0.88f, 7, br, bg, bb)
    b.addTaperedSegment(ox + 0.12f, oy + trunkH * 0.52f, oz + 0.06f, trunkR * 0.88f, ox + 0.04f, oy + trunkH * 0.95f, oz, trunkR * 0.55f, 6, br, bg, bb)

    val limbs = 5
    for (i in 0 until limbs) {
      val a = i * (2f * PI.toFloat() / limbs) + 0.35f
      val bx = ox + cos(a) * 1.05f * s
      val bz = oz + sin(a) * 1.05f * s
      val by = oy + trunkH * (1.06f + (i % 2) * 0.16f)
      b.addTaperedSegment(ox + 0.08f, oy + trunkH * 0.82f, oz + 0.03f, trunkR * 0.45f, bx, by, bz, trunkR * 0.15f, 5, br, bg, bb, 0f, 0.25f)
      if (!isBareWinter) {
        val isBloom = season == Season.SPRING || stage == GrowthStage.FLOWERING_TREE
        val cr = if (isBloom) 0.98f else fr
        val cg = if (isBloom) 0.70f else fg
        val cb = if (isBloom) 0.82f else fb
        b.addOrganicCluster(bx, by + 0.16f * s, bz, 0.82f * s, 0.52f * s, 0.82f * s, 4, 6, cr, cg, cb, 0.74f, seed + i * 11)
      }
    }
    if (!isBareWinter) {
      val isBloom = season == Season.SPRING || stage == GrowthStage.FLOWERING_TREE
      val cr = if (isBloom) 1.0f else fr
      val cg = if (isBloom) 0.78f else fg
      val cb = if (isBloom) 0.88f else fb
      b.addOrganicCluster(ox + 0.04f, oy + trunkH * 1.32f, oz, 0.92f * s, 0.56f * s, 0.92f * s, 4, 7, cr, cg, cb, 0.78f, seed + 81)
    }
  }

  private fun buildAppleTree(
    b: MeshBuilder, ox: Float, oy: Float, oz: Float, s: Float,
    br: Float, bg: Float, bb: Float, fr: Float, fg: Float, fb: Float,
    isBareWinter: Boolean, season: Season, stage: GrowthStage, seed: Int,
  ) {
    val trunkH = 1.75f * s
    val trunkR = 0.21f * s
    b.addTaperedSegment(ox, oy - 0.05f, oz, trunkR * 1.4f, ox + 0.05f, oy + trunkH * 0.52f, oz, trunkR * 0.9f, 7, br, bg, bb)
    b.addTaperedSegment(ox + 0.05f, oy + trunkH * 0.52f, oz, trunkR * 0.9f, ox, oy + trunkH, oz, trunkR * 0.58f, 6, br, bg, bb)

    val branches = 5
    for (i in 0 until branches) {
      val a = i * (2f * PI.toFloat() / branches) + 0.1f
      val bx = ox + cos(a) * 0.85f * s
      val bz = oz + sin(a) * 0.85f * s
      val by = oy + trunkH * (1.06f + (i % 2) * 0.12f)
      b.addTaperedSegment(ox + 0.02f, oy + trunkH * 0.85f, oz, trunkR * 0.46f, bx, by, bz, trunkR * 0.16f, 5, br, bg, bb, 0f, 0.22f)
      if (!isBareWinter) {
        b.addOrganicCluster(bx, by + 0.16f * s, bz, 0.74f * s, 0.62f * s, 0.74f * s, 4, 6, fr, fg, fb, 0.62f, seed + i * 5)
      }
    }
    if (!isBareWinter) {
      b.addOrganicCluster(ox, oy + trunkH * 1.32f, oz, 0.88f * s, 0.68f * s, 0.88f * s, 4, 6, fr * 1.04f, fg * 1.04f, fb * 1.04f, 0.66f, seed + 44)
      // White blossoms in Spring or bright crimson apples when Mature/Flowering
      val showFruitOrBlossom = season == Season.SPRING || stage == GrowthStage.MATURE_TREE || stage == GrowthStage.FLOWERING_TREE
      if (showFruitOrBlossom) {
        val isSpringBlossom = season == Season.SPRING && stage != GrowthStage.FLOWERING_TREE
        val (ar, ag, ab) = if (isSpringBlossom) Triple(0.99f, 0.92f, 0.94f) else Triple(0.90f, 0.18f, 0.18f)
        for (k in 0 until 8) {
          val fa = k * 0.785f + 0.2f
          val fx = ox + cos(fa) * 0.82f * s
          val fz = oz + sin(fa) * 0.82f * s
          val fy = oy + trunkH * (1.08f + (k % 3) * 0.16f)
          b.addOrganicCluster(fx, fy, fz, 0.11f * s, 0.11f * s, 0.11f * s, 3, 5, ar, ag, ab, 0.72f, seed + 200 + k)
        }
      }
    }
  }

  private fun barkColor(species: GoalSpecies): Triple<Float, Float, Float> = when (species) {
    GoalSpecies.BIRCH -> Triple(0.86f, 0.84f, 0.80f)
    GoalSpecies.PINE -> Triple(0.46f, 0.28f, 0.19f)
    GoalSpecies.CEDAR -> Triple(0.40f, 0.26f, 0.20f)
    GoalSpecies.CHERRY_BLOSSOM -> Triple(0.30f, 0.21f, 0.22f)
    GoalSpecies.OAK -> Triple(0.36f, 0.26f, 0.18f)
    else -> Triple(0.40f, 0.28f, 0.19f)
  }

  private fun foliageColor(species: GoalSpecies, season: Season): Triple<Float, Float, Float> = when (season) {
    Season.SPRING -> when (species) {
      GoalSpecies.CHERRY_BLOSSOM -> Triple(0.96f, 0.70f, 0.80f)
      GoalSpecies.PINE -> Triple(0.16f, 0.48f, 0.25f)
      GoalSpecies.CEDAR -> Triple(0.14f, 0.42f, 0.30f)
      GoalSpecies.BIRCH -> Triple(0.46f, 0.76f, 0.34f)
      GoalSpecies.WILLOW -> Triple(0.38f, 0.72f, 0.36f)
      else -> Triple(0.28f, 0.66f, 0.30f)
    }
    Season.SUMMER -> when (species) {
      GoalSpecies.PINE -> Triple(0.12f, 0.40f, 0.22f)
      GoalSpecies.CEDAR -> Triple(0.11f, 0.35f, 0.26f)
      GoalSpecies.CHERRY_BLOSSOM -> Triple(0.24f, 0.56f, 0.26f)
      GoalSpecies.WILLOW -> Triple(0.24f, 0.58f, 0.30f)
      else -> Triple(0.18f, 0.52f, 0.22f)
    }
    Season.AUTUMN -> when (species) {
      GoalSpecies.PINE -> Triple(0.14f, 0.40f, 0.22f)
      GoalSpecies.CEDAR -> Triple(0.12f, 0.36f, 0.26f)
      GoalSpecies.MAPLE -> Triple(0.88f, 0.26f, 0.14f)
      GoalSpecies.BIRCH -> Triple(0.92f, 0.74f, 0.20f)
      GoalSpecies.OAK -> Triple(0.76f, 0.44f, 0.16f)
      GoalSpecies.WILLOW -> Triple(0.78f, 0.64f, 0.24f)
      else -> Triple(0.82f, 0.50f, 0.18f)
    }
    Season.WINTER -> when (species) {
      GoalSpecies.PINE -> Triple(0.20f, 0.44f, 0.32f)
      GoalSpecies.CEDAR -> Triple(0.18f, 0.38f, 0.34f)
      else -> Triple(0.50f, 0.45f, 0.40f)
    }
  }
}
