package com.steamcards.domain.model

data class Question(
    val card: GameCard,
    val maskedDescription: String,
    val choices: List<String>,
) {
    val correctAnswer: String
        get() = card.name
}
