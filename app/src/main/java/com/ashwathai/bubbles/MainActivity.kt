package com.ashwathai.bubbles

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.navigationBarsPadding
import com.ashwathai.bubbles.ui.theme.soap.SoapColors
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.ashwathai.bubbles.data.local.EconomyRepositoryImpl
import com.ashwathai.bubbles.data.local.ScoreRepositoryImpl
import com.ashwathai.bubbles.data.local.SettingsRepositoryImpl
import com.ashwathai.bubbles.data.sound.MusicManager
import com.ashwathai.bubbles.data.sound.SoundManager
import com.ashwathai.bubbles.di.AppModule
import com.ashwathai.bubbles.domain.model.Achievements
import com.ashwathai.bubbles.domain.model.Bubble
import com.ashwathai.bubbles.domain.model.BubbleSkin
import com.ashwathai.bubbles.domain.model.BubbleSkins
import com.ashwathai.bubbles.domain.model.BubbleThemes
import com.ashwathai.bubbles.domain.model.BubbleType
import com.ashwathai.bubbles.domain.model.EconomyConfig
import com.ashwathai.bubbles.domain.model.EconomyState
import com.ashwathai.bubbles.domain.model.GameState
import com.ashwathai.bubbles.domain.model.Particle
import com.ashwathai.bubbles.domain.model.PopMessage
import com.ashwathai.bubbles.domain.model.PowerUpType
import com.ashwathai.bubbles.domain.model.ThemePalette
import com.ashwathai.bubbles.domain.model.starsForTimeFraction
import com.ashwathai.bubbles.domain.repository.EconomyRepository
import com.ashwathai.bubbles.domain.repository.ScoreRepository
import com.ashwathai.bubbles.domain.repository.SettingsRepository
import com.ashwathai.bubbles.ui.game.GameViewModel
import com.ashwathai.bubbles.ui.game.drawSoapBackground
import com.ashwathai.bubbles.ui.game.drawSoapBubble
import com.ashwathai.bubbles.domain.model.Soap
import com.ashwathai.bubbles.domain.model.BreathCycle
import com.ashwathai.bubbles.ui.shelf.BreatheSummaryChip
import com.ashwathai.bubbles.domain.model.SoapShelf
import com.ashwathai.bubbles.domain.model.Soaps
import com.ashwathai.bubbles.ui.shelf.JarIcon
import com.ashwathai.bubbles.ui.shelf.SoapShelfScreen
import com.ashwathai.bubbles.ui.menu.HushpopMenu
import com.ashwathai.bubbles.ui.shelf.SoapUnlockedChip
import com.ashwathai.bubbles.ui.settings.SettingsScreen
import com.ashwathai.bubbles.ui.text.UiText
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ashwathai.bubbles.ui.result.GameOverScreen
import com.ashwathai.bubbles.ui.result.LevelCompleteScreen
import com.ashwathai.bubbles.ui.result.PauseOverlay
import com.ashwathai.bubbles.ui.theme.BubblesTheme
import com.ashwathai.bubbles.ui.theme.luxury.GlassSurface
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryButton
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryColors
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryIcons
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryMotion
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryRadius
import com.ashwathai.bubbles.ui.theme.luxury.LuxurySectionTitle
import com.ashwathai.bubbles.ui.theme.luxury.LuxurySpacing
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryStat
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryTimerRing
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryToggle
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryTypography

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    private val dataStore by lazy {
        AppModule.provideDataStore(this)
    }
    private val scoreRepository: ScoreRepository by lazy {
        AppModule.provideScoreRepository(dataStore)
    }
    private val settingsRepository: SettingsRepository by lazy {
        AppModule.provideSettingsRepository(dataStore)
    }
    private val economyRepository: EconomyRepository by lazy {
        AppModule.provideEconomyRepository(dataStore)
    }
    private val soundManager: SoundManager by lazy {
        AppModule.provideSoundManager(this)
    }
    private val musicManager: MusicManager by lazy {
        AppModule.provideMusicManager(this)
    }
    private val gameViewModel: GameViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = newGameViewModel() as T
        }
    }

    private fun newGameViewModel(): GameViewModel =
        GameViewModel(
            scoreRepository = scoreRepository,
            settingsRepository = settingsRepository,
            economyRepository = economyRepository,
            soundManager = soundManager,
            musicManager = musicManager,
            spawnBubblesUseCase = AppModule.provideSpawnBubblesUseCase(),
            updateBubblesUseCase = AppModule.provideUpdateBubblesUseCase(),
            handleTapUseCase = AppModule.provideHandleTapUseCase(),
            updateMessagesUseCase = AppModule.provideUpdateMessagesUseCase(),
            updateParticlesUseCase = AppModule.provideUpdateParticlesUseCase(),
            checkLevelCompleteUseCase = AppModule.provideCheckLevelCompleteUseCase(),
            canSpawnBubbleUseCase = AppModule.provideCanSpawnBubbleUseCase()
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CaptureMode.readIntent(intent)
        LevelPlayAdManager.trackActivity(this)
        // Dark night-room UI everywhere: light status/nav bar icons.
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (CaptureMode.enabled) {
            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        setContent {
            BubblesTheme {
                Box(Modifier.fillMaxSize()) {
                    BubbleScreen(gameViewModel)
                    if (CaptureMode.enabled) CaptureSyncFlash(onSynced = {
                        if (CaptureMode.breathe) gameViewModel.startBreathe(1)
                        CaptureMode.script?.let { gameViewModel.startDirector(com.ashwathai.bubbles.ui.game.Director.parse(it)) }
                    })
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.onAppBackgrounded()
    }

    override fun onResume() {
        super.onResume()
        gameViewModel.onActivityResumed()
    }

    override fun onDestroy() {
        soundManager.release()
        musicManager.release()
        super.onDestroy()
    }
}

/** App version shown in Settings → About. Keep in sync with app/build.gradle.kts. */
const val APP_VERSION = "1.5.0"

/** Short, friendly feedback when an opt-in ad can't be shown (instead of a silent tap). */
fun showAdUnavailable(context: android.content.Context, reason: String) {
    val text = when {
        reason.contains("limit", ignoreCase = true) -> context.getString(R.string.ad_limit_today)
        reason.contains("Cooldown", ignoreCase = true) ->
            context.getString(R.string.ad_try_again_in, Regex("(\\d+)s").find(reason)?.groupValues?.get(1)?.toIntOrNull() ?: 60)
        else -> context.getString(R.string.ad_unavailable)
    }
    android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
}

fun openUrl(context: android.content.Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

@Composable
fun BubbleScreen(gameViewModel: GameViewModel) {
    val gameState = gameViewModel.gameState
    val bubbles = gameViewModel.bubbles
    val messages = gameViewModel.messages
    val particles = gameViewModel.particles
    val activePowerUps = gameViewModel.activePowerUps
    val economy = gameViewModel.economy
    val skin = BubbleSkins.fromName(economy.skin)
    val theme = BubbleThemes.fromName(economy.theme)
    val combo = gameViewModel.combo
    val shakeTrauma = gameViewModel.shakeTrauma

    var showSettings by remember { mutableStateOf(false) }
    LaunchedEffect(showSettings) { if (!showSettings) gameViewModel.onSettingsClosed() }
    val consent by LevelPlayAdManager.consent.collectAsStateWithLifecycle()

    // In-app review (1.3.2): once, at a happy moment, never mid-play.
    val reviewContext = LocalContext.current
    val reviewPrompter = remember { com.ashwathai.bubbles.data.review.ReviewPrompter(reviewContext) }
    LaunchedEffect(gameViewModel.reviewMoment) {
        val act = reviewContext as? android.app.Activity ?: return@LaunchedEffect
        if (gameViewModel.reviewMoment == 0) return@LaunchedEffect
        val fromSoap = gameViewModel.reviewMomentIsSoap
        // Let the "New soap" chip be enjoyed first.
        kotlinx.coroutines.delay(if (fromSoap) 4_000 else 800)
        reviewPrompter.maybeAsk(act, fromSoap, gameViewModel.economy.daysPlayed, gameViewModel.economy.lifetimePops)
    }

    // The Supporter Pack is the former Remove Ads purchase.
    val supporter by BillingManager.adsRemoved.collectAsStateWithLifecycle()
    LaunchedEffect(supporter) { gameViewModel.updateSupporter(supporter) }

    // Relaunch: the app opens straight into calm Float mode (no menu first).
    var openedFloat by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!openedFloat && gameViewModel.gameState is GameState.Ready) {
            openedFloat = true
            gameViewModel.startZen()
        }
    }

    // System Back never closes the app mid-flow: it closes Settings, pauses/resumes play,
    // and returns to the menu from result screens. Only the start screen lets Back exit.
    // Float is "home": Back there leaves the app; Back from the menu returns to Float.
    val inFloat = gameState is GameState.Playing && gameViewModel.isFloat
    BackHandler(enabled = showSettings || !inFloat || gameViewModel.shelfOpen) {
        when {
            gameViewModel.shelfOpen -> gameViewModel.closeShelf()
            showSettings -> showSettings = false
            gameState is GameState.Ready -> gameViewModel.startZen()
            gameState is GameState.Playing -> gameViewModel.pauseGame()
            gameState is GameState.Paused -> gameViewModel.resumeGame()
            else -> gameViewModel.goHome()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Pop on touch-DOWN (not on lift) so the pop lands the instant the finger does.
                // Buttons consume their own downs, so menu taps never reach the game.
                awaitEachGesture {
                    val down = awaitFirstDown()
                    gameViewModel.onPointerDown(down.position)
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            gameViewModel.onPointerMove(change.position)
                        }
                    } finally {
                        gameViewModel.onPointerUp()
                    }
                }
            }
            .background(
                Brush.verticalGradient(
                    listOf(gameViewModel.activeSoap.backgroundTop, gameViewModel.activeSoap.backgroundBottom)
                )
            )
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        val density = LocalDensity.current.density
        if (width > 0 && height > 0) {
            LaunchedEffect(width, height, density) {
                gameViewModel.onSurfaceSizeChanged(width, height, density)
            }
        }

        when (gameState) {
            is GameState.Ready -> {
                HushpopMenu(
                    soap = gameViewModel.activeSoap,
                    highestLevel = gameViewModel.highestLevel,
                    maxLevel = gameViewModel.challengeLevels,
                    reducedMotion = gameViewModel.reducedMotion,
                    onFloat = { gameViewModel.startZen() },
                    onChallenge = { level -> gameViewModel.startGame(level) },
                    onShelf = { gameViewModel.openShelf() },
                    onSettings = { showSettings = true }
                )
            }
            is GameState.Playing -> {
                GameScreen(
                    width = width,
                    height = height,
                    bubbles = bubbles,
                    messages = messages,
                    particles = particles,
                    score = gameState.score,
                    highScore = gameState.highScore,
                    level = gameState.currentLevel,
                    activePowerUps = activePowerUps,
                    timeRemaining = gameViewModel.levelTimeRemaining,
                    timeLimit = gameViewModel.levelTimeLimit,
                    bubblesLeft = bubbles.size,
                    combo = combo,
                    coins = economy.coins,
                    isZen = gameState.isZen,
                    skin = skin,
                    theme = theme,
                    shakeTrauma = shakeTrauma,
                    reducedMotion = gameViewModel.reducedMotion,
                    pxPerWorld = gameViewModel.pxPerWorld,
                    popsToday = economy.popsOn(todayString()),
                    onMenu = { gameViewModel.goHome() },
                    blowing = gameViewModel.blowing,
                    showBlowHint = gameViewModel.showBlowHint,
                    soap = gameViewModel.activeSoap,
                    beatPulse = if (gameViewModel.reducedMotion) 0f else gameViewModel.beatPulse,
                    jarFill = economy.jarDrops / SoapShelf.JAR_CAPACITY.toFloat(),
                    onShelf = { gameViewModel.openShelf() },
                    breatheBubble = gameViewModel.breatheBubble,
                    breathePhase = gameViewModel.breathePhase,
                    breatheSecondsLeft = gameViewModel.breatheSecondsLeft,
                    onBreathe = { gameViewModel.startBreathe(it) },
                    onEndBreathe = { gameViewModel.stopBreathe() },
                    onPause = { gameViewModel.pauseGame() },
                    onEndZen = { gameViewModel.endZenSession() }
                )
            }
            is GameState.Paused -> {
                GameScreen(
                    width = width,
                    height = height,
                    bubbles = bubbles,
                    messages = messages,
                    particles = particles,
                    score = gameState.score,
                    highScore = gameState.highScore,
                    level = gameState.currentLevel,
                    activePowerUps = activePowerUps,
                    timeRemaining = gameViewModel.levelTimeRemaining,
                    timeLimit = gameViewModel.levelTimeLimit,
                    bubblesLeft = bubbles.size,
                    combo = combo,
                    coins = economy.coins,
                    isZen = gameState.isZen,
                    skin = skin,
                    theme = theme,
                    shakeTrauma = 0f,
                    reducedMotion = gameViewModel.reducedMotion,
                    onPause = { gameViewModel.resumeGame() },
                    onEndZen = {},
                    isPaused = true,
                    pxPerWorld = gameViewModel.pxPerWorld,
                    soap = gameViewModel.activeSoap
                )
                PauseOverlay(
                    onResume = { gameViewModel.resumeGame() },
                    onRestart = { gameViewModel.restartGame() },
                    onHome = { gameViewModel.goHome() },
                    accent = gameViewModel.activeSoap.lamp
                )
            }
            is GameState.LevelComplete -> {
                val activity = LocalContext.current as? android.app.Activity
                val waitingForAd = gameState.waitingForAd

                if (waitingForAd) {
                    // Paced interstitial (not a rewarded ad). The callback always fires once,
                    // whether the ad closes, fails, or isn't shown, so play always continues.
                    LaunchedEffect(gameState.completedLevel) {
                        if (activity != null) {
                            LevelPlayAdManager.showLevelCompleteInterstitial(activity) {
                                gameViewModel.startNextLevelConfirmed()
                            }
                        } else {
                            gameViewModel.startNextLevelConfirmed()
                        }
                    }
                }
                run {
                    // Always rendered (also behind a pending ad) so the screen is never blank.
                    val milestoneCoins = EconomyConfig.milestoneRewardForLevel(gameState.completedLevel)
                    LevelCompleteScreen(
                        accent = gameViewModel.activeSoap.lamp,
                        score = gameState.score,
                        highScore = gameState.highScore,
                        completedLevel = gameState.completedLevel,
                        nextLevel = gameState.nextLevel,
                        milestoneCoins = milestoneCoins,
                        stars = starsForTimeFraction(gameViewModel.lastLevelTimeFraction),
                        unlockedNextLevel = gameViewModel.levelUnlockedThisRun,
                        reducedMotion = gameViewModel.reducedMotion,
                        onNext = { gameViewModel.startNextLevel() },
                        onHome = { gameViewModel.goHome() },
                        onCoinBonus = if (activity != null && gameState.completedLevel >= 3 && !gameViewModel.bonusClaimed) {
                            {
                                LevelPlayAdManager.loadAndShowRewardedAd(
                                    adType = "coin_bonus",
                                    activity = activity,
                                    onAdLoaded = {},
                                    onAdFailed = { reason -> showAdUnavailable(activity, reason) },
                                    onUserEarnedReward = {
                                        gameViewModel.addBonusCoins(50)
                                    }
                                )
                            }
                        } else null,
                        adsRemaining = LevelPlayAdManager.adsRemaining()
                    )
                }
            }
            is GameState.GameOver -> {
                val activity = LocalContext.current as? android.app.Activity
                GameOverScreen(
                    accent = gameViewModel.activeSoap.lamp,
                    finalScore = gameState.finalScore,
                    highScore = gameState.highScore,
                    isNewHighScore = gameState.isNewHighScore,
                    won = gameState.won,
                    coins = economy.coins,
                    canContinueWithCoins = economy.coins >= EconomyConfig.CONTINUE_COST && !gameState.won && !gameState.zen,
                    onRestart = { gameViewModel.restartGame() },
                    onHome = { gameViewModel.goHome() },
                    onContinue = if (!gameState.won && !gameState.zen && activity != null) {
                        {
                            LevelPlayAdManager.loadAndShowRewardedAd(
                                adType = "continue",
                                activity = activity,
                                onAdLoaded = {},
                                onAdFailed = { reason -> showAdUnavailable(activity, reason) },
                                onUserEarnedReward = {
                                    gameViewModel.continueAfterAd()
                                }
                            )
                        }
                    } else null,
                    onContinueWithCoins = if (!gameState.won && !gameState.zen && economy.coins >= EconomyConfig.CONTINUE_COST) {
                        {
                            gameViewModel.continueWithCoins()
                        }
                    } else null,
                    onCoinBonus = if (!gameState.zen && activity != null && !gameViewModel.bonusClaimed) {
                        {
                            LevelPlayAdManager.loadAndShowRewardedAd(
                                adType = "coin_bonus",
                                activity = activity,
                                onAdLoaded = {},
                                onAdFailed = { reason -> showAdUnavailable(activity, reason) },
                                onUserEarnedReward = {
                                    gameViewModel.addBonusCoins(50)
                                }
                            )
                        }
                    } else null,
                    adsRemaining = LevelPlayAdManager.adsRemaining()
                )
            }
        }

        // ── Soap Shelf + "new soap" moment ──
        if (gameViewModel.shelfOpen) {
            val shelfActivity = LocalContext.current as? android.app.Activity
            SoapShelfScreen(
                jarDrops = economy.jarDrops,
                unlocked = economy.unlockedSoaps,
                activeSoapId = gameViewModel.activeSoap.id,
                daysPlayed = economy.daysPlayed,
                today = todayString(),
                supporter = gameViewModel.isSupporter,
                onWatchForDrops = shelfActivity?.let { act ->
                    if (LevelPlayAdManager.adsRemaining() > 0) {
                        {
                            LevelPlayAdManager.loadAndShowRewardedAd(
                                adType = "jar_drops",
                                activity = act,
                                onAdLoaded = {},
                                onAdFailed = { reason -> showAdUnavailable(act, reason) },
                                onUserEarnedReward = { gameViewModel.addJarBonus(EconomyConfig.REWARDED_JAR_DROPS) }
                            )
                        }
                    } else null
                },
                onSelect = { gameViewModel.selectSoap(it) },
                onClose = { gameViewModel.closeShelf() }
            )
        }
        gameViewModel.breatheSummary?.let { breaths ->
            BreatheSummaryChip(breaths = breaths, onDismiss = { gameViewModel.dismissBreatheSummary() })
        }
        if (!CaptureMode.enabled) gameViewModel.newSoapUnlocked?.let { soap ->
            SoapUnlockedChip(soap = soap, onDismiss = { gameViewModel.dismissSoapChip() })
        }

        // ── Achievement unlock chip (gold glass moment) ──
        if (!CaptureMode.enabled) gameViewModel.newlyUnlockedAchievement?.let { achievementId ->
            AchievementUnlockChip(
                achievementId = achievementId,
                reducedMotion = gameViewModel.reducedMotion,
                onDismiss = { gameViewModel.dismissAchievementChip() }
            )
        }

        if (showSettings) {
            val activity = LocalContext.current as? android.app.Activity
            val adsRemoved by BillingManager.adsRemoved.collectAsStateWithLifecycle()
            SettingsScreen(
                theme = theme,
                economy = economy,
                soundEnabled = gameViewModel.soundEnabled,
                musicEnabled = gameViewModel.musicEnabled,
                sfxVolume = gameViewModel.sfxVolume,
                musicVolume = gameViewModel.musicVolume,
                hapticsEnabled = gameViewModel.hapticsEnabled,
                reducedMotion = gameViewModel.reducedMotion,
                adsRemoved = adsRemoved,
                onToggleSound = { gameViewModel.toggleSound() },
                onToggleMusic = { gameViewModel.toggleMusic() },
                onSfxVolumeChange = { gameViewModel.updateSfxVolume(it) },
                onMusicVolumeChange = { gameViewModel.updateMusicVolume(it) },
                floatMusic = gameViewModel.floatMusic,
                onSelectFloatMusic = { gameViewModel.selectFloatMusic(it) },
                onToggleHaptics = { gameViewModel.toggleHaptics() },
                onToggleReducedMotion = { gameViewModel.toggleReducedMotion() },
                onClose = { showSettings = false },
                onRemoveAds = if (activity != null && !adsRemoved) {
                    { BillingManager.launchRemoveAdsFlow(activity) }
                } else null,
                personalisedAds = consent.let { LevelPlayAdManager.personalisedAdsOn },
                onTogglePersonalisedAds = { LevelPlayAdManager.setConsent(!LevelPlayAdManager.personalisedAdsOn) }
            )
        }

        // ── One-time ad choice (V1.4_SPEC §1): EEA/UK/CH players who haven't answered ──
        if (LevelPlayAdManager.shouldAskConsent && consent == com.ashwathai.bubbles.domain.model.AdConsent.UNKNOWN &&
            !CaptureMode.enabled && !gameViewModel.shelfOpen
        ) {
            com.ashwathai.bubbles.ui.consent.AdConsentCard(
                accent = gameViewModel.activeSoap.lamp,
                onAllow = { LevelPlayAdManager.setConsent(true) },
                onDeny = { LevelPlayAdManager.setConsent(false) }
            )
        }

        // No banner while playing (calm promise); menus only.
        if (gameState !is GameState.Playing && gameState !is GameState.Paused && !CaptureMode.enabled) {
            LevelPlayBanner(Modifier.align(Alignment.BottomCenter))
        }
    }
}

