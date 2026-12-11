package com.steamcards.domain.rules

import java.security.MessageDigest

/** Les règles du compte : n'importe quel nom (20 caractères maximum) et n'importe quel mot de passe. */
object AccountRules {

    const val USERNAME_MAX_LENGTH = 20

    /** Un nom non vide, de 20 caractères maximum. */
    fun isValidUsername(username: String): Boolean {
        return username.isNotEmpty() && username.length <= USERNAME_MAX_LENGTH
    }

    /** N'importe quel mot de passe, tant qu'il n'est pas vide. */
    fun isValidPassword(password: String): Boolean {
        return password.isNotEmpty()
    }

    /**
     * Empreinte SHA-256 du mot de passe : on n'enregistre jamais le mot de passe lui-même.
     * À la connexion, on recalcule l'empreinte et on compare les deux.
     */
    fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        val result = StringBuilder()
        for (b in bytes) {
            result.append(String.format("%02x", b)) // chaque octet en 2 chiffres hexadécimaux
        }
        return result.toString()
    }
}
