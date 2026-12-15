package com.steamcards.data.mapper

import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.local.entity.OwnedCardWithGame
import com.steamcards.data.remote.dto.SteamSpyGameDto
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules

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

fun gameCardFrom(entity: GameEntity): GameCard {
    return GameCard(
        appId = entity.appId,
        name = entity.name,
        developer = entity.developer,
        owners = entity.owners,
        popularityRank = entity.popularityRank,
        rarity = Rarity.valueOf(entity.rarity),
        power = entity.power,
        shortDescription = entity.shortDescription,
        headerImageUrl = entity.headerImageUrl,
    )
}

fun gameCardsFrom(entities: List<GameEntity>): List<GameCard> {
    val cards = ArrayList<GameCard>()
    for (entity in entities) {
        cards.add(gameCardFrom(entity))
    }
    return cards
}

fun ownedCardFrom(row: OwnedCardWithGame): OwnedCard {
    return OwnedCard(card = gameCardFrom(row.game), quantity = row.quantity)
}

fun ownedCardsFrom(rows: List<OwnedCardWithGame>): List<OwnedCard> {
    val cards = ArrayList<OwnedCard>()
    for (row in rows) {
        cards.add(ownedCardFrom(row))
    }
    return cards
}

fun decodeHtmlEntities(text: String): String {
    var decoded = text

    decoded = decoded.replace("&quot;", "\"")
    decoded = decoded.replace("&#39;", "'")
    decoded = decoded.replace("&apos;", "'")
    decoded = decoded.replace("&lt;", "<")
    decoded = decoded.replace("&gt;", ">")
    decoded = decoded.replace("&nbsp;", " ")

    decoded = decodeNumericEntities(decoded)

    decoded = decoded.replace("&amp;", "&")
    return decoded
}

private fun decodeNumericEntities(text: String): String {
    val result = StringBuilder()
    var i = 0
    while (i < text.length) {
        if (text.startsWith("&#", i)) {
            val end = text.indexOf(';', i)
            if (end != -1) {
                val code = readEntityCode(text.substring(i + 2, end))
                if (code != null) {
                    result.appendCodePoint(code)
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

private fun readEntityCode(digits: String): Int? {
    var isHexadecimal = false
    var number = digits
    if (number.startsWith("x") || number.startsWith("X")) {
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

    var code = number.toIntOrNull(10)
    if (isHexadecimal) {
        code = number.toIntOrNull(16)
    }
    if (code == null || !Character.isValidCodePoint(code) || code == 0) {
        return null
    }
    if (code in 0xD800..0xDFFF) {
        return null
    }
    return code
}
