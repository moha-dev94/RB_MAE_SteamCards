package com.steamcards.domain.model

/** Une question du duel : « Quel jeu correspond à cette description ? » */
data class Question(
    /** La carte du joueur concernée : sa puissance est le nombre de points en jeu. */
    val card: GameCard,
    /** La description du jeu, avec son nom remplacé par « _____ ». */
    val maskedDescription: String,
    /** 4 noms de jeux dans le désordre, dont un seul est le bon. */
    val choices: List<String>,
) {
    val correctAnswer: String
        get() = card.name
}
