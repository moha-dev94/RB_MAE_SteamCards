package com.steamcards.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.steamcards.R
import com.steamcards.domain.model.Rarity
import com.steamcards.ui.theme.SteamCardsTheme
import com.steamcards.ui.theme.rarityColor

@Composable
fun RarityStamp(rarity: Rarity, modifier: Modifier = Modifier) {
    val inkColor = rarityColor(rarity)
    Text(
        text = stringResource(rarityLabelRes(rarity)),
        color = inkColor,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        softWrap = false,
        modifier = modifier
            .rotate(-8f)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
            .border(width = 1.5.dp, color = inkColor, shape = RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@StringRes
fun rarityLabelRes(rarity: Rarity): Int = when (rarity) {
    Rarity.COMMON -> R.string.rarity_common
    Rarity.RARE -> R.string.rarity_rare
    Rarity.EPIC -> R.string.rarity_epic
    Rarity.LEGENDARY -> R.string.rarity_legendary
}

@PreviewLightDark
@Composable
private fun RarityStampPreview() {
    SteamCardsTheme {
        Surface {
            Column {
                Rarity.entries.forEach { rarity ->
                    RarityStamp(rarity, Modifier.padding(12.dp))
                }
            }
        }
    }
}
