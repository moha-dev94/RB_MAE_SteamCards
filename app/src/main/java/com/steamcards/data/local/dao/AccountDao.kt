package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.steamcards.data.local.entity.AccountEntity

/** Accès à la table `account`. */
@Dao
interface AccountDao {

    /** Le compte qui porte ce nom, ou null s'il n'existe pas encore. */
    @Query("SELECT * FROM account WHERE username = :username")
    suspend fun getAccount(username: String): AccountEntity?

    @Insert
    suspend fun insertAccount(account: AccountEntity)
}
