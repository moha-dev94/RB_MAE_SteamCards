package com.steamcards.domain.model

/** Le score d'un duel en cours. Immuable : chaque réponse produit un nouveau DuelState (voir DuelEngine). */
data class DuelState(
    val playerScore: Int = 0,
    val computerScore: Int = 0,
    val nbAnsweredQuestions: Int = 0,
)

/** Issue d'un duel. Stockée dans Room sous forme de texte ("WIN", "LOSS", "DRAW"). */
enum class DuelOutcome { WIN, LOSS, DRAW }
