package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.models.AppLanguage
import com.example.models.AppThemeId
import com.example.models.ThemePreferenceMode
import com.example.models.UserSettings

@Immutable
data class GlassTokens(
  val tintColor: Color,
  val cardAlpha: Float,
  val elevatedAlpha: Float,
  val barAlpha: Float,
  val borderHighlight: Color,
  val borderSubtle: Color,
  val scrimColor: Color,
  val blurRadius: Dp,
  val backdropGradientTop: Color,
  val backdropGradientBottom: Color,
  val shadowColor: Color,
)

@Immutable
data class ChartPalette(
  val seriesPrimary: Color,
  val seriesSecondary: Color,
  val seriesTertiary: Color,
  val seriesQuaternary: Color,
  val gridLine: Color,
  val axisLabel: Color,
  val heatmapLevels: List<Color>,
)

@Immutable
data class Garden2DPalette(
  val skyTop: Color,
  val skyBottom: Color,
  val distantRidge: Color,
  val midHill: Color,
  val meadowTop: Color,
  val meadowBottom: Color,
  val waterFill: Color,
  val waterHighlight: Color,
  val inkOutline: Color,
  val soil: Color,
  val trunkDark: Color,
  val trunkBirch: Color,
  val foliageMain: Color,
  val foliageHighlight: Color,
  val foliageShadow: Color,
  val blossomAccent: Color,
  val stonePath: Color,
  val selectionHalo: Color,
)

@Immutable
data class Garden3DPalette(
  val skyZenithTint: Color,
  val skyHorizonTint: Color,
  val sunTint: Color,
  val ambientTint: Color,
  val fogTint: Color,
  val tintStrength: Float,
  val highlightR: Float,
  val highlightG: Float,
  val highlightB: Float,
)

@Immutable
data class SemanticStatusColors(
  val completed: Color,
  val restDay: Color,
  val planned: Color,
  val postponed: Color,
  val skipped: Color,
  val missed: Color,
)

@Immutable
data class LifeGardenDesignTokens(
  val themeId: AppThemeId,
  val isDark: Boolean,
  val glass: GlassTokens,
  val charts: ChartPalette,
  val garden2d: Garden2DPalette,
  val garden3d: Garden3DPalette,
  val status: SemanticStatusColors,
)

val LocalLifeGardenTokens = staticCompositionLocalOf {
  designTokensForTheme(AppThemeId.FOREST_SANCTUARY)
}

fun resolveEffectiveThemeId(
  themeMode: ThemePreferenceMode,
  explicitThemeId: AppThemeId,
  systemLightThemeId: AppThemeId,
  systemDarkThemeId: AppThemeId,
  systemIsDark: Boolean,
): AppThemeId = when (themeMode) {
  ThemePreferenceMode.SYSTEM_DEFAULT -> if (systemIsDark) {
    if (systemDarkThemeId.isDark) systemDarkThemeId else AppThemeId.MIDNIGHT_GARDEN
  } else {
    if (!systemLightThemeId.isDark) systemLightThemeId else AppThemeId.FOREST_SANCTUARY
  }
  ThemePreferenceMode.EXPLICIT -> explicitThemeId
}

@Composable
fun rememberEffectiveThemeId(settings: UserSettings): AppThemeId {
  val systemDark = isSystemInDarkTheme()
  return resolveEffectiveThemeId(
    themeMode = settings.themeMode,
    explicitThemeId = settings.themeId,
    systemLightThemeId = settings.systemLightThemeId,
    systemDarkThemeId = settings.systemDarkThemeId,
    systemIsDark = systemDark,
  )
}

