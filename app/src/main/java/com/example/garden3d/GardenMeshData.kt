package com.example.garden3d

import com.example.models.Season
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.*
import kotlin.random.Random

/**
 * Vertex layout (10 floats = 40 bytes):
 * [0..2] position (x, y, z)
 * [3..5] normal (nx, ny, nz)
 * [6..8] color (r, g, b)
 * [9]    sway / animation weight (0 = rigid, 1 = full sway or wing/tail motion)
 */
class MeshData(val vertexBuffer: FloatBuffer, val vertexCount: Int) {
  companion object {
    const val FLOATS_PER_VERTEX = 10
    const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
  }
}

class MeshBuilder(initialFloats: Int = 8000) {
  private var data = FloatArray(initialFloats)
  private var size = 0

  private fun ensureCapacity(extra: Int) {
    if (size + extra > data.size) {
      data = data.copyOf((data.size * 2).coerceAtLeast(size + extra))
    }
  }

  fun addVertex(
    x: Float, y: Float, z: Float,
    nx: Float, ny: Float, nz: Float,
    r: Float, g: Float, b: Float,
    sway: Float,
  ) {
    ensureCapacity(10)
    data[size++] = x
    data[size++] = y
    data[size++] = z
    data[size++] = nx
    data[size++] = ny
    data[size++] = nz
    data[size++] = r.coerceIn(0f, 1f)
    data[size++] = g.coerceIn(0f, 1f)
    data[size++] = b.coerceIn(0f, 1f)
    data[size++] = sway
  }

  fun addTriangle(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    r: Float, g: Float, b: Float,
    swayA: Float = 0f, swayB: Float = 0f, swayC: Float = 0f,
  ) {
    val ux = bx - ax
    val uy = by - ay
    val uz = bz - az
    val vx = cx - ax
    val vy = cy - ay
    val vz = cz - az
    var nx = uy * vz - uz * vy
    var ny = uz * vx - ux * vz
    var nz = ux * vy - uy * vx
    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
    nx /= len
    ny /= len
    nz /= len
    addVertex(ax, ay, az, nx, ny, nz, r, g, b, swayA)
    addVertex(bx, by, bz, nx, ny, nz, r, g, b, swayB)
    addVertex(cx, cy, cz, nx, ny, nz, r, g, b, swayC)
  }

  fun addTriangleColor(
    ax: Float, ay: Float, az: Float, ar: Float, ag: Float, ab: Float,
    bx: Float, by: Float, bz: Float, br: Float, bg: Float, bb: Float,
    cx: Float, cy: Float, cz: Float, cr: Float, cg: Float, cb: Float,
    swayA: Float = 0f, swayB: Float = 0f, swayC: Float = 0f,
  ) {
    val ux = bx - ax
    val uy = by - ay
    val uz = bz - az
    val vx = cx - ax
    val vy = cy - ay
    val vz = cz - az
    var nx = uy * vz - uz * vy
    var ny = uz * vx - ux * vz
    var nz = ux * vy - uy * vx
    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
    nx /= len
    ny /= len
    nz /= len
    addVertex(ax, ay, az, nx, ny, nz, ar, ag, ab, swayA)
    addVertex(bx, by, bz, nx, ny, nz, br, bg, bb, swayB)
    addVertex(cx, cy, cz, nx, ny, nz, cr, cg, cb, swayC)
  }

  fun addQuad(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    dx: Float, dy: Float, dz: Float,
    r: Float, g: Float, b: Float,
    swayTop: Float = 0f, swayBottom: Float = 0f,
  ) {
    addTriangle(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b, swayBottom, swayBottom, swayTop)
    addTriangle(ax, ay, az, cx, cy, cz, dx, dy, dz, r, g, b, swayBottom, swayTop, swayTop)
  }

