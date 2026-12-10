package com.steamcards.data.repository

import com.steamcards.data.local.dao.AccountDao
import com.steamcards.data.local.entity.AccountEntity
import com.steamcards.domain.rules.AccountRules
import kotlinx.coroutines.test.runTest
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
    private val repository = AccountRepositoryImpl(accountDao)

    @Test
    fun newName_createsTheAccountWithTheHash() = runTest {
        whenever(accountDao.getAccount("rafael")).thenReturn(null)

        assertTrue(repository.connect("rafael", "secret"))

        verify(accountDao).insertAccount(AccountEntity("rafael", AccountRules.hashPassword("secret")))
    }

    @Test
    fun existingName_needsTheRightPassword() = runTest {
        whenever(accountDao.getAccount("rafael")).thenReturn(AccountEntity("rafael", AccountRules.hashPassword("secret")))

        assertTrue(repository.connect("rafael", "secret"))
        assertFalse(repository.connect("rafael", "mauvais"))
        verify(accountDao, never()).insertAccount(any()) // le nom est déjà pris : rien n'est créé
    }
}