private fun todayString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

private enum class BreatheChoice(val minutes: Int) { ONE(1), THREE(3), FIVE(5) }

/** Quiet rounded pill used across the Soap UI. [a11yLabel] is read by TalkBack when [label] is a symbol. */
@Composable
fun SoapPillButton(label: String, a11yLabel: String = label, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(SoapColors.PillFill)
            .border(1.dp, SoapColors.PillStroke, RoundedCornerShape(50))
            .clickable(onClickLabel = a11yLabel) { onClick() }
            .semantics { contentDescription = a11yLabel }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(label, color = SoapColors.TextPrimary, fontSize = 15.sp)
    }
}

/** Breathe session guide: one calm line, and time left with a way out. */
@Composable
fun BreatheOverlay(phase: BreathCycle.Phase, secondsLeft: Int, accent: Color, onEnd: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.animation.Crossfade(
            targetState = phase,
            animationSpec = androidx.compose.animation.core.tween(600),
            label = "breathGuide",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 190.dp)
        ) { p ->
            Text(
                text = UiText.breathGuide(p),
                color = if (p == BreathCycle.Phase.POP) accent else SoapColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text(
                "%d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                color = SoapColors.TextSecondary,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            SoapPillButton(stringResource(R.string.breathe_end)) { onEnd() }
        }
    }
}