  /**
   * Adds a tapered organic limb segment between p0 and p1 with given radii.
   */
  fun addTaperedSegment(
    x0: Float, y0: Float, z0: Float, r0: Float,
    x1: Float, y1: Float, z1: Float, r1: Float,
    sides: Int,
    r: Float, g: Float, b: Float,
    sway0: Float = 0f, sway1: Float = 0f,
  ) {
    val dx = x1 - x0
    val dy = y1 - y0
    val dz = z1 - z0
    val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-4f)
    val dirX = dx / len
    val dirY = dy / len
    val dirZ = dz / len

    val upX = if (abs(dirY) < 0.9f) 0f else 1f
    val upY = if (abs(dirY) < 0.9f) 1f else 0f
    val upZ = 0f
    var tx = upY * dirZ - upZ * dirY
    var ty = upZ * dirX - upX * dirZ
    var tz = upX * dirY - upY * dirX
    val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-4f)
    tx /= tLen; ty /= tLen; tz /= tLen
    val bx = dirY * tz - dirZ * ty
    val by = dirZ * tx - dirX * tz
    val bz = dirX * ty - dirY * tx

    for (i in 0 until sides) {
      val a0 = (i.toFloat() / sides) * (2f * PI.toFloat())
      val a1 = ((i + 1).toFloat() / sides) * (2f * PI.toFloat())
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)

      val nx0 = tx * c0 + bx * s0
      val ny0 = ty * c0 + by * s0
      val nz0 = tz * c0 + bz * s0
      val nx1 = tx * c1 + bx * s1
      val ny1 = ty * c1 + by * s1
      val nz1 = tz * c1 + bz * s1

      val shade0 = 0.88f + 0.12f * c0
      val shade1 = 0.88f + 0.12f * c1
      val px00 = x0 + nx0 * r0; val py00 = y0 + ny0 * r0; val pz00 = z0 + nz0 * r0
      val px01 = x0 + nx1 * r0; val py01 = y0 + ny1 * r0; val pz01 = z0 + nz1 * r0
      val px11 = x1 + nx1 * r1; val py11 = y1 + ny1 * r1; val pz11 = z1 + nz1 * r1
      val px10 = x1 + nx0 * r1; val py10 = y1 + ny0 * r1; val pz10 = z1 + nz0 * r1

      addVertex(px00, py00, pz00, nx0, ny0, nz0, r * shade0, g * shade0, b * shade0, sway0)
      addVertex(px01, py01, pz01, nx1, ny1, nz1, r * shade1, g * shade1, b * shade1, sway0)
      addVertex(px11, py11, pz11, nx1, ny1, nz1, r * shade1, g * shade1, b * shade1, sway1)

      addVertex(px00, py00, pz00, nx0, ny0, nz0, r * shade0, g * shade0, b * shade0, sway0)
      addVertex(px11, py11, pz11, nx1, ny1, nz1, r * shade1, g * shade1, b * shade1, sway1)
      addVertex(px10, py10, pz10, nx0, ny0, nz0, r * shade0, g * shade0, b * shade0, sway1)
    }
  }

  /**
   * Adds an organic sculpted foliage/rock/cloud cluster with smooth outward normals
   * and rich upper-canopy sun tint vs lower-canopy shadow tint.
   */
  fun addOrganicCluster(
    cx: Float, cy: Float, cz: Float,
    rx: Float, ry: Float, rz: Float,
    rings: Int, sectors: Int,
    cr: Float, cg: Float, cb: Float,
    sway: Float,
    seed: Int = 17,
    bumpiness: Float = 0.16f,
  ) {
    val rng = Random(seed)
    val pts = Array(rings + 1) { Array(sectors + 1) { FloatArray(6) } }
    for (i in 0..rings) {
      val v = i.toFloat() / rings
      val phi = v * PI.toFloat()
      for (j in 0..sectors) {
        val u = j.toFloat() / sectors
        val theta = u * 2f * PI.toFloat()
        val jitter = if (i == 0 || i == rings || j == sectors) {
          if (j == sectors && i != 0 && i != rings) {
            // Match seam exactly
            val sx = pts[i][0][0] - cx
            val sy = pts[i][0][1] - cy
            val sz = pts[i][0][2] - cz
            pts[i][j][0] = cx + sx
            pts[i][j][1] = cy + sy
            pts[i][j][2] = cz + sz
            pts[i][j][3] = pts[i][0][3]
            pts[i][j][4] = pts[i][0][4]
            pts[i][j][5] = pts[i][0][5]
            continue
          }
          1f
        } else {
          1f + (rng.nextFloat() - 0.5f) * bumpiness
        }
        val nx = sin(phi) * cos(theta)
        val ny = cos(phi)
        val nz = sin(phi) * sin(theta)
        val px = nx * rx * jitter
        val py = ny * ry * jitter
        val pz = nz * rz * jitter
        pts[i][j][0] = cx + px
        pts[i][j][1] = cy + py
        pts[i][j][2] = cz + pz
        pts[i][j][3] = nx
        pts[i][j][4] = ny
        pts[i][j][5] = nz
      }
    }
    for (i in 0 until rings) {
      for (j in 0 until sectors) {
        val a = pts[i][j]
        val b = pts[i + 1][j]
        val c = pts[i + 1][j + 1]
        val d = pts[i][j + 1]

        val topTint = 0.78f + 0.34f * (1f - i.toFloat() / rings)
        val botTint = 0.78f + 0.34f * (1f - (i + 1).toFloat() / rings)

        if (i != 0) {
          addVertex(a[0], a[1], a[2], a[3], a[4], a[5], cr * topTint, cg * topTint, cb * topTint, sway)
          addVertex(b[0], b[1], b[2], b[3], b[4], b[5], cr * botTint, cg * botTint, cb * botTint, sway)
          addVertex(d[0], d[1], d[2], d[3], d[4], d[5], cr * topTint, cg * topTint, cb * topTint, sway)
        }
        if (i != rings - 1) {
          addVertex(b[0], b[1], b[2], b[3], b[4], b[5], cr * botTint, cg * botTint, cb * botTint, sway)
          addVertex(c[0], c[1], c[2], c[3], c[4], c[5], cr * botTint, cg * botTint, cb * botTint, sway)
          addVertex(d[0], d[1], d[2], d[3], d[4], d[5], cr * topTint, cg * topTint, cb * topTint, sway)
        }
      }
    }
  }

  fun build(): MeshData {
    val bb = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
    val fb = bb.asFloatBuffer()
    fb.put(data, 0, size)
    fb.position(0)
    return MeshData(fb, size / MeshData.FLOATS_PER_VERTEX)
  }
}

