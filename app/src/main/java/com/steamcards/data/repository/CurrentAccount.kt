package com.steamcards.data.repository

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CurrentAccount @Inject constructor() {
    var username: String = ""
}
