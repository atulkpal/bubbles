package com.ashwathai.bubbles.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashwathai.bubbles.data.sound.MusicManager
import com.ashwathai.bubbles.data.sound.SoundManager
import com.ashwathai.bubbles.domain.model.WorldScale
import com.ashwathai.bubbles.domain.model.BlowMechanics
import com.ashwathai.bubbles.domain.model.BreathCycle
import com.ashwathai.bubbles.domain.model.SoapPopPitch
import com.ashwathai.bubbles.domain.model.Soap
import com.ashwathai.bubbles.domain.model.SoapShelf
import com.ashwathai.bubbles.domain.model.Soaps
import com.ashwathai.bubbles.domain.model.AchievementEngine
import com.ashwathai.bubbles.domain.model.AudioConfig
import com.ashwathai.bubbles.domain.model.MusicBeats
import com.ashwathai.bubbles.domain.model.MusicTrack
import com.ashwathai.bubbles.domain.model.Achievements
import com.ashwathai.bubbles.domain.model.Bubble
import com.ashwathai.bubbles.domain.model.BubbleSkins
import com.ashwathai.bubbles.domain.model.BubbleThemes
import com.ashwathai.bubbles.domain.model.BubbleType
import com.ashwathai.bubbles.domain.model.EconomyConfig
import com.ashwathai.bubbles.domain.model.EconomyState
import com.ashwathai.bubbles.domain.model.GameConfig
import com.ashwathai.bubbles.domain.model.GameState
import com.ashwathai.bubbles.domain.model.LevelConfig
import com.ashwathai.bubbles.domain.model.Particle
import com.ashwathai.bubbles.domain.model.PopMessage
import com.ashwathai.bubbles.domain.model.PowerUpType
import com.ashwathai.bubbles.domain.repository.EconomyRepository
import com.ashwathai.bubbles.domain.repository.ScoreRepository
import com.ashwathai.bubbles.domain.repository.SettingsRepository
import com.ashwathai.bubbles.domain.usecase.FloatMotion
import com.ashwathai.bubbles.domain.usecase.CanSpawnBubbleUseCase
import com.ashwathai.bubbles.domain.usecase.CheckLevelCompleteUseCase
import com.ashwathai.bubbles.domain.usecase.HandleTapUseCase
import com.ashwathai.bubbles.domain.usecase.SpawnBubblesUseCase
import com.ashwathai.bubbles.domain.usecase.UpdateBubblesUseCase
import com.ashwathai.bubbles.domain.usecase.UpdateMessagesUseCase
import com.ashwathai.bubbles.domain.usecase.UpdateParticlesUseCase
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class GameMode { ADVENTURE, ZEN }