object GardenTerrain {
  const val WATER_LEVEL = -0.26f
  const val POND_CENTER_X = 5.2f
  const val POND_CENTER_Z = 3.5f

  fun streamCenterX(z: Float): Float = sin(z * 0.14f) * 3.2f

  fun pathCenterX(z: Float): Float = -4.2f + sin(z * 0.12f) * 1.6f

  fun heightAt(x: Float, z: Float): Float {
    val dist = sqrt(x * x + z * z)
    // Rolling meadow hills, subtle overlook knoll in NW, rising gracefully into foothills
    var h = sin(x * 0.15f) * cos(z * 0.15f) * 0.45f +
      sin((x + z) * 0.08f) * 0.25f +
      cos(x * 0.34f - z * 0.28f) * 0.09f

    // Northwest overlook terrace
    val knollDist = hypot(x + 9.5f, z + 8.5f)
    if (knollDist < 6.5f) {
      val k = 1f - knollDist / 6.5f
      h += k * k * 0.95f
    }

    if (dist > 14f) {
      h += ((dist - 14f) * 0.15f).coerceAtMost(3.2f)
    }

    // Winding stream channel
    val streamDist = abs(x - streamCenterX(z))
    if (streamDist < 2.4f) {
      val t = 1f - (streamDist / 2.4f)
      h -= t * t * 0.82f
    }

    // Serene pond basin around (5.2, 3.5)
    val pondDist = hypot(x - POND_CENTER_X, z - POND_CENTER_Z)
    if (pondDist < 3.6f) {
      val t = 1f - (pondDist / 3.6f)
      h -= t * t * 0.92f
    }
    return h
  }

