package com.steamcards.data.repository

import java.io.IOException

/**
 * Un jeu tiré n'a pas de fiche exploitable sur le Store (success = false, ou description manquante).
 * Hérite d'IOException : pour le joueur, c'est la même chose qu'un problème réseau → « Réessayer ».
 */
class CardsUnavailableException : IOException("Fiche du jeu indisponible sur le Store Steam")

/** Le paiement a été refusé : pas assez de pièces, ou plus de paquet gratuit dans la tranche de 10 minutes en cours. */
class PaymentRefusedException : Exception("Paiement du paquet refusé")
