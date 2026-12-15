package com.steamcards.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = StampRed,
    onPrimary = Color.White,
    secondaryContainer = StampRedPale,
    onSecondaryContainer = InkBlack,
    background = PaperCream,
    onBackground = InkBlack,
    surface = CardOffWhite,
    onSurface = InkBlack,
    surfaceContainerLowest = CardOffWhite,
    surfaceContainerLow = CardOffWhite,
    surfaceContainer = CardOffWhite,
    surfaceContainerHigh = CardOffWhite,
    surfaceContainerHighest = CardOffWhite,
    outline = PencilGrey,
    onSurfaceVariant = PencilText,
)

private val DarkColors = darkColorScheme(
    primary = StampRedSoft,
    onPrimary = NightInk,
    secondaryContainer = StampRedDeep,
    onSecondaryContainer = CreamText,
    background = NightInk,
    onBackground = CreamText,
    surface = CardSlate,
    onSurface = CreamText,
    surfaceContainerLowest = CardSlate,
    surfaceContainerLow = CardSlate,
    surfaceContainer = CardSlate,
    surfaceContainerHigh = CardSlate,
    surfaceContainerHighest = CardSlate,
    outline = SlateBorder,
    onSurfaceVariant = PencilTextLight,
)

@Composable
fun SteamCardsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SteamCardsTypography,
        content = content,
    )
}
