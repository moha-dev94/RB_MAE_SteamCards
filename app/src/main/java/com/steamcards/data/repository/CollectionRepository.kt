package com.steamcards.data.repository

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.PackPayment
import kotlinx.coroutines.flow.Flow

/** L'album du joueur et l'ouverture des paquets. */
interface CollectionRepository {

    /** Toutes les cartes possédées, de la plus populaire à la moins populaire. Fonctionne hors ligne. */
    fun observeAlbum(): Flow<List<OwnedCard>>

    /** Nombre de jeux différents dans l'album. */
    fun observeNbCards(): Flow<Int>

    /**
     * Ouvre un paquet (5 cartes, ou 10 pour le Grand paquet) et l'ajoute à l'album.
     * Tout ou rien : si le Store ne répond pas pour une seule carte, rien n'est débité ni ajouté.
     * Échecs possibles : IOException / HttpException (réseau), PaymentRefusedException (paiement refusé).
     */
    suspend fun openPack(payment: PackPayment): Result<List<GameCard>>

    /** Nombre d'exemplaires possédés d'un jeu (0 si le joueur ne l'a pas). Fonctionne hors ligne. */
    fun observeQuantity(appId: Int): Flow<Int>

    /**
     * Vend un exemplaire en double : retire 1 exemplaire et crédite CardRules.sellPrice(rareté) pièces, ensemble.
     * Renvoie false (et ne fait rien) si le joueur n'a pas au moins 2 exemplaires.
     */
    suspend fun sellDuplicate(card: GameCard): Boolean
}
