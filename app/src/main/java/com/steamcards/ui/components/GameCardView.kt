package com.steamcards.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.steamcards.R
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import com.steamcards.ui.theme.SteamCardsTheme
import com.steamcards.ui.theme.rarityColor

/** Les images d'en-tête Steam font 460 × 215 pixels. */
private const val HEADER_IMAGE_RATIO = 460f / 215f

/** Durée d'un passage du reflet holographique (il est hors de la carte une partie du temps : ça fait une pause). */
private const val SHINE_DURATION_MILLIS = 3000

/** Durée d'un tour de la bordure dorée des Légendaires. */
private const val GOLD_BORDER_DURATION_MILLIS = 2000

/** Couleur claire de la bordure dorée, pour le reflet qui la parcourt. */
private val LightGold = Color(0xFFFFF1B5)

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
        // Box : superpose les effets et le tampon de rareté par-dessus le contenu de la fiche.
        Box {
            CardContent(card)

            // Reflet holographique sur les Épiques et les Légendaires.
            if (card.rarity == Rarity.EPIC || card.rarity == Rarity.LEGENDARY) {
                HoloShine(Modifier.matchParentSize())
            }

            RarityStamp(
                rarity = card.rarity,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )

            // Bordure dorée animée, seulement pour les Légendaires.
            if (card.rarity == Rarity.LEGENDARY) {
                GoldBorder(color = rarityColor(Rarity.LEGENDARY), modifier = Modifier.matchParentSize())
            }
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

/**
 * Une bande de lumière blanche, en diagonale, qui traverse la carte de gauche à droite en boucle.
 * La valeur animée n'est lue que dans le Canvas : seul le dessin est refait à chaque image,
 * pas toute la carte.
 */
@Composable
private fun HoloShine(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "reflet holographique")
    // 0 = bande loin à gauche de la carte ; 1 = bande loin à droite.
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHINE_DURATION_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "position du reflet",
    )

    Canvas(modifier = modifier) {
        val bandWidth = size.width * 0.4f
        // La bande part de 2 largeurs à gauche et finit 2 largeurs à droite :
        // elle n'est visible qu'au milieu du trajet, le reste du temps sert de pause.
        val bandStart = -2f * size.width + progress * 4f * size.width
        val shine = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
            start = Offset(bandStart, 0f),
            end = Offset(bandStart + bandWidth, size.height),
        )
        drawRect(brush = shine)
    }
}

/** Un contour doré parcouru par un reflet plus clair, qui tourne en boucle. */
@Composable
private fun GoldBorder(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bordure dorée")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(GOLD_BORDER_DURATION_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "position du reflet doré",
    )

    Canvas(modifier = modifier) {
        val strokeWidth = 3.dp.toPx()
        // Le dégradé glisse de toute la largeur de la carte ; TileMode.Mirror le répète sans coupure.
        val shift = progress * size.width * 2f
        val gold = Brush.linearGradient(
            colors = listOf(color, LightGold, color),
            start = Offset(shift - size.width, 0f),
            end = Offset(shift, size.height),
            tileMode = TileMode.Mirror,
        )
        // Le trait est centré sur le bord : on le décale d'une demi-épaisseur pour qu'il reste dans la carte.
        drawRoundRect(
            brush = gold,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(width = strokeWidth),
        )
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
    SteamCardsTheme {
        GameCardView(card = previewCard, modifier = Modifier.width(220.dp).padding(8.dp))
    }
}
