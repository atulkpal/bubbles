package com.ashwathai.bubbles.ui.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.ashwathai.bubbles.R
import com.ashwathai.bubbles.domain.model.Achievement
import com.ashwathai.bubbles.domain.model.BreathCycle
import com.ashwathai.bubbles.domain.model.BubbleType
import com.ashwathai.bubbles.domain.model.PopMessage
import com.ashwathai.bubbles.domain.model.PopWord
import com.ashwathai.bubbles.domain.model.PowerUpType

/**
 * Turns text made by the game logic (which has no Android context) into the player's
 * language (V1.4_SPEC §2). Soap names are brand names and stay as they are.
 */
object UiText {

    private val achievementTitles = mapOf(
        "pops_100" to R.string.ach_pops_100, "pops_1000" to R.string.ach_pops_1000,
        "pops_10000" to R.string.ach_pops_10000, "combo_10" to R.string.ach_combo_10,
        "combo_25" to R.string.ach_combo_25, "combo_50" to R.string.ach_combo_50,
        "level_5" to R.string.ach_level_5, "level_20" to R.string.ach_level_20,
        "soap_1" to R.string.ach_soap_1, "soaps_all" to R.string.ach_soaps_all,
        "games_10" to R.string.ach_games_10, "days_7" to R.string.ach_days_7
    )
    private val achievementDescriptions = mapOf(
        "pops_100" to R.string.ach_pops_100_d, "pops_1000" to R.string.ach_pops_1000_d,
        "pops_10000" to R.string.ach_pops_10000_d, "combo_10" to R.string.ach_combo_10_d,
        "combo_25" to R.string.ach_combo_25_d, "combo_50" to R.string.ach_combo_50_d,
        "level_5" to R.string.ach_level_5_d, "level_20" to R.string.ach_level_20_d,
        "soap_1" to R.string.ach_soap_1_d, "soaps_all" to R.string.ach_soaps_all_d,
        "games_10" to R.string.ach_games_10_d, "days_7" to R.string.ach_days_7_d
    )

    /** Ids with a translation; a test checks every achievement is covered. */
    val translatedAchievementIds: Set<String> get() = achievementTitles.keys intersect achievementDescriptions.keys

    @Composable
    fun title(a: Achievement): String = achievementTitles[a.id]?.let { stringResource(it) } ?: a.title

    @Composable
    fun description(a: Achievement): String = achievementDescriptions[a.id]?.let { stringResource(it) } ?: a.description

    @Composable
    fun breathGuide(phase: BreathCycle.Phase): String = when (phase) {
        BreathCycle.Phase.INHALE -> stringResource(R.string.breath_in)
        BreathCycle.Phase.HOLD -> stringResource(R.string.breath_hold)
        BreathCycle.Phase.EXHALE -> stringResource(R.string.breath_out)
        BreathCycle.Phase.POP -> stringResource(R.string.breath_pop)
        BreathCycle.Phase.DONE -> ""
    }

    @StringRes
    fun powerUp(type: PowerUpType): Int = when (type) {
        PowerUpType.SLOW_MO -> R.string.pu_slow
        PowerUpType.FREEZE -> R.string.pu_freeze
        PowerUpType.MULTI_POP -> R.string.pu_multi
        PowerUpType.PRISM -> R.string.pu_prism
    }

    @StringRes
    private fun bubbleType(type: BubbleType): Int? = when (type) {
        BubbleType.BOMB -> R.string.type_bomb
        BubbleType.FROZEN -> R.string.type_frozen
        BubbleType.RAINBOW -> R.string.type_rainbow
        BubbleType.BOSS -> R.string.type_boss
        else -> null
    }

    /** The floating pop word in the player's language (English [PopMessage.text] if unknown). */
    @Composable
    fun pop(msg: PopMessage): String = when (msg.word) {
        PopWord.CRACK -> stringResource(R.string.pop_crack)
        PopWord.BOSS_HITS -> stringResource(R.string.pop_boss, msg.n)
        PopWord.BOSS_DOWN -> stringResource(R.string.pop_boss_down, msg.n)
        PopWord.CHAIN -> stringResource(R.string.pop_chain, msg.n, msg.n2)
        PopWord.COMBO -> stringResource(R.string.pop_combo, msg.n)
        PopWord.NEW_TYPE -> BubbleType.entries.getOrNull(msg.n)?.let(::bubbleType)
            ?.let { stringResource(R.string.pop_new_type, stringResource(it)) } ?: msg.text
        PopWord.PRAISE -> stringArrayResource(R.array.praise).getOrNull(msg.n) ?: msg.text
        null -> msg.text
    }
}
