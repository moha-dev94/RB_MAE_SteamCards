package com.steamcards.data.repository

interface AccountRepository {
    suspend fun connect(username: String, password: String): Boolean
}
