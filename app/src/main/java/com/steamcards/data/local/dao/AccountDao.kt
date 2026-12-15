package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.steamcards.data.local.entity.AccountEntity

@Dao
interface AccountDao {
    @Query("SELECT * FROM account WHERE username = :username COLLATE NOCASE")
    suspend fun getAccount(username: String): AccountEntity?

    @Insert
    suspend fun insertAccount(account: AccountEntity)
}
