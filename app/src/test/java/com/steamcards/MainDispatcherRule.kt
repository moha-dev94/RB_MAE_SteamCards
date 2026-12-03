package com.steamcards

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Les ViewModels lancent leurs coroutines sur Dispatchers.Main, qui n'existe pas sur la JVM du PC.
 * Cette règle le remplace par un dispatcher de test le temps de chaque test.
 * Avec StandardTestDispatcher, rien ne s'exécute tant que le test n'appelle pas advanceUntilIdle().
 */
@OptIn(ExperimentalCoroutinesApi::class) // les outils de test des coroutines sont marqués « expérimentaux »
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
