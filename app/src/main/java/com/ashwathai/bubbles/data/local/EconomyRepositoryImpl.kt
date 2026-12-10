package com.ashwathai.bubbles.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ashwathai.bubbles.domain.model.BubbleSkins
import com.ashwathai.bubbles.domain.model.BubbleThemes
import com.ashwathai.bubbles.domain.model.EconomyConfig
import com.ashwathai.bubbles.domain.model.EconomyState
import com.ashwathai.bubbles.domain.model.SoapShelf
import com.ashwathai.bubbles.domain.model.Soaps
import com.ashwathai.bubbles.domain.repository.EconomyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class EconomyRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val today: () -> String = {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }
) : EconomyRepository {

    private val COINS_KEY = intPreferencesKey("eco_coins")
    private val SLOWMO_KEY = intPreferencesKey("eco_slowmo")
    private val FREEZE_KEY = intPreferencesKey("eco_freeze")
    private val MULTIPOP_KEY = intPreferencesKey("eco_multipop")
    private val PRISM_KEY = intPreferencesKey("eco_prism")
    private val SKIN_KEY = stringPreferencesKey("eco_skin")
    private val THEME_KEY = stringPreferencesKey("eco_theme")
    private val POPS_KEY = longPreferencesKey("eco_lifetime_pops")
    private val MAX_COMBO_KEY = intPreferencesKey("eco_max_combo")
    private val GAMES_KEY = intPreferencesKey("eco_games_played")
    private val PRESTIGE_KEY = intPreferencesKey("eco_prestige")
    private val SEEN_TYPES_KEY = stringSetPreferencesKey("eco_seen_bubble_types")
    private val ACHIEVEMENTS_KEY = stringSetPreferencesKey("eco_unlocked_achievements")
    private val POPS_TODAY_KEY = intPreferencesKey("eco_pops_today")
    private val POPS_DATE_KEY = stringPreferencesKey("eco_pops_date")
    private val JAR_KEY = intPreferencesKey("soap_jar_drops")
    private val SOAPS_KEY = stringSetPreferencesKey("soap_unlocked")
    private val SELECTED_SOAP_KEY = stringPreferencesKey("soap_selected")
    private val DAYS_PLAYED_KEY = intPreferencesKey("soap_days_played")
    private val LAST_PLAY_KEY = stringPreferencesKey("soap_last_play_date")
    private val SOAP_MIGRATED_KEY = booleanPreferencesKey("soap_migrated")

    /** Serialises every read-modify-write so overlapping coin/stat updates can't lose each other. */
    private val writeLock = Mutex()

    /**
     * Completes when the first read from disk has finished (B5). Every write waits for it, so a
     * write in the first moments after start can't save over the real values with defaults (0 coins).
     */
    private val loaded = kotlinx.coroutines.CompletableDeferred<Unit>()

    private suspend fun <T> locked(block: suspend () -> T): T {
        loaded.await()
        return writeLock.withLock { block() }
    }

    private val _state = MutableStateFlow(EconomyState())
    override val state: kotlinx.coroutines.flow.StateFlow<EconomyState> = _state.asStateFlow()

    init {
        load()
    }

    private fun load() {
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = try {
                dataStore.data.firstOrNull()
            } catch (e: Exception) {
                null
            }
            if (prefs == null) {
                loaded.complete(Unit) // nothing on disk (or unreadable): start from defaults
                return@launch
            }
            _state.value = EconomyState(
                coins = prefs[COINS_KEY] ?: 0,
                slowMoLevel = (prefs[SLOWMO_KEY] ?: 1).coerceIn(1, EconomyConfig.UPGRADE_MAX),
                freezeLevel = (prefs[FREEZE_KEY] ?: 1).coerceIn(1, EconomyConfig.UPGRADE_MAX),
                multiPopLevel = (prefs[MULTIPOP_KEY] ?: 1).coerceIn(1, EconomyConfig.UPGRADE_MAX),
                prismLevel = (prefs[PRISM_KEY] ?: 1).coerceIn(1, EconomyConfig.UPGRADE_MAX),
                skin = prefs[SKIN_KEY] ?: BubbleSkins.CLASSIC.name,
                theme = prefs[THEME_KEY] ?: BubbleThemes.OCEAN.name,
                lifetimePops = prefs[POPS_KEY] ?: 0L,
                maxCombo = prefs[MAX_COMBO_KEY] ?: 0,
                gamesPlayed = prefs[GAMES_KEY] ?: 0,
                prestigeLevel = prefs[PRESTIGE_KEY] ?: 0,
                seenBubbleTypes = prefs[SEEN_TYPES_KEY] ?: emptySet(),
                unlockedAchievements = prefs[ACHIEVEMENTS_KEY] ?: emptySet(),
                popsToday = prefs[POPS_TODAY_KEY] ?: 0,
                popsDate = prefs[POPS_DATE_KEY] ?: "",
                jarDrops = prefs[JAR_KEY] ?: 0,
                unlockedSoaps = (prefs[SOAPS_KEY] ?: emptySet()) + Soaps.CLEAR_NIGHT.id,
                selectedSoap = prefs[SELECTED_SOAP_KEY] ?: Soaps.CLEAR_NIGHT.id,
                daysPlayed = prefs[DAYS_PLAYED_KEY] ?: 0,
                lastPlayDate = prefs[LAST_PLAY_KEY] ?: "",
                soapMigrated = prefs[SOAP_MIGRATED_KEY] ?: false
            )
            loaded.complete(Unit)
            migrateToSoapShelf()
        }
    }

    override suspend fun addCoins(amount: Int) = locked {
        if (amount <= 0) return@locked
        val newCoins = _state.value.coins + amount
        dataStore.edit { it[COINS_KEY] = newCoins }
        _state.value = _state.value.copy(coins = newCoins)
    }

    override suspend fun spendCoins(amount: Int): Boolean = locked {
        if (amount <= 0) return@locked true
        val current = _state.value
        if (current.coins < amount) return@locked false
        val newCoins = current.coins - amount
        dataStore.edit { it[COINS_KEY] = newCoins }
        _state.value = current.copy(coins = newCoins)
        true
    }

    override suspend fun setUpgradeLevel(key: String, level: Int) = locked {
        val clamped = level.coerceIn(1, EconomyConfig.UPGRADE_MAX)
        val current = _state.value
        val updated = when (key) {
            "slowMo" -> current.copy(slowMoLevel = clamped)
            "freeze" -> current.copy(freezeLevel = clamped)
            "multiPop" -> current.copy(multiPopLevel = clamped)
            "prism" -> current.copy(prismLevel = clamped)
            else -> current
        }
        if (updated != current) {
            when (key) {
                "slowMo" -> dataStore.edit { it[SLOWMO_KEY] = clamped }
                "freeze" -> dataStore.edit { it[FREEZE_KEY] = clamped }
                "multiPop" -> dataStore.edit { it[MULTIPOP_KEY] = clamped }
                "prism" -> dataStore.edit { it[PRISM_KEY] = clamped }
            }
            _state.value = updated
        }
    }

    override suspend fun setSkin(name: String) = locked {
        dataStore.edit { it[SKIN_KEY] = name }
        _state.value = _state.value.copy(skin = name)
    }

    override suspend fun setTheme(name: String) = locked {
        dataStore.edit { it[THEME_KEY] = name }
        _state.value = _state.value.copy(theme = name)
    }

    override suspend fun recordPops(count: Int): List<String> = locked {
        if (count <= 0) return@locked emptyList()
        val current = _state.value
        val date = today()
        val newPops = current.lifetimePops + count
        val newToday = current.popsOn(date) + count
        val fill = SoapShelf.addDrops(current.jarDrops, current.unlockedSoaps, count)
        val (days, lastDay) = SoapShelf.recordPlayDay(current.daysPlayed, current.lastPlayDate, date)
        dataStore.edit {
            it[POPS_KEY] = newPops
            it[POPS_TODAY_KEY] = newToday
            it[POPS_DATE_KEY] = date
            it[JAR_KEY] = fill.jarDrops
            it[SOAPS_KEY] = fill.unlocked
            it[DAYS_PLAYED_KEY] = days
            it[LAST_PLAY_KEY] = lastDay
        }
        _state.value = current.copy(
            lifetimePops = newPops, popsToday = newToday, popsDate = date,
            jarDrops = fill.jarDrops, unlockedSoaps = fill.unlocked,
            daysPlayed = days, lastPlayDate = lastDay
        )
        fill.newlyUnlocked
    }

    override suspend fun addJarDrops(drops: Int): List<String> = locked {
        if (drops <= 0) return@locked emptyList()
        val current = _state.value
        val fill = SoapShelf.addDrops(current.jarDrops, current.unlockedSoaps, drops)
        dataStore.edit {
            it[JAR_KEY] = fill.jarDrops
            it[SOAPS_KEY] = fill.unlocked
        }
        _state.value = current.copy(jarDrops = fill.jarDrops, unlockedSoaps = fill.unlocked)
        fill.newlyUnlocked
    }

    override suspend fun selectSoap(id: String) = locked {
        dataStore.edit { it[SELECTED_SOAP_KEY] = id }
        _state.value = _state.value.copy(selectedSoap = id)
    }

    /** One-time: players from before the relaunch get a jar head start from their coins. */
    private suspend fun migrateToSoapShelf() = locked {
        val current = _state.value
        if (current.soapMigrated) return@locked
        val fill = SoapShelf.addDrops(current.jarDrops, current.unlockedSoaps, SoapShelf.migrationDrops(current.coins))
        dataStore.edit {
            it[JAR_KEY] = fill.jarDrops
            it[SOAPS_KEY] = fill.unlocked
            it[SOAP_MIGRATED_KEY] = true
        }
        _state.value = current.copy(jarDrops = fill.jarDrops, unlockedSoaps = fill.unlocked, soapMigrated = true)
    }

    override suspend fun recordMaxCombo(combo: Int) = locked {
        if (combo <= _state.value.maxCombo) return@locked
        dataStore.edit { it[MAX_COMBO_KEY] = combo }
        _state.value = _state.value.copy(maxCombo = combo)
    }

    override suspend fun recordGamePlayed() = locked {
        val newGames = _state.value.gamesPlayed + 1
        dataStore.edit { it[GAMES_KEY] = newGames }
        _state.value = _state.value.copy(gamesPlayed = newGames)
    }

    override suspend fun markBubbleTypeSeen(type: String) = locked {
        if (type in _state.value.seenBubbleTypes) return@locked
        val updated = _state.value.seenBubbleTypes + type
        dataStore.edit { it[SEEN_TYPES_KEY] = updated }
        _state.value = _state.value.copy(seenBubbleTypes = updated)
    }

    override suspend fun unlockAchievements(ids: Set<String>, rewardPerUnlock: Int): Set<String> =
        locked {
            val current = _state.value
            val newlyUnlocked = ids - current.unlockedAchievements
            if (newlyUnlocked.isEmpty()) return@locked emptySet()
            val updated = current.unlockedAchievements + newlyUnlocked
            val coins = current.coins + newlyUnlocked.size * rewardPerUnlock.coerceAtLeast(0)
            dataStore.edit {
                it[ACHIEVEMENTS_KEY] = updated
                it[COINS_KEY] = coins
            }
            _state.value = current.copy(unlockedAchievements = updated, coins = coins)
            newlyUnlocked
        }
}