/** Capture mode: a 300 ms full-white frame at start, logged as SYNC, to align sound with video. */
@Composable
fun CaptureSyncFlash(onSynced: () -> Unit = {}) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1_500) // let the first frames settle
        show = true
        androidx.compose.runtime.withFrameNanos { }  // the frame that draws the white
        CaptureMode.log("SYNC")
        kotlinx.coroutines.delay(300)
        show = false
        onSynced()
    }
    if (show) Box(Modifier.fillMaxSize().background(Color.White))
}

/**
 * Float mode's whole UI (relaunch spec §3): one quiet "pops today" pill and a small
 * menu button. Everything else on screen is bubbles.
 */
@Composable
fun FloatHud(
    popsToday: Int,
    onMenu: () -> Unit,
    showBlowHint: Boolean = false,
    jarFill: Float = 0f,
    jarColor: Color = SoapColors.Lamp,
    onShelf: () -> Unit = {},
    breathing: Boolean = false,
    onBreathe: (Int) -> Unit = {}
) {
    var choosingLength by remember { mutableStateOf(false) }
    val shelfLabel = stringResource(R.string.soap_shelf)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(50))
                .background(SoapColors.PillFill)
                .border(1.dp, SoapColors.PillStroke, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = pluralStringResource(R.plurals.pops_today, popsToday, popsToday),
                color = SoapColors.TextPrimary,
                fontSize = 14.sp
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(48.dp)
                .clip(CircleShape)
                .background(SoapColors.PillFill)
                .border(1.dp, SoapColors.PillStroke, CircleShape)
                .clickable(onClickLabel = stringResource(R.string.open_soap_shelf)) { onShelf() }
                .semantics { contentDescription = shelfLabel },
            contentAlignment = Alignment.Center
        ) {
            JarIcon(fill = jarFill, liquid = jarColor, modifier = Modifier.size(30.dp))
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(CircleShape)
                .background(SoapColors.PillFill)
                .border(1.dp, SoapColors.PillStroke, CircleShape)
                .clickable(onClickLabel = stringResource(R.string.open_menu)) { onMenu() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = stringResource(R.string.menu),
                tint = SoapColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
        if (!breathing) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                if (choosingLength) {
                    Text(stringResource(R.string.breathe_for), color = SoapColors.TextSecondary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BreatheChoice.entries.forEach { choice ->
                            SoapPillButton(pluralStringResource(R.plurals.minutes_short, choice.minutes, choice.minutes)) {
                                choosingLength = false
                                onBreathe(choice.minutes)
                            }
                        }
                        SoapPillButton("✕", a11yLabel = stringResource(R.string.cancel)) { choosingLength = false }
                    }
                } else {
                    SoapPillButton(stringResource(R.string.breathe)) { choosingLength = true }
                }
            }
        }
        if (showBlowHint) {
            Text(
                text = stringResource(R.string.blow_hint),
                color = SoapColors.TextSecondary,
                fontSize = 15.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 100.dp) // sits just above the Breathe button
            )
        }
    }
}

