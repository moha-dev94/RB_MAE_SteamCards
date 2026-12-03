package com.steamcards.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

private val defaultTypography = Typography()

/**
 * Titres en serif (comme une fiche imprimée), texte courant avec la police système.
 * La puissance des cartes utilisera FontFamily.Monospace directement, comme une cote de bibliothèque.
 */
val SteamCardsTypography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = FontFamily.Serif),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = FontFamily.Serif),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = FontFamily.Serif),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = FontFamily.Serif),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = FontFamily.Serif),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = FontFamily.Serif),
)
