package com.example.garden3d

import com.example.models.AppThemeId
import com.example.models.Season
import com.example.models.WeatherMode
import com.example.ui.theme.designTokensForTheme
import kotlin.math.*

data class AtmosphereState(
  val zenithR: Float, val zenithG: Float, val zenithB: Float,
  val horizonR: Float, val horizonG: Float, val horizonB: Float,
  val sunX: Float, val sunY: Float, val sunZ: Float,
  val sunR: Float, val sunG: Float, val sunB: Float,
  val ambSkyR: Float, val ambSkyG: Float, val ambSkyB: Float,
  val ambGroundR: Float, val ambGroundG: Float, val ambGroundB: Float,
  val fogR: Float, val fogG: Float, val fogB: Float,
  val fogDensity: Float,
  val cloudR: Float, val cloudG: Float, val cloudB: Float,
  val cloudAlpha: Float,
  val starAlpha: Float,
  val moonAlpha: Float,
  val sunAlpha: Float,
  val lanternGlow: Float,
  val highlightR: Float = 0.45f,
  val highlightG: Float = 1.0f,
  val highlightB: Float = 0.38f,
)

object GardenAtmosphere {

  private data class Keyframe(
    val hour: Float,
    val zenith: Triple<Float, Float, Float>,
    val horizon: Triple<Float, Float, Float>,
    val sun: Triple<Float, Float, Float>,
    val ambSky: Triple<Float, Float, Float>,
    val ambGround: Triple<Float, Float, Float>,
  )

  private val keyframes = listOf(
    Keyframe(0.0f, Triple(0.03f, 0.06f, 0.14f), Triple(0.09f, 0.15f, 0.27f), Triple(0.32f, 0.42f, 0.64f), Triple(0.14f, 0.19f, 0.30f), Triple(0.08f, 0.10f, 0.16f)),
    Keyframe(4.8f, Triple(0.06f, 0.10f, 0.22f), Triple(0.18f, 0.22f, 0.38f), Triple(0.45f, 0.46f, 0.62f), Triple(0.18f, 0.21f, 0.32f), Triple(0.10f, 0.12f, 0.18f)),
    Keyframe(6.0f, Triple(0.34f, 0.46f, 0.72f), Triple(0.95f, 0.64f, 0.50f), Triple(1.00f, 0.72f, 0.50f), Triple(0.42f, 0.36f, 0.42f), Triple(0.24f, 0.20f, 0.18f)),
    Keyframe(8.5f, Triple(0.24f, 0.58f, 0.88f), Triple(0.72f, 0.88f, 0.96f), Triple(1.00f, 0.94f, 0.84f), Triple(0.44f, 0.52f, 0.58f), Triple(0.24f, 0.28f, 0.22f)),
    Keyframe(12.5f, Triple(0.18f, 0.54f, 0.88f), Triple(0.66f, 0.86f, 0.96f), Triple(1.00f, 0.98f, 0.92f), Triple(0.48f, 0.55f, 0.62f), Triple(0.26f, 0.30f, 0.22f)),
    Keyframe(16.0f, Triple(0.22f, 0.52f, 0.84f), Triple(0.76f, 0.84f, 0.88f), Triple(1.00f, 0.90f, 0.76f), Triple(0.46f, 0.48f, 0.52f), Triple(0.26f, 0.26f, 0.20f)),
    Keyframe(17.75f, Triple(0.32f, 0.44f, 0.70f), Triple(0.98f, 0.66f, 0.38f), Triple(1.00f, 0.70f, 0.38f), Triple(0.48f, 0.38f, 0.34f), Triple(0.28f, 0.22f, 0.16f)),
    Keyframe(19.0f, Triple(0.20f, 0.24f, 0.48f), Triple(0.90f, 0.46f, 0.38f), Triple(0.95f, 0.52f, 0.34f), Triple(0.34f, 0.28f, 0.34f), Triple(0.18f, 0.14f, 0.16f)),
    Keyframe(20.5f, Triple(0.05f, 0.09f, 0.20f), Triple(0.14f, 0.20f, 0.34f), Triple(0.35f, 0.45f, 0.68f), Triple(0.16f, 0.20f, 0.32f), Triple(0.09f, 0.11f, 0.17f)),
    Keyframe(24.0f, Triple(0.03f, 0.06f, 0.14f), Triple(0.09f, 0.15f, 0.27f), Triple(0.32f, 0.42f, 0.64f), Triple(0.14f, 0.19f, 0.30f), Triple(0.08f, 0.10f, 0.16f)),
  )

