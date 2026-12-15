package com.steamcards.data.repository

import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.local.dao.AccountDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.AccountEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.domain.rules.AccountRules
import com.steamcards.domain.rules.CardRules
import javax.inject.Inject

class AccountRepositoryImpl @Inject constructor(
    private val accountDao: AccountDao,
    private val playerDao: PlayerDao,
    private val transactionRunner: TransactionRunner,
    private val currentAccount: CurrentAccount,
) : AccountRepository {

    override suspend fun connect(username: String, password: String): Boolean {
        val passwordHash = AccountRules.hashPassword(password)
        val account = accountDao.getAccount(username)

        var accountName = username
        if (account == null) {
            transactionRunner.runInTransaction {
                accountDao.insertAccount(AccountEntity(username = username, passwordHash = passwordHash))
                playerDao.insertPlayerIfAbsent(newPlayer(username))
            }
        } else if (account.passwordHash == passwordHash) {
            accountName = account.username
            playerDao.insertPlayerIfAbsent(newPlayer(accountName))
        } else {
            return false
        }

        currentAccount.username = accountName
        return true
    }

    private fun newPlayer(username: String): PlayerEntity {
        return PlayerEntity(
            username = username,
            coins = CardRules.STARTING_COINS,
            freePackPeriod = 0,
            nbFreePacksTaken = 0,
            lastCatalogSync = 0,
        )
    }
}
