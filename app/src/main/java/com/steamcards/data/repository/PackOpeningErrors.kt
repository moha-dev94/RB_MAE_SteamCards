package com.steamcards.data.repository

import java.io.IOException

class CardsUnavailableException : IOException("Fiche du jeu indisponible sur le Store Steam")

class PaymentRefusedException : Exception("Paiement du paquet refusé")
