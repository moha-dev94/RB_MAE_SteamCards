package com.ludotheque.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ludotheque.domain.model.Rarity

// Couleurs d'encre des tampons de rareté : une version foncée sur papier crème,
// une version plus claire pour rester lisible sur le fond sombre.
private val GoldInk = Color(0xFFA87200)
private val GoldInkLight = Color(0xFFE3B341)
private val BurgundyInk = Color(0xFF7B1E3A)
private val BurgundyInkLight = Color(0xFFD46A86)
private val BlueInk = Color(0xFF2F5D8A)
private val BlueInkLight = Color(0xFF7FA7D9)
private val GreyInk = Color(0xFF6B6B6B)
private val GreyInkLight = Color(0xFFA8A8A8)

/** Couleur du tampon d'une rareté, adaptée au mode clair ou sombre. */
@Composable
fun rarityColor(rarity: Rarity): Color {
    val darkTheme = isSystemInDarkTheme()
    return when (rarity) {
        Rarity.LEGENDARY -> if (darkTheme) GoldInkLight else GoldInk
        Rarity.EPIC -> if (darkTheme) BurgundyInkLight else BurgundyInk
        Rarity.RARE -> if (darkTheme) BlueInkLight else BlueInk
        Rarity.COMMON -> if (darkTheme) GreyInkLight else GreyInk
    }
}