  /**
   * Computes smooth finite-difference terrain normal for realistic rolling lighting.
   */
  fun normalAt(x: Float, z: Float): Triple<Float, Float, Float> {
    val eps = 0.22f
    val hL = heightAt(x - eps, z)
    val hR = heightAt(x + eps, z)
    val hD = heightAt(x, z - eps)
    val hU = heightAt(x, z + eps)
    var nx = hL - hR
    var ny = 2f * eps
    var nz = hD - hU
    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
    nx /= len; ny /= len; nz /= len
    return Triple(nx, ny, nz)
  }

  fun terrainColorAt(x: Float, y: Float, z: Float, season: Season): Triple<Float, Float, Float> {
    val streamDist = abs(x - streamCenterX(z))
    val pondDist = hypot(x - POND_CENTER_X, z - POND_CENTER_Z)
    val waterProximity = max(
      (2.4f - streamDist).coerceAtLeast(0f) / 2.4f,
      (3.6f - pondDist).coerceAtLeast(0f) / 3.6f,
    )

    // Submerged riverbed / shoreline pebbles
    if (y < WATER_LEVEL + 0.16f || waterProximity > 0.78f) {
      val wet = if (y < WATER_LEVEL) 0.72f else 1.0f
      return when (season) {
        Season.WINTER -> Triple(0.55f * wet, 0.62f * wet, 0.68f * wet)
        else -> Triple(0.52f * wet, 0.46f * wet, 0.34f * wet)
      }
    }

    // Cobblestone Memory Path
    val pathDist = abs(x - pathCenterX(z))
    if (pathDist < 0.74f && z in -16f..14f) {
      val cobble = sin(x * 4.5f) * cos(z * 4.5f) * 0.04f
      return when (season) {
        Season.WINTER -> Triple(0.72f + cobble, 0.77f + cobble, 0.82f + cobble)
        else -> Triple(0.56f + cobble, 0.51f + cobble, 0.43f + cobble)
      }
    }

    // Multi-frequency organic grass & moss variation
    val macroNoise = sin(x * 0.28f) * cos(z * 0.25f) * 0.055f + sin((x - z) * 0.55f) * 0.03f
    val ridgeDist = hypot(x, z)
    val hillFactor = ((ridgeDist - 13f) / 14f).coerceIn(0f, 1f)

    return when (season) {
      Season.SPRING -> Triple(
        0.22f + macroNoise + hillFactor * 0.04f,
        0.56f + macroNoise - hillFactor * 0.06f,
        0.23f + macroNoise * 0.4f,
      )
      Season.SUMMER -> Triple(
        0.16f + macroNoise + hillFactor * 0.03f,
        0.47f + macroNoise - hillFactor * 0.05f,
        0.19f + macroNoise * 0.3f,
      )
      Season.AUTUMN -> {
        val leafWarmth = (sin(x * 0.4f + z * 0.3f) * 0.5f + 0.5f) * 0.14f
        Triple(
          0.44f + macroNoise + leafWarmth,
          0.42f + macroNoise * 0.6f - leafWarmth * 0.25f,
          0.18f + macroNoise * 0.2f,
        )
      }
      Season.WINTER -> {
        val snowDepth = (0.85f + macroNoise * 0.5f).coerceIn(0.76f, 0.96f)
        Triple(snowDepth * 0.94f, snowDepth * 0.97f, snowDepth)
      }
    }
  }
}
