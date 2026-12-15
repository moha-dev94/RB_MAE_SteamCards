package com.steamcards.domain.model

data class DuelState(
    val playerScore: Int = 0,
    val computerScore: Int = 0,
    val nbAnsweredQuestions: Int = 0,
)

enum class DuelOutcome { WIN, LOSS, DRAW }
