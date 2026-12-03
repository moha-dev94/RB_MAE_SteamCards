package com.steamcards.data.mapper

import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.local.entity.OwnedCardWithGame
import com.steamcards.data.remote.dto.SteamSpyGameDto
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules

/**
 * Convertit un jeu SteamSpy en ligne de la table `games`.
 * C'est ici que la rareté et la puissance sont calculées, une fois pour toutes, à la synchronisation.
 * Description et image restent null : elles viendront du Store quand la carte sera obtenue.
 */
fun SteamSpyGameDto.toEntity(popularityRank: Int): GameEntity = GameEntity(
    appId = appid,
    name = name,
    developer = developer,
    owners = owners,
    popularityRank = popularityRank,
    rarity = CardRules.rarityForRank(popularityRank).name,
    power = CardRules.powerFromReviews(nbPositiveReviews = positive, nbNegativeReviews = negative),
    shortDescription = null,
    headerImageUrl = null,
)

/** Entités HTML nommées qu'on rencontre dans les descriptions du Store. */
private val namedHtmlEntities = mapOf(
    "&quot;" to "\"",
    "&#39;" to "'",
    "&apos;" to "'",
    "&lt;" to "<",
    "&gt;" to ">",
    "&nbsp;" to " ",
)

/** Entités numériques, ex. "&#233;" (é) ou "&#xE9;" (é en hexadécimal). */
private val numericHtmlEntity = Regex("&#(x?)([0-9a-fA-F]+);")

/**
 * Le Store renvoie parfois du texte avec des entités HTML ("Tom &amp; Jerry").
 * On les remplace par les vrais caractères avant d'enregistrer la description.
 * Fonction Kotlin pure (pas Html.fromHtml d'Android) pour pouvoir la tester sur le PC.
 */
fun decodeHtmlEntities(text: String): String {
    var decoded = text
    namedHtmlEntities.forEach { (entity, character) -> decoded = decoded.replace(entity, character) }
    decoded = numericHtmlEntity.replace(decoded) { match ->
        val isHexadecimal = match.groupValues[1] == "x"
        val code = match.groupValues[2].toInt(radix = if (isHexadecimal) 16 else 10)
        code.toChar().toString()
    }
    // &amp; en dernier : sinon "&amp;lt;" deviendrait "<" au lieu de "&lt;".
    return decoded.replace("&amp;", "&")
}

/** Convertit une ligne de la table `games` en modèle métier pour l'interface et les règles. */
fun GameEntity.toDomain(): GameCard = GameCard(
    appId = appId,
    name = name,
    developer = developer,
    owners = owners,
    popularityRank = popularityRank,
    rarity = Rarity.valueOf(rarity), // le texte a été écrit par toEntity() : c'est toujours un nom valide
    power = power,
    shortDescription = shortDescription,
    headerImageUrl = headerImageUrl,
)

/** Convertit une ligne de la jointure album (owned_cards + games) en carte de l'album. */
fun OwnedCardWithGame.toDomain(): OwnedCard = OwnedCard(card = game.toDomain(), quantity = quantity)
