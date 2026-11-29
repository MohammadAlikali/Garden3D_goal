package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.models.GoalCategory
import com.example.models.GoalSpecies
import com.example.models.GrowthStage
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassDialog

fun iconForSpecies(species: GoalSpecies): ImageVector = when (species) {
  GoalSpecies.OAK -> Icons.Rounded.Park
  GoalSpecies.MAPLE -> Icons.Rounded.Forest
  GoalSpecies.BIRCH -> Icons.Rounded.Nature
  GoalSpecies.WILLOW -> Icons.Rounded.Spa
  GoalSpecies.PINE -> Icons.Rounded.Landscape
  GoalSpecies.CEDAR -> Icons.Rounded.Terrain
  GoalSpecies.CHERRY_BLOSSOM -> Icons.Rounded.LocalFlorist
  GoalSpecies.APPLE -> Icons.Rounded.Eco
}

fun iconForCategory(category: GoalCategory): ImageVector = when (category) {
  GoalCategory.EDUCATION -> Icons.Rounded.School
  GoalCategory.CAREER -> Icons.Rounded.WorkOutline
  GoalCategory.HEALTH -> Icons.Rounded.FavoriteBorder
  GoalCategory.FITNESS -> Icons.Rounded.FitnessCenter
  GoalCategory.PERSONAL_DEVELOPMENT -> Icons.Rounded.SelfImprovement
  GoalCategory.CREATIVITY -> Icons.Rounded.Palette
  GoalCategory.RELATIONSHIPS -> Icons.Rounded.PeopleOutline
  GoalCategory.SPIRITUAL -> Icons.Rounded.WbTwilight
  GoalCategory.FINANCE -> Icons.Rounded.AccountBalanceWallet
  GoalCategory.FAMILY -> Icons.Rounded.Home
  GoalCategory.HOME -> Icons.Rounded.Cottage
  GoalCategory.COMMUNITY -> Icons.Rounded.Diversity3
  GoalCategory.CUSTOM -> Icons.Rounded.BookmarkBorder
}

@Composable
fun GrowthStageChip(
  stage: GrowthStage,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.secondaryContainer,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (stage == GrowthStage.FLOWERING_TREE) Icons.Rounded.LocalFlorist else Icons.Rounded.Eco,
        contentDescription = null,
        modifier = Modifier.size(14.dp),
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Text(
        text = strings.growthStageName(stage),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  body: String,
  actionLabel: String? = null,
  actionTestTag: String = "empty_action_button",
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(48.dp),
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Button(
          onClick = onAction,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(actionTestTag),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun ConfirmDestructiveDialog(
  title: String,
  body: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  GlassDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(body) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_destructive_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  )
}
