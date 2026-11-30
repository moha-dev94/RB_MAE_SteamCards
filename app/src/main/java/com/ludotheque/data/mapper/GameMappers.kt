package com.ludotheque.data.mapper

import com.ludotheque.data.local.entity.GameEntity
import com.ludotheque.data.remote.dto.SteamSpyGameDto
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Rarity
import com.ludotheque.domain.rules.CardRules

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
    power = CardRules.powerFromReviews(positiveReviews = positive, negativeReviews = negative),
    shortDescription = null,
    headerImageUrl = null,
)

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
