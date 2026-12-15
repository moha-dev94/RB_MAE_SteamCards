package com.steamcards.ui.shop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.steamcards.R
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.theme.SteamCardsTheme
import com.steamcards.ui.theme.rarityColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Durées des animations, en millisecondes : c'est ici qu'on règle le rythme de l'ouverture.
private const val PACK_WOBBLE_MILLIS = 700      // un balancement du paquet fermé
private const val PACK_BURST_MILLIS = 350       // le paquet qui éclate
private const val DEAL_GAP_MILLIS = 120L        // écart entre deux cartes distribuées
private const val DEAL_DURATION_MILLIS = 350    // le trajet d'une carte jusqu'à sa place
private const val PAUSE_BEFORE_FLIP_MILLIS = 200L // petite pause entre la dernière carte posée et le 1er retournement
private const val FLIP_GAP_MILLIS = 450L        // écart entre deux retournements
private const val SPARKLES_MILLIS = 900         // les étincelles d'une Légendaire
private const val NB_SPARKLES = 16

/**
 * L'ouverture d'un paquet, en 3 temps :
 * 1. le paquet fermé se balance ; un toucher le fait éclater ;
 * 2. les cartes (5 ou 10) arrivent du bas, face cachée, l'une après l'autre ;
 * 3. elles se retournent : plus la carte est rare, plus c'est lent, avec un halo
 *    de la couleur de sa rareté (et des étincelles pour une Légendaire).
 *
 * État purement visuel : il reste dans l'écran, le ViewModel n'en sait rien.
 */
@Composable
fun PackOpening(cards: List<GameCard>, packNumber: Int) {
    // rememberSaveable(packNumber) : remis à false à chaque nouveau paquet, mais gardé après une rotation de l'écran.
    var isPackOpened by rememberSaveable(packNumber) { mutableStateOf(false) }
    if (isPackOpened) {
        DealtCards(cards = cards, packNumber = packNumber)
    } else {
        SealedPack(nbCards = cards.size, onOpened = { isPackOpened = true })
    }
}

/** Le paquet fermé, qui se balance doucement. Un toucher le fait grossir et disparaître. */
@Composable
private fun SealedPack(nbCards: Int, onOpened: () -> Unit) {
    // Balancement continu de -3° à +3°, pour donner envie de toucher le paquet.
    val wobble = rememberInfiniteTransition(label = "balancement du paquet")
    val angle by wobble.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(PACK_WOBBLE_MILLIS), RepeatMode.Reverse),
        label = "angle du paquet",
    )

    // 0 = paquet fermé ; 1 = paquet éclaté (plus gros et transparent).
    val burst = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(width = 160.dp, height = 230.dp)
                .graphicsLayer {
                    rotationZ = angle
                    scaleX = 1f + burst.value * 0.5f
                    scaleY = 1f + burst.value * 0.5f
                    alpha = 1f - burst.value
                }
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
                )
                .clickable {
                    // Un seul toucher compte : on ignore les suivants pendant l'éclatement.
                    if (burst.value == 0f && !burst.isRunning) {
                        scope.launch {
                            burst.animateTo(1f, tween(PACK_BURST_MILLIS))
                            onOpened()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.shop_pack_size, nbCards),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Text(
            text = stringResource(R.string.shop_tap_to_open),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp),
        )
    }
}

/** Les cartes du paquet (5 ou 10), en grille. */
@Composable
private fun DealtCards(cards: List<GameCard>, packNumber: Int) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp), // 2 colonnes en portrait, plus en paysage
        contentPadding = PaddingValues(8.dp),
    ) {
        // Clé unique par paquet et par position : un même jeu peut apparaître deux fois dans un paquet,
        // donc l'appId seul ne suffirait pas (deux éléments avec la même clé font planter la grille).
        itemsIndexed(cards, key = { index, card -> "$packNumber-$index-${card.appId}" }) { index, card ->
            DealtCard(card = card, index = index, nbCards = cards.size, modifier = Modifier.padding(8.dp))
        }
    }
}

/**
 * Une carte qui arrive du bas de l'écran, face cachée, puis se retourne.
 * La rotation autour de l'axe vertical (rotationY) va de 0° à 180° :
 * avant 90°, on voit le dos ; après 90°, on voit la face.
 */
