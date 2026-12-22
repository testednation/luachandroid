package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemePreference { SYSTEM, LIGHT, DARK }

enum class CoverColorway(
    val title: String,
    val subtitle: String,
    val swatchHex: Color,
    val paperSwatch: Color,
    val isDarkOnly: Boolean = false
) {
    NATURAL_PEARL("Natural Pearl", "Archival cotton & Tekhelet", TekheletPrimary, LimestoneBackground),
    ENCHANTED_FOREST("Enchanted Forest", "Botanical moss & heritage cream", ForestPrimary, ForestBackground),
    WILD_ROSE("Wild Rose & Fawn", "Dusty rose & warm linen", WildRosePrimary, FawnBackground),
    MIDNIGHT_STARLIGHT("Midnight Starlight", "Deep ink & candlelight brass", StarlightPrimary, NightBackground, isDarkOnly = true)
}

enum class PlannerStyle(val title: String, val subtitle: String) {
    SIGNATURE("Signature", "Guided intention, top priorities & gratitude reflection"),
    MINIMALIST("Minimalist", "Pure archival calendar, Zmanim & clean whitespace")
}

enum class PlannerLayoutMode(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY_VERTICAL("Weekly Vertical"),
    WEEKLY_HORIZONTAL("Weekly Horizontal")
}

@Immutable
data class LuachExtendedColors(
    val goldAccent: Color,
    val goldSurface: Color,
    val oliveAccent: Color,
    val oliveContainer: Color,
    val shabbatAccent: Color,
    val fastAccent: Color,
    val fastContainer: Color,
    val cardBorder: Color,
    val hairlineRule: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color
)

val LocalLuachColors = staticCompositionLocalOf {
    LuachExtendedColors(
        goldAccent = GoldHighlightLight,
        goldSurface = MenorahGoldContainer,
        oliveAccent = OliveLight,
        oliveContainer = OliveContainerLight,
        shabbatAccent = ShabbatTintLight,
        fastAccent = PomegranateTertiary,
        fastContainer = PomegranateContainer,
        cardBorder = LimestoneOutlineVariant,
        hairlineRule = Color(0xFFE3DCCE),
        heroScrimStart = Color(0x660B1D36),
        heroScrimEnd = Color(0xE60B1A30)
    )
}

private val NaturalPearlLightScheme = lightColorScheme(
    primary = TekheletPrimary,
    onPrimary = TekheletOnPrimary,
    primaryContainer = TekheletContainer,
    onPrimaryContainer = TekheletOnContainer,
    secondary = MenorahGold,
    onSecondary = MenorahOnGold,
    secondaryContainer = MenorahGoldContainer,
    onSecondaryContainer = MenorahOnGoldContainer,
    tertiary = PomegranateTertiary,
    onTertiary = PomegranateOnTertiary,
    tertiaryContainer = PomegranateContainer,
    onTertiaryContainer = PomegranateOnContainer,
    background = LimestoneBackground,
    onBackground = LimestoneOnBackground,
    surface = LimestoneSurface,
    onSurface = LimestoneOnSurface,
    surfaceVariant = LimestoneSurfaceVariant,
    onSurfaceVariant = LimestoneOnSurfaceVariant,
    surfaceContainerLowest = LimestoneSurfaceContainerLowest,
    surfaceContainerLow = LimestoneSurfaceContainerLow,
    surfaceContainer = LimestoneSurfaceContainer,
    surfaceContainerHigh = LimestoneSurfaceContainerHigh,
    surfaceContainerHighest = LimestoneSurfaceContainerHighest,
    outline = LimestoneOutline,
    outlineVariant = LimestoneOutlineVariant
)

private val EnchantedForestLightScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestContainer,
    onPrimaryContainer = ForestOnContainer,
    secondary = ForestBrassSecondary,
    onSecondary = ForestOnBrass,
    secondaryContainer = ForestBrassContainer,
    onSecondaryContainer = ForestOnBrassContainer,
    tertiary = ForestTerracottaTertiary,
    onTertiary = ForestOnTerracotta,
    tertiaryContainer = ForestTerracottaContainer,
    onTertiaryContainer = ForestOnTerracottaContainer,
    background = ForestBackground,
    onBackground = ForestOnBackground,
    surface = ForestBackground,
    onSurface = ForestOnBackground,
    surfaceVariant = ForestSurfaceVariant,
    onSurfaceVariant = ForestOnSurfaceVariant,
    surfaceContainerLowest = ForestContainerLowest,
    surfaceContainerLow = ForestContainerLow,
    surfaceContainer = ForestContainerMed,
    surfaceContainerHigh = ForestContainerHigh,
    surfaceContainerHighest = ForestContainerHighest,
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant
)

