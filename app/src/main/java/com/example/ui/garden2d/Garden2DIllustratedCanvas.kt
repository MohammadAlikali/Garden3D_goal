package com.example.ui.garden2d

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.glass.GlassCard
import com.example.ui.theme.Garden2DPalette
import com.example.ui.theme.LocalLifeGardenTokens
import kotlin.math.*

private data class Positioned2DPlant(
  val node: GardenPlantNode,
  val basePos: Offset,
  val plotGroupIndex: Int,
)

private data class PlotBedBounds(
  val categoryKey: String,
  val label: String,
  val center: Offset,
  val width: Float,
  val height: Float,
)

/**
 * Distinct, genuinely 2D illustrated botanical garden mode.
 * Features atmospheric sky, layered mountain ridges & rolling hills,
 * winding water stream + pond, stepping-stone memory path,
 * category-grouped soil plots, and crisp ink-outlined, shaded botanical
 * illustrations for all 8 species x 7 growth stages.
 */
@Composable
fun Garden2DIllustratedCanvas(
  sceneState: GardenSceneState,
  selectedGoalId: Long?,
  cameraResetSignal: Int,
  onSelectPlant: (GardenPlantNode?) -> Unit,
  modifier: Modifier = Modifier,
  showAreaFilters: Boolean = true,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val palette = tokens.garden2d

  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var zoom by remember { mutableFloatStateOf(1f) }
  var canvasSize by remember { mutableStateOf(Size(1080f, 1920f)) }
  var selectedAreaKey by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(cameraResetSignal) {
    if (cameraResetSignal > 0) {
      panOffset = Offset.Zero
      zoom = 1f
      selectedAreaKey = null
    }
  }

  val availableCategories = remember(sceneState.plants) {
    sceneState.plants
      .map { it.categoryKey to (it.customCategoryName ?: strings.categoryName(GoalCategory.fromKey(it.categoryKey))) }
      .distinctBy { it.first }
  }

  val visiblePlants = remember(sceneState.plants, selectedAreaKey) {
    if (selectedAreaKey == null) sceneState.plants
    else sceneState.plants.filter { it.categoryKey == selectedAreaKey }
  }

  // Gentle ambient phase for water shimmer, clouds, and weather particles (static if reducedMotion)
  val ambientPhase by if (!sceneState.reducedMotion) {
    val infinite = rememberInfiniteTransition(label = "garden2d_ambient")
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 12_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "garden2d_cycle",
    )
  } else {
    remember { mutableFloatStateOf(0.25f) }
  }

  // Arrange plants cleanly into terraced category soil beds in 2D landscape space
  val layoutResult = remember(visiblePlants, panOffset, zoom, canvasSize, strings) {
    val w = canvasSize.width.coerceAtLeast(320f)
    val h = canvasSize.height.coerceAtLeast(320f)
    val grouped = visiblePlants.groupBy { it.categoryKey }
    val groupEntries = grouped.entries.toList()
    val beds = mutableListOf<PlotBedBounds>()
    val placed = mutableListOf<Positioned2DPlant>()

    val baseScale = (min(w, h) / 720f).coerceIn(0.65f, 1.55f) * zoom
    val centerX = w * 0.5f + panOffset.x
    val meadowTopY = h * 0.44f + panOffset.y

    if (groupEntries.isNotEmpty()) {
      val cols = if (groupEntries.size == 1) 1 else 2
      val rows = (groupEntries.size + cols - 1) / cols
      val cellW = (w * 0.40f) * zoom
      val cellH = (h * 0.19f) * zoom

      groupEntries.forEachIndexed { groupIdx, (catKey, nodes) ->
        val col = groupIdx % cols
        val row = groupIdx / cols
        val colOffset = (col - (cols - 1) * 0.5f) * (cellW * 1.06f)
        val rowOffset = row * (cellH * 1.05f) + 64f * baseScale
        val bedCx = centerX + colOffset
        val bedCy = meadowTopY + rowOffset
        val bedW = max(cellW * 0.86f, (nodes.size.coerceAtMost(3) * 86f + 44f) * baseScale)
        val bedH = (86f + ((nodes.size - 1) / 3) * 42f) * baseScale
        val catLabel = nodes.firstOrNull()?.let { n ->
          n.customCategoryName ?: strings.categoryName(GoalCategory.fromKey(n.categoryKey))
        } ?: catKey

        beds.add(PlotBedBounds(catKey, catLabel, Offset(bedCx, bedCy), bedW, bedH))

        nodes.forEachIndexed { idx, node ->
          val localCols = min(nodes.size, 3).coerceAtLeast(1)
          val lCol = idx % localCols
          val lRow = idx / localCols
          val spacingX = (bedW * 0.72f) / max(1, localCols)
          val px = bedCx + (lCol - (localCols - 1) * 0.5f) * spacingX
          val py = bedCy + (lRow - 0.15f) * (36f * baseScale)
          placed.add(Positioned2DPlant(node, Offset(px, py), groupIdx))
        }
      }
    }
    beds to placed
  }

  val plotBeds = layoutResult.first
  val positionedPlants = layoutResult.second

  Box(modifier = modifier.fillMaxSize()) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .semantics {
          contentDescription = "${strings.switch2D}: ${visiblePlants.size} ${strings.navGoals}"
        }
        .pointerInput(Unit) {
          detectTransformGestures { _, pan, gestureZoom, _ ->
            zoom = (zoom * gestureZoom).coerceIn(0.65f, 2.5f)
            panOffset = Offset(
              (panOffset.x + pan.x).coerceIn(-700f, 700f),
              (panOffset.y + pan.y).coerceIn(-500f, 500f),
            )
          }
        }
        .pointerInput(positionedPlants, zoom) {
          detectTapGestures { tap ->
            val hitRadius = 96f * zoom.coerceIn(0.8f, 1.5f)
            val hit = positionedPlants.minByOrNull { item ->
              hypot(item.basePos.x - tap.x, (item.basePos.y - 26f * zoom) - tap.y)
            }
            if (hit != null && hypot(hit.basePos.x - tap.x, (hit.basePos.y - 26f * zoom) - tap.y) < hitRadius) {
              onSelectPlant(hit.node)
            } else {
              onSelectPlant(null)
            }
          }
        },
    ) {
      canvasSize = size
      val w = size.width
      val h = size.height
      val hour = sceneState.normalizedHour
      val isNight = hour < 5.3f || hour > 19.7f
      val isGolden = hour in 5.3f..7.2f || hour in 17.0f..19.7f

      // 1. Atmospheric Sky (blended cleanly with theme's Garden2DPalette + time of day)
      val (skyTop, skyBot) = resolve2DSky(palette, hour, sceneState.season, sceneState.weatherMode)
      drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBot), startY = 0f, endY = h * 0.48f),
        size = Size(w, h * 0.48f),
      )

      // Night stars or Sun/Moon orb
      if (isNight) {
        for (i in 0 until 24) {
          val sx = ((i * 173) % 97) / 100f * w
          val sy = ((i * 89) % 34) / 100f * h + 16f
          val twinkle = if (sceneState.reducedMotion) 0.7f else (0.45f + 0.55f * abs(sin(ambientPhase * PI.toFloat() * 2f + i)))
          drawCircle(Color.White.copy(alpha = twinkle * 0.75f), radius = (1.6f + (i % 3) * 0.9f), center = Offset(sx, sy))
        }
      }

      val celestialX = w * (0.18f + 0.64f * ((hour - 6f).coerceIn(0f, 12f) / 12f))
      val celestialY = if (isNight) h * 0.14f else h * (0.24f - 0.12f * sin(((hour - 6f).coerceIn(0f, 12f) / 12f) * PI.toFloat()))
      if (isNight) {
        drawCircle(Color(0xFFEAF4FF).copy(alpha = 0.22f), radius = 44f, center = Offset(celestialX, celestialY))
        drawCircle(Color(0xFFF3F8FF), radius = 22f, center = Offset(celestialX, celestialY))
      } else {
        val sunColor = if (isGolden) Color(0xFFFFCA6C) else Color(0xFFFFF2C2)
        drawCircle(sunColor.copy(alpha = 0.26f), radius = 56f, center = Offset(celestialX, celestialY))
        drawCircle(sunColor, radius = 26f, center = Offset(celestialX, celestialY))
      }

      // 2. Soft Illustrated Drifting Clouds
      if (sceneState.weatherMode != WeatherMode.CLEAR || !isNight) {
        val cloudAlpha = when (sceneState.weatherMode) {
          WeatherMode.CLOUDY, WeatherMode.LIGHT_RAIN, WeatherMode.HEAVY_RAIN -> 0.62f
          WeatherMode.FOG -> 0.72f
          else -> 0.42f
        }
        val drift = if (sceneState.reducedMotion) 0f else ambientPhase * w * 0.35f
        for (c in 0 until 4) {
          val cx = ((c * w * 0.32f + drift) % (w + 180f)) - 90f
          val cy = h * (0.10f + (c % 2) * 0.07f)
          drawIllustratedCloud(Offset(cx, cy), scale = 0.85f + (c % 2) * 0.35f, color = Color.White.copy(alpha = cloudAlpha))
        }
      }

      // 3. Distant Mountain Ridges & Rolling Mid-Hills
      val ridgePath = Path().apply {
        moveTo(0f, h * 0.38f)
        lineTo(w * 0.16f, h * 0.26f)
        lineTo(w * 0.36f, h * 0.34f)
        lineTo(w * 0.58f, h * 0.23f)
        lineTo(w * 0.82f, h * 0.33f)
        lineTo(w, h * 0.27f)
        lineTo(w, h * 0.48f)
        lineTo(0f, h * 0.48f)
        close()
      }
      drawPath(ridgePath, color = palette.distantRidge.copy(alpha = if (isNight) 0.55f else 0.85f))

      val midHillPath = Path().apply {
        moveTo(0f, h * 0.41f)
        quadraticTo(w * 0.26f, h * 0.32f, w * 0.52f, h * 0.39f)
        quadraticTo(w * 0.80f, h * 0.44f, w, h * 0.35f)
        lineTo(w, h * 0.52f)
        lineTo(0f, h * 0.52f)
        close()
      }
      drawPath(midHillPath, color = palette.midHill)

      // 4. Sunlit Botanical Meadow Base
      val meadowTop = seasonAdjustedMeadow(palette.meadowTop, sceneState.season, isTop = true)
      val meadowBot = seasonAdjustedMeadow(palette.meadowBottom, sceneState.season, isTop = false)
      drawRect(
        brush = Brush.verticalGradient(listOf(meadowTop, meadowBot), startY = h * 0.39f, endY = h),
        topLeft = Offset(0f, h * 0.39f),
        size = Size(w, h * 0.61f),
      )

      // Subtle grass tufts on meadow
      val tuftColor = palette.foliageHighlight.copy(alpha = 0.32f)
      for (t in 0 until 16) {
        val tx = ((t * 199 + 47) % 100) / 100f * w
        val ty = h * (0.43f + ((t * 73) % 52) / 100f)
        drawLine(tuftColor, Offset(tx, ty), Offset(tx - 5f, ty - 9f), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawLine(tuftColor, Offset(tx, ty), Offset(tx + 4f, ty - 11f), strokeWidth = 2.2f, cap = StrokeCap.Round)
      }

      // 5. Winding Illustrated Stream & Pond
      val streamPath = Path().apply {
        moveTo(w * 0.56f + panOffset.x * 0.35f, h * 0.40f)
        cubicTo(
          w * 0.34f + panOffset.x * 0.55f, h * 0.56f,
          w * 0.74f + panOffset.x * 0.75f, h * 0.76f,
          w * 0.46f + panOffset.x * 0.90f, h,
        )
      }
      drawPath(
        streamPath,
        color = palette.inkOutline.copy(alpha = 0.35f),
        style = Stroke(width = 34f * zoom, cap = StrokeCap.Round),
      )
      drawPath(
        streamPath,
        color = palette.waterFill.copy(alpha = 0.88f),
        style = Stroke(width = 28f * zoom, cap = StrokeCap.Round),
      )
      drawPath(
        streamPath,
        color = palette.waterHighlight.copy(alpha = 0.55f),
        style = Stroke(width = 8f * zoom, cap = StrokeCap.Round),
      )

      // Serene pond in foreground right
      val pondTopLeft = Offset(w * 0.64f + panOffset.x * 0.75f, h * 0.77f + panOffset.y * 0.6f)
      val pondSize = Size(138f * zoom, 74f * zoom)
      drawOval(
        color = palette.inkOutline.copy(alpha = 0.42f),
        topLeft = Offset(pondTopLeft.x - 3f, pondTopLeft.y - 3f),
        size = Size(pondSize.width + 6f, pondSize.height + 6f),
      )
      drawOval(color = palette.waterFill, topLeft = pondTopLeft, size = pondSize)
      val rippleOffset = if (sceneState.reducedMotion) 0f else sin(ambientPhase * PI.toFloat() * 4f) * 6f
      drawOval(
        color = palette.waterHighlight.copy(alpha = 0.55f),
        topLeft = Offset(pondTopLeft.x + 22f * zoom + rippleOffset, pondTopLeft.y + 18f * zoom),
        size = Size(58f * zoom, 20f * zoom),
        style = Stroke(width = 2.5f),
      )

      // 6. Stepping Stones Memory Path
      val stoneCount = sceneState.memoryMarkerCount.coerceIn(0, 14)
      for (i in 0 until stoneCount) {
        val sy = h * 0.45f + i * 32f * zoom + panOffset.y * 0.55f
        val sx = w * 0.16f + sin(i * 0.75f) * 20f * zoom + panOffset.x * 0.6f
        drawOval(
          color = palette.inkOutline.copy(alpha = 0.45f),
          topLeft = Offset(sx - 12f * zoom, sy - 7f * zoom),
          size = Size(24f * zoom, 14f * zoom),
        )
        drawOval(
          color = palette.stonePath,
          topLeft = Offset(sx - 10f * zoom, sy - 5.5f * zoom),
          size = Size(20f * zoom, 11f * zoom),
        )
      }

      // 7. Terraced Category Soil Beds / Garden Plots
      plotBeds.forEach { bed ->
        val topLeft = Offset(bed.center.x - bed.width * 0.5f, bed.center.y - bed.height * 0.32f)
        val bedSize = Size(bed.width, bed.height * 0.76f)
        val corner = CornerRadius(24f * zoom, 24f * zoom)
        drawRoundRect(
          color = palette.soil.copy(alpha = 0.88f),
          topLeft = topLeft,
          size = bedSize,
          cornerRadius = corner,
        )
        drawRoundRect(
          color = palette.inkOutline.copy(alpha = 0.55f),
          topLeft = topLeft,
          size = bedSize,
          cornerRadius = corner,
          style = Stroke(width = 2.4f),
        )
        // Raised mulch rim highlight
        drawRoundRect(
          color = palette.stonePath.copy(alpha = 0.22f),
          topLeft = Offset(topLeft.x + 6f, topLeft.y + 5f),
          size = Size((bedSize.width - 12f).coerceAtLeast(10f), (bedSize.height - 10f).coerceAtLeast(10f)),
          cornerRadius = corner,
          style = Stroke(width = 1.5f),
        )
      }

      // 8. Botanical Illustrations (8 Species x 7 Stages), depth-sorted back-to-front
      val strokeScale = zoom.coerceIn(0.8f, 1.5f)
      positionedPlants
        .sortedBy { it.basePos.y }
        .forEach { placed ->
          drawIllustratedBotanicalPlant(
            node = placed.node,
            base = placed.basePos,
            zoom = zoom,
            strokeScale = strokeScale,
            season = sceneState.season,
            palette = palette,
            isSelected = selectedGoalId == placed.node.goalId,
          )
        }

      // 9. Atmospheric Weather Overlay (Rain, Snow, Autumn Leaves, Spring Petals, Fireflies)
      draw2DWeatherOverlay(
        weather = sceneState.weatherMode,
        season = sceneState.season,
        isNight = isNight,
        phase = ambientPhase,
        reducedMotion = sceneState.reducedMotion,
        palette = palette,
      )
    }

    // Floating Category / Garden Plots Filter Bar
    if (showAreaFilters && availableCategories.size > 1) {
      GlassCard(
        elevated = false,
        reducedMotion = sceneState.reducedMotion,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(start = 12.dp, end = 80.dp, bottom = 14.dp)
          .testTag("garden_2d_area_filters"),
      ) {
        LazyRow(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          item {
            Icon(
              Icons.Rounded.FilterList,
              contentDescription = strings.garden2DPlotsLabel,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          item {
            FilterChip(
              selected = selectedAreaKey == null,
              onClick = { selectedAreaKey = null },
              label = { Text(strings.garden2DAreaAll, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
          items(availableCategories, key = { it.first }) { (key, label) ->
            FilterChip(
              selected = selectedAreaKey == key,
              onClick = { selectedAreaKey = if (selectedAreaKey == key) null else key },
              label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
        }
      }
    }
  }
}

private fun DrawScope.drawIllustratedCloud(center: Offset, scale: Float, color: Color) {
  drawCircle(color, radius = 24f * scale, center = center)
  drawCircle(color, radius = 18f * scale, center = Offset(center.x - 20f * scale, center.y + 6f * scale))
  drawCircle(color, radius = 19f * scale, center = Offset(center.x + 22f * scale, center.y + 5f * scale))
}

private fun DrawScope.drawIllustratedBotanicalPlant(
  node: GardenPlantNode,
  base: Offset,
  zoom: Float,
  strokeScale: Float,
  season: Season,
  palette: Garden2DPalette,
  isSelected: Boolean,
) {
  val stageScale = (0.42f + node.growthStage.level * 0.13f) * zoom
  val outlineW = 2.2f * strokeScale

  if (isSelected) {
    drawOval(
      color = palette.selectionHalo.copy(alpha = 0.36f),
      topLeft = Offset(base.x - 40f * stageScale, base.y - 16f * stageScale),
      size = Size(80f * stageScale, 28f * stageScale),
    )
    drawCircle(
      color = palette.selectionHalo.copy(alpha = 0.25f),
      radius = 48f * stageScale,
      center = Offset(base.x, base.y - 34f * stageScale),
      style = Stroke(width = 3f),
    )
  }

  // Soft ground shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.18f),
    topLeft = Offset(base.x - 26f * stageScale, base.y - 6f * stageScale),
    size = Size(52f * stageScale, 14f * stageScale),
  )

  when (node.growthStage) {
    GrowthStage.SEED -> {
      drawOval(
        color = palette.soil,
        topLeft = Offset(base.x - 16f * zoom, base.y - 8f * zoom),
        size = Size(32f * zoom, 16f * zoom),
      )
      drawOval(
        color = palette.inkOutline,
        topLeft = Offset(base.x - 16f * zoom, base.y - 8f * zoom),
        size = Size(32f * zoom, 16f * zoom),
        style = Stroke(width = outlineW),
      )
      drawCircle(palette.foliageHighlight, radius = 5f * zoom, center = Offset(base.x, base.y - 10f * zoom))
      return
    }
    GrowthStage.SPROUT -> {
      val stemPath = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(base.x - 3f * zoom, base.y - 14f * zoom, base.x, base.y - 24f * zoom)
      }
      drawPath(stemPath, palette.foliageMain, style = Stroke(width = 3.5f * zoom, cap = StrokeCap.Round))
      drawOval(palette.foliageHighlight, Offset(base.x - 14f * zoom, base.y - 28f * zoom), Size(14f * zoom, 9f * zoom))
      drawOval(palette.foliageMain, Offset(base.x, base.y - 26f * zoom), Size(14f * zoom, 9f * zoom))
      drawOval(palette.inkOutline, Offset(base.x - 14f * zoom, base.y - 28f * zoom), Size(14f * zoom, 9f * zoom), style = Stroke(width = outlineW * 0.8f))
      drawOval(palette.inkOutline, Offset(base.x, base.y - 26f * zoom), Size(14f * zoom, 9f * zoom), style = Stroke(width = outlineW * 0.8f))
      return
    }
    GrowthStage.YOUNG_PLANT -> {
      val stemH = 34f * zoom
      drawLine(palette.foliageShadow, base, Offset(base.x, base.y - stemH), strokeWidth = 4f * zoom, cap = StrokeCap.Round)
      for (lvl in 0..1) {
        val ly = base.y - (16f + lvl * 13f) * zoom
        val lw = (18f - lvl * 3f) * zoom
        drawOval(palette.foliageMain, Offset(base.x - lw, ly - 5f * zoom), Size(lw, 10f * zoom))
        drawOval(palette.foliageHighlight, Offset(base.x, ly - 6f * zoom), Size(lw, 10f * zoom))
        drawOval(palette.inkOutline, Offset(base.x - lw, ly - 5f * zoom), Size(lw, 10f * zoom), style = Stroke(width = outlineW * 0.7f))
        drawOval(palette.inkOutline, Offset(base.x, ly - 6f * zoom), Size(lw, 10f * zoom), style = Stroke(width = outlineW * 0.7f))
      }
      return
    }
    else -> Unit
  }

  // Woody stages: SAPLING, DEVELOPING_TREE, MATURE_TREE, FLOWERING_TREE
  val trunkColor = if (node.species == GoalSpecies.BIRCH) palette.trunkBirch else palette.trunkDark
  val trunkH = when (node.growthStage) {
    GrowthStage.SAPLING -> 36f * stageScale
    GrowthStage.DEVELOPING_TREE -> 46f * stageScale
    else -> 54f * stageScale
  }
  val trunkW = when (node.growthStage) {
    GrowthStage.SAPLING -> 7f * stageScale
    else -> 11f * stageScale
  }

  // Tapered Trunk + Outline
  val trunkPath = Path().apply {
    moveTo(base.x - trunkW * 0.65f, base.y)
    lineTo(base.x - trunkW * 0.35f, base.y - trunkH)
    lineTo(base.x + trunkW * 0.35f, base.y - trunkH)
    lineTo(base.x + trunkW * 0.65f, base.y)
    close()
  }
  drawPath(trunkPath, trunkColor)
  drawPath(trunkPath, palette.inkOutline, style = Stroke(width = outlineW, join = StrokeJoin.Round))

  if (node.species == GoalSpecies.BIRCH) {
    for (b in 1..4) {
      val by = base.y - trunkH * (b * 0.2f)
      drawLine(
        palette.inkOutline.copy(alpha = 0.65f),
        Offset(base.x - trunkW * 0.3f, by),
        Offset(base.x + trunkW * 0.25f, by),
        strokeWidth = 1.6f * zoom,
      )
    }
  }

  // Seasonal foliage color modulation anchored to theme palette
  val baseFoliage = when (season) {
    Season.AUTUMN -> when (node.species) {
      GoalSpecies.PINE, GoalSpecies.CEDAR -> palette.foliageMain
      GoalSpecies.MAPLE -> Color(0xFFD6512B)
      else -> Color(0xFFD9933B)
    }
    Season.WINTER -> if (node.species == GoalSpecies.PINE || node.species == GoalSpecies.CEDAR) {
      lerp(palette.foliageMain, Color(0xFF5D897E), 0.35f)
    } else {
      lerp(palette.foliageMain, palette.stonePath, 0.45f)
    }
    Season.SPRING -> if (node.species == GoalSpecies.CHERRY_BLOSSOM) palette.blossomAccent else palette.foliageMain
    Season.SUMMER -> palette.foliageMain
  }
  val hiFoliage = lerp(baseFoliage, palette.foliageHighlight, 0.45f)
  val shFoliage = lerp(baseFoliage, palette.foliageShadow, 0.45f)

  val crownY = base.y - trunkH
  val radius = when (node.growthStage) {
    GrowthStage.SAPLING -> 22f * stageScale
    GrowthStage.DEVELOPING_TREE -> 28f * stageScale
    else -> 34f * stageScale
  }

  when (node.species) {
    GoalSpecies.PINE -> {
      // 3 crisp tiered conifer triangles with ink outlines
      for (tier in 0..2) {
        val tw = radius * (1.28f - tier * 0.24f)
        val ty = crownY + 8f * stageScale - tier * (radius * 0.56f)
        val th = radius * 0.92f
        val tri = Path().apply {
          moveTo(base.x, ty - th)
          lineTo(base.x + tw, ty)
          lineTo(base.x - tw, ty)
          close()
        }
        drawPath(tri, if (tier == 0) shFoliage else if (tier == 1) baseFoliage else hiFoliage)
        drawPath(tri, palette.inkOutline, style = Stroke(width = outlineW, join = StrokeJoin.Round))
      }
    }
    GoalSpecies.CEDAR -> {
      // Horizontal layered cedar bough plates
      for (tier in 0..2) {
        val plateW = radius * (2.2f - tier * 0.45f)
        val plateH = radius * 0.46f
        val py = crownY - tier * (radius * 0.52f) - 2f * stageScale
        drawOval(
          color = if (tier == 0) shFoliage else if (tier == 1) baseFoliage else hiFoliage,
          topLeft = Offset(base.x - plateW * 0.5f, py - plateH * 0.5f),
          size = Size(plateW, plateH),
        )
        drawOval(
          color = palette.inkOutline,
          topLeft = Offset(base.x - plateW * 0.5f, py - plateH * 0.5f),
          size = Size(plateW, plateH),
          style = Stroke(width = outlineW),
        )
      }
    }
    GoalSpecies.WILLOW -> {
      // Domed upper canopy + cascading weeping fronds
      drawCircle(shFoliage, radius * 0.96f, Offset(base.x, crownY - radius * 0.35f))
      drawCircle(baseFoliage, radius * 0.85f, Offset(base.x - radius * 0.28f, crownY - radius * 0.45f))
      drawCircle(hiFoliage, radius * 0.58f, Offset(base.x + radius * 0.15f, crownY - radius * 0.68f))
      drawCircle(palette.inkOutline, radius * 0.96f, Offset(base.x, crownY - radius * 0.35f), style = Stroke(width = outlineW))
      for (f in -3..3) {
        val fx = base.x + f * (radius * 0.25f)
        val sway = sin(f * 0.7f) * 5f * zoom
        drawLine(
          shFoliage,
          Offset(fx, crownY - radius * 0.1f),
          Offset(fx + sway, base.y - 8f * stageScale),
          strokeWidth = 3.2f * zoom,
          cap = StrokeCap.Round,
        )
      }
    }
    GoalSpecies.MAPLE -> {
      // Crisp 3-lobe scalloped autumn/maple cloud
      val lobes = listOf(
        Offset(base.x - radius * 0.52f, crownY - radius * 0.18f) to radius * 0.68f,
        Offset(base.x + radius * 0.52f, crownY - radius * 0.18f) to radius * 0.68f,
        Offset(base.x, crownY - radius * 0.62f) to radius * 0.82f,
      )
      lobes.forEach { (c, r) -> drawCircle(shFoliage, r, c) }
      drawCircle(baseFoliage, radius * 0.78f, Offset(base.x, crownY - radius * 0.42f))
      drawCircle(hiFoliage, radius * 0.48f, Offset(base.x - radius * 0.2f, crownY - radius * 0.68f))
      lobes.forEach { (c, r) -> drawCircle(palette.inkOutline, r, c, style = Stroke(width = outlineW)) }
    }
    else -> {
      // OAK, BIRCH, CHERRY_BLOSSOM, APPLE: shaded multi-lobe botanical canopy
      drawCircle(shFoliage, radius * 0.76f, Offset(base.x - radius * 0.50f, crownY - radius * 0.12f))
      drawCircle(shFoliage, radius * 0.76f, Offset(base.x + radius * 0.50f, crownY - radius * 0.12f))
      drawCircle(baseFoliage, radius * 0.92f, Offset(base.x, crownY - radius * 0.46f))
      drawCircle(hiFoliage, radius * 0.52f, Offset(base.x - radius * 0.22f, crownY - radius * 0.68f))

      drawCircle(palette.inkOutline, radius * 0.76f, Offset(base.x - radius * 0.50f, crownY - radius * 0.12f), style = Stroke(width = outlineW))
      drawCircle(palette.inkOutline, radius * 0.76f, Offset(base.x + radius * 0.50f, crownY - radius * 0.12f), style = Stroke(width = outlineW))
      drawCircle(palette.inkOutline, radius * 0.92f, Offset(base.x, crownY - radius * 0.46f), style = Stroke(width = outlineW))
    }
  }

  // Flowering / Fruiting / Radiant Crown highlights
  if (node.growthStage == GrowthStage.FLOWERING_TREE || node.growthStage == GrowthStage.MATURE_TREE) {
    val count = if (node.growthStage == GrowthStage.FLOWERING_TREE) 6 else 3
    val accentColor = when (node.species) {
      GoalSpecies.APPLE -> Color(0xFFE0484D)
      GoalSpecies.CHERRY_BLOSSOM -> Color(0xFFFFD8E4)
      else -> palette.blossomAccent
    }
    for (i in 0 until count) {
      val ang = (i.toFloat() / count) * PI.toFloat() * 2f + 0.4f
      val bx = base.x + cos(ang) * radius * 0.52f
      val by = crownY - radius * 0.45f + sin(ang) * radius * 0.36f
      drawCircle(accentColor, radius = 4.5f * stageScale, center = Offset(bx, by))
      drawCircle(palette.inkOutline, radius = 4.5f * stageScale, center = Offset(bx, by), style = Stroke(width = 1.2f))
    }
  }
}

private fun DrawScope.draw2DWeatherOverlay(
  weather: WeatherMode,
  season: Season,
  isNight: Boolean,
  phase: Float,
  reducedMotion: Boolean,
  palette: Garden2DPalette,
) {
  val w = size.width
  val h = size.height
  val motionOffset = if (reducedMotion) 0f else phase
  when (weather) {
    WeatherMode.LIGHT_RAIN, WeatherMode.HEAVY_RAIN -> {
      val count = if (weather == WeatherMode.HEAVY_RAIN) 52 else 26
      val dropColor = palette.waterHighlight.copy(alpha = 0.55f)
      for (i in 0 until count) {
        val x = ((i * 83 + motionOffset * 180f) % w)
        val y = ((i * 119 + motionOffset * h * 1.4f) % h)
        drawLine(dropColor, Offset(x, y), Offset(x - 6f, y + 18f), strokeWidth = 1.8f, cap = StrokeCap.Round)
      }
    }
    WeatherMode.SNOW -> {
      for (i in 0 until 32) {
        val x = ((i * 97 + sin(motionOffset * 6.28f + i) * 28f) % w + w) % w
        val y = ((i * 131 + motionOffset * h) % h)
        drawCircle(Color.White.copy(alpha = 0.8f), radius = 3.2f, center = Offset(x, y))
      }
    }
    WeatherMode.FOG -> {
      drawRect(
        color = palette.skyBottom.copy(alpha = 0.32f),
        topLeft = Offset(0f, h * 0.25f),
        size = Size(w, h * 0.55f),
      )
    }
    else -> {
      if (isNight && (season == Season.SPRING || season == Season.SUMMER)) {
        // Gentle golden fireflies
        for (i in 0 until 12) {
          val x = ((i * 149 + sin(motionOffset * 6.28f + i) * 26f) % w + w) % w
          val y = h * (0.48f + ((i * 37) % 44) / 100f)
          val glow = if (reducedMotion) 0.7f else (0.4f + 0.6f * abs(sin(motionOffset * 6.28f + i)))
          drawCircle(Color(0xFFFFE57F).copy(alpha = glow * 0.8f), radius = 4f, center = Offset(x, y))
        }
      }
    }
  }
}

private fun resolve2DSky(
  palette: Garden2DPalette,
  hour: Float,
  season: Season,
  weather: WeatherMode,
): Pair<Color, Color> {
  val baseTop = when {
    hour < 5.3f || hour > 19.7f -> lerp(palette.skyTop, Color(0xFF0A1424), 0.72f)
    hour in 5.3f..7.2f -> lerp(palette.skyTop, Color(0xFF7B90B6), 0.45f)
    hour in 17.0f..19.7f -> lerp(palette.skyTop, Color(0xFF745B96), 0.45f)
    season == Season.WINTER -> lerp(palette.skyTop, Color(0xFFAEC7DC), 0.35f)
    else -> palette.skyTop
  }
  val baseBot = when {
    hour < 5.3f || hour > 19.7f -> lerp(palette.skyBottom, Color(0xFF182B44), 0.72f)
    hour in 5.3f..7.2f -> lerp(palette.skyBottom, Color(0xFFF3BA96), 0.42f)
    hour in 17.0f..19.7f -> lerp(palette.skyBottom, Color(0xFFF29C78), 0.48f)
    else -> palette.skyBottom
  }
  return when (weather) {
    WeatherMode.HEAVY_RAIN, WeatherMode.LIGHT_RAIN ->
      lerp(baseTop, Color(0xFF566B7C), 0.45f) to lerp(baseBot, Color(0xFF889BA8), 0.45f)
    WeatherMode.CLOUDY, WeatherMode.FOG ->
      lerp(baseTop, Color(0xFF93A5B0), 0.35f) to lerp(baseBot, Color(0xFFD0DCE0), 0.35f)
    else -> baseTop to baseBot
  }
}

private fun seasonAdjustedMeadow(base: Color, season: Season, isTop: Boolean): Color = when (season) {
  Season.SPRING -> base
  Season.SUMMER -> lerp(base, if (isTop) Color(0xFF4B9C6B) else Color(0xFF2D6A4F), 0.25f)
  Season.AUTUMN -> lerp(base, if (isTop) Color(0xFFC59B56) else Color(0xFF92663D), 0.42f)
  Season.WINTER -> lerp(base, if (isTop) Color(0xFFDDE7EE) else Color(0xFFB5C8D8), 0.50f)
}
