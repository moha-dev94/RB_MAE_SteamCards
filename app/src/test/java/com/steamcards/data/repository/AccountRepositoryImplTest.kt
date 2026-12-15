package com.steamcards.data.repository

import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.local.dao.AccountDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.AccountEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.domain.rules.AccountRules
import com.steamcards.domain.rules.CardRules
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class AccountRepositoryImplTest {
    private val accountDao = mock<AccountDao>()
    private val playerDao = mock<PlayerDao>()
    private val transactionRunner = object : TransactionRunner {
        override suspend fun runInTransaction(block: suspend () -> Unit) = block()
    }
    private val currentAccount = CurrentAccount()
    private val repository = AccountRepositoryImpl(accountDao, playerDao, transactionRunner, currentAccount)

    @Test
    fun newName_createsTheAccountAndItsOwnPlayer() = runTest {
        whenever(accountDao.getAccount("rafael")).thenReturn(null)

        assertTrue(repository.connect("rafael", "secret"))

        verify(accountDao).insertAccount(AccountEntity("rafael", AccountRules.hashPassword("secret")))
        verify(playerDao).insertPlayerIfAbsent(
            PlayerEntity(
                username = "rafael",
                coins = CardRules.STARTING_COINS,
                freePackPeriod = 0,
                nbFreePacksTaken = 0,
                lastCatalogSync = 0,
            ),
        )
        assertEquals("rafael", currentAccount.username)
    }

    @Test
    fun existingName_needsTheRightPassword() = runTest {
        whenever(accountDao.getAccount("rafael")).thenReturn(AccountEntity("rafael", AccountRules.hashPassword("secret")))

        assertFalse(repository.connect("rafael", "mauvais"))
        assertEquals("", currentAccount.username)

        assertTrue(repository.connect("rafael", "secret"))
        assertEquals("rafael", currentAccount.username)
        verify(accountDao, never()).insertAccount(any())
    }

    @Test
    fun nameWithOtherCase_opensTheSameAccount() = runTest {
        whenever(accountDao.getAccount("RAFAEL")).thenReturn(AccountEntity("Rafael", AccountRules.hashPassword("secret")))

        assertTrue(repository.connect("RAFAEL", "secret"))

        assertEquals("Rafael", currentAccount.username)
        verify(accountDao, never()).insertAccount(any())
    }
}
