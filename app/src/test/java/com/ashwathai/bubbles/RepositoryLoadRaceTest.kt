package com.ashwathai.bubbles

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.ashwathai.bubbles.data.local.EconomyRepositoryImpl
import com.ashwathai.bubbles.data.local.ScoreRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * B5: a write made right after start (before the first disk read finishes) used to start
 * from the default 0 and save over the player's real coins / games played.
 */
class RepositoryLoadRaceTest {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val file = File.createTempFile("load_race_test", ".preferences_pb")
    private val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun `addCoins straight after start adds to the saved coins`() = runBlocking {
        dataStore.edit { it[intPreferencesKey("eco_coins")] = 500 }
        repeat(20) { i ->
            val repo = EconomyRepositoryImpl(dataStore)
            repo.addCoins(1) // no waiting for the load
            assertEquals("round $i", 501 + i, repo.state.value.coins)
            assertEquals("round $i (disk)", 501 + i, dataStore.data.first()[intPreferencesKey("eco_coins")])
        }
    }

    @Test
    fun `incrementGamesPlayed straight after start counts from the saved value`() = runBlocking {
        dataStore.edit { it[intPreferencesKey("games_played")] = 40 }
        repeat(20) { i ->
            ScoreRepositoryImpl(dataStore).incrementGamesPlayed() // no waiting for the load
            assertEquals("round $i", 41 + i, dataStore.data.first()[intPreferencesKey("games_played")])
        }
    }
}
