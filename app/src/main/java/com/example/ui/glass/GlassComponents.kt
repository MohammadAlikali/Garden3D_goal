package com.example.ui.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLifeGardenTokens

/**
 * Full-bleed atmospheric backdrop gradient driven by active theme's [GlassTokens],
 * replacing flat background planes so glass surfaces have subtle depth behind them.
 */
@Composable
fun LifeGardenBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalLifeGardenTokens.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            tokens.glass.backdropGradientTop,
            MaterialTheme.colorScheme.background,
            tokens.glass.backdropGradientBottom,
          ),
        ),
      ),
    content = content,
  )
}

/**
 * Reusable Glassmorphism card with controlled translucent tint, luminous top-edge highlight,
 * and optional backdrop blur on API 31+ (applied safely behind content so text remains razor-sharp).
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.large,
  elevated: Boolean = false,
  reducedMotion: Boolean = false,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalLifeGardenTokens.current
  val glass = tokens.glass
  val fillAlpha = if (reducedMotion) 0.94f else if (elevated) glass.elevatedAlpha else glass.cardAlpha
  val fillBrush = Brush.verticalGradient(
    colors = listOf(
      glass.tintColor.copy(alpha = fillAlpha),
      MaterialTheme.colorScheme.surface.copy(alpha = (fillAlpha - 0.06f).coerceIn(0.65f, 0.96f)),
    ),
  )
  val borderBrush = Brush.verticalGradient(
    colors = listOf(glass.borderHighlight, glass.borderSubtle),
  )

  val baseModifier = modifier
    .clip(shape)
    .background(fillBrush)
    .border(width = 1.dp, brush = borderBrush, shape = shape)

  if (onClick != null) {
    Surface(
      onClick = onClick,
      shape = shape,
      color = Color.Transparent,
      contentColor = MaterialTheme.colorScheme.onSurface,
      modifier = baseModifier,
    ) {
      Column(content = content)
    }
  } else {
    Surface(
      shape = shape,
      color = Color.Transparent,
      contentColor = MaterialTheme.colorScheme.onSurface,
      modifier = baseModifier,
    ) {
      Column(content = content)
    }
  }
}

/**
 * Frosted glass background layer helper for overlays over active scenes (like 2D/3D garden HUDs).
 * Never applies RenderEffect directly to foreground text/children.
 */
@Composable
fun GlassBackdropLayer(
  modifier: Modifier = Modifier,
  blurRadius: Dp = 12.dp,
  reducedMotion: Boolean = false,
  shape: Shape = MaterialTheme.shapes.large,
) {
  val tokens = LocalLifeGardenTokens.current
  val blurModifier = if (!reducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val px = blurRadius.value * 2f
    Modifier.graphicsLayer {
      renderEffect = RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .clip(shape)
      .then(blurModifier)
      .background(tokens.glass.tintColor.copy(alpha = tokens.glass.elevatedAlpha))
      .border(1.dp, tokens.glass.borderHighlight, shape),
  )
}

@Composable
fun GlassButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  primary: Boolean = false,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalLifeGardenTokens.current
  val shape = RoundedCornerShape(16.dp)
  if (primary) {
    Button(
      onClick = onClick,
      enabled = enabled,
      shape = shape,
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
      border = BorderStroke(1.dp, tokens.glass.borderHighlight.copy(alpha = 0.45f)),
      modifier = modifier.minimumInteractiveComponentSize(),
      content = content,
    )
  } else {
    OutlinedButton(
      onClick = onClick,
      enabled = enabled,
      shape = shape,
      colors = ButtonDefaults.outlinedButtonColors(
        containerColor = tokens.glass.tintColor.copy(alpha = tokens.glass.cardAlpha),
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
      border = BorderStroke(1.dp, tokens.glass.borderSubtle),
      modifier = modifier.minimumInteractiveComponentSize(),
      content = content,
    )
  }
}

@Composable
fun GlassChartContainer(
  title: String,
  subtitle: String,
  explanation: String,
  modifier: Modifier = Modifier,
  headerAction: @Composable (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  GlassCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .semantics(mergeDescendants = false) {},
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        headerAction?.invoke()
      }

      content()

      Text(
        text = explanation,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun GlassDialog(
  onDismissRequest: () -> Unit,
  title: @Composable () -> Unit,
  text: @Composable () -> Unit,
  confirmButton: @Composable () -> Unit,
  dismissButton: @Composable (() -> Unit)? = null,
) {
  val tokens = LocalLifeGardenTokens.current
  AlertDialog(
    onDismissRequest = onDismissRequest,
    title = title,
    text = text,
    confirmButton = confirmButton,
    dismissButton = dismissButton,
    containerColor = tokens.glass.tintColor.copy(alpha = tokens.glass.elevatedAlpha),
    tonalElevation = 0.dp,
    shape = MaterialTheme.shapes.large,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
  onDismissRequest: () -> Unit,
  sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalLifeGardenTokens.current
  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    sheetState = sheetState,
    containerColor = tokens.glass.tintColor.copy(alpha = tokens.glass.elevatedAlpha),
    scrimColor = tokens.glass.scrimColor,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    content = content,
  )
}

@Composable
fun GlassNavigationBar(
  modifier: Modifier = Modifier,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalLifeGardenTokens.current
  Surface(
    color = tokens.glass.tintColor.copy(alpha = tokens.glass.barAlpha),
    border = BorderStroke(1.dp, tokens.glass.borderSubtle),
    tonalElevation = 0.dp,
    modifier = modifier,
  ) {
    NavigationBar(
      containerColor = Color.Transparent,
      tonalElevation = 0.dp,
      content = content,
    )
  }
}