  fun compute(
    normalizedHour: Float,
    season: Season,
    weather: WeatherMode,
    themeId: AppThemeId = AppThemeId.FOREST_SANCTUARY,
  ): AtmosphereState {
    val h = ((normalizedHour % 24f) + 24f) % 24f
    var k0 = keyframes.first()
    var k1 = keyframes.last()
    for (i in 0 until keyframes.size - 1) {
      if (h >= keyframes[i].hour && h <= keyframes[i + 1].hour) {
        k0 = keyframes[i]
        k1 = keyframes[i + 1]
        break
      }
    }
    val span = (k1.hour - k0.hour).coerceAtLeast(0.001f)
    val t = ((h - k0.hour) / span).coerceIn(0f, 1f)
    val smoothT = t * t * (3f - 2f * t)

    var zenR = lerp(k0.zenith.first, k1.zenith.first, smoothT)
    var zenG = lerp(k0.zenith.second, k1.zenith.second, smoothT)
    var zenB = lerp(k0.zenith.third, k1.zenith.third, smoothT)

    var horR = lerp(k0.horizon.first, k1.horizon.first, smoothT)
    var horG = lerp(k0.horizon.second, k1.horizon.second, smoothT)
    var horB = lerp(k0.horizon.third, k1.horizon.third, smoothT)

    var sunR = lerp(k0.sun.first, k1.sun.first, smoothT)
    var sunG = lerp(k0.sun.second, k1.sun.second, smoothT)
    var sunB = lerp(k0.sun.third, k1.sun.third, smoothT)

    var ambSkyR = lerp(k0.ambSky.first, k1.ambSky.first, smoothT)
    var ambSkyG = lerp(k0.ambSky.second, k1.ambSky.second, smoothT)
    var ambSkyB = lerp(k0.ambSky.third, k1.ambSky.third, smoothT)

    var ambGndR = lerp(k0.ambGround.first, k1.ambGround.first, smoothT)
    var ambGndG = lerp(k0.ambGround.second, k1.ambGround.second, smoothT)
    var ambGndB = lerp(k0.ambGround.third, k1.ambGround.third, smoothT)

    val dayFactor = when {
      h in 5.5f..19.5f -> sin(((h - 5.5f) / 14f) * PI.toFloat()).coerceIn(0f, 1f)
      else -> 0f
    }

    // Seasonal sky tinting
    if (season == Season.WINTER && dayFactor > 0.1f) {
      zenR = lerp(zenR, 0.56f, 0.35f * dayFactor)
      zenG = lerp(zenG, 0.70f, 0.35f * dayFactor)
      zenB = lerp(zenB, 0.84f, 0.30f * dayFactor)
      horR = lerp(horR, 0.82f, 0.4f * dayFactor)
      horG = lerp(horG, 0.88f, 0.4f * dayFactor)
      horB = lerp(horB, 0.94f, 0.35f * dayFactor)
    } else if (season == Season.AUTUMN && dayFactor > 0.1f) {
      horR = (horR + 0.05f * dayFactor).coerceAtMost(1f)
      horG = (horG + 0.02f * dayFactor).coerceAtMost(1f)
    }

    var cloudR = lerp(horR, 0.98f, 0.55f)
    var cloudG = lerp(horG, 0.98f, 0.55f)
    var cloudB = lerp(horB, 1.00f, 0.55f)
    var cloudAlpha = 0.88f
    var fogDensity = 0.011f
    var starMul = 1.0f
    var sunAlpha = smoothstep(5.3f, 6.4f, h) * (1f - smoothstep(18.6f, 19.6f, h))
    val moonAlpha = 1f - smoothstep(5.0f, 6.5f, h) + smoothstep(18.5f, 20.2f, h)

    when (weather) {
      WeatherMode.CLOUDY -> {
        zenR = lerp(zenR, 0.48f * (0.35f + 0.65f * dayFactor), 0.55f)
        zenG = lerp(zenG, 0.54f * (0.35f + 0.65f * dayFactor), 0.55f)
        zenB = lerp(zenB, 0.62f * (0.35f + 0.65f * dayFactor), 0.55f)
        horR = lerp(horR, 0.64f * (0.35f + 0.65f * dayFactor), 0.55f)
        horG = lerp(horG, 0.68f * (0.35f + 0.65f * dayFactor), 0.55f)
        horB = lerp(horB, 0.74f * (0.35f + 0.65f * dayFactor), 0.55f)
        sunR *= 0.62f; sunG *= 0.65f; sunB *= 0.70f
        cloudR *= 0.78f; cloudG *= 0.80f; cloudB *= 0.84f
        fogDensity = 0.017f
        starMul = 0.25f
        sunAlpha *= 0.45f
      }
      WeatherMode.LIGHT_RAIN -> {
        zenR *= 0.68f; zenG *= 0.74f; zenB *= 0.82f
        horR = lerp(horR * 0.72f, 0.52f, 0.35f)
        horG = lerp(horG * 0.75f, 0.58f, 0.35f)
        horB = lerp(horB * 0.82f, 0.66f, 0.35f)
        sunR *= 0.56f; sunG *= 0.62f; sunB *= 0.70f
        cloudR *= 0.65f; cloudG *= 0.68f; cloudB *= 0.75f
        fogDensity = 0.021f
        starMul = 0.05f
        sunAlpha *= 0.2f
      }
      WeatherMode.HEAVY_RAIN -> {
        zenR *= 0.48f; zenG *= 0.54f; zenB *= 0.64f
        horR = lerp(horR * 0.55f, 0.42f, 0.45f)
        horG = lerp(horG * 0.58f, 0.48f, 0.45f)
        horB = lerp(horB * 0.65f, 0.56f, 0.45f)
        sunR *= 0.42f; sunG *= 0.48f; sunB *= 0.58f
        cloudR *= 0.50f; cloudG *= 0.54f; cloudB *= 0.62f
        fogDensity = 0.028f
        starMul = 0f
        sunAlpha = 0f
      }
      WeatherMode.SNOW -> {
        zenR = lerp(zenR, 0.66f * (0.35f + 0.65f * dayFactor), 0.55f)
        zenG = lerp(zenG, 0.74f * (0.35f + 0.65f * dayFactor), 0.55f)
        zenB = lerp(zenB, 0.84f * (0.35f + 0.65f * dayFactor), 0.55f)
        horR = lerp(horR, 0.80f * (0.35f + 0.65f * dayFactor), 0.55f)
        horG = lerp(horG, 0.85f * (0.35f + 0.65f * dayFactor), 0.55f)
        horB = lerp(horB, 0.90f * (0.35f + 0.65f * dayFactor), 0.55f)
        sunR *= 0.72f; sunG *= 0.76f; sunB *= 0.82f
        fogDensity = 0.024f
        starMul = 0.1f
        sunAlpha *= 0.35f
      }
      WeatherMode.FOG -> {
        val mist = 0.78f * (0.32f + 0.68f * dayFactor)
        zenR = lerp(zenR, mist, 0.65f); zenG = lerp(zenG, mist + 0.03f, 0.65f); zenB = lerp(zenB, mist + 0.05f, 0.65f)
        horR = lerp(horR, mist + 0.04f, 0.78f); horG = lerp(horG, mist + 0.06f, 0.78f); horB = lerp(horB, mist + 0.08f, 0.78f)
        sunR *= 0.65f; sunG *= 0.68f; sunB *= 0.72f
        fogDensity = 0.042f
        starMul = 0.05f
        sunAlpha *= 0.25f
      }
      WeatherMode.CLEAR, WeatherMode.WINDY -> Unit
    }

    // Solar direction (arcs east -> zenith -> west; moonlight at night)
    val isDaylight = h in 5.5f..19.5f
    val arcAngle = if (isDaylight) {
      ((h - 5.5f) / 14f) * PI.toFloat()
    } else {
      val nightProgress = if (h > 19.5f) (h - 19.5f) / 10f else (h + 4.5f) / 10f
      nightProgress.coerceIn(0f, 1f) * PI.toFloat()
    }
    val sunX = cos(arcAngle) * 0.85f
    val sunY = sin(arcAngle).coerceAtLeast(0.22f)
    val sunZ = 0.42f

    val starAlpha = ((1f - dayFactor * 2.2f).coerceIn(0f, 1f)) * starMul
    val lanternGlow = (1f - dayFactor * 1.8f).coerceIn(0f, 1f)

    // Blend subtle theme atmosphere tint from active Garden3DPalette
    val palette = designTokensForTheme(themeId).garden3d
    val themeBlend = (palette.tintStrength * (if (themeId.isDark && dayFactor < 0.5f) 0.70f else 0.42f)).coerceIn(0f, 0.72f)
    zenR = lerp(zenR, palette.skyZenithTint.red, themeBlend).coerceIn(0f, 1f)
    zenG = lerp(zenG, palette.skyZenithTint.green, themeBlend).coerceIn(0f, 1f)
    zenB = lerp(zenB, palette.skyZenithTint.blue, themeBlend).coerceIn(0f, 1f)

    horR = lerp(horR, palette.skyHorizonTint.red, themeBlend).coerceIn(0f, 1f)
    horG = lerp(horG, palette.skyHorizonTint.green, themeBlend).coerceIn(0f, 1f)
    horB = lerp(horB, palette.skyHorizonTint.blue, themeBlend).coerceIn(0f, 1f)

    sunR = lerp(sunR, palette.sunTint.red, themeBlend * 0.55f).coerceIn(0f, 1f)
    sunG = lerp(sunG, palette.sunTint.green, themeBlend * 0.55f).coerceIn(0f, 1f)
    sunB = lerp(sunB, palette.sunTint.blue, themeBlend * 0.55f).coerceIn(0f, 1f)

    ambSkyR = lerp(ambSkyR, palette.ambientTint.red, themeBlend * 0.65f).coerceIn(0f, 1f)
    ambSkyG = lerp(ambSkyG, palette.ambientTint.green, themeBlend * 0.65f).coerceIn(0f, 1f)
    ambSkyB = lerp(ambSkyB, palette.ambientTint.blue, themeBlend * 0.65f).coerceIn(0f, 1f)

    val fogR = lerp(horR, palette.fogTint.red, themeBlend * 0.75f).coerceIn(0f, 1f)
    val fogG = lerp(horG, palette.fogTint.green, themeBlend * 0.75f).coerceIn(0f, 1f)
    val fogB = lerp(horB, palette.fogTint.blue, themeBlend * 0.75f).coerceIn(0f, 1f)

    return AtmosphereState(
      zenithR = zenR, zenithG = zenG, zenithB = zenB,
      horizonR = horR, horizonG = horG, horizonB = horB,
      sunX = sunX, sunY = sunY, sunZ = sunZ,
      sunR = sunR, sunG = sunG, sunB = sunB,
      ambSkyR = ambSkyR, ambSkyG = ambSkyG, ambSkyB = ambSkyB,
      ambGroundR = ambGndR.coerceIn(0f, 1f), ambGroundG = ambGndG.coerceIn(0f, 1f), ambGroundB = ambGndB.coerceIn(0f, 1f),
      fogR = fogR, fogG = fogG, fogB = fogB,
      fogDensity = fogDensity,
      cloudR = cloudR.coerceIn(0f, 1f), cloudG = cloudG.coerceIn(0f, 1f), cloudB = cloudB.coerceIn(0f, 1f),
      cloudAlpha = cloudAlpha.coerceIn(0f, 1f),
      starAlpha = starAlpha.coerceIn(0f, 1f),
      moonAlpha = (moonAlpha.coerceIn(0f, 1f) * starMul.coerceAtLeast(0.3f)).coerceIn(0f, 1f),
      sunAlpha = sunAlpha.coerceIn(0f, 1f),
      lanternGlow = lanternGlow,
      highlightR = palette.highlightR.coerceIn(0f, 1f),
      highlightG = palette.highlightG.coerceIn(0f, 1f),
      highlightB = palette.highlightB.coerceIn(0f, 1f),
    )
  }

  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

  private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }
}