fun colorSchemeForTheme(themeId: AppThemeId): ColorScheme = when (themeId) {
  AppThemeId.MORNING_MIST -> lightColorScheme(
    primary = MorningMistPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCBECE5),
    onPrimaryContainer = Color(0xFF072B24),
    secondary = MorningMistSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF0EC),
    onSecondaryContainer = Color(0xFF10342C),
    tertiary = MorningMistTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE7F3),
    onTertiaryContainer = Color(0xFF172B40),
    background = MorningMistBg,
    onBackground = Color(0xFF0F221E),
    surface = MorningMistSurface,
    onSurface = Color(0xFF0F221E),
    surfaceVariant = MorningMistSurfaceVariant,
    onSurfaceVariant = Color(0xFF39504B),
    outline = Color(0xFFA7C1BC),
    error = Color(0xFFB3261E),
  )

  AppThemeId.FOREST_SANCTUARY -> lightColorScheme(
    primary = ForestSanctuaryPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEDC),
    onPrimaryContainer = Color(0xFF072114),
    secondary = ForestSanctuarySecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4F2E7),
    onSecondaryContainer = Color(0xFF133622),
    tertiary = ForestSanctuaryTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6E3CE),
    onTertiaryContainer = Color(0xFF3A2107),
    background = ForestSanctuaryBg,
    onBackground = Color(0xFF122017),
    surface = ForestSanctuarySurface,
    onSurface = Color(0xFF122017),
    surfaceVariant = ForestSanctuarySurfaceVariant,
    onSurfaceVariant = Color(0xFF3C5042),
    outline = Color(0xFFB2C7B8),
    error = Color(0xFFB3261E),
  )

  AppThemeId.GOLDEN_HORIZON -> lightColorScheme(
    primary = GoldenHorizonPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCDFD1),
    onPrimaryContainer = Color(0xFF3E1304),
    secondary = GoldenHorizonSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFAE8CC),
    onSecondaryContainer = Color(0xFF3B2103),
    tertiary = GoldenHorizonTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDEBD8),
    onTertiaryContainer = Color(0xFF152B19),
    background = GoldenHorizonBg,
    onBackground = Color(0xFF281B12),
    surface = GoldenHorizonSurface,
    onSurface = Color(0xFF281B12),
    surfaceVariant = GoldenHorizonSurfaceVariant,
    onSurfaceVariant = Color(0xFF5D4838),
    outline = Color(0xFFD5BEA8),
    error = Color(0xFFB3261E),
  )

  AppThemeId.ARCTIC_BLOOM -> lightColorScheme(
    primary = ArcticBloomPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4E7FA),
    onPrimaryContainer = Color(0xFF09233A),
    secondary = ArcticBloomSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFADCE7),
    onSecondaryContainer = Color(0xFF421023),
    tertiary = ArcticBloomTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5EFF2),
    onTertiaryContainer = Color(0xFF0A2E34),
    background = ArcticBloomBg,
    onBackground = Color(0xFF12212F),
    surface = ArcticBloomSurface,
    onSurface = Color(0xFF12212F),
    surfaceVariant = ArcticBloomSurfaceVariant,
    onSurfaceVariant = Color(0xFF42586B),
    outline = Color(0xFFB8CADB),
    error = Color(0xFFB3261E),
  )

  AppThemeId.MIDNIGHT_GARDEN -> darkColorScheme(
    primary = MidnightGardenPrimary,
    onPrimary = Color(0xFF042215),
    primaryContainer = Color(0xFF184431),
    onPrimaryContainer = Color(0xFFD6F5E3),
    secondary = MidnightGardenSecondary,
    onSecondary = Color(0xFF072518),
    secondaryContainer = Color(0xFF1F3E31),
    onSecondaryContainer = Color(0xFFD8F5E6),
    tertiary = MidnightGardenTertiary,
    onTertiary = Color(0xFF2A2006),
    tertiaryContainer = Color(0xFF463712),
    onTertiaryContainer = Color(0xFFFBE9B8),
    background = MidnightGardenBg,
    onBackground = Color(0xFFE7F2EC),
    surface = MidnightGardenSurface,
    onSurface = Color(0xFFE7F2EC),
    surfaceVariant = MidnightGardenSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3CBBE),
    outline = Color(0xFF39594A),
    error = Color(0xFFF2B8B5),
  )

  AppThemeId.EMERALD_ECLIPSE -> darkColorScheme(
    primary = EmeraldEclipsePrimary,
    onPrimary = Color(0xFF02241A),
    primaryContainer = Color(0xFF0B4E3B),
    onPrimaryContainer = Color(0xFFCFFAEA),
    secondary = EmeraldEclipseSecondary,
    onSecondary = Color(0xFF032319),
    secondaryContainer = Color(0xFF133F34),
    onSecondaryContainer = Color(0xFFB8F7E1),
    tertiary = EmeraldEclipseTertiary,
    onTertiary = Color(0xFF042233),
    tertiaryContainer = Color(0xFF0E3E56),
    onTertiaryContainer = Color(0xFFCBEFFF),
    background = EmeraldEclipseBg,
    onBackground = Color(0xFFE5F7F2),
    surface = EmeraldEclipseSurface,
    onSurface = Color(0xFFE5F7F2),
    surfaceVariant = EmeraldEclipseSurfaceVariant,
    onSurfaceVariant = Color(0xFF9FC9BC),
    outline = Color(0xFF2D5D4F),
    error = Color(0xFFF2B8B5),
  )

  AppThemeId.OBSIDIAN_AURORA -> darkColorScheme(
    primary = ObsidianAuroraPrimary,
    onPrimary = Color(0xFF042420),
    primaryContainer = Color(0xFF144845),
    onPrimaryContainer = Color(0xFFCFFBF4),
    secondary = ObsidianAuroraSecondary,
    onSecondary = Color(0xFF1E1142),
    secondaryContainer = Color(0xFF33265F),
    onSecondaryContainer = Color(0xFFE7DFFF),
    tertiary = ObsidianAuroraTertiary,
    onTertiary = Color(0xFF06233D),
    tertiaryContainer = Color(0xFF133A5C),
    onTertiaryContainer = Color(0xFFD4ECFF),
    background = ObsidianAuroraBg,
    onBackground = Color(0xFFE9EEF9),
    surface = ObsidianAuroraSurface,
    onSurface = Color(0xFFE9EEF9),
    surfaceVariant = ObsidianAuroraSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3BDD8),
    outline = Color(0xFF3B486A),
    error = Color(0xFFF2B8B5),
  )

  AppThemeId.TWILIGHT_EMBER -> darkColorScheme(
    primary = TwilightEmberPrimary,
    onPrimary = Color(0xFF361204),
    primaryContainer = Color(0xFF5D2712),
    onPrimaryContainer = Color(0xFFFFDFD0),
    secondary = TwilightEmberSecondary,
    onSecondary = Color(0xFF2E2004),
    secondaryContainer = Color(0xFF4D380E),
    onSecondaryContainer = Color(0xFFFCE8BA),
    tertiary = TwilightEmberTertiary,
    onTertiary = Color(0xFF08251C),
    tertiaryContainer = Color(0xFF174335),
    onTertiaryContainer = Color(0xFFD2F3E4),
    background = TwilightEmberBg,
    onBackground = Color(0xFFF6ECE8),
    surface = TwilightEmberSurface,
    onSurface = Color(0xFFF6ECE8),
    surfaceVariant = TwilightEmberSurfaceVariant,
    onSurfaceVariant = Color(0xFFD0BDB6),
    outline = Color(0xFF5D4640),
    error = Color(0xFFF2B8B5),
  )
}

