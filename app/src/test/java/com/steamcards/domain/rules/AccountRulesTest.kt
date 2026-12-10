package com.steamcards.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRulesTest {

    @Test
    fun username_anyNameUpTo20Characters() {
        assertTrue(AccountRules.isValidUsername("R"))
        assertTrue(AccountRules.isValidUsername("Raf aël @94"))
        assertTrue(AccountRules.isValidUsername("a".repeat(20)))

        assertFalse(AccountRules.isValidUsername(""))
        assertFalse(AccountRules.isValidUsername("a".repeat(21)))
    }

    @Test
    fun password_anythingButEmpty() {
        assertTrue(AccountRules.isValidPassword("1"))
        assertFalse(AccountRules.isValidPassword(""))
    }

    @Test
    fun hash_isStable_andNeverThePassword() {
        assertEquals(AccountRules.hashPassword("secret"), AccountRules.hashPassword("secret"))
        assertNotEquals(AccountRules.hashPassword("secret"), AccountRules.hashPassword("Secret"))
        assertNotEquals("secret", AccountRules.hashPassword("secret"))
        assertEquals(64, AccountRules.hashPassword("secret").length) // SHA-256 en hexadécimal
    }
}
