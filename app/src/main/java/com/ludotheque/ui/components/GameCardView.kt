package com.ludotheque.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ludotheque.R
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Rarity
import com.ludotheque.ui.theme.LudothequeTheme

/** Les images d'en-tête Steam font 460 × 215 pixels. */
private const val HEADER_IMAGE_RATIO = 460f / 215f

/**
 * Une carte affichée comme une fiche cartonnée : image du jeu, nom en serif, développeur,
 * puissance en chiffres monospace et tampon de rareté dans le coin.
 *
 * Nommée GameCardView et pas GameCard pour ne pas la confondre avec le modèle métier GameCard.
 * Composable sans état : elle affiche la carte qu'on lui donne, rien de plus.
 */
@Composable
fun GameCardView(card: GameCard, modifier: Modifier = Modifier) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        // Box : superpose le tampon de rareté au coin supérieur droit de la fiche.
        Box {
            CardContent(card)
            RarityStamp(
                rarity = card.rarity,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }
    }
}

/** Image, nom, développeur et puissance, les uns sous les autres. */
@Composable
private fun CardContent(card: GameCard) {
    Column {
        // Coil télécharge l'image en arrière-plan et la garde en cache.
        // Tant qu'elle n'est pas là (ou sans réseau), on voit le fond gris de la zone.
        AsyncImage(
            model = card.headerImageUrl,
            contentDescription = null, // le nom du jeu est écrit juste en dessous
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(HEADER_IMAGE_RATIO)
                .background(MaterialTheme.colorScheme.outline),
        )
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.developer.isNotBlank()) {
                Text(
                    text = card.developer,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PowerLine(power = card.power)
        }
    }
}

/** La puissance, en chiffres monospace comme une cote de bibliothèque. */
@Composable
private fun PowerLine(power: Int) {
    Row(
        modifier = Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(R.string.card_power_label), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.width(6.dp))
        Text(
            text = power.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Carte d'exemple pour les aperçus (pas d'image : Coil ne télécharge rien dans l'aperçu). */
private val previewCard = GameCard(
    appId = 730,
    name = "Counter-Strike 2",
    developer = "Valve",
    owners = "200,000,000 .. 500,000,000",
    popularityRank = 2,
    rarity = Rarity.LEGENDARY,
    power = 86,
    shortDescription = "Un jeu de tir tactique en équipe.",
    headerImageUrl = null,
)

@PreviewLightDark
@Composable
private fun GameCardViewPreview() {
    LudothequeTheme {
        GameCardView(card = previewCard, modifier = Modifier.width(220.dp).padding(8.dp))
    }
}