@Composable
fun GameScreen(
    width: Float,
    height: Float,
    bubbles: List<Bubble>,
    messages: List<PopMessage>,
    particles: List<Particle>,
    score: Int,
    highScore: Int,
    level: Int,
    activePowerUps: List<PowerUpType>,
    timeRemaining: Float,
    timeLimit: Float,
    bubblesLeft: Int,
    combo: Int,
    coins: Int,
    isZen: Boolean,
    skin: BubbleSkin,
    theme: ThemePalette,
    shakeTrauma: Float,
    reducedMotion: Boolean,
    onPause: () -> Unit,
    onEndZen: () -> Unit,
    isPaused: Boolean = false,
    pxPerWorld: Float = 1f,
    popsToday: Int = 0,
    onMenu: () -> Unit = {},
    blowing: Bubble? = null,
    showBlowHint: Boolean = false,
    soap: Soap = Soaps.CLEAR_NIGHT,
    beatPulse: Float = 0f,
    jarFill: Float = 0f,
    onShelf: () -> Unit = {},
    breatheBubble: Bubble? = null,
    breathePhase: BreathCycle.Phase? = null,
    breatheSecondsLeft: Int = 0,
    onBreathe: (Int) -> Unit = {},
    onEndBreathe: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val shakePx = if (reducedMotion || shakeTrauma <= 0f) {
            0f
        } else {
            (Random.nextFloat() - 0.5f) * 2f * shakeTrauma * 14f
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shakePx
                    translationY = shakePx
                }
        ) {
            drawSoapBackground(soap.backgroundTop, soap.backgroundBottom, soap.lamp)
            val timeSec = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000f
            // Entities live in world units; scale them onto this screen.
            withTransform({ scale(pxPerWorld, pxPerWorld, pivot = Offset.Zero) }) {
                particles.forEach { drawParticle(it, reducedMotion) }
                val swell = 1f + 0.07f * beatPulse  // bubbles breathe with the beat
                bubbles.forEach {
                    withTransform({ scale(swell, swell, pivot = Offset(it.x, it.y)) }) {
                        drawBubble(it, skin, timeSec, wobble = !reducedMotion, soap = soap)
                    }
                }
                blowing?.let { drawSoapBubble(it, timeSec, wobble = !reducedMotion, film = soap.film, lamp = soap.lamp) }
                breatheBubble?.let { drawSoapBubble(it, timeSec, wobble = !reducedMotion, film = soap.film, lamp = soap.lamp) }
            }
        }

        messages.forEach { PopMessageView(it, pxPerWorld) }

        if (CaptureMode.enabled) {
            // Capture mode: no HUD at all, just bubbles (and the Breathe guide when a session runs).
            if (breathePhase != null) {
                BreatheOverlay(phase = breathePhase, secondsLeft = breatheSecondsLeft, accent = soap.lamp, onEnd = onEndBreathe)
            }
        } else if (isZen) {
            FloatHud(
                popsToday = popsToday, onMenu = onMenu,
                showBlowHint = showBlowHint && breathePhase == null,
                jarFill = jarFill, jarColor = soap.lamp, onShelf = onShelf,
                breathing = breathePhase != null, onBreathe = onBreathe
            )
            if (breathePhase != null) {
                BreatheOverlay(phase = breathePhase, secondsLeft = breatheSecondsLeft, accent = soap.lamp, onEnd = onEndBreathe)
            }
        } else Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.padding(top = 70.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.MD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LuxuryStat(stringResource(R.string.score), "$score", LuxuryColors.Gold400)
                        LuxuryStat(stringResource(R.string.best), "$highScore", Color.White)
                        LuxuryStat(stringResource(R.string.level), "$level", theme.accent)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = LuxuryIcons.Coin,
                                contentDescription = null,
                                tint = LuxuryColors.Gold400,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "$coins",
                                style = LuxuryTypography.HeadlineMedium,
                                color = LuxuryColors.Gold400
                            )
                        }
                    }
                }

                if (!isZen) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        LuxuryTimerRing(
                            progress = timeRemaining / timeLimit,
                            accent = if (timeRemaining < 10f) LuxuryColors.Destructive else theme.accent,
                            size = 64.dp
                        )
                        Text(
                            text = stringResource(R.string.seconds_short, timeRemaining.toInt()),
                            style = LuxuryTypography.HeadlineSmall,
                            color = if (timeRemaining < 10f) LuxuryColors.Destructive else Color.White
                        )
                    }
                }

                if (combo >= 2) {
                    ComboDisplay(combo = combo)
                }

                if (activePowerUps.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        activePowerUps.forEach { powerUp ->
                            PowerUpIndicator(powerUp = powerUp)
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.bubbles_left, bubblesLeft),
                    style = LuxuryTypography.BodySmall,
                    color = if (bubblesLeft <= 0) theme.accent else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        if (!isZen && !CaptureMode.enabled) Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopEnd
        ) {
            GlassSurface(
                shape = CircleShape,
                modifier = Modifier
                    .padding(top = 140.dp, end = 16.dp)
                    .size(44.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClickLabel = stringResource(R.string.pause)) { onPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LuxuryIcons.Pause,
                        contentDescription = stringResource(R.string.pause),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )
        }

    }
}

