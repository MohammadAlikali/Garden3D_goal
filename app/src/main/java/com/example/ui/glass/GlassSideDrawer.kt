package com.example.ui.glass

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.localization.LocalAppStrings
import com.example.models.ThemePreferenceMode
import com.example.models.UserSettings
import com.example.navigation.AppRoute
import com.example.ui.theme.LocalLifeGardenTokens
import kotlinx.coroutines.launch

data class DrawerNavItem(
  val route: AppRoute,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
fun GlassSideDrawer(
  drawerState: DrawerState,
  isGardenScreen: Boolean,
  currentDestination: NavDestination?,
  navItems: List<DrawerNavItem>,
  settings: UserSettings,
  onNavigate: (AppRoute) -> Unit,
  onToggleSystemDefaultTheme: () -> Unit,
  content: @Composable () -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val scrollState = rememberScrollState()

  fun hapticTap() {
    if (settings.hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  fun closeDrawerOnly() {
    if (drawerState.targetValue == DrawerValue.Closed && !drawerState.isOpen) return
    scope.launch {
      drawerState.close()
    }
  }

  fun closeAndNavigate(route: AppRoute) {
    // Prevent competing close/navigation coroutines during rapid double-taps
    if (drawerState.isAnimationRunning && drawerState.targetValue == DrawerValue.Closed) return
    hapticTap()
    scope.launch {
      try {
        drawerState.close()
      } finally {
        onNavigate(route)
      }
    }
  }

  // Dedicated BackHandler when drawer is open so system back always closes the drawer cleanly
  BackHandler(enabled = drawerState.isOpen) {
    closeDrawerOnly()
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    // Disable opening swipe on the 3D/2D Garden canvas so orbit/pan gestures never fight the drawer,
    // while ALWAYS keeping swipe-to-close enabled whenever the drawer is open.
    gesturesEnabled = drawerState.isOpen || !isGardenScreen,
    scrimColor = tokens.glass.scrimColor,
    drawerContent = {
      val drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
      ModalDrawerSheet(
        drawerShape = drawerShape,
        drawerContainerColor = Color.Transparent,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        drawerTonalElevation = 0.dp,
        modifier = Modifier
          .fillMaxWidth(0.82f)
          .widthIn(min = 240.dp, max = 312.dp)
          .fillMaxHeight()
          .semantics {
            stateDescription = if (drawerState.isOpen) "Open" else "Closed"
          }
          .testTag("navigation_drawer_sheet"),
      ) {
        Surface(
          shape = drawerShape,
          color = Color.Transparent,
          border = BorderStroke(1.dp, tokens.glass.borderHighlight),
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  tokens.glass.tintColor.copy(alpha = tokens.glass.elevatedAlpha),
                  MaterialTheme.colorScheme.surface.copy(alpha = tokens.glass.elevatedAlpha),
                ),
              ),
              shape = drawerShape,
            ),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
              .padding(horizontal = 12.dp, vertical = 14.dp)
              .verticalScroll(scrollState),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, bottom = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.appName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.themeName(tokens.themeId),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              IconButton(
                onClick = {
                  hapticTap()
                  closeDrawerOnly()
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("drawer_close_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = strings.closeMenu,
                )
              }
            }

            HorizontalDivider(color = tokens.glass.borderSubtle, modifier = Modifier.padding(bottom = 8.dp))

            navItems.forEach { item ->
              val selected = currentDestination?.hasRoute(item.route::class) == true
              NavigationDrawerItem(
                label = {
                  Text(
                    text = item.label,
                    maxLines = 1,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  )
                },
                selected = selected,
                icon = { Icon(item.icon, contentDescription = null) },
                onClick = { closeAndNavigate(item.route) },
                colors = NavigationDrawerItemDefaults.colors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                  selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  unselectedContainerColor = Color.Transparent,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                  .padding(vertical = 2.dp)
                  .heightIn(min = 48.dp)
                  .testTag(item.testTag),
              )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = tokens.glass.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))

            // Safe quick theme toggle inside drawer (also exercises theme change while drawer stays open)
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, tokens.glass.borderSubtle),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.systemDefaultThemeTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = strings.themeName(tokens.themeId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.themeMode == ThemePreferenceMode.SYSTEM_DEFAULT,
                  onCheckedChange = {
                    hapticTap()
                    onToggleSystemDefaultTheme()
                  },
                  modifier = Modifier.testTag("drawer_system_theme_switch"),
                )
              }
            }
          }
        }
      }
    },
    content = content,
  )
}
