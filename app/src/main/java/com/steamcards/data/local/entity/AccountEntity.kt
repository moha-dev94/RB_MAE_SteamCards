package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un compte, dans la table `account`. Le nom est la clé : deux comptes ne peuvent pas avoir le même nom.
 * Le mot de passe n'est jamais stocké, seulement son empreinte (voir AccountRules.hashPassword).
 */
@Entity(tableName = "account")
data class AccountEntity(
    @PrimaryKey val username: String,
    val passwordHash: String,
)