/**
 * Achievement unlock moment — gold glass chip springing in at top-center with
 * the badge name and coin reward. Auto-dismisses. Static appearance under
 * reduced motion (no spring).
 */
@Composable
fun AchievementUnlockChip(
    achievementId: String,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val achievement = Achievements.fromId(achievementId) ?: return

    val entrance = remember { androidx.compose.animation.core.Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(achievementId) {
        if (!reducedMotion) {
            entrance.animateTo(
                1.12f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
            entrance.animateTo(1f, spring())
        } else {
            entrance.snapTo(1f)
        }
        kotlinx.coroutines.delay(3500)
        onDismiss()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        GlassSurface(
            shape = RoundedCornerShape(LuxuryRadius.Pill),
            modifier = Modifier
                .padding(top = 64.dp)
                .graphicsLayer {
                    scaleX = entrance.value
                    scaleY = entrance.value
                    alpha = entrance.value.coerceIn(0f, 1f)
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = LuxuryIcons.Star,
                    contentDescription = null,
                    tint = LuxuryColors.Gold400,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        stringResource(R.string.achievement_unlocked).uppercase(),
                        style = LuxuryTypography.LabelSmall,
                        color = LuxuryColors.Gold300
                    )
                    Text(
                        UiText.title(achievement),
                        style = LuxuryTypography.LabelLarge,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "+${achievement.rewardCoins}",
                    style = LuxuryTypography.LabelMedium,
                    color = LuxuryColors.Gold400
                )
            }
        }
    }
}

@Composable
fun ComboDisplay(combo: Int) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(combo) {
        if (combo > 1) {
            scale.snapTo(1.3f)
            scale.animateTo(1f, tween(220, easing = LuxuryMotion.EaseOut))
        }
    }
    Text(
        text = stringResource(R.string.combo_x, combo),
        style = LuxuryTypography.HeadlineLarge,
        color = LuxuryColors.Gold400,
        modifier = Modifier
            .padding(top = 6.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
    )
}

@Composable
fun PowerUpIndicator(powerUp: PowerUpType) {
    val (icon, color) = when (powerUp) {
        PowerUpType.SLOW_MO -> LuxuryIcons.Timer to LuxuryColors.IceBlue
        PowerUpType.FREEZE -> LuxuryIcons.Snowflake to LuxuryColors.IceBlue
        PowerUpType.MULTI_POP -> LuxuryIcons.Burst to LuxuryColors.Gold400
        PowerUpType.PRISM -> LuxuryIcons.Prism to LuxuryColors.PrismMagenta
    }
    val label = stringResource(UiText.powerUp(powerUp)).uppercase()

    GlassSurface(
        shape = RoundedCornerShape(LuxuryRadius.Pill),
        modifier = Modifier.padding(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = LuxuryTypography.LabelSmall,
                color = color
            )
        }
    }
}

