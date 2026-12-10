package com.ashwathai.bubbles.ui.result

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashwathai.bubbles.R
import com.ashwathai.bubbles.domain.model.EconomyConfig
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryIcons
import com.ashwathai.bubbles.ui.theme.soap.SoapButton
import com.ashwathai.bubbles.ui.theme.soap.SoapCard
import com.ashwathai.bubbles.ui.theme.soap.SoapColors

/** Dimmed night-room backdrop with a centred card that scrolls on small screens. */
@Composable
private fun ResultBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoapColors.NightTop.copy(alpha = 0.6f))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun Title(text: String, color: Color = SoapColors.TextPrimary) =
    Text(text, color = color, fontSize = 34.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center)

@Composable
private fun Line(text: String, color: Color = SoapColors.TextSecondary, size: Int = 15) =
    Text(text, color = color, fontSize = size.sp, textAlign = TextAlign.Center)

@Composable
private fun Gap(h: Int = 12) = Spacer(Modifier.height(h.dp))

@Composable
fun PauseOverlay(onResume: () -> Unit, onRestart: () -> Unit, onHome: () -> Unit, accent: Color = SoapColors.Lamp) {
    ResultBackdrop {
        SoapCard {
            Title(stringResource(R.string.paused))
            Line(stringResource(R.string.pause_take_a_breath))
            Gap(24)
            SoapButton(stringResource(R.string.resume), onResume, primary = true, accent = accent)
            Gap()
            SoapButton(stringResource(R.string.restart_level), onRestart)
            Gap()
            SoapButton(stringResource(R.string.home), onHome)
        }
    }
}

@Composable
fun LevelCompleteScreen(
    score: Int,
    highScore: Int,
    completedLevel: Int,
    nextLevel: Int,
    milestoneCoins: Int = 0,
    stars: Int = 1,
    unlockedNextLevel: Boolean = false,
    reducedMotion: Boolean = false,
    accent: Color = SoapColors.Lamp,
    onNext: () -> Unit,
    onHome: () -> Unit,
    onCoinBonus: (() -> Unit)? = null,
    adsRemaining: Int = 5
) {
    // Card rises in softly, stars pop one by one, the score counts up.
    val entrance = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) entrance.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow))
    }
    var starsRevealed by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            kotlinx.coroutines.delay(250)
            starsRevealed = true
        }
    }
    ResultBackdrop {
        SoapCard(Modifier.graphicsLayer {
            scaleX = 0.9f + 0.1f * entrance.value
            scaleY = 0.9f + 0.1f * entrance.value
            alpha = entrance.value.coerceIn(0f, 1f)
        }) {
            Line(stringResource(R.string.level_n, completedLevel))
            Title(stringResource(R.string.level_clear))
            Gap(16)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { index ->
                    val earned = index < stars
                    val starScale by animateFloatAsState(
                        targetValue = if (starsRevealed && earned) 1f else 0.4f,
                        animationSpec = if (reducedMotion) snap() else keyframes {
                            durationMillis = 450
                            1.35f at 220
                            1f at 450
                        },
                        label = "star$index"
                    )
                    Icon(
                        imageVector = LuxuryIcons.Star,
                        contentDescription = stringResource(if (earned) R.string.cd_star_earned else R.string.cd_star_not_earned),
                        tint = if (earned) accent else SoapColors.PillStroke,
                        modifier = Modifier.size(38.dp).graphicsLayer { scaleX = starScale; scaleY = starScale }
                    )
                }
            }
            Gap(16)
            val shown by animateIntAsState(
                targetValue = score,
                animationSpec = if (reducedMotion) snap() else tween(900),
                label = "scoreCountUp"
            )
            Text("$shown", color = SoapColors.TextPrimary, fontSize = 40.sp, fontWeight = FontWeight.Light)
            Line(stringResource(R.string.best_n, highScore))
            if (milestoneCoins > 0) {
                Gap()
                Line(stringResource(R.string.plus_coins, milestoneCoins), color = accent, size = 17)
            }
            if (unlockedNextLevel) {
                Gap(6)
                Line(stringResource(R.string.level_unlocked, nextLevel), color = accent)
            }
            Gap(24)
            SoapButton(stringResource(R.string.next_level_n, nextLevel), onNext, primary = true, accent = accent)
            if (onCoinBonus != null && adsRemaining > 0) {
                Gap()
                SoapButton(stringResource(R.string.coins_watch_video, 50), onCoinBonus)
            }
            Gap()
            SoapButton(stringResource(R.string.home), onHome)
        }
    }
}

/**
 * End of a Challenge run: time ran out, or all 20 levels are cleared ([won]).
 * Float never ends here (it has no end), so there is no Float/zen variant.
 */
@Composable
fun GameOverScreen(
    finalScore: Int,
    highScore: Int,
    isNewHighScore: Boolean,
    won: Boolean,
    coins: Int,
    accent: Color = SoapColors.Lamp,
    canContinueWithCoins: Boolean = false,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onContinue: (() -> Unit)? = null,
    onContinueWithCoins: (() -> Unit)? = null,
    onCoinBonus: (() -> Unit)? = null,
    adsRemaining: Int = 5
) {
    ResultBackdrop {
        SoapCard {
            if (won) {
                Title(stringResource(R.string.all_levels_cleared), color = accent)
                Line(stringResource(R.string.all_levels_cleared_sub, finalScore))
            } else {
                Title(stringResource(R.string.times_up))
                Line(stringResource(R.string.times_up_hint))
            }
            Gap(16)
            if (!won) {
                Text("$finalScore", color = SoapColors.TextPrimary, fontSize = 44.sp, fontWeight = FontWeight.Light)
                Line(
                    if (isNewHighScore) stringResource(R.string.new_best) else stringResource(R.string.best_n, highScore),
                    color = if (isNewHighScore) accent else SoapColors.TextSecondary
                )
                Line(stringResource(R.string.coins_n, coins))
            }
            Gap(24)
            SoapButton(stringResource(R.string.try_again), onRestart, primary = true, accent = accent)
            if (!won && onContinue != null && adsRemaining > 0) {
                Gap()
                SoapButton(stringResource(R.string.continue_watch_video), onContinue)
            }
            if (!won && canContinueWithCoins && onContinueWithCoins != null) {
                Gap()
                SoapButton(stringResource(R.string.continue_coins, EconomyConfig.CONTINUE_COST), onContinueWithCoins)
            }
            if (onCoinBonus != null && adsRemaining > 0) {
                Gap()
                SoapButton(stringResource(R.string.coins_watch_video, 50), onCoinBonus)
            }
            if (adsRemaining in 0..5) {
                Gap(6)
                Line(pluralStringResource(R.plurals.videos_left_today, adsRemaining, adsRemaining), size = 12)
            }
            Gap()
            SoapButton(stringResource(R.string.home), onHome)
        }
    }
}
