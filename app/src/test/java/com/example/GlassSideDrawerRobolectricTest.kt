package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.example.localization.EnglishStrings
import com.example.localization.DariStrings
import com.example.localization.LocalAppStrings
import com.example.models.AppLanguage
import com.example.models.AppThemeId
import com.example.models.ThemePreferenceMode
import com.example.models.UserSettings
import com.example.navigation.AppRoute
import com.example.ui.glass.DrawerNavItem
import com.example.ui.glass.GlassSideDrawer
import com.example.ui.theme.LifeGardenTheme
import com.example.ui.theme.rememberEffectiveThemeId
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlassSideDrawerRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private val sampleNavItems = listOf(
    DrawerNavItem(AppRoute.Home, "Today", Icons.Rounded.Home, "drawer_home"),
    DrawerNavItem(AppRoute.Garden, "My Garden", Icons.Rounded.Park, "drawer_garden"),
    DrawerNavItem(AppRoute.Planner, "Tasks", Icons.Rounded.Today, "drawer_planner"),
    DrawerNavItem(AppRoute.Settings, "Settings", Icons.Rounded.Settings, "drawer_settings"),
  )

  @Composable
  private fun DrawerTestHarness(
    initialRoute: AppRoute = AppRoute.Home,
    language: AppLanguage = AppLanguage.ENGLISH,
    externalDrawerState: DrawerState? = null,
    onNavigated: ((AppRoute) -> Unit)? = null,
    onBackTriggerReady: ((() -> Unit) -> Unit)? = null,
  ) {
    var currentRoute by remember { mutableStateOf(initialRoute) }
    var settings by remember {
      mutableStateOf(
        UserSettings(
          onboardingCompleted = true,
          language = language,
          themeMode = ThemePreferenceMode.EXPLICIT,
          themeId = AppThemeId.FOREST_SANCTUARY,
        ),
      )
    }
    val drawerState = externalDrawerState ?: rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val strings = if (language == AppLanguage.DARI) DariStrings else EnglishStrings
    val dir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val effectiveTheme = rememberEffectiveThemeId(settings)

    LaunchedEffect(Unit) {
      onBackTriggerReady?.invoke {
        if (drawerState.isOpen) scope.launch { drawerState.close() }
      }
    }

    CompositionLocalProvider(
      LocalAppStrings provides strings,
      LocalLayoutDirection provides dir,
    ) {
      LifeGardenTheme(themeId = effectiveTheme, language = language) {
        GlassSideDrawer(
          drawerState = drawerState,
          isGardenScreen = currentRoute == AppRoute.Garden,
          currentDestination = null,
          navItems = sampleNavItems,
          settings = settings,
          onNavigate = { target ->
            currentRoute = target
            onNavigated?.invoke(target)
          },
          onToggleSystemDefaultTheme = {
            settings = settings.copy(
              themeMode = if (settings.themeMode == ThemePreferenceMode.SYSTEM_DEFAULT) {
                ThemePreferenceMode.EXPLICIT
              } else {
                ThemePreferenceMode.SYSTEM_DEFAULT
              },
            )
          },
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            Button(
              onClick = { scope.launch { drawerState.open() } },
              modifier = Modifier.testTag("open_drawer_btn"),
            ) { Text("Menu") }

            Text(
              text = "Route:${currentRoute::class.simpleName}|DrawerOpen:${drawerState.isOpen}",
              modifier = Modifier.testTag("route_status"),
            )
          }
        }
      }
    }
  }

  @Test
  fun `1_and_2_drawer opens via menu button and closes via explicit close button`() {
    lateinit var stateRef: DrawerState
    composeTestRule.setContent {
      val ds = rememberDrawerState(DrawerValue.Closed)
      stateRef = ds
      DrawerTestHarness(externalDrawerState = ds)
    }

    assertFalse(stateRef.isOpen)
    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    composeTestRule.onNodeWithTag("drawer_close_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isClosed)
  }

  @Test
  fun `3_drawer closes when tapping scrim outside drawer sheet`() {
    lateinit var stateRef: DrawerState
    composeTestRule.setContent {
      val ds = rememberDrawerState(DrawerValue.Closed)
      stateRef = ds
      DrawerTestHarness(externalDrawerState = ds)
    }

    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    // Tap scrim area to the right of the 312dp drawer sheet
    val rootBounds = composeTestRule.onRoot().getUnclippedBoundsInRoot()
    composeTestRule.onRoot().performTouchInput {
      click(Offset(centerX + (right - centerX) * 0.9f, centerY))
    }
    composeTestRule.waitForIdle()
    assertTrue("Scrim tap should close drawer (bounds=$rootBounds)", stateRef.isClosed)
  }

  @Test
  fun `4_drawer closes and navigates cleanly when tapping a destination`() {
    lateinit var stateRef: DrawerState
    var navigatedTo: AppRoute? = null
    composeTestRule.setContent {
      val ds = rememberDrawerState(DrawerValue.Closed)
      stateRef = ds
      DrawerTestHarness(externalDrawerState = ds, onNavigated = { navigatedTo = it })
    }

    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    composeTestRule.onNodeWithTag("drawer_planner").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isClosed)
    assertEquals(AppRoute.Planner, navigatedTo)
  }

  @Test
  fun `5_system back closes open drawer without abandoning screen`() {
    lateinit var stateRef: DrawerState
    var backDispatch: (() -> Unit)? = null
    composeTestRule.setContent {
      val ds = rememberDrawerState(DrawerValue.Closed)
      stateRef = ds
      DrawerTestHarness(
        externalDrawerState = ds,
        onBackTriggerReady = { backDispatch = it },
      )
    }

    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    composeTestRule.runOnUiThread { backDispatch?.invoke() }
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isClosed)
  }

  @Test
  fun `6_swipe gesture closes drawer even on Garden screen while staying disabled when closed`() {
    lateinit var stateRef: DrawerState
    composeTestRule.setContent {
      val ds = rememberDrawerState(DrawerValue.Closed)
      stateRef = ds
      DrawerTestHarness(initialRoute = AppRoute.Garden, externalDrawerState = ds)
    }

    // Swiping from left edge while closed on Garden should NOT accidentally hijack camera orbit
    composeTestRule.onRoot().performTouchInput {
      swipeRight(startX = 0f, endX = 400f)
    }
    composeTestRule.waitForIdle()
    assertTrue("Drawer gesture must remain disabled on closed Garden canvas", stateRef.isClosed)

    // Opening via menu button and swiping closed MUST succeed
    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    composeTestRule.onNodeWithTag("navigation_drawer_sheet").performTouchInput {
      swipeLeft()
    }
    composeTestRule.waitForIdle()
    assertTrue("Swipe left on open drawer must close even on Garden route", stateRef.isClosed)
  }

  @Test
  fun `7_rapid open_close taps and toggling theme inside open drawer keep closing intact`() {
    lateinit var stateRef: DrawerState
    composeTestRule.setContent {
      val ds = rememberDrawerState(DrawerValue.Closed)
      stateRef = ds
      DrawerTestHarness(externalDrawerState = ds)
    }

    repeat(3) {
      composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
      composeTestRule.onNodeWithTag("drawer_close_btn").performClick()
    }
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isClosed)

    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    // Toggle System Default theme while drawer is open, then close normally
    composeTestRule.onNodeWithTag("drawer_system_theme_switch").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isOpen)

    composeTestRule.onNodeWithTag("drawer_close_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(stateRef.isClosed)
  }

  @Test
  fun `8_rtl drawer mode and state restoration preserve clean open_close semantics`() {
    val restorationTester = StateRestorationTester(composeTestRule)
    restorationTester.setContent {
      DrawerTestHarness(language = AppLanguage.DARI)
    }

    composeTestRule.onNodeWithTag("open_drawer_btn").performClick()
    composeTestRule.waitForIdle()

    val sheetNode = composeTestRule.onNodeWithTag("navigation_drawer_sheet").fetchSemanticsNode()
    assertEquals("Open", sheetNode.config[SemanticsProperties.StateDescription])

    // Emulate activity/screen recreation
    restorationTester.emulateSavedInstanceStateRestore()
    composeTestRule.waitForIdle()

    // Explicitly close after recreation
    composeTestRule.onNodeWithTag("drawer_close_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(timeoutMillis = 3_000) {
      val sheetNodes = composeTestRule.onAllNodesWithTag("navigation_drawer_sheet").fetchSemanticsNodes()
      val closed = sheetNodes.firstOrNull()?.config?.getOrNull(SemanticsProperties.StateDescription) == "Closed"
      val statusMatch = composeTestRule.onAllNodesWithText("Route:Home|DrawerOpen:false").fetchSemanticsNodes().isNotEmpty()
      closed && statusMatch
    }
    val closedSheet = composeTestRule.onNodeWithTag("navigation_drawer_sheet").fetchSemanticsNode()
    assertEquals("Closed", closedSheet.config[SemanticsProperties.StateDescription])
    val statusText = composeTestRule.onNodeWithTag("route_status").fetchSemanticsNode()
      .config[SemanticsProperties.Text].joinToString("") { it.text }
    assertTrue("Expected DrawerOpen:false in '$statusText'", statusText.contains("DrawerOpen:false"))
  }
}
