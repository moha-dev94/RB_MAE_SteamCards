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
fun gameEntityFrom(dto: SteamSpyGameDto, popularityRank: Int): GameEntity {
    return GameEntity(
        appId = dto.appid,
        name = dto.name,
        developer = dto.developer,
        owners = dto.owners,
        popularityRank = popularityRank,
        rarity = CardRules.rarityForRank(popularityRank).name,
        power = CardRules.powerFromReviews(dto.positive, dto.negative),
        shortDescription = null,
        headerImageUrl = null,
    )
}

/** Convertit une ligne de la table `games` en modèle métier pour l'interface et les règles. */
fun gameCardFrom(entity: GameEntity): GameCard {
    return GameCard(
        appId = entity.appId,
        name = entity.name,
        developer = entity.developer,
        owners = entity.owners,
        popularityRank = entity.popularityRank,
        rarity = Rarity.valueOf(entity.rarity), // le texte a été écrit par gameEntityFrom() : c'est toujours un nom valide
        power = entity.power,
        shortDescription = entity.shortDescription,
        headerImageUrl = entity.headerImageUrl,
    )
}

/** Convertit toute une liste de lignes de la table `games`. */
fun gameCardsFrom(entities: List<GameEntity>): List<GameCard> {
    val cards = ArrayList<GameCard>()
    for (entity in entities) {
        cards.add(gameCardFrom(entity))
    }
    return cards
}

/** Convertit une ligne de la jointure album (owned_cards + games) en carte de l'album. */
fun ownedCardFrom(row: OwnedCardWithGame): OwnedCard {
    return OwnedCard(card = gameCardFrom(row.game), quantity = row.quantity)
}

/** Convertit toutes les lignes de l'album. */
fun ownedCardsFrom(rows: List<OwnedCardWithGame>): List<OwnedCard> {
    val cards = ArrayList<OwnedCard>()
    for (row in rows) {
        cards.add(ownedCardFrom(row))
    }
    return cards
}

/**
 * Le Store renvoie parfois du texte avec des entités HTML ("Tom &amp; Jerry").
 * On les remplace par les vrais caractères avant d'enregistrer la description.
 * Fonction Kotlin pure (pas Html.fromHtml d'Android) pour pouvoir la tester sur le PC.
 */
fun decodeHtmlEntities(text: String): String {
    var decoded = text

    // Les entités nommées qu'on rencontre dans les descriptions du Store.
    decoded = decoded.replace("&quot;", "\"")
    decoded = decoded.replace("&#39;", "'")
    decoded = decoded.replace("&apos;", "'")
    decoded = decoded.replace("&lt;", "<")
    decoded = decoded.replace("&gt;", ">")
    decoded = decoded.replace("&nbsp;", " ")

    // Les entités numériques, ex. "&#233;" (é) ou "&#xE9;" (é en hexadécimal).
    decoded = decodeNumericEntities(decoded)

    // &amp; en dernier : sinon "&amp;lt;" deviendrait "<" au lieu de "&lt;".
    decoded = decoded.replace("&amp;", "&")
    return decoded
}

/** Remplace chaque "&#233;" ou "&#xE9;" par le caractère correspondant. */
private fun decodeNumericEntities(text: String): String {
    val result = StringBuilder()
    var i = 0
    while (i < text.length) {
        if (text.startsWith("&#", i)) {
            val end = text.indexOf(';', i)
            if (end != -1) {
                val code = readEntityCode(text.substring(i + 2, end))
                if (code != null) {
                    result.append(code.toChar())
                    i = end + 1
                    continue
                }
            }
        }
        result.append(text[i])
        i = i + 1
    }
    return result.toString()
}

/**
 * Lit le nombre d'une entité : "233" (décimal) ou "xE9" (hexadécimal).
 * Renvoie null si ce n'est pas un nombre valide : l'entité est alors laissée telle quelle.
 */
private fun readEntityCode(digits: String): Int? {
    var isHexadecimal = false
    var number = digits
    if (number.startsWith("x")) {
        isHexadecimal = true
        number = number.substring(1)
    }
    if (number.isEmpty()) {
        return null
    }

    for (c in number) {
        val isDecimalDigit = c in '0'..'9'
        val isHexLetter = (c in 'a'..'f') || (c in 'A'..'F')
        if (!isDecimalDigit && !(isHexadecimal && isHexLetter)) {
            return null
        }
    }

    if (isHexadecimal) {
        return number.toIntOrNull(16)
    }
    return number.toIntOrNull(10)
}