private fun DrawScope.drawBubble(
    bubble: Bubble,
    skin: BubbleSkin,
    timeSec: Float = 0f,
    wobble: Boolean = true,
    soap: Soap = Soaps.CLEAR_NIGHT
) {
    val center = Offset(bubble.x, bubble.y)
    val r = bubble.radius
    drawSoapBubble(bubble, timeSec, wobble, film = soap.film, lamp = soap.lamp)

    // Soap bubbles are clear, so icons are always light.
    val iconColor = Color.White.copy(alpha = 0.9f)
    val iconSize = r * 1.4f
    when (bubble.bubbleType) {
        BubbleType.NORMAL -> {
            if (skin.emoji != null) {
                drawSparkleIcon(center.x, center.y, r * 0.8f, iconColor)
            }
        }
        BubbleType.BOMB -> {
            drawBombIcon(center.x, center.y, iconSize, iconColor)
        }
        BubbleType.RAINBOW -> {
            drawPrismIcon(center.x, center.y, iconSize, iconColor)
        }
        BubbleType.FROZEN -> {
            drawIceIcon(center.x, center.y, iconSize, iconColor)
            if (bubble.cracked) {
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(center.x - r * 0.5f, center.y - r * 0.4f),
                    end = Offset(center.x + r * 0.2f, center.y + r * 0.5f),
                    strokeWidth = 3.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(center.x + r * 0.4f, center.y - r * 0.3f),
                    end = Offset(center.x - r * 0.3f, center.y + r * 0.3f),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
        BubbleType.BOSS -> {
            drawCrownIcon(center.x, center.y, iconSize, LuxuryColors.Gold400)
            val pips = bubble.health
            val pipSize = 8.dp.toPx()
            val gap = 4.dp.toPx()
            val total = pips * pipSize + (pips - 1) * gap
            val startX = center.x - total / 2f
            val pipY = center.y + r + 10.dp.toPx()
            for (i in 0 until pips) {
                drawCircle(
                    color = LuxuryColors.Gold300,
                    radius = pipSize / 2f,
                    center = Offset(startX + i * (pipSize + gap) + pipSize / 2f, pipY)
                )
            }
        }
        BubbleType.MAGNET -> {
            // Draw magnet symbol: N/S split with a line
            drawPath(
                path = Path().apply {
                    val mr = iconSize * 0.7f
                    moveTo(center.x - mr, center.y)
                    lineTo(center.x + mr, center.y)
                    moveTo(center.x, center.y - mr)
                    lineTo(center.x, center.y + mr)
                },
                color = LuxuryColors.Ink950,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = LuxuryColors.Gold400.copy(alpha = 0.5f),
                radius = iconSize * 0.4f,
                center = center
            )
        }
        BubbleType.TICKING_BOMB -> {
            drawBombIcon(center.x, center.y, iconSize, iconColor)
            // Countdown tick mark
            drawCircle(
                color = LuxuryColors.Gold400,
                radius = iconSize * 0.3f,
                center = Offset(center.x, center.y - iconSize * 0.1f),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
        BubbleType.CHAOS -> {
            // Chaos symbol: swirling arcs
            repeat(3) { i ->
                val rot = i * 2.0f * 3.14159f / 3f
                val path = Path()
                val sr = iconSize * 0.5f
                val cx = center.x + cos(rot) * sr * 0.3f
                val cy = center.y + sin(rot) * sr * 0.3f
                path.moveTo(cx - sr * 0.5f, cy)
                path.arcTo(
                    Rect(cx - sr * 0.5f, cy - sr * 0.5f, cx + sr * 0.5f, cy + sr * 0.5f),
                    0f,
                    270f,
                    false
                )
                drawPath(path, iconColor)
            }
        }
        BubbleType.GHOST -> {
            // Ghost: wavy outline icon
            drawPath(
                path = Path().apply {
                    val gr = iconSize * 0.4f
                    moveTo(center.x - gr, center.y + gr * 0.3f)
                    quadraticTo(
                        center.x, center.y - gr * 1.2f,
                        center.x + gr, center.y + gr * 0.3f
                    )
                    lineTo(center.x + gr * 0.8f, center.y + gr * 0.8f)
                    quadraticTo(
                        center.x, center.y + gr * 1.2f,
                        center.x - gr * 0.8f, center.y + gr * 0.8f
                    )
                    close()
                },
                color = iconColor.copy(alpha = 0.8f),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
    }

    if (bubble.isPowerUp) {
        drawCircle(
            color = com.ashwathai.bubbles.ui.theme.soap.SoapColors.Lamp.copy(alpha = 0.85f),
            radius = r * 1.1f,
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )
        when (bubble.powerUpType) {
            PowerUpType.SLOW_MO -> drawClockIcon(center.x, center.y, iconSize * 0.8f, iconColor)
            PowerUpType.FREEZE -> drawIceIcon(center.x, center.y, iconSize * 0.8f, iconColor)
            PowerUpType.MULTI_POP -> drawSparkleIcon(center.x, center.y, iconSize * 0.8f, iconColor)
            PowerUpType.PRISM -> drawPrismIcon(center.x, center.y, iconSize * 0.8f, iconColor)
            null -> {}
        }
    }
}

private fun DrawScope.drawSparkleIcon(cx: Float, cy: Float, s: Float, color: Color) {
    val r = s / 2f
    val path = Path()
    path.moveTo(cx, cy - r)
    path.lineTo(cx + r * 0.25f, cy - r * 0.25f)
    path.lineTo(cx + r, cy)
    path.lineTo(cx + r * 0.25f, cy + r * 0.25f)
    path.lineTo(cx, cy + r)
    path.lineTo(cx - r * 0.25f, cy + r * 0.25f)
    path.lineTo(cx - r, cy)
    path.lineTo(cx - r * 0.25f, cy - r * 0.25f)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawBombIcon(cx: Float, cy: Float, s: Float, color: Color) {
    val r = s / 2f
    val path = Path()
    path.addOval(Rect(cx - r * 0.9f, cy - r * 0.7f, cx + r * 0.9f, cy + r * 0.95f))
    path.moveTo(cx - r * 0.35f, cy - r * 0.65f)
    path.lineTo(cx - r * 0.1f, cy - r * 1.05f)
    path.lineTo(cx + r * 0.25f, cy - r * 0.9f)
    path.lineTo(cx + r * 0.35f, cy - r * 0.6f)
    path.close()
    path.moveTo(cx + r * 0.05f, cy - r * 1.05f)
    path.lineTo(cx + r * 0.05f, cy - r * 1.4f)
    path.lineTo(cx + r * 0.45f, cy - r * 1.1f)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawPrismIcon(cx: Float, cy: Float, s: Float, color: Color) {
    val r = s / 2f
    val path = Path()
    path.moveTo(cx, cy - r * 0.75f)
    path.lineTo(cx + r * 0.95f, cy + r * 0.65f)
    path.lineTo(cx - r * 0.95f, cy + r * 0.65f)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawIceIcon(cx: Float, cy: Float, s: Float, color: Color) {
    val r = s / 2f
    val path = Path()
    path.moveTo(cx, cy - r * 0.8f)
    path.lineTo(cx + r * 0.7f, cy + r * 0.7f)
    path.lineTo(cx - r * 0.7f, cy + r * 0.7f)
    path.close()
    path.moveTo(cx, cy + r * 0.8f)
    path.lineTo(cx + r * 0.7f, cy - r * 0.7f)
    path.lineTo(cx - r * 0.7f, cy - r * 0.7f)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawCrownIcon(cx: Float, cy: Float, s: Float, color: Color) {
    val r = s / 2f
    val path = Path()
    path.moveTo(cx - r * 0.8f, cy + r * 0.55f)
    path.lineTo(cx - r * 0.9f, cy - r * 0.45f)
    path.lineTo(cx - r * 0.3f, cy + r * 0.0f)
    path.lineTo(cx, cy - r * 0.7f)
    path.lineTo(cx + r * 0.3f, cy + r * 0.0f)
    path.lineTo(cx + r * 0.9f, cy - r * 0.45f)
    path.lineTo(cx + r * 0.8f, cy + r * 0.55f)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawClockIcon(cx: Float, cy: Float, s: Float, color: Color) {
    val r = s / 2f
    val path = Path()
    path.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    path.moveTo(cx - r * 0.07f, cy - r * 0.6f)
    path.lineTo(cx + r * 0.07f, cy - r * 0.6f)
    path.lineTo(cx + r * 0.07f, cy + r * 0.12f)
    path.lineTo(cx - r * 0.07f, cy + r * 0.12f)
    path.close()
    path.moveTo(cx - r * 0.07f, cy)
    path.lineTo(cx + r * 0.5f, cy + r * 0.42f)
    path.lineTo(cx + r * 0.3f, cy + r * 0.58f)
    path.lineTo(cx - r * 0.07f, cy + r * 0.14f)
    path.close()
    drawPath(path, color)
}

@Composable
fun PopMessageView(msg: PopMessage, pxPerWorld: Float = 1f) {
    Text(
        text = UiText.pop(msg),
        color = msg.color.copy(alpha = msg.alpha),
        fontSize = (msg.fontSize * msg.scale).sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        style = TextStyle(
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.4f * msg.alpha),
                blurRadius = 8f
            )
        ),
        softWrap = false,
        modifier = Modifier
            // Keep the whole word on screen ("Boss down! +180" used to run off the right edge).
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minWidth = 0, maxWidth = androidx.compose.ui.unit.Constraints.Infinity))
                val screenW = if (constraints.hasBoundedWidth) constraints.maxWidth else p.width
                val x = popWordLeft((msg.x * pxPerWorld).roundToInt() - 50.dp.roundToPx(), p.width, screenW, 12.dp.roundToPx())
                layout(screenW, p.height) { p.place(x, (msg.y * pxPerWorld).roundToInt()) }
            }
            .rotate(msg.rotation)
    )
}

/** Left edge for a pop word: as wanted, but never past either side of the screen (with [margin]). */
internal fun popWordLeft(wanted: Int, width: Int, screenW: Int, margin: Int): Int =
    if (width + 2 * margin >= screenW) ((screenW - width) / 2) else wanted.coerceIn(margin, screenW - width - margin)

fun DrawScope.drawParticle(particle: Particle, reducedMotion: Boolean) {
    if (reducedMotion && particle.alpha > 0.4f) return
    val alpha = if (reducedMotion) particle.alpha * 0.5f else particle.alpha
    val c = Offset(particle.x, particle.y)
    if (particle.isRing) {
        drawCircle(
            color = particle.color.copy(alpha = alpha),
            radius = particle.radius,
            center = c,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = particle.color.copy(alpha = alpha * 0.3f),
            radius = particle.radius * 0.7f,
            center = c,
            style = Stroke(width = 6.dp.toPx())
        )
    } else {
        drawCircle(
            color = particle.color.copy(alpha = alpha * 0.22f),
            radius = particle.radius * 2.1f,
            center = c
        )
        drawCircle(
            color = particle.color.copy(alpha = alpha),
            radius = particle.radius,
            center = c
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.5f),
            radius = particle.radius * 0.4f,
            center = c
        )
    }
}