@Composable
private fun DealtCard(card: GameCard, index: Int, nbCards: Int, modifier: Modifier = Modifier) {
    // true une fois l'animation finie : après une rotation de l'écran, la carte reste posée et retournée.
    var isAnimationDone by rememberSaveable { mutableStateOf(false) }

    // Si l'animation a déjà eu lieu, on démarre directement à la fin.
    var startDeal = 0f
    var startFlip = 0f
    var startSparkles = 0f
    if (isAnimationDone) {
        startDeal = 1f
        startFlip = 180f
        startSparkles = 1f
    }
    val deal = remember { Animatable(startDeal) }         // 0 = en bas de l'écran ; 1 = posée à sa place
    val flip = remember { Animatable(startFlip) }         // 0° = dos visible ; 180° = face visible
    val sparkles = remember { Animatable(startSparkles) } // 0 → 1 : les étincelles s'éloignent et s'effacent

    LaunchedEffect(Unit) {
        if (!isAnimationDone) {
            // 1. Distribution : chaque carte part un peu après la précédente.
            delay(index * DEAL_GAP_MILLIS)
            deal.animateTo(1f, tween(DEAL_DURATION_MILLIS, easing = FastOutSlowInEasing))

            // 2. Les cartes se retournent dans l'ordre, une fois toutes posées (5 ou 10 cartes).
            val lastCardPosedAt = (nbCards - 1) * DEAL_GAP_MILLIS + DEAL_DURATION_MILLIS
            val timeAlreadySpent = index * DEAL_GAP_MILLIS + DEAL_DURATION_MILLIS
            val flipTime = lastCardPosedAt + PAUSE_BEFORE_FLIP_MILLIS + index * FLIP_GAP_MILLIS
            delay(flipTime - timeAlreadySpent)
            flip.animateTo(180f, tween(flipDurationFor(card.rarity)))
            isAnimationDone = true

            // 3. Une Légendaire lance des étincelles.
            if (card.rarity == Rarity.LEGENDARY) {
                sparkles.animateTo(1f, tween(SPARKLES_MILLIS))
            }
        }
    }

    val isFaceVisible = flip.value >= 90f
    val color = rarityColor(card.rarity)

    Box(
        modifier = modifier.graphicsLayer {
            // La carte monte depuis le bas en se redressant, et devient visible en chemin.
            translationY = (1f - deal.value) * 800f
            rotationZ = (1f - deal.value) * -15f
            alpha = deal.value
        },
    ) {
        // Le halo est dessiné en premier : il dépasse un peu derrière la carte.
        if (isFaceVisible && card.rarity != Rarity.COMMON) {
            RarityHalo(rarity = card.rarity, color = color, modifier = Modifier.matchParentSize())
        }

        Box(
            modifier = Modifier.graphicsLayer {
                rotationY = flip.value
                cameraDistance = 12f * density // sans ça, la perspective déforme trop la carte
            },
        ) {
            // La face est toujours là (c'est elle qui donne sa taille à la carte), mais invisible au début.
            // Elle est pré-tournée de 180° pour ne pas apparaître à l'envers une fois retournée.
            GameCardView(
                card = card,
                modifier = Modifier.graphicsLayer {
                    rotationY = 180f
                    alpha = if (isFaceVisible) 1f else 0f
                },
            )
            if (!isFaceVisible) {
                CardBack(Modifier.matchParentSize())
            }
        }

        if (sparkles.value > 0f && sparkles.value < 1f) {
            Sparkles(progress = sparkles.value, color = color, modifier = Modifier.matchParentSize())
        }
    }
}

/** Plus la carte est rare, plus elle met de temps à se retourner : ça fait monter le suspense. */
private fun flipDurationFor(rarity: Rarity): Int {
    if (rarity == Rarity.LEGENDARY) {
        return 1200
    }
    if (rarity == Rarity.EPIC) {
        return 900
    }
    if (rarity == Rarity.RARE) {
        return 700
    }
    return 500
}

/**
 * Une lueur de la couleur de la rareté, un peu plus grande que la carte.
 * Fixe pour une Rare ; elle « respire » (s'allume et s'éteint doucement) pour une Épique ou une Légendaire.
 */
@Composable
private fun RarityHalo(rarity: Rarity, color: Color, modifier: Modifier = Modifier) {
    var haloAlpha = 0.35f
    if (rarity == Rarity.EPIC || rarity == Rarity.LEGENDARY) {
        val pulse = rememberInfiniteTransition(label = "halo")
        val pulsingAlpha by pulse.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.6f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "intensité du halo",
        )
        haloAlpha = pulsingAlpha
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = 1.08f
                scaleY = 1.05f
            }
            .background(color.copy(alpha = haloAlpha), RoundedCornerShape(12.dp)),
    )
}

/** Des étincelles qui partent du centre de la carte dans toutes les directions, puis s'effacent. */
@Composable
private fun Sparkles(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val maxDistance = size.minDimension * 0.9f
        for (i in 0 until NB_SPARKLES) {
            val angle = Math.toRadians(i * 360.0 / NB_SPARKLES)

            // Une étincelle sur deux va moins loin : l'explosion paraît moins régulière.
            var distance = maxDistance * progress
            if (i % 2 == 1) {
                distance = distance * 0.6f
            }

            val x = center.x + (Math.cos(angle) * distance).toFloat()
            val y = center.y + (Math.sin(angle) * distance).toFloat()
            drawCircle(
                color = color,
                radius = 6.dp.toPx() * (1f - progress), // de plus en plus petites…
                center = Offset(x, y),
                alpha = 1f - progress, // …et de plus en plus transparentes
            )
        }
    }
}

/** Le dos d'une fiche : le nom de l'application, comme un tampon de bibliothèque. */
@Composable
private fun CardBack(modifier: Modifier = Modifier) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SealedPackPreview() {
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SealedPack(nbCards = CardRules.CARDS_PER_PACK, onOpened = {})
        }
    }
}
