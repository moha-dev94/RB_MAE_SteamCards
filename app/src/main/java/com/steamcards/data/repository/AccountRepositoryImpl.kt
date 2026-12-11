package com.steamcards.data.repository

import com.steamcards.data.local.dao.AccountDao
import com.steamcards.data.local.entity.AccountEntity
import com.steamcards.domain.rules.AccountRules
import javax.inject.Inject

class AccountRepositoryImpl @Inject constructor(
    private val accountDao: AccountDao,
) : AccountRepository {

    override suspend fun connect(username: String, password: String): Boolean {
        val passwordHash = AccountRules.hashPassword(password)
        val account = accountDao.getAccount(username)

        if (account == null) {
            // Nom libre : on crée le compte.
            accountDao.insertAccount(AccountEntity(username = username, passwordHash = passwordHash))
            return true
        }
        // Nom déjà pris : il faut le bon mot de passe.
        return account.passwordHash == passwordHash
    }
}
