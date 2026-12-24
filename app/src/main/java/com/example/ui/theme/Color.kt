package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// High-contrast accessible Parchment & Deep Emerald palette for elderly & low-literacy users
val EmeraldPrimary = Color(0xFF0B5D44)
val OnEmerald = Color(0xFFFFFFFF)
val EmeraldContainer = Color(0xFFCDEEE0)
val OnEmeraldContainer = Color(0xFF04261B)

val WarmAmberSecondary = Color(0xFFB45309)
val OnWarmAmber = Color(0xFFFFFFFF)
val WarmAmberContainer = Color(0xFFFDE68A)
val OnWarmAmberContainer = Color(0xFF3B1A00)

val SlateTertiary = Color(0xFF1D4ED8)
val OnSlate = Color(0xFFFFFFFF)
val SlateContainer = Color(0xFFDBEAFE)
val OnSlateContainer = Color(0xFF0A2463)

val ParchmentBg = Color(0xFFFAF7F0)
val OnParchmentText = Color(0xFF111412)
val ParchmentCardLow = Color(0xFFF2EDE1)
val ParchmentCard = Color(0xFFE9E2D2)
val ParchmentCardHigh = Color(0xFFDFD6C2)
val ParchmentOutline = Color(0xFF5D645E)
val ParchmentOutlineVariant = Color(0xFFC9C0AC)

// High-contrast Dark Theme
val JadePrimaryDark = Color(0xFF5EEAD4)
val OnJadeDark = Color(0xFF00372D)
val JadeContainerDark = Color(0xFF0D4E40)
val OnJadeContainerDark = Color(0xFFCCFBF1)

val LuminousGoldDark = Color(0xFFF5C451)
val OnLuminousGoldDark = Color(0xFF3A2800)
val LuminousGoldContainerDark = Color(0xFF594000)
val OnLuminousGoldContainerDark = Color(0xFFFFECB3)

val SkyBlueDark = Color(0xFF93C5FD)
val OnSkyBlueDark = Color(0xFF072B59)
val SkyBlueContainerDark = Color(0xFF163F7A)
val OnSkyBlueContainerDark = Color(0xFFDBEAFE)

val ObsidianBg = Color(0xFF0B1411)
val OnObsidianText = Color(0xFFF3F5F2)
val ObsidianCardLow = Color(0xFF13201B)
val ObsidianCard = Color(0xFF1B2B25)
val ObsidianCardHigh = Color(0xFF253831)
val ObsidianOutline = Color(0xFF929E97)
val ObsidianOutlineVariant = Color(0xFF394C44)

// Semantic Accessibility Badges & Active Word Pill Colors
val OfflineBadgeBg = Color(0xFF15803D)
val OfflineBadgeContent = Color(0xFFFFFFFF)
val OnlineBadgeBg = Color(0xFF1D4ED8)
val OnlineBadgeContent = Color(0xFFFFFFFF)
val FavoriteCardBgLight = Color(0xFFE8F4ED)
val ActiveWordPillBgLight = Color(0xFFFDE07A)
val ActiveWordPillTextLight = Color(0xFF0A2E20)
val ActiveWordPillUnderlineLight = Color(0xFFB45309)
val ActiveWordPillBgDark = Color(0xFFF5C451)
val ActiveWordPillTextDark = Color(0xFF1A1400)
val ActiveWordPillUnderlineDark = Color(0xFFFFFFFF)

val TartilLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = WarmAmberSecondary,
    onSecondary = OnWarmAmber,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = SlateTertiary,
    onTertiary = OnSlate,
    tertiaryContainer = SlateContainer,
    onTertiaryContainer = OnSlateContainer,
    background = ParchmentBg,
    onBackground = OnParchmentText,
    surface = ParchmentBg,
    onSurface = OnParchmentText,
    surfaceVariant = ParchmentCard,
    onSurfaceVariant = Color(0xFF2D332E),
    surfaceContainerLow = ParchmentCardLow,
    surfaceContainer = ParchmentCard,
    surfaceContainerHigh = ParchmentCardHigh,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutlineVariant
)

val TartilDarkColorScheme = darkColorScheme(
    primary = JadePrimaryDark,
    onPrimary = OnJadeDark,
    primaryContainer = JadeContainerDark,
    onPrimaryContainer = OnJadeContainerDark,
    secondary = LuminousGoldDark,
    onSecondary = OnLuminousGoldDark,
    secondaryContainer = LuminousGoldContainerDark,
    onSecondaryContainer = OnLuminousGoldContainerDark,
    tertiary = SkyBlueDark,
    onTertiary = OnSkyBlueDark,
    tertiaryContainer = SkyBlueContainerDark,
    onTertiaryContainer = OnSkyBlueContainerDark,
    background = ObsidianBg,
    onBackground = OnObsidianText,
    surface = ObsidianBg,
    onSurface = OnObsidianText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = Color(0xFFD0D8D2),
    surfaceContainerLow = ObsidianCardLow,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)