private val WildRoseLightScheme = lightColorScheme(
    primary = WildRosePrimary,
    onPrimary = WildRoseOnPrimary,
    primaryContainer = WildRoseContainer,
    onPrimaryContainer = WildRoseOnContainer,
    secondary = FawnBronzeSecondary,
    onSecondary = FawnOnBronze,
    secondaryContainer = FawnBronzeContainer,
    onSecondaryContainer = FawnOnBronzeContainer,
    tertiary = FawnSageTertiary,
    onTertiary = FawnOnSage,
    tertiaryContainer = FawnSageContainer,
    onTertiaryContainer = FawnOnSageContainer,
    background = FawnBackground,
    onBackground = FawnOnBackground,
    surface = FawnBackground,
    onSurface = FawnOnBackground,
    surfaceVariant = FawnSurfaceVariant,
    onSurfaceVariant = FawnOnSurfaceVariant,
    surfaceContainerLowest = FawnContainerLowest,
    surfaceContainerLow = FawnContainerLow,
    surfaceContainer = FawnContainerMed,
    surfaceContainerHigh = FawnContainerHigh,
    surfaceContainerHighest = FawnContainerHighest,
    outline = FawnOutline,
    outlineVariant = FawnOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = StarlightPrimary,
    onPrimary = StarlightOnPrimary,
    primaryContainer = StarlightPrimaryContainer,
    onPrimaryContainer = StarlightOnPrimaryContainer,
    secondary = NightTekheletSecondary,
    onSecondary = NightTekheletOnSecondary,
    secondaryContainer = NightTekheletContainer,
    onSecondaryContainer = NightTekheletOnContainer,
    tertiary = NightPomegranateTertiary,
    onTertiary = NightPomegranateOnTertiary,
    tertiaryContainer = NightPomegranateContainer,
    onTertiaryContainer = NightPomegranateOnContainer,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightSurfaceContainerLowest,
    surfaceContainerLow = NightSurfaceContainerLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    surfaceContainerHighest = NightSurfaceContainerHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant
)

val LuachShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LuachTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    coverColorway: CoverColorway = CoverColorway.NATURAL_PEARL,
    content: @Composable () -> Unit
) {
    val darkTheme = when {
        coverColorway == CoverColorway.MIDNIGHT_STARLIGHT -> true
        themePreference == ThemePreference.DARK -> true
        themePreference == ThemePreference.LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        when (coverColorway) {
            CoverColorway.NATURAL_PEARL -> NaturalPearlLightScheme
            CoverColorway.ENCHANTED_FOREST -> EnchantedForestLightScheme
            CoverColorway.WILD_ROSE -> WildRoseLightScheme
            CoverColorway.MIDNIGHT_STARLIGHT -> DarkColorScheme
        }
    }

    val extendedColors = if (darkTheme) {
        LuachExtendedColors(
            goldAccent = GoldHighlightDark,
            goldSurface = StarlightPrimaryContainer,
            oliveAccent = OliveDark,
            oliveContainer = OliveContainerDark,
            shabbatAccent = ShabbatTintDark,
            fastAccent = NightPomegranateTertiary,
            fastContainer = NightPomegranateContainer,
            cardBorder = NightOutlineVariant,
            hairlineRule = Color(0xFF253449),
            heroScrimStart = Color(0x66060D1A),
            heroScrimEnd = Color(0xED070F1E)
        )
    } else {
        when (coverColorway) {
            CoverColorway.ENCHANTED_FOREST -> LuachExtendedColors(
                goldAccent = ForestBrassSecondary,
                goldSurface = ForestBrassContainer,
                oliveAccent = ForestPrimary,
                oliveContainer = ForestContainer,
                shabbatAccent = ForestPrimary,
                fastAccent = ForestTerracottaTertiary,
                fastContainer = ForestTerracottaContainer,
                cardBorder = ForestOutlineVariant,
                hairlineRule = Color(0xFFDCD7CA),
                heroScrimStart = Color(0x5212261E),
                heroScrimEnd = Color(0xE810231B)
            )
            CoverColorway.WILD_ROSE -> LuachExtendedColors(
                goldAccent = FawnBronzeSecondary,
                goldSurface = FawnBronzeContainer,
                oliveAccent = FawnSageTertiary,
                oliveContainer = FawnSageContainer,
                shabbatAccent = WildRosePrimary,
                fastAccent = WildRosePrimary,
                fastContainer = WildRoseContainer,
                cardBorder = FawnOutlineVariant,
                hairlineRule = Color(0xFFE5D8CF),
                heroScrimStart = Color(0x52341819),
                heroScrimEnd = Color(0xE82D1416)
            )
            else -> LuachExtendedColors(
                goldAccent = GoldHighlightLight,
                goldSurface = MenorahGoldContainer,
                oliveAccent = OliveLight,
                oliveContainer = OliveContainerLight,
                shabbatAccent = ShabbatTintLight,
                fastAccent = PomegranateTertiary,
                fastContainer = PomegranateContainer,
                cardBorder = LimestoneOutlineVariant,
                hairlineRule = Color(0xFFE3DCCE),
                heroScrimStart = Color(0x520B1D36),
                heroScrimEnd = Color(0xE80A192E)
            )
        }
    }

    CompositionLocalProvider(LocalLuachColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuachTypography,
            shapes = LuachShapes,
            content = content
        )
    }
}