class GameViewModel(
    private val scoreRepository: ScoreRepository,
    private val settingsRepository: SettingsRepository,
    private val economyRepository: EconomyRepository,
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
    private val spawnBubblesUseCase: SpawnBubblesUseCase,
    private val updateBubblesUseCase: UpdateBubblesUseCase,
    private val handleTapUseCase: HandleTapUseCase,
    private val updateMessagesUseCase: UpdateMessagesUseCase,
    private val updateParticlesUseCase: UpdateParticlesUseCase,
    private val checkLevelCompleteUseCase: CheckLevelCompleteUseCase,
    private val canSpawnBubbleUseCase: CanSpawnBubbleUseCase = CanSpawnBubbleUseCase()
) : ViewModel() {

    private val config = GameConfig()
    private var currentLevelConfig: LevelConfig = config.levels[0]
    private var mode = GameMode.ADVENTURE
    private var timeSinceLastSpawn = 0f

    /** Float mode (the calm default, formerly Zen): few, slow, large rising bubbles. */
    private val zenLevelConfig = LevelConfig(
        level = 0,
        maxBubbles = if (com.ashwathai.bubbles.CaptureMode.enabled) 12 else EconomyConfig.FLOAT_MAX_BUBBLES,
        spawnInterval = if (com.ashwathai.bubbles.CaptureMode.enabled) 0.95f else EconomyConfig.FLOAT_SPAWN_INTERVAL,
        baseSpeed = FloatMotion.RISE_SPEED,
        powerUpChance = 0f,
        timeLimit = 99999f
    )
    private var elapsedSec = 0f

    /** The soap in use (selected if owned or today's free soap; otherwise the starter). */
    val activeSoap: Soap
        get() = com.ashwathai.bubbles.CaptureMode.soapId?.let { Soaps.byId(it) }
            ?: SoapShelf.effectiveSoap(economy.selectedSoap, economy.unlockedSoaps, todayDate(), isSupporter)

    /** Supporter Pack owner (the former Remove Ads purchase): ad-free + Moonlit Pearl soap. */
    var isSupporter by mutableStateOf(false)
        private set

    fun updateSupporter(owned: Boolean) { isSupporter = owned }

    /** Opt-in rewarded video on the Soap Shelf: "+50 drops". */
    fun addJarBonus(drops: Int) {
        viewModelScope.launch { celebrateNewSoaps(economyRepository.addJarDrops(drops)) }
    }

    /**
     * Increments at a moment where an in-app review may be appropriate (the Activity applies
     * ReviewPolicy + the once-only flag). [reviewMomentIsSoap] = it came from a soap unlock.
     */
    var reviewMoment by mutableStateOf(0)
        private set
    var reviewMomentIsSoap = false
        private set

    /** A full jar: switch to the new soap straight away and celebrate quietly. */
    private suspend fun celebrateNewSoaps(ids: List<String>) {
        if (ids.isEmpty()) return
        reviewMomentIsSoap = true
        reviewMoment++
        val soap = Soaps.byId(ids.last())
        economyRepository.selectSoap(soap.id)
        newSoapUnlocked = soap
        soundManager.playBlowRelease()
        soundManager.vibrateLevelUp()
    }

    /** Soap Shelf overlay open: the game ignores touches underneath it. */
    var shelfOpen by mutableStateOf(false)
        private set

    /** Soap just unlocked by a full jar (chip moment). Null = none showing. */
    var newSoapUnlocked by mutableStateOf<Soap?>(null)
        private set

    // ── Breathe mode (relaunch step 5) ──
    /** The single guided-breath bubble. Null when not breathing. */
    var breatheBubble by mutableStateOf<Bubble?>(null)
        private set
    /** Current breath phase; null = not in a Breathe session. */
    var breathePhase by mutableStateOf<BreathCycle.Phase?>(null)
        private set
    var breatheSecondsLeft by mutableStateOf(0)
        private set
    /** Breaths completed in the session that just ended (summary chip). Null = none showing. */
    var breatheSummary by mutableStateOf<Int?>(null)
        private set
    private var breatheCycleT = 0f
    private var breathsDone = 0
    private var breathsTarget = 0
    val isBreathing: Boolean get() = breathePhase != null

    fun startBreathe(minutes: Int) {
        if (!isFloat || gameState !is GameState.Playing) return
        releaseBlownBubble()
        breathsTarget = BreathCycle.breathsIn(minutes)
        breathsDone = 0
        breatheSummary = null
        beginBreath()
        soundManager.playBlowRelease()
        musicManager.play(MusicTrack.CALM)
    }

    /** Ends the session; [completed] shows the kind summary. Float's own music comes back unless [restoreMusic] is false. */
    fun stopBreathe(completed: Boolean = false, restoreMusic: Boolean = true) {
        if (!isBreathing) return
        breathePhase = null
        breatheBubble = null
        if (completed || breathsDone > 0) breatheSummary = breathsDone
        if (restoreMusic) musicManager.play(floatMusic)
    }

    fun dismissBreatheSummary() { breatheSummary = null }

    private fun beginBreath() {
        breatheCycleT = 0f
        breathePhase = BreathCycle.Phase.INHALE
        breatheBubble = Bubble(
            id = System.nanoTime(),
            x = width / 2f,
            y = height * BreathCycle.heightFraction(0f),
            radius = BlowMechanics.startRadius(config),
            color = activeSoap.palette.random(),
            vx = 0f,
            vy = 0f,
            level = 0
        )
    }

    private fun updateBreathe(dt: Float) {
        val b = breatheBubble ?: return
        breatheCycleT += dt
        val s = BreathCycle.stateAt(breatheCycleT)
        if (s.phase != breathePhase) {
            breathePhase = s.phase
            if (s.phase != BreathCycle.Phase.DONE) soundManager.vibratePop() // soft cue at each phase
        }
        if (s.phase == BreathCycle.Phase.DONE) {
            popBreathBubble() // it waited long enough: pops itself softly
            return
        }
        val r = BlowMechanics.startRadius(config) +
            (BlowMechanics.maxRadius(config) * 1.15f - BlowMechanics.startRadius(config)) * BreathCycle.inflation(breatheCycleT)
        breatheBubble = b.copy(
            x = width / 2f + sin(elapsedSec * 0.6f) * WorldScale.dpToWorld(6f),
            y = height * BreathCycle.heightFraction(breatheCycleT),
            radius = r
        )
        val remaining = (breathsTarget - breathsDone - 1) * BreathCycle.CYCLE_SEC + (BreathCycle.CYCLE_SEC - breatheCycleT)
        breatheSecondsLeft = remaining.toInt().coerceAtLeast(0)
    }

    /** Pops the breath bubble through the normal pop pipeline (sound, drops, jar). */
    private fun popBreathBubble() {
        val b = breatheBubble ?: return
        breatheBubble = null
        bubbles.add(b)
        handleTap(b.x, b.y, gameClockMs)
        breathsDone++
        if (breathsDone >= breathsTarget) stopBreathe(completed = true) else beginBreath()
    }

    fun openShelf() { releaseBlownBubble(); shelfOpen = true }
    fun closeShelf() { shelfOpen = false }
    fun dismissSoapChip() { newSoapUnlocked = null }

    fun selectSoap(id: String) {
        viewModelScope.launch { economyRepository.selectSoap(id) }
        soundManager.playBlowRelease()
    }

    /** True while the calm Float mode is running (no timer, no score text, no ads). */
    val isFloat: Boolean get() = mode == GameMode.ZEN

    var gameState by mutableStateOf<GameState>(GameState.Ready)
        private set

    var levelTimeRemaining by mutableStateOf(0f)
        private set
    var levelTimeLimit by mutableStateOf(60f)
        private set



    val bubbles = mutableStateListOf<Bubble>()
    val messages = mutableStateListOf<PopMessage>()
    val particles = mutableStateListOf<Particle>()
    val activePowerUps = mutableStateListOf<PowerUpType>()

    var combo by mutableStateOf(0)
        private set
    var shakeTrauma by mutableStateOf(0f)
        private set
    var hitStopRemaining by mutableStateOf(0f)
        private set

    /** Types whose first-appearance label has already been shown this session. */
    private val labelShownThisSession = mutableSetOf<BubbleType>()

    var economy by mutableStateOf(EconomyState())
        private set
    var soundEnabled by mutableStateOf(true)
        private set
    /** Float's music, picked in Settings (capture mode can force one with `--es music <NAME>`). */
    var floatMusic by mutableStateOf(MusicTrack.floatFromName(com.ashwathai.bubbles.CaptureMode.music))
        private set

    private var previewingMusic = false

    /**
     * Saves the pick and plays it at once so the player hears it: in Float it simply becomes the music;
     * from the menu (Settings) it is a preview that [onSettingsClosed] undoes. Never during Breathe or a Challenge level.
     */
    fun selectFloatMusic(track: MusicTrack) {
        if (track !in MusicTrack.floatChoices) return
        floatMusic = track
        lastSpawnBeat = -1L
        viewModelScope.launch { settingsRepository.setFloatMusic(track.name) }
        val s = gameState
        val inFloat = isFloat && (s is GameState.Playing || s is GameState.Paused)
        when {
            isBreathing -> Unit
            inFloat -> musicManager.play(track)
            s is GameState.Ready -> { previewingMusic = true; musicManager.play(track) }
        }
    }

    /** Settings closed: if a pick was previewed on the menu, the menu's own music comes back. */
    fun onSettingsClosed() {
        if (!previewingMusic) return
        previewingMusic = false
        if (gameState is GameState.Ready) musicManager.play(MusicTrack.ADVENTURE)
    }
    /** 0..1, peaks on each beat of the Float music; the renderer swells bubbles with it. */
    var beatPulse by mutableStateOf(0f)
        private set
    private var lastSpawnBeat = -1L

    var musicEnabled by mutableStateOf(true)
        private set
    var sfxVolume by mutableStateOf(AudioConfig.DEFAULT_SFX_VOLUME)
        private set
    var musicVolume by mutableStateOf(AudioConfig.DEFAULT_MUSIC_VOLUME)
        private set
    var hapticsEnabled by mutableStateOf(true)
        private set
    var reducedMotion by mutableStateOf(false)
        private set

    /** True on the LevelComplete screen when a NEW level was just unlocked (gold chip). */
    var levelUnlockedThisRun by mutableStateOf(false)
        private set

    /** Most recently unlocked achievement id (gold chip moment). Null = none showing. */
    var newlyUnlockedAchievement by mutableStateOf<String?>(null)
        private set

    /** Fraction of the level timer remaining when the last level was cleared (drives star rating). */
    var lastLevelTimeFraction by mutableStateOf(1f)
        private set

    /** Highest adventure level cleared (persisted). Drives Continue + level select. */
    var highestLevel by mutableStateOf(1)
        private set

    /**
     * Game time in ms (B15): advances only while the game really runs, so power-ups and
     * combos don't run out during pause, a tutorial card or hit-stop. Never reset.
     */
    private val gameClock = com.ashwathai.bubbles.domain.model.GameClock()
    private val gameClockMs: Long get() = gameClock.nowMs
    private var slowMoEndTime: Long = 0
    private var freezeEndTime: Long = 0
    private var multiPopEndTime: Long = 0
    private var multiPopActive = false
    private var comboExpiresAt = 0L
    private var bubblesPoppedThisLevel = 0
    private var bubblesSpawnedThisLevel = 0
    private var gameLoopJob: kotlinx.coroutines.Job? = null

    // ── Ad Reward State ──
    private var lastGameOverState: GameState.GameOver? = null
    var previewSkinName: String? = null
        private set
    private var originalSkinBeforePreview: String = ""
    var guaranteeNextPowerUp = false
        private set

    private var width: Float = 0f
    private var height: Float = 0f

    private val achievementsInFlight = mutableSetOf<String>()
    private var lastTapX = 0f
    private var lastTapY = 0f
    private var lastPopRadius = 0f
    private var popNoteStep = 0
    private var lastPopAtMs = 0L

    /**
     * True once the one-time rewarded bonus on the current Level Complete / Game Over
     * screen has been claimed, so its button hides (prevents unlimited coin farming).
     */
    var bonusClaimed by mutableStateOf(false)
        private set

    init {
        observeHighScore()
        observeHighestLevel()
        observeEconomy()
        observeSettings()
    }

    private fun observeHighestLevel() {
        viewModelScope.launch {
            scoreRepository.highestLevel.collect { highestLevel = it }
        }
    }

    private fun observeHighScore() {
        viewModelScope.launch {
            scoreRepository.highScore.collect { highScore ->
                when (val state = gameState) {
                    is GameState.Ready -> {}
                    is GameState.Playing -> gameState = state.copy(highScore = highScore)
                    is GameState.Paused -> gameState = state.copy(highScore = highScore)
                    is GameState.LevelComplete -> gameState = state.copy(highScore = highScore)
                    is GameState.GameOver -> {}
                }
            }
        }
    }

    private fun observeEconomy() {
        viewModelScope.launch {
            economyRepository.state.collect { state ->
                economy = state
                evaluateAchievements()
            }
        }
    }

    /**
     * Achievement watch: every economy mutation re-runs the pure engine; any
     * not-yet-unlocked satisfied achievement is persisted, rewarded, and surfaced
     * as a chip. Self-terminating — unlocking changes economy state, and the
     * re-evaluation then returns empty.
     */
    private fun evaluateAchievements() {
        // Ids already being written are skipped so two quick economy updates can't
        // celebrate (or pay for) the same achievement twice.
        val candidates = AchievementEngine.evaluate(economy, highestLevel) - achievementsInFlight
        if (candidates.isEmpty()) return
        achievementsInFlight += candidates
        viewModelScope.launch {
            val newly = economyRepository.unlockAchievements(candidates, Achievements.REWARD_COINS)
            achievementsInFlight -= candidates
            if (newly.isNotEmpty()) {
                soundManager.playLevelUp()
                soundManager.vibrateLevelUp()
                newlyUnlockedAchievement = newly.last()
            }
        }
    }

    /** Dismiss the achievement unlock chip (auto-called by the UI after a delay). */
    fun dismissAchievementChip() {
        newlyUnlockedAchievement = null
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.soundEnabled.collect {
                soundEnabled = it
                soundManager.setSoundEnabled(it)
            }
        }
        viewModelScope.launch {
            settingsRepository.hapticsEnabled.collect {
                hapticsEnabled = it
                soundManager.setHapticsEnabled(it)
            }
        }
        viewModelScope.launch {
            settingsRepository.reducedMotion.collect {
                reducedMotion = it
            }
        }
        viewModelScope.launch {
            settingsRepository.musicEnabled.collect {
                musicEnabled = it
                musicManager.setMusicEnabled(it)
            }
        }
        viewModelScope.launch {
            settingsRepository.sfxVolume.collect {
                sfxVolume = it
                soundManager.setSfxVolume(it)
            }
        }
        if (com.ashwathai.bubbles.CaptureMode.music == null) viewModelScope.launch {
            settingsRepository.floatMusic.collect { saved ->
                val pick = MusicTrack.floatFromName(saved)
                if (pick != floatMusic) {
                    floatMusic = pick
                    val s = gameState
                    if (isFloat && !isBreathing && s is GameState.Playing) musicManager.play(pick)
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.musicVolume.collect {
                musicVolume = it
                musicManager.setVolume(it)
            }
        }
    }

    /** Screen pixels per world unit; the UI scales its drawing by this. */
    var pxPerWorld by mutableStateOf(1f)
        private set

    /** Surface size arrives in screen px; the simulation works in world units. */
    fun onSurfaceSizeChanged(wPx: Float, hPx: Float, density: Float) {
        pxPerWorld = WorldScale.pxPerWorld(density)
        width = wPx / pxPerWorld
        height = hPx / pxPerWorld
        seedFloatIfEmpty()
    }

    /** The bubble being blown right now (Float only), drawn at the fingertip. Null = none. */
    var blowing by mutableStateOf<Bubble?>(null)
        private set
    private var blowHeldSec = 0f
    private var blowFingerX = 0f
    private var blowFingerY = 0f

    /** True until the player has blown their first bubble: drives the one-time hint. */
    val showBlowHint: Boolean
        get() = isFloat && !com.ashwathai.bubbles.CaptureMode.enabled &&
            BlowMechanics.HINT_SEEN_MARKER !in economy.seenBubbleTypes &&
            (economy.popsOn(todayDate()) >= 5 || elapsedSec > 20f)

    /**
     * Finger down, in screen px. Pops the touched bubble the instant the finger lands
     * (same frame, not on lift). In Float, touching empty space starts blowing a bubble.
     */
    fun onPointerDown(offset: androidx.compose.ui.geometry.Offset) {
        // Touches on menus/overlays never reach the game.
        if (gameState !is GameState.Playing || shelfOpen) return
        val x = offset.x / pxPerWorld
        val y = offset.y / pxPerWorld
        if (isBreathing) {
            val b = breatheBubble
            val onBreath = b != null &&
                kotlin.math.hypot(x - b.x, y - b.y) < b.radius + WorldScale.TOUCH_SLOP
            if (onBreath) {
                if (BreathCycle.canPop(breatheCycleT)) popBreathBubble()
                return // not yet: the breath isn't finished
            }
            handleTap(x, y, gameClockMs) // leftover bubbles still pop; no blowing
            return
        }
        val popped = handleTap(x, y, gameClockMs)
        if (popped == 0 && isFloat && blowing == null) startBlowAt(x, y)
    }

    /** Begin blowing a bubble at a fingertip (world units). */
    private fun startBlowAt(x: Float, y: Float) {
        blowHeldSec = 0f
        blowFingerX = x
        blowFingerY = y
        val r = BlowMechanics.startRadius(config)
        blowing = Bubble(
            id = System.nanoTime(),
            x = x,
            y = BlowMechanics.centerYAboveFinger(y, r),
            radius = r,
            color = activeSoap.palette.random(),
            vx = 0f,
            vy = 0f,
            level = 0
        )
        soundManager.playBlowStart()
    }

    fun onPointerMove(offset: androidx.compose.ui.geometry.Offset) {
        if (blowing == null) return
        blowFingerX = offset.x / pxPerWorld
        blowFingerY = offset.y / pxPerWorld
    }

    fun onPointerUp() {
        releaseBlownBubble()
    }

    private fun updateBlowing(dt: Float) {
        val b = blowing ?: return
        blowHeldSec += dt
        val r = BlowMechanics.radiusAt(config, blowHeldSec)
        val k = min(1f, 14f * dt)
        val targetY = BlowMechanics.centerYAboveFinger(blowFingerY, r)
        blowing = b.copy(x = b.x + (blowFingerX - b.x) * k, y = b.y + (targetY - b.y) * k, radius = r)
        soundManager.setBlowProgress(blowHeldSec / BlowMechanics.FULL_SEC)
        if (BlowMechanics.shouldAutoRelease(blowHeldSec)) releaseBlownBubble()
    }

    /** Let the blown bubble go: it joins the others and drifts up. A quick tap blows nothing. */
    private fun releaseBlownBubble() {
        val b = blowing ?: return
        blowing = null
        soundManager.stopBlow()
        if (blowHeldSec < BlowMechanics.MIN_HOLD_SEC || gameState !is GameState.Playing) return
        bubbles.add(
            b.copy(
                radius = BlowMechanics.releasedRadius(config, b.radius),
                level = BlowMechanics.levelFor(config, b.radius),
                vy = -FloatMotion.RISE_SPEED * 0.4f
            )
        )
        soundManager.playBlowRelease()
        soundManager.vibratePop()
        if (BlowMechanics.HINT_SEEN_MARKER !in economy.seenBubbleTypes) {
            viewModelScope.launch { economyRepository.markBubbleTypeSeen(BlowMechanics.HINT_SEEN_MARKER) }
        }
    }

    private fun todayDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Start an Adventure session. [level] defaults to 1; passing any previously
     * cleared level (from the level-select UI) replays it from a clean slate.
     */
    fun startGame(level: Int = 1) {
        mode = GameMode.ADVENTURE
        val requestedLevel = level.coerceIn(1, config.levels.size)
        beginSession(
            levelConfig = config.levels[requestedLevel - 1],
            level = requestedLevel,
            highScore = scoreRepository.highScore.value
        )
    }

    // ---------------------------------------------------------------- Director mode (debug capture only)
    // docs/DIRECTOR_MODE.md: a written scene the real game performs, for the store promo and trailers.
    private var director: Director? = null
    private val directorIds = HashMap<String, Long>()
    private var directorBlowUntil = -1f

    /** Called at the capture SYNC flash. Challenge scenes start their level; Float scenes start clean. */
    fun startDirector(script: Director.Script) {
        if (!com.ashwathai.bubbles.BuildConfig.DEBUG) return
        script.challengeLevel?.let { startGame(it) } ?: run { if (!isFloat || gameState !is GameState.Playing) startZen() }
        if (!script.gameSpawns) bubbles.clear()
        directorIds.clear()
        directorBlowUntil = -1f
        director = Director(script)
        com.ashwathai.bubbles.CaptureMode.log("DIR_START", "at=0 level=${script.challengeLevel ?: "float"} events=${script.events.size}")
    }

    private fun runDirector(d: Director, dt: Float) {
        if (directorBlowUntil >= 0f && d.clock >= directorBlowUntil) {
            directorBlowUntil = -1f
            releaseBlownBubble()
        }
        for (e in d.due(dt)) when (e) {
            is Director.Event.Spawn -> {
                val palette = activeSoap.palette
                val radius = e.r * config.minRadius
                val b = Bubble(
                    id = System.nanoTime(),
                    x = e.x * width, y = e.y * height, radius = radius,
                    color = com.ashwathai.bubbles.domain.usecase.specialColorFor(e.type)
                        ?: palette[(e.colorIndex ?: Random.nextInt(palette.size)).mod(palette.size)],
                    vx = e.vx * width, vy = e.vy * height,
                    // size class from size, as the game does (level 0 = smallest, never splits)
                    level = if (e.type == BubbleType.BOSS) 3 else ((radius - config.minRadius) / config.radiusStep).roundToInt().coerceIn(0, 3),
                    bubbleType = e.type,
                    health = e.hp ?: when (e.type) { BubbleType.BOSS -> 5; BubbleType.FROZEN -> 2; else -> 1 }
                )
                directorIds[e.id] = b.id
                bubbles.add(b)
                com.ashwathai.bubbles.CaptureMode.log("DIR_SPAWN", "at=${d.clock} id=${e.id} type=${e.type}")
            }
            is Director.Event.Tap -> {
                val b = directorIds[e.id]?.let { id -> bubbles.firstOrNull { it.id == id } }
                if (b == null) com.ashwathai.bubbles.CaptureMode.log("DIR_MISS", "at=${d.clock} id=${e.id}")
                else {
                    // Tap a visible part of THIS bubble (others drawn on top of it would take a centre tap).
                    val top = { px: Float, py: Float -> bubbles.lastOrNull { kotlin.math.hypot(px - it.x, py - it.y) < it.radius + WorldScale.TOUCH_SLOP } }
                    val spots = listOf(0f to 0f) + (0 until 12).flatMap { k ->
                        val a = k * (Math.PI / 6).toFloat()
                        listOf(0.5f, 0.85f).map { f -> kotlin.math.cos(a) * b.radius * f to kotlin.math.sin(a) * b.radius * f }
                    }
                    val spot = spots.firstOrNull { (dx, dy) -> top(b.x + dx, b.y + dy)?.id == b.id }
                    if (spot == null) { bubbles.remove(b); bubbles.add(b) } // fully covered: bring it to the top
                    val (dx, dy) = spot ?: (0f to 0f)
                    com.ashwathai.bubbles.CaptureMode.log("DIR_TAP", "at=${d.clock} id=${e.id} x=${b.x / width} y=${b.y / height}")
                    handleTap(b.x + dx, b.y + dy, gameClockMs)
                }
            }
            is Director.Event.TapAt -> {
                com.ashwathai.bubbles.CaptureMode.log("DIR_TAP", "at=${d.clock} x=${e.x} y=${e.y}")
                handleTap(e.x * width, e.y * height, gameClockMs)
            }
            is Director.Event.Blow -> {
                com.ashwathai.bubbles.CaptureMode.log("DIR_BLOW", "at=${d.clock} x=${e.x} y=${e.y} hold=${e.holdSec}")
                if (blowing == null) startBlowAt(e.x * width, e.y * height) // never pops what is under the finger
                directorBlowUntil = d.clock + e.holdSec
            }
        }
    }

    fun startZen() {
        mode = GameMode.ZEN
        beginSession(
            levelConfig = zenLevelConfig,
            level = 0,
            highScore = scoreRepository.zenBest.value,
            isZen = true
        )
        seedFloatIfEmpty()
    }

    /** Never open Float on an empty screen: a few bubbles are already drifting up. */
    private fun seedFloatIfEmpty() {
        if (!isFloat || gameState !is GameState.Playing || bubbles.isNotEmpty()) return
        if (width <= 0f || height <= 0f) return
        val palette = activeSoap.palette
        repeat(3) { i ->
            val b = FloatMotion.spawn(config, width, height, palette, Random.Default)
            bubbles.add(b.copy(y = height * (0.45f + 0.2f * i)))
        }
    }

    private fun beginSession(
        levelConfig: LevelConfig,
        level: Int,
        highScore: Int,
        isZen: Boolean = false
    ) {
        currentLevelConfig = levelConfig
        bubblesPoppedThisLevel = 0
        bubblesSpawnedThisLevel = 0
        combo = 0
        comboExpiresAt = 0
        activePowerUps.clear()
        slowMoEndTime = 0
        freezeEndTime = 0
        multiPopActive = false
        multiPopEndTime = 0
        bubbles.clear()
        messages.clear()
        particles.clear()
        shakeTrauma = 0f
        hitStopRemaining = 0f
        timeSinceLastSpawn = 0f

        levelTimeLimit = levelConfig.timeLimit
        levelTimeRemaining = levelConfig.timeLimit
        bonusClaimed = false

        gameState = GameState.Playing(
            score = 0,
            highScore = highScore,
            currentLevel = level,
            bubblesPoppedThisLevel = 0,
            isZen = isZen
        )
        musicManager.play(AudioConfig.trackFor(isZen, breathing = false, floatPick = floatMusic))
        soundManager.playClick()
        startGameLoop()
    }

    fun pauseGame(silent: Boolean = false) {
        releaseBlownBubble()
        when (val state = gameState) {
            is GameState.Playing -> {
                gameState = GameState.Paused(state.score, state.highScore, state.currentLevel, state.isZen)
                gameLoopJob?.cancel()
                if (!silent) soundManager.playClick()
                musicManager.pause()
            }
            else -> {}
        }
    }

    fun resumeGame(silent: Boolean = false) {
        when (val state = gameState) {
            is GameState.Paused -> {
                gameState = GameState.Playing(state.score, state.highScore, state.currentLevel, bubblesPoppedThisLevel, state.isZen)
                if (!silent) soundManager.playClick()
                musicManager.resume()
                startGameLoop()
            }
            else -> {}
        }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var last = System.nanoTime()
            while (isActive) {
                if (gameState !is GameState.Playing) break
                val now = System.nanoTime()
                val dt = min((now - last) / 1_000_000_000f, 0.05f)
                last = now
                updateGame(dt)
                kotlinx.coroutines.delay(16)
            }
        }
    }

    private fun updateGame(dt: Float) {

        shakeTrauma = max(0f, shakeTrauma - 2.2f * dt)

        if (hitStopRemaining > 0f) {
            hitStopRemaining -= dt
            return
        }

        gameClock.advance(dt)
        director?.let { runDirector(it, dt) }
        val isFrozen = freezeEndTime > gameClockMs
        val slowMoFactor = if (slowMoEndTime > gameClockMs) 0.25f else 1f

        if (mode != GameMode.ZEN && director == null) {
            levelTimeRemaining -= dt
            if (levelTimeRemaining <= 0f) {
                levelTimeRemaining = 0f
                gameOver(isTimeUp = true)
                return
            }
        }

        if (combo > 0 && gameClockMs > comboExpiresAt) {
            combo = 0
        }

        val specialChance = 0.12f * economy.prismBoost
        val forcePowerUp = guaranteeNextPowerUp
        if (guaranteeNextPowerUp) guaranteeNextPowerUp = false

        timeSinceLastSpawn += dt
        val isEndlessMode = mode != GameMode.ADVENTURE
        // Float with a beat: bubbles arrive on the beat and every bubble swells a little on it.
        val playing = musicManager.track
        val beats = if (isFloat && musicEnabled && playing != null)
            MusicBeats.beatsAt(musicManager.positionMs(), playing.bpm) else null
        beatPulse = MusicBeats.pulse(beats)
        val spawnDue = if (beats != null) {
            val beat = kotlin.math.floor(beats).toLong()
            val every = MusicBeats.beatsPerSpawn(playing!!.bpm)
            val due = beat != lastSpawnBeat && beat % every == 0L
            if (due) { lastSpawnBeat = beat; com.ashwathai.bubbles.CaptureMode.log("BEAT", "n=$beat pos=${musicManager.positionMs()}") }
            due
        } else timeSinceLastSpawn >= currentLevelConfig.spawnInterval
        if (
            !isBreathing &&
            (director?.script?.gameSpawns ?: true) &&
            spawnDue &&
            canSpawnBubbleUseCase(
                bubblesOnBoard = bubbles.size,
                maxBubbles = currentLevelConfig.maxBubbles,
                bubblesSpawnedSoFar = bubblesSpawnedThisLevel,
                isEndlessMode = isEndlessMode
            )
        ) {
            timeSinceLastSpawn = 0f
            val newBubbles = spawnBubblesUseCase(
                config, currentLevelConfig, width, height, bubbles.toList(),
                palette = activeSoap.palette,
                specialChance = specialChance,
                prismBoost = economy.prismBoost,
                forcePowerUp = forcePowerUp,
                maxBubbles = currentLevelConfig.maxBubbles,
                floatMode = isFloat
            )
            bubbles.addAll(newBubbles)
            bubblesSpawnedThisLevel += newBubbles.size
            maybeShowFirstAppearanceLabel(newBubbles)
        }

        elapsedSec += dt
        updateBlowing(dt)
        updateBreathe(dt)
        val updatedBubbles = updateBubblesUseCase(
            bubbles.toList(), dt, width, height, currentLevelConfig, isFrozen, slowMoFactor,
            floatMode = isFloat, timeSec = elapsedSec
        )
        bubbles.clear()
        bubbles.addAll(updatedBubbles)

        val updatedMessages = updateMessagesUseCase(messages.toList(), dt)
        messages.clear()
        messages.addAll(updatedMessages)

        val updatedParticles = updateParticlesUseCase(particles.toList(), dt)
        particles.clear()
        particles.addAll(updatedParticles)

        checkPowerUpExpiration()

        if (
            mode == GameMode.ADVENTURE && director == null &&
            checkLevelCompleteUseCase(
                bubbles.toList(),
                totalBubblesToSpawn = currentLevelConfig.maxBubbles,
                bubblesSpawnedSoFar = bubblesSpawnedThisLevel
            )
        ) {
            completeLevel()
        }
    }

    /** Pops whatever is under the touch; returns how many bubbles popped. */
    private fun handleTap(tapX: Float, tapY: Float, tapTimeMs: Long): Int {
        lastTapX = tapX
        lastTapY = tapY
        lastPopRadius = bubbles.lastOrNull {
            kotlin.math.hypot(tapX - it.x, tapY - it.y) < it.radius + WorldScale.TOUCH_SLOP
        }?.radius ?: config.minRadius
        val result = handleTapUseCase(
            bubbles.toList(), tapX, tapY, config, currentLevelConfig,
            palette = activeSoap.palette,
            multiPopRadius = if (multiPopActive) economy.multiPopRadius else 0f
        )

        bubbles.clear()
        bubbles.addAll(result.newBubbles)
        // Float is quiet: no "Splosh!"-style words, just the pop itself.
        if (!isFloat) messages.addAll(result.newMessages)
        particles.addAll(result.newParticles)

        if (result.bubblesPopped > 0) {
            applyCombo(result, tapTimeMs)
        }

        if (result.powerUpCollected != null) {
            soundManager.playPowerUp()
            activatePowerUp(result.powerUpCollected!!)
        }

        bubblesPoppedThisLevel += result.bubblesPopped
        return result.bubblesPopped
    }

    /**
     * First time a special type ever spawns for this player, attach a small
     * "NEW — TYPE" label message near the bubble (non-blocking).
     */
    private fun maybeShowFirstAppearanceLabel(newBubbles: List<Bubble>) {
        if (mode == GameMode.ZEN) return
        for (bubble in newBubbles) {
            val type = bubble.bubbleType
            if (type == BubbleType.NORMAL || type == BubbleType.BOSS) continue
            if (type.name in economy.seenBubbleTypes || type in labelShownThisSession) continue
            labelShownThisSession.add(type)
            messages.add(
                PopMessage(
                    id = System.nanoTime() + 21,
                    text = "NEW — ${type.name.replace('_', ' ')}",
                    word = com.ashwathai.bubbles.domain.model.PopWord.NEW_TYPE,
                    n = type.ordinal,
                    x = bubble.x.coerceIn(60f, (width - 60f).coerceAtLeast(60f)),
                    y = (bubble.y - bubble.radius - 20f).coerceAtLeast(80f),
                    rotation = 0f,
                    scale = 0.9f,
                    color = LuxuryColors.Gold300,
                    fontSize = 18
                )
            )
        }
    }

    private fun applyCombo(result: com.ashwathai.bubbles.domain.usecase.TapResult, tapTimeMs: Long) {
        combo = if (tapTimeMs < comboExpiresAt) combo + 1 else 1
        comboExpiresAt = tapTimeMs + EconomyConfig.COMBO_WINDOW_MS

        val comboMultiplier = 1f + (combo - 1) * 0.25f
        val scoreGain = (result.scoreGain * comboMultiplier).toInt()

        if (scoreGain > 0) {
            updateScore(scoreGain)
        }

        if (mode != GameMode.ZEN) {
            levelTimeRemaining = min(levelTimeLimit, levelTimeRemaining + 0.5f)
        }

        val coinsGain = result.bubblesPopped * EconomyConfig.COINS_PER_POP * economy.coinMultiplier +
            (min(combo, EconomyConfig.COMBO_BONUS_CAP) - 1) * EconomyConfig.CHAIN_BONUS
        if (coinsGain > 0) {
            viewModelScope.launch {
                economyRepository.addCoins(coinsGain)
            }
        }

        if (result.isBigPop) {
            soundManager.playBigPop()
            soundManager.vibrateBigPop()
            shakeTrauma = min(1f, shakeTrauma + 0.6f)
            hitStopRemaining = 0.08f
        } else {
            popNoteStep = SoapPopPitch.nextStep(popNoteStep, lastPopAtMs, tapTimeMs)
            lastPopAtMs = tapTimeMs
            soundManager.playSoapPop(
                SoapPopPitch.rate(lastPopRadius, config.minRadius, BlowMechanics.maxRadius(config), popNoteStep) *
                    activeSoap.pitch
            )
            soundManager.vibratePop()
            shakeTrauma = min(1f, shakeTrauma + 0.12f)
        }

        if (combo >= 3) {
            // Float stays quiet: the rising pentatonic notes are the only "combo" feedback.
            if (!isFloat) {
                soundManager.playCombo()
                soundManager.vibrateCombo()
            }
            if (!isFloat) messages.add(
                PopMessage(
                    id = System.nanoTime() + 7,
                    text = "COMBO x$combo!",
                    word = com.ashwathai.bubbles.domain.model.PopWord.COMBO,
                    n = combo,
                    x = lastTapX,
                    y = (lastTapY - WorldScale.dpToWorld(40f)).coerceAtLeast(0f),
                    rotation = 0f,
                    scale = 1.2f,
                    color = LuxuryColors.Gold400,
                    fontSize = 34
                )
            )
            if (combo % 5 == 0 && !isFloat) soundManager.playCoin()
        }

        viewModelScope.launch {
            celebrateNewSoaps(economyRepository.recordPops(result.bubblesPopped))
            if (combo > 1) economyRepository.recordMaxCombo(combo)
        }
    }

    private fun updateScore(gain: Int) {
        when (val state = gameState) {
            is GameState.Playing -> gameState = state.copy(score = state.score + gain)
            else -> {}
        }
    }

    private fun activatePowerUp(type: PowerUpType) {
        val now = gameClockMs
        when (type) {
            PowerUpType.SLOW_MO -> {
                slowMoEndTime = now + economy.slowMoDurationMs
                if (type !in activePowerUps) activePowerUps.add(type)
            }
            PowerUpType.FREEZE -> {
                freezeEndTime = now + economy.freezeDurationMs
                if (type !in activePowerUps) activePowerUps.add(type)
            }
            PowerUpType.MULTI_POP -> {
                multiPopActive = true
                multiPopEndTime = now + 6000
                if (type !in activePowerUps) activePowerUps.add(type)
            }
            PowerUpType.PRISM -> {
                if (type !in activePowerUps) activePowerUps.add(type)
            }
        }
    }

    private fun checkPowerUpExpiration() {
        val now = gameClockMs
        val expired = activePowerUps.filter {
            (it == PowerUpType.SLOW_MO && slowMoEndTime <= now) ||
            (it == PowerUpType.FREEZE && freezeEndTime <= now) ||
            (it == PowerUpType.MULTI_POP && multiPopEndTime <= now)
        }.toList()
        expired.forEach { activePowerUps.remove(it) }
        if (PowerUpType.MULTI_POP !in activePowerUps) {
            multiPopActive = false
        }
    }

    private fun completeLevel() {
        soundManager.playLevelUp()
        soundManager.vibrateLevelUp()

        val currentLevel = (gameState as? GameState.Playing)?.currentLevel ?: 1
        val score = (gameState as? GameState.Playing)?.score ?: 0
        val highScore = (gameState as? GameState.Playing)?.highScore ?: 0

        // ── Unlock tracking ──
        levelUnlockedThisRun = false
        lastLevelTimeFraction = if (levelTimeLimit > 0f) {
            (levelTimeRemaining / levelTimeLimit).coerceIn(0f, 1f)
        } else 1f

        // ── Milestone reward coins ──
        val milestoneCoins = EconomyConfig.milestoneRewardForLevel(currentLevel)
        viewModelScope.launch {
            economyRepository.addCoins(milestoneCoins)
        }

        // ── Level-clear celebration particles ──
        particles.clear()
        val burstParticles = (1..24).map { i ->
            val angle = (i.toFloat() / 24f) * 2 * 3.14159f
            val speed = 180f + Random.nextFloat() * 220f
            Particle(
                id = System.nanoTime() + i.toLong(),
                x = width / 2f,
                y = height / 2f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 4f + Random.nextFloat() * 4f,
                color = LuxuryColors.Gold400,
                alpha = 1f,
                life = 1f,
                isRing = false
            )
        }
        particles.addAll(burstParticles)

        val nextLevel = currentLevel + 1
        if (nextLevel <= config.levels.size) {
            currentLevelConfig = config.levels[nextLevel - 1]
            bubblesPoppedThisLevel = 0

            if (nextLevel > scoreRepository.highestLevel.value) {
                levelUnlockedThisRun = true
                viewModelScope.launch { scoreRepository.setHighestLevel(nextLevel) }
            }

            bonusClaimed = false
            gameState = GameState.LevelComplete(score, highScore, currentLevel, nextLevel)
            gameLoopJob?.cancel()
        } else {
            gameOver(won = true)
        }
    }

    fun startNextLevel() {
        val completedLevel = (gameState as? GameState.LevelComplete)?.completedLevel ?: 0
        val shouldShowAd = EconomyConfig.shouldShowAdBetweenLevels(completedLevel)

        if (shouldShowAd) {
            // Handled by the caller (MainActivity) — this flag is read in onNext
            // When ad is shown and rewarded, startNextLevelConfirmed() is called.
            gameState = GameState.LevelComplete(
                score = (gameState as? GameState.LevelComplete)?.score ?: 0,
                highScore = (gameState as? GameState.LevelComplete)?.highScore ?: 0,
                completedLevel = completedLevel,
                nextLevel = (gameState as? GameState.LevelComplete)?.nextLevel ?: 1,
                waitingForAd = true
            )
            return
        }

        startNextLevelConfirmed()
    }

    /** Called after the interstitial ad is watched (or no ad is needed). */
    fun startNextLevelConfirmed() {
        // Idempotent: a late ad callback after the level already started must not restart at 1.
        if (gameState !is GameState.LevelComplete) return
        val completedLevel = (gameState as? GameState.LevelComplete)?.completedLevel ?: 0
        val nextLevel = (gameState as? GameState.LevelComplete)?.nextLevel ?: 1
        val score = (gameState as? GameState.LevelComplete)?.score ?: 0
        val highScore = (gameState as? GameState.LevelComplete)?.highScore ?: 0

        currentLevelConfig = config.levels[nextLevel - 1]
        bubblesPoppedThisLevel = 0
        bubblesSpawnedThisLevel = 0
        combo = 0
        comboExpiresAt = 0
        activePowerUps.clear()
        slowMoEndTime = 0
        freezeEndTime = 0
        multiPopActive = false
        multiPopEndTime = 0
        bubbles.clear()
        messages.clear()
        timeSinceLastSpawn = 0f
        levelUnlockedThisRun = false

        levelTimeLimit = currentLevelConfig.timeLimit
        levelTimeRemaining = currentLevelConfig.timeLimit

        gameState = GameState.Playing(score, highScore, nextLevel, bubblesPoppedThisLevel)
        startGameLoop()
    }

    fun endZenSession() {
        gameOver(zen = true)
    }

    private fun gameOver(isTimeUp: Boolean = false, won: Boolean = false, zen: Boolean = false) {
        val score = (gameState as? GameState.Playing)?.score ?: 0
        val isNewHighScore: Boolean
        val highScore: Int

        when {
            zen -> {
                isNewHighScore = score > scoreRepository.zenBest.value
                highScore = max(score, scoreRepository.zenBest.value)
                if (isNewHighScore) {
                    viewModelScope.launch { scoreRepository.setZenBest(score) }
                }
            }
            else -> {
                isNewHighScore = score > scoreRepository.highScore.value
                highScore = max(score, scoreRepository.highScore.value)
                if (isNewHighScore) {
                    viewModelScope.launch { scoreRepository.setHighScore(score) }
                }
            }
        }

        viewModelScope.launch {
            scoreRepository.incrementGamesPlayed()
            economyRepository.recordGamePlayed()
        }

        if (zen) {
            soundManager.playGameOver()
        } else if (!isTimeUp && won) {
            soundManager.playLevelUp()
            soundManager.vibrateLevelUp()
        } else {
            soundManager.playGameOver()
        }

        val gameOverState = GameState.GameOver(
            score, highScore, isNewHighScore, isTimeUp, won, zen,
            currentLevel = (gameState as? GameState.Playing)?.currentLevel ?: 1
        )
        lastGameOverState = gameOverState
        bonusClaimed = false
        gameState = gameOverState
        gameLoopJob?.cancel()
    }

    /** Replays the current mode; Adventure replays the level the player was on. */
    fun restartGame() {
        revertPreviewSkin()
        guaranteeNextPowerUp = false
        val level = when (val state = gameState) {
            is GameState.Paused -> state.currentLevel
            is GameState.GameOver -> state.currentLevel
            is GameState.Playing -> state.currentLevel
            else -> 1
        }
        when (mode) {
            GameMode.ZEN -> startZen()
            else -> startGame(level.coerceAtLeast(1))
        }
    }

    /** Called when the app goes to the background: never let the timer run unseen. */
    fun onAppBackgrounded() {
        if (gameState is GameState.Playing) pauseGame(silent = true)
        musicManager.pause()
    }

    fun goHome() {
        releaseBlownBubble()
        stopBreathe(restoreMusic = false)
        reviewMomentIsSoap = false
        reviewMoment++
        revertPreviewSkin()
        guaranteeNextPowerUp = false
        lastGameOverState = null
        gameLoopJob?.cancel()
        gameState = GameState.Ready
        soundManager.playClick()
        musicManager.play(MusicTrack.ADVENTURE)
    }

    fun upgradePowerUp(key: String) {
        val currentLevel = when (key) {
            "slowMo" -> economy.slowMoLevel
            "freeze" -> economy.freezeLevel
            "multiPop" -> economy.multiPopLevel
            else -> economy.prismLevel
        }
        if (currentLevel >= EconomyConfig.UPGRADE_MAX) return
        viewModelScope.launch {
            val ok = economyRepository.spendCoins(EconomyConfig.UPGRADE_COST)
            if (ok) {
                economyRepository.setUpgradeLevel(key, currentLevel + 1)
                soundManager.playCoin()
            }
        }
    }

    fun selectSkin(name: String) {
        viewModelScope.launch {
            economyRepository.setSkin(name)
        }
    }

    fun selectTheme(name: String) {
        viewModelScope.launch {
            economyRepository.setTheme(name)
        }
    }

    /** Number of Challenge levels (relaunch: 20). */
    val challengeLevels: Int get() = config.levels.size

    fun toggleSound() {
        viewModelScope.launch { settingsRepository.setSoundEnabled(!soundEnabled) }
    }

    fun toggleMusic() {
        viewModelScope.launch { settingsRepository.setMusicEnabled(!musicEnabled) }
    }

    fun updateSfxVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setSfxVolume(volume) }
    }

    fun updateMusicVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setMusicVolume(volume) }
    }

    fun toggleHaptics() {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(!hapticsEnabled) }
    }

    fun toggleReducedMotion() {
        viewModelScope.launch { settingsRepository.setReducedMotion(!reducedMotion) }
    }

    /**
     * Called by the Activity on resume (including return from ad activities).
     * Restarts ambient music unless the game itself is paused.
     */
    fun onActivityResumed() {
        when (gameState) {
            // Float is calm: no pause menu on return, it simply carries on drifting.
            is GameState.Paused -> if (isFloat) resumeGame(silent = true)
            is GameState.Ready -> musicManager.play(MusicTrack.ADVENTURE)
            else -> musicManager.resume()
        }
    }

    // ── Ad Reward Methods ──

    /** Add bonus coins from a rewarded ad (coin_bonus). */
    fun addBonusCoins(amount: Int) {
        if (bonusClaimed) return
        bonusClaimed = true
        viewModelScope.launch {
            economyRepository.addCoins(amount)
        }
    }

    /** Grant a time bonus (e.g. +15s after Continue ad). */
    fun addTimeBonus(seconds: Float) {
        if (seconds > 0f) {
            levelTimeRemaining = min(levelTimeLimit, levelTimeRemaining + seconds)
        }
    }

    /** Continue after Game Over by spending coins (no ad needed). */
    fun continueWithCoins() {
        if (economy.coins < EconomyConfig.CONTINUE_COST || lastGameOverState == null) return
        viewModelScope.launch {
            if (economyRepository.spendCoins(EconomyConfig.CONTINUE_COST)) {
                continueGameWithTimeBonus(EconomyConfig.CONTINUE_TIME_BONUS)
            }
        }
    }

    /** Continue after a fully watched rewarded ad: same level, full timer + bonus seconds. */
    fun continueAfterAd() {
        continueGameWithTimeBonus(EconomyConfig.AD_CONTINUE_TIME_BONUS)
    }

    private fun continueGameWithTimeBonus(timeBonus: Float) {
        val last = lastGameOverState ?: return
        if (last.won || last.zen) return

        val savedScore = last.finalScore
        val savedHighScore = last.highScore
        val savedLevel = last.currentLevel.coerceAtLeast(1)

        val lvlIndex = (savedLevel - 1).coerceIn(0, config.levels.size - 1)
        currentLevelConfig = config.levels[lvlIndex]
        // Raise the limit too, so the bonus isn't clamped away and the ring stays <= 100%.
        levelTimeLimit = currentLevelConfig.timeLimit + timeBonus
        levelTimeRemaining = levelTimeLimit
        bubblesPoppedThisLevel = 0
        bubblesSpawnedThisLevel = 0
        combo = 0
        comboExpiresAt = 0
        activePowerUps.clear()
        slowMoEndTime = 0
        freezeEndTime = 0
        multiPopActive = false
        multiPopEndTime = 0
        bubbles.clear()
        messages.clear()
        particles.clear()
        shakeTrauma = 0f
        hitStopRemaining = 0f
        lastGameOverState = null
        levelUnlockedThisRun = false

        gameState = GameState.Playing(
            score = savedScore,
            highScore = savedHighScore,
            currentLevel = savedLevel,
            bubblesPoppedThisLevel = 0
        )
        startGameLoop()
    }

    /** Set the flag to guarantee the next spawned bubble is a power-up. */
    fun setGuaranteeNextPowerUp() {
        guaranteeNextPowerUp = true
    }

    /** Preview a locked skin temporarily — reverts after the game ends. */
    fun previewSkin(name: String) {
        if (previewSkinName == null) {
            originalSkinBeforePreview = economy.skin
        }
        previewSkinName = name
        viewModelScope.launch {
            economyRepository.setSkin(name)
        }
    }

    /** Revert to the original skin after a preview game ends. */
    private fun revertPreviewSkin() {
        if (previewSkinName != null) {
            val original = originalSkinBeforePreview
            previewSkinName = null
            viewModelScope.launch {
                economyRepository.setSkin(original)
            }
        }
    }

    override fun onCleared() {
        gameLoopJob?.cancel()
        super.onCleared()
    }
}