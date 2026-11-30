package com.ludotheque.data.repository

import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.OwnedCard
import com.ludotheque.domain.model.PackPayment
import kotlinx.coroutines.flow.Flow

/** L'album du joueur et l'ouverture des paquets. */
interface CollectionRepository {

    /** Toutes les cartes possédées, de la plus populaire à la moins populaire. Fonctionne hors ligne. */
    fun observeAlbum(): Flow<List<OwnedCard>>

    /** Nombre de jeux différents dans l'album. */
    fun observeCardCount(): Flow<Int>

    /**
     * Ouvre un paquet de 5 cartes et l'ajoute à l'album.
     * Tout ou rien : si le Store ne répond pas pour une seule carte, rien n'est débité ni ajouté.
     * Échecs possibles : IOException / HttpException (réseau), PaymentRefusedException (paiement refusé).
     */
    suspend fun openPack(payment: PackPayment): Result<List<GameCard>>
}
