package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// =====================================================================
// Rosé Capital — Light Palette (from DESIGN.md)
// =====================================================================
val RosePrimaryLight = Color(0xFFB7005E)
val RoseOnPrimaryLight = Color(0xFFFFFFFF)
val RosePrimaryContainerLight = Color(0xFFDB2777)
val RoseOnPrimaryContainerLight = Color(0xFFFFFDFF)
val RosePrimaryFixedLight = Color(0xFFFFD9E2)

val RoseSecondaryLight = Color(0xFF695A64)
val RoseOnSecondaryLight = Color(0xFFFFFFFF)
val RoseSecondaryContainerLight = Color(0xFFEFDAE6)
val RoseOnSecondaryContainerLight = Color(0xFF6E5E68)

val RoseTertiaryLight = Color(0xFFB90739)
val RoseOnTertiaryLight = Color(0xFFFFFFFF)
val RoseTertiaryContainerLight = Color(0xFFDD2D4F)
val RoseOnTertiaryContainerLight = Color(0xFFFFFDFF)

val RoseBackgroundLight = Color(0xFFFFF8F7)
val RoseOnBackgroundLight = Color(0xFF400014)
val RoseSurfaceLight = Color(0xFFFFF8F7)
val RoseOnSurfaceLight = Color(0xFF400014)
val RoseSurfaceVariantLight = Color(0xFFFFD9DD)
val RoseOnSurfaceVariantLight = Color(0xFF594047)

val RoseSurfaceContainerLowestLight = Color(0xFFFFFFFF)
val RoseSurfaceContainerLowLight = Color(0xFFFFF0F1)
val RoseSurfaceContainerLight = Color(0xFFFFE9EA)
val RoseSurfaceContainerHighLight = Color(0xFFFFE1E4)
val RoseSurfaceContainerHighestLight = Color(0xFFFFD9DD)

val RoseOutlineLight = Color(0xFF8D6F77)
val RoseOutlineVariantLight = Color(0xFFF3CBD4)
val RoseErrorLight = Color(0xFFBA1A1A)
val RoseOnErrorLight = Color(0xFFFFFFFF)
val RoseErrorContainerLight = Color(0xFFFFDAD6)
val RoseOnErrorContainerLight = Color(0xFF93000A)

// =====================================================================
// Rosé Nocturne — Dark Palette (Velvet Plum & Luminous Rose)
// Engineered for eye comfort at night without harsh glare
// =====================================================================
val RosePrimaryDark = Color(0xFFFF6BA9)
val RoseOnPrimaryDark = Color(0xFF470022)
val RosePrimaryContainerDark = Color(0xFFC81E6E)
val RoseOnPrimaryContainerDark = Color(0xFFFFE6F0)

val RoseSecondaryDark = Color(0xFFD8B9C9)
val RoseOnSecondaryDark = Color(0xFF39232F)
val RoseSecondaryContainerDark = Color(0xFF4A2036)
val RoseOnSecondaryContainerDark = Color(0xFFFFD9E6)

val RoseTertiaryDark = Color(0xFFFF869D)
val RoseOnTertiaryDark = Color(0xFF57001B)
val RoseTertiaryContainerDark = Color(0xFF8C1435)
val RoseOnTertiaryContainerDark = Color(0xFFFFD9DF)

val RoseBackgroundDark = Color(0xFF14090E)
val RoseOnBackgroundDark = Color(0xFFFCEBF0)
val RoseSurfaceDark = Color(0xFF14090E)
val RoseOnSurfaceDark = Color(0xFFFCEBF0)
val RoseSurfaceVariantDark = Color(0xFF3A212C)
val RoseOnSurfaceVariantDark = Color(0xFFCBA8B5)

val RoseSurfaceContainerLowestDark = Color(0xFF1E0F17)
val RoseSurfaceContainerLowDark = Color(0xFF26141E)
val RoseSurfaceContainerDark = Color(0xFF2F1925)
val RoseSurfaceContainerHighDark = Color(0xFF3A202E)
val RoseSurfaceContainerHighestDark = Color(0xFF472838)

val RoseOutlineDark = Color(0xFF9E7A88)
val RoseOutlineVariantDark = Color(0xFF4E2D3C)
val RoseErrorDark = Color(0xFFFF8A8A)
val RoseOnErrorDark = Color(0xFF5A060B)
val RoseErrorContainerDark = Color(0xFF5B1622)
val RoseOnErrorContainerDark = Color(0xFFFFDAD6)

@Immutable
data class ExtendedColors(
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val cardBorder: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val positiveBg: Color,
    val positiveBorder: Color,
    val positiveText: Color,
    val warningBg: Color,
    val warningText: Color,
    val chartSegment1: Color,
    val chartSegment2: Color,
    val chartSegment3: Color,
    val chartSegment4: Color,
    val chartTrack: Color,
    val chartGrid: Color,
    val navBarBg: Color,
    val navActivePill: Color,
    val topBarBg: Color,
    val tooltipBg: Color,
    val tooltipText: Color
)

val LightExtendedColors = ExtendedColors(
    canvasTop = Color(0xFFFFF0F5),
    canvasMid = Color(0xFFFFF7F9),
    canvasBottom = Color(0xFFFFF2F5),
    cardBorder = Color(0xFFF5D0DC),
    badgeBg = Color(0xFFFCE7F3),
    badgeText = Color(0xFFB7005E),
    positiveBg = Color(0xFFECFDF5),
    positiveBorder = Color(0xFFA7F3D0),
    positiveText = Color(0xFF047857),
    warningBg = Color(0xFFFFF7ED),
    warningText = Color(0xFFC2410C),
    chartSegment1 = Color(0xFFB7005E),
    chartSegment2 = Color(0xFFDB2777),
    chartSegment3 = Color(0xFFF472B6),
    chartSegment4 = Color(0xFFFBCFE8),
    chartTrack = Color(0xFFFFE4EC),
    chartGrid = Color(0xFFFCE7F3),
    navBarBg = Color(0xF2FFF6F9),
    navActivePill = Color(0xFFFCE7F3),
    topBarBg = Color(0xECFFF4F7),
    tooltipBg = Color(0xFF400014),
    tooltipText = Color(0xFFFFFFFF)
)

val DarkExtendedColors = ExtendedColors(
    canvasTop = Color(0xFF190B12),
    canvasMid = Color(0xFF14090E),
    canvasBottom = Color(0xFF12070C),
    cardBorder = Color(0xFF462736),
    badgeBg = Color(0xFF431B2F),
    badgeText = Color(0xFFFF88BA),
    positiveBg = Color(0xFF0E2F24),
    positiveBorder = Color(0xFF1E5D46),
    positiveText = Color(0xFF6EE7B7),
    warningBg = Color(0xFF3E2212),
    warningText = Color(0xFFFDBA74),
    chartSegment1 = Color(0xFFFF4D94),
    chartSegment2 = Color(0xFFDB2777),
    chartSegment3 = Color(0xFFF472B6),
    chartSegment4 = Color(0xFF7D3C5C),
    chartTrack = Color(0xFF331B27),
    chartGrid = Color(0xFF381E2B),
    navBarBg = Color(0xF51A0C13),
    navActivePill = Color(0xFF461D32),
    topBarBg = Color(0xED190B12),
    tooltipBg = Color(0xFFFF6BA9),
    tooltipText = Color(0xFF2B0014)
)
