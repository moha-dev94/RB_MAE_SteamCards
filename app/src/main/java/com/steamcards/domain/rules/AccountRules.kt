package com.steamcards.domain.rules

import java.security.MessageDigest

object AccountRules {

    const val USERNAME_MAX_LENGTH = 20
    const val PASSWORD_MIN_LENGTH = 3

    fun isValidUsername(username: String): Boolean {
        if (username.isEmpty() || hasInvisibleCharacter(username)) {
            return false
        }
        return lengthOf(username) <= USERNAME_MAX_LENGTH
    }

    fun isValidPassword(password: String): Boolean {
        if (lengthOf(password) < PASSWORD_MIN_LENGTH) {
            return false
        }
        for (c in password) {
            if (c.isWhitespace()) {
                return false
            }
        }
        return !hasInvisibleCharacter(password)
    }

    fun lengthOf(text: String): Int {
        return text.codePointCount(0, text.length)
    }

    private fun hasInvisibleCharacter(text: String): Boolean {
        for (c in text) {
            if (Character.isISOControl(c) || Character.getType(c) == Character.FORMAT.toInt()) {
                return true
            }
        }
        return false
    }

    fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        val result = StringBuilder()
        for (b in bytes) {
            result.append(String.format("%02x", b))
        }
        return result.toString()
    }
}