fun designTokensForTheme(themeId: AppThemeId): LifeGardenDesignTokens {
  val scheme = colorSchemeForTheme(themeId)
  val isDark = themeId.isDark

  val glass = when (themeId) {
    AppThemeId.MORNING_MIST -> GlassTokens(
      tintColor = Color(0xFFEFF8F6),
      cardAlpha = 0.80f,
      elevatedAlpha = 0.90f,
      barAlpha = 0.88f,
      borderHighlight = Color.White.copy(alpha = 0.85f),
      borderSubtle = Color(0xFF9AC2BA).copy(alpha = 0.45f),
      scrimColor = Color(0xFF0A1D19).copy(alpha = 0.36f),
      blurRadius = 16.dp,
      backdropGradientTop = Color(0xFFE1F0ED),
      backdropGradientBottom = Color(0xFFF5FAF8),
      shadowColor = Color(0xFF1B4E44).copy(alpha = 0.12f),
    )
    AppThemeId.FOREST_SANCTUARY -> GlassTokens(
      tintColor = Color(0xFFF5FAF3),
      cardAlpha = 0.82f,
      elevatedAlpha = 0.92f,
      barAlpha = 0.90f,
      borderHighlight = Color.White.copy(alpha = 0.85f),
      borderSubtle = Color(0xFFA2C2AC).copy(alpha = 0.48f),
      scrimColor = Color(0xFF0B1C11).copy(alpha = 0.36f),
      blurRadius = 14.dp,
      backdropGradientTop = Color(0xFFE5F0E1),
      backdropGradientBottom = Color(0xFFF8FBF5),
      shadowColor = Color(0xFF1B4332).copy(alpha = 0.12f),
    )
    AppThemeId.GOLDEN_HORIZON -> GlassTokens(
      tintColor = Color(0xFFFFF8F0),
      cardAlpha = 0.82f,
      elevatedAlpha = 0.92f,
      barAlpha = 0.90f,
      borderHighlight = Color.White.copy(alpha = 0.88f),
      borderSubtle = Color(0xFFD6B292).copy(alpha = 0.50f),
      scrimColor = Color(0xFF271409).copy(alpha = 0.36f),
      blurRadius = 14.dp,
      backdropGradientTop = Color(0xFFF9E9D8),
      backdropGradientBottom = Color(0xFFFEF9F3),
      shadowColor = Color(0xFF8C411E).copy(alpha = 0.12f),
    )
    AppThemeId.ARCTIC_BLOOM -> GlassTokens(
      tintColor = Color(0xFFF3F8FE),
      cardAlpha = 0.80f,
      elevatedAlpha = 0.91f,
      barAlpha = 0.89f,
      borderHighlight = Color.White.copy(alpha = 0.90f),
      borderSubtle = Color(0xFFACC6DE).copy(alpha = 0.52f),
      scrimColor = Color(0xFF0C1A29).copy(alpha = 0.36f),
      blurRadius = 18.dp,
      backdropGradientTop = Color(0xFFE1ECF8),
      backdropGradientBottom = Color(0xFFF7FAFE),
      shadowColor = Color(0xFF204C73).copy(alpha = 0.12f),
    )
    AppThemeId.MIDNIGHT_GARDEN -> GlassTokens(
      tintColor = Color(0xFF152B22),
      cardAlpha = 0.78f,
      elevatedAlpha = 0.90f,
      barAlpha = 0.88f,
      borderHighlight = Color(0xFF8FE2B8).copy(alpha = 0.28f),
      borderSubtle = Color(0xFF3E6856).copy(alpha = 0.45f),
      scrimColor = Color.Black.copy(alpha = 0.56f),
      blurRadius = 18.dp,
      backdropGradientTop = Color(0xFF07110D),
      backdropGradientBottom = Color(0xFF10221B),
      shadowColor = Color.Black.copy(alpha = 0.42f),
    )
    AppThemeId.EMERALD_ECLIPSE -> GlassTokens(
      tintColor = Color(0xFF0E2924),
      cardAlpha = 0.76f,
      elevatedAlpha = 0.90f,
      barAlpha = 0.88f,
      borderHighlight = Color(0xFF34E5B3).copy(alpha = 0.32f),
      borderSubtle = Color(0xFF286153).copy(alpha = 0.48f),
      scrimColor = Color.Black.copy(alpha = 0.58f),
      blurRadius = 20.dp,
      backdropGradientTop = Color(0xFF040E0C),
      backdropGradientBottom = Color(0xFF0B201C),
      shadowColor = Color.Black.copy(alpha = 0.45f),
    )
    AppThemeId.OBSIDIAN_AURORA -> GlassTokens(
      tintColor = Color(0xFF171F35),
      cardAlpha = 0.76f,
      elevatedAlpha = 0.90f,
      barAlpha = 0.88f,
      borderHighlight = Color(0xFF69EAD7).copy(alpha = 0.30f),
      borderSubtle = Color(0xFF475782).copy(alpha = 0.48f),
      scrimColor = Color.Black.copy(alpha = 0.58f),
      blurRadius = 20.dp,
      backdropGradientTop = Color(0xFF070A14),
      backdropGradientBottom = Color(0xFF12182B),
      shadowColor = Color.Black.copy(alpha = 0.45f),
    )
    AppThemeId.TWILIGHT_EMBER -> GlassTokens(
      tintColor = Color(0xFF281C1A),
      cardAlpha = 0.80f,
      elevatedAlpha = 0.91f,
      barAlpha = 0.89f,
      borderHighlight = Color(0xFFF3A77D).copy(alpha = 0.30f),
      borderSubtle = Color(0xFF694B43).copy(alpha = 0.48f),
      scrimColor = Color.Black.copy(alpha = 0.58f),
      blurRadius = 16.dp,
      backdropGradientTop = Color(0xFF100A09),
      backdropGradientBottom = Color(0xFF211614),
      shadowColor = Color.Black.copy(alpha = 0.45f),
    )
  }

  val charts = ChartPalette(
    seriesPrimary = scheme.primary,
    seriesSecondary = scheme.secondary,
    seriesTertiary = scheme.tertiary,
    seriesQuaternary = if (isDark) Color(0xFFF59E0B) else Color(0xFF6B5CA5),
    gridLine = scheme.outline.copy(alpha = 0.35f),
    axisLabel = scheme.onSurfaceVariant,
    heatmapLevels = listOf(
      scheme.surfaceVariant.copy(alpha = 0.65f),
      scheme.primary.copy(alpha = 0.32f),
      scheme.primary.copy(alpha = 0.58f),
      scheme.primary.copy(alpha = 0.82f),
      scheme.primary,
    ),
  )

  val garden2d = when (themeId) {
    AppThemeId.MORNING_MIST -> Garden2DPalette(
      skyTop = Color(0xFFA7D4DE),
      skyBottom = Color(0xFFE7F4F1),
      distantRidge = Color(0xFF83B1B8),
      midHill = Color(0xFF6EA398),
      meadowTop = Color(0xFF85C4A9),
      meadowBottom = Color(0xFF5FA387),
      waterFill = Color(0xFF4CA8C2),
      waterHighlight = Color(0xFFD5F2F8),
      inkOutline = Color(0xFF1F423B),
      soil = Color(0xFF7A5A46),
      trunkDark = Color(0xFF5A4032),
      trunkBirch = Color(0xFFECEAE4),
      foliageMain = Color(0xFF3E8E75),
      foliageHighlight = Color(0xFF7BC4AB),
      foliageShadow = Color(0xFF286352),
      blossomAccent = Color(0xFFF2A6B8),
      stonePath = Color(0xFFD6DED9),
      selectionHalo = Color(0xFFFFD166),
    )
    AppThemeId.FOREST_SANCTUARY -> Garden2DPalette(
      skyTop = Color(0xFF8CCAE0),
      skyBottom = Color(0xFFE1F2DF),
      distantRidge = Color(0xFF7CA992),
      midHill = Color(0xFF5E9674),
      meadowTop = Color(0xFF75BF8E),
      meadowBottom = Color(0xFF4A9466),
      waterFill = Color(0xFF45A8CC),
      waterHighlight = Color(0xFFCEF0FA),
      inkOutline = Color(0xFF1B3A28),
      soil = Color(0xFF6F4E37),
      trunkDark = Color(0xFF523828),
      trunkBirch = Color(0xFFE8E5DC),
      foliageMain = Color(0xFF3A8856),
      foliageHighlight = Color(0xFF72BC86),
      foliageShadow = Color(0xFF245C39),
      blossomAccent = Color(0xFFF49AB0),
      stonePath = Color(0xFFE0D7C5),
      selectionHalo = Color(0xFFFFD166),
    )
    AppThemeId.GOLDEN_HORIZON -> Garden2DPalette(
      skyTop = Color(0xFFDF926A),
      skyBottom = Color(0xFFFBE6C8),
      distantRidge = Color(0xFFC48B6F),
      midHill = Color(0xFFA77E58),
      meadowTop = Color(0xFFB5A95F),
      meadowBottom = Color(0xFF8B8445),
      waterFill = Color(0xFF5C9EAD),
      waterHighlight = Color(0xFFFEE8C8),
      inkOutline = Color(0xFF3B2416),
      soil = Color(0xFF784E36),
      trunkDark = Color(0xFF5B3624),
      trunkBirch = Color(0xFFF0E4D4),
      foliageMain = Color(0xFF6B8A49),
      foliageHighlight = Color(0xFFA6BA68),
      foliageShadow = Color(0xFF476030),
      blossomAccent = Color(0xFFE87A54),
      stonePath = Color(0xFFE8D3B8),
      selectionHalo = Color(0xFFFFE066),
    )
    AppThemeId.ARCTIC_BLOOM -> Garden2DPalette(
      skyTop = Color(0xFF9AC2E4),
      skyBottom = Color(0xFFEAF2FA),
      distantRidge = Color(0xFF92B3D1),
      midHill = Color(0xFF7CA0BE),
      meadowTop = Color(0xFFA6C9DC),
      meadowBottom = Color(0xFF7FA7BF),
      waterFill = Color(0xFF4A94C2),
      waterHighlight = Color(0xFFE8F6FF),
      inkOutline = Color(0xFF1C354C),
      soil = Color(0xFF6D5852),
      trunkDark = Color(0xFF503F3A),
      trunkBirch = Color(0xFFF2F5F8),
      foliageMain = Color(0xFF45878E),
      foliageHighlight = Color(0xFF82BCC2),
      foliageShadow = Color(0xFF2B5B61),
      blossomAccent = Color(0xFFE97BA2),
      stonePath = Color(0xFFD9E4EF),
      selectionHalo = Color(0xFFF7B2C4),
    )
    AppThemeId.MIDNIGHT_GARDEN -> Garden2DPalette(
      skyTop = Color(0xFF0A1624),
      skyBottom = Color(0xFF1A333A),
      distantRidge = Color(0xFF172D2B),
      midHill = Color(0xFF1F3E34),
      meadowTop = Color(0xFF234B3A),
      meadowBottom = Color(0xFF153226),
      waterFill = Color(0xFF27687A),
      waterHighlight = Color(0xFF7EC8D9),
      inkOutline = Color(0xFF8EDBB4),
      soil = Color(0xFF4B372B),
      trunkDark = Color(0xFF3E2D24),
      trunkBirch = Color(0xFFC5CFC9),
      foliageMain = Color(0xFF327858),
      foliageHighlight = Color(0xFF66BA8E),
      foliageShadow = Color(0xFF1D4B37),
      blossomAccent = Color(0xFFE9C46A),
      stonePath = Color(0xFF4F695E),
      selectionHalo = Color(0xFFE9C46A),
    )
    AppThemeId.EMERALD_ECLIPSE -> Garden2DPalette(
      skyTop = Color(0xFF07131B),
      skyBottom = Color(0xFF123036),
      distantRidge = Color(0xFF102A2B),
      midHill = Color(0xFF163A34),
      meadowTop = Color(0xFF194B3F),
      meadowBottom = Color(0xFF0E3028),
      waterFill = Color(0xFF1D6E85),
      waterHighlight = Color(0xFF69E0F5),
      inkOutline = Color(0xFF4AE8BC),
      soil = Color(0xFF44352C),
      trunkDark = Color(0xFF372A23),
      trunkBirch = Color(0xFFBBD3CB),
      foliageMain = Color(0xFF1E8468),
      foliageHighlight = Color(0xFF49C7A3),
      foliageShadow = Color(0xFF105241),
      blossomAccent = Color(0xFF56D8F8),
      stonePath = Color(0xFF3D6158),
      selectionHalo = Color(0xFF4CE8BE),
    )
    AppThemeId.OBSIDIAN_AURORA -> Garden2DPalette(
      skyTop = Color(0xFF0A0E1E),
      skyBottom = Color(0xFF1D294A),
      distantRidge = Color(0xFF1A2240),
      midHill = Color(0xFF21304C),
      meadowTop = Color(0xFF203A4B),
      meadowBottom = Color(0xFF142533),
      waterFill = Color(0xFF2C668E),
      waterHighlight = Color(0xFF7BEBD8),
      inkOutline = Color(0xFF8BEAD8),
      soil = Color(0xFF463B46),
      trunkDark = Color(0xFF382D38),
      trunkBirch = Color(0xFFC9D1E6),
      foliageMain = Color(0xFF2C7878),
      foliageHighlight = Color(0xFF62C4BC),
      foliageShadow = Color(0xFF1B4B50),
      blossomAccent = Color(0xFFB49BF8),
      stonePath = Color(0xFF4B5B7C),
      selectionHalo = Color(0xFF64E8D4),
    )
    AppThemeId.TWILIGHT_EMBER -> Garden2DPalette(
      skyTop = Color(0xFF170F16),
      skyBottom = Color(0xFF402527),
      distantRidge = Color(0xFF301E1F),
      midHill = Color(0xFF3E2924),
      meadowTop = Color(0xFF463529),
      meadowBottom = Color(0xFF2B211A),
      waterFill = Color(0xFF3B6673),
      waterHighlight = Color(0xFFF2AA7E),
      inkOutline = Color(0xFFF2A479),
      soil = Color(0xFF4E362C),
      trunkDark = Color(0xFF3F2B23),
      trunkBirch = Color(0xFFD6C5BC),
      foliageMain = Color(0xFF4C7A63),
      foliageHighlight = Color(0xFF86B697),
      foliageShadow = Color(0xFF2E4D3E),
      blossomAccent = Color(0xFFF39C6B),
      stonePath = Color(0xFF69534B),
      selectionHalo = Color(0xFFF2B366),
    )
  }

  val garden3d = when (themeId) {
    AppThemeId.MORNING_MIST -> Garden3DPalette(Color(0xFF6EAEC0), Color(0xFFCDE9E4), Color(0xFFF5F8F0), Color(0xFF6F9692), Color(0xFFD7EAE7), 0.22f, 0.96f, 0.92f, 0.48f)
    AppThemeId.FOREST_SANCTUARY -> Garden3DPalette(Color(0xFF3B85B8), Color(0xFFC4EAD2), Color(0xFFFFF4DB), Color(0xFF628C72), Color(0xFFCDE5D6), 0.14f, 1.0f, 0.90f, 0.42f)
    AppThemeId.GOLDEN_HORIZON -> Garden3DPalette(Color(0xFF8C6B8A), Color(0xFFF6C28B), Color(0xFFFFD699), Color(0xFF8C725A), Color(0xFFF0C69A), 0.28f, 1.0f, 0.80f, 0.35f)
    AppThemeId.ARCTIC_BLOOM -> Garden3DPalette(Color(0xFF568FC4), Color(0xFFDCEBF8), Color(0xFFF5FAFF), Color(0xFF7090AD), Color(0xFFDDECF8), 0.26f, 0.96f, 0.62f, 0.78f)
    AppThemeId.MIDNIGHT_GARDEN -> Garden3DPalette(Color(0xFF081424), Color(0xFF193530), Color(0xFF6FB09C), Color(0xFF28473D), Color(0xFF152D28), 0.42f, 0.95f, 0.84f, 0.40f)
    AppThemeId.EMERALD_ECLIPSE -> Garden3DPalette(Color(0xFF05101A), Color(0xFF123634), Color(0xFF5CE0BA), Color(0xFF1F4D44), Color(0xFF0F2D2C), 0.45f, 0.30f, 0.95f, 0.78f)
    AppThemeId.OBSIDIAN_AURORA -> Garden3DPalette(Color(0xFF0B0E24), Color(0xFF1D3052), Color(0xFF78E6D8), Color(0xFF2A3B5E), Color(0xFF1A2847), 0.46f, 0.45f, 0.92f, 0.88f)
    AppThemeId.TWILIGHT_EMBER -> Garden3DPalette(Color(0xFF1B1120), Color(0xFF4E2A2B), Color(0xFFF29A6D), Color(0xFF4A312C), Color(0xFF3E2424), 0.44f, 0.98f, 0.68f, 0.42f)
  }

  val status = SemanticStatusColors(
    completed = if (isDark) Color(0xFF6FE0A9) else Color(0xFF1E7E57),
    restDay = if (isDark) Color(0xFF6FC7F0) else Color(0xFF2B6FA3),
    planned = if (isDark) Color(0xFFB7C4D0) else Color(0xFF516270),
    postponed = if (isDark) Color(0xFFF0BA66) else Color(0xFFB56A14),
    skipped = if (isDark) Color(0xFF9EA5AF) else Color(0xFF6B7280),
    missed = scheme.error,
  )

  return LifeGardenDesignTokens(
    themeId = themeId,
    isDark = isDark,
    glass = glass,
    charts = charts,
    garden2d = garden2d,
    garden3d = garden3d,
    status = status,
  )
}

val LifeGardenShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun LifeGardenTheme(
  themeId: AppThemeId = AppThemeId.FOREST_SANCTUARY,
  language: AppLanguage = AppLanguage.ENGLISH,
  content: @Composable () -> Unit,
) {
  val tokens = designTokensForTheme(themeId)
  CompositionLocalProvider(LocalLifeGardenTokens provides tokens) {
    MaterialTheme(
      colorScheme = colorSchemeForTheme(themeId),
      typography = typographyForLanguage(language),
      shapes = LifeGardenShapes,
      content = content,
    )
  }
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
  LifeGardenTheme(content = content)
}
