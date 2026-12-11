package com.ashwathai.bubbles.ui.settings

import androidx.compose.ui.res.stringResource
import com.ashwathai.bubbles.R
import com.ashwathai.bubbles.ui.text.UiText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import com.ashwathai.bubbles.APP_VERSION
import com.ashwathai.bubbles.openUrl
import com.ashwathai.bubbles.domain.model.Achievement
import com.ashwathai.bubbles.domain.model.Achievements
import com.ashwathai.bubbles.domain.model.BubbleSkin
import com.ashwathai.bubbles.domain.model.BubbleSkins
import com.ashwathai.bubbles.domain.model.BubbleThemes
import com.ashwathai.bubbles.domain.model.EconomyConfig
import com.ashwathai.bubbles.domain.model.EconomyState
import com.ashwathai.bubbles.domain.model.MusicCredit
import com.ashwathai.bubbles.domain.model.MusicTrack
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.ashwathai.bubbles.domain.model.ThemePalette
import com.ashwathai.bubbles.ui.theme.luxury.GlassSurface
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryButton
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryColors
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryIcons
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryMotion
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryRadius
import com.ashwathai.bubbles.ui.theme.luxury.LuxurySectionTitle
import com.ashwathai.bubbles.ui.theme.luxury.LuxurySlider
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryToggle
import com.ashwathai.bubbles.ui.theme.luxury.LuxurySpacing
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryTypography

@Composable
fun SettingsScreen(
    theme: ThemePalette,
    economy: EconomyState,
    soundEnabled: Boolean,
    musicEnabled: Boolean = true,
    sfxVolume: Float = 1f,
    musicVolume: Float = 0.35f,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    adsRemoved: Boolean,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit = {},
    onSfxVolumeChange: (Float) -> Unit = {},
    onMusicVolumeChange: (Float) -> Unit = {},
    floatMusic: MusicTrack = MusicTrack.DEFAULT_FLOAT,
    onSelectFloatMusic: (MusicTrack) -> Unit = {},
    onToggleHaptics: () -> Unit,
    onToggleReducedMotion: () -> Unit,
    onClose: () -> Unit,
    onRemoveAds: (() -> Unit)? = null,
    personalisedAds: Boolean = true,
    onTogglePersonalisedAds: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Solid night-room backdrop: nothing from the screen underneath bleeds through.
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(com.ashwathai.bubbles.ui.theme.soap.SoapColors.NightTop, com.ashwathai.bubbles.ui.theme.soap.SoapColors.NightBottom)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(shape = RoundedCornerShape(LuxuryRadius.XL),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_scroll")
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.settings_title).uppercase(),
                        style = LuxuryTypography.DisplaySmall,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    GlassSurface(
                        shape = RoundedCornerShape(LuxuryRadius.Pill),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.close_settings),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(LuxurySpacing.SM))
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.Pill),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = LuxuryIcons.Coin,
                            contentDescription = null,
                            tint = LuxuryColors.Gold400,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.coins_pill, economy.coins),
                            style = LuxuryTypography.LabelLarge,
                            color = LuxuryColors.Gold400
                        )
                    }
                }
                Spacer(modifier = Modifier.height(LuxurySpacing.MD))

                LuxurySectionTitle(stringResource(R.string.audio_haptics), LuxuryIcons.Volume)
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.MD)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        LuxuryToggle(stringResource(R.string.sound), soundEnabled, onToggleSound)
                        LuxuryToggle(stringResource(R.string.music), musicEnabled, onToggleMusic)
                        LuxurySlider(
                            label = stringResource(R.string.effects_volume),
                            value = sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            testTag = "sfx_volume_slider"
                        )
                        LuxurySlider(
                            label = stringResource(R.string.music_volume),
                            value = musicVolume,
                            onValueChange = onMusicVolumeChange,
                            testTag = "music_volume_slider"
                        )
                        LuxuryToggle(stringResource(R.string.haptics), hapticsEnabled, onToggleHaptics)
                        LuxuryToggle(stringResource(R.string.reduced_motion), reducedMotion, onToggleReducedMotion)
                    }
                }

                // ── Float music (1.5) ──
                Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                LuxurySectionTitle(stringResource(R.string.float_music), LuxuryIcons.Volume)
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.MD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        FloatMusicPicker(floatMusic, onSelectFloatMusic)
                        Spacer(modifier = Modifier.height(LuxurySpacing.SM))
                        Text(
                            stringResource(R.string.float_music_help),
                            style = LuxuryTypography.BodySmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }

                // ── Remove Ads ──
                if (!adsRemoved && onRemoveAds != null) {
                    Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                    LuxurySectionTitle(stringResource(R.string.premium), LuxuryIcons.Sparkle)
                    GlassSurface(
                        shape = RoundedCornerShape(LuxuryRadius.MD),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                stringResource(R.string.supporter_pack),
                                style = LuxuryTypography.HeadlineSmall,
                                color = LuxuryColors.Gold400
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.supporter_pack_body),
                                style = LuxuryTypography.BodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(LuxurySpacing.SM))
                            LuxuryButton(
                                text = stringResource(R.string.become_supporter).uppercase(),
                                onClick = onRemoveAds,
                                modifier = Modifier.fillMaxWidth(),
                                icon = LuxuryIcons.Sparkle,
                                height = 48.dp
                            )
                        }
                    }
                }
                if (adsRemoved) {
                    Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                    LuxurySectionTitle(stringResource(R.string.premium), LuxuryIcons.Sparkle)
                    GlassSurface(
                        shape = RoundedCornerShape(LuxuryRadius.MD),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LuxuryColors.Gold400,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.supporter_thanks),
                                style = LuxuryTypography.BodyLarge,
                                color = LuxuryColors.Gold400
                            )
                        }
                    }
                }

                // ── Ad privacy (V1.4_SPEC §1): everyone can change it, any time ──
                if (onTogglePersonalisedAds != null) {
                    Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                    LuxurySectionTitle(stringResource(R.string.privacy), LuxuryIcons.Lotus)
                    GlassSurface(
                        shape = RoundedCornerShape(LuxuryRadius.MD),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            LuxuryToggle(stringResource(R.string.personalised_ads), personalisedAds, onTogglePersonalisedAds)
                            Text(
                                stringResource(R.string.personalised_ads_help),
                                style = LuxuryTypography.BodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                LuxurySectionTitle(stringResource(R.string.achievements), LuxuryIcons.Star)
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.MD)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            stringResource(R.string.achievements_count, economy.unlockedAchievements.size, Achievements.all.size),
                            style = LuxuryTypography.LabelMedium,
                            color = LuxuryColors.Gold400
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Achievements.all.forEach { achievement ->
                            AchievementRow(
                                achievement = achievement,
                                unlocked = achievement.id in economy.unlockedAchievements
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                LuxurySectionTitle(stringResource(R.string.stats), LuxuryIcons.Chart)
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.MD)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        StatRow(stringResource(R.string.stat_lifetime_pops), "${economy.lifetimePops}")
                        StatRow(stringResource(R.string.stat_best_combo), "x${economy.maxCombo}")
                        StatRow(stringResource(R.string.stat_games_played), "${economy.gamesPlayed}")
                        StatRow(stringResource(R.string.stat_days), "${economy.daysPlayed}")
                        StatRow(stringResource(R.string.stat_soaps), "${economy.unlockedSoaps.size}")
                    }
                }

                Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                LuxurySectionTitle(stringResource(R.string.about), LuxuryIcons.Lotus)
                GlassSurface(
                    shape = RoundedCornerShape(LuxuryRadius.MD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Hushpop",
                            style = LuxuryTypography.HeadlineSmall,
                            color = Color.White
                        )
                        Text(
                            "v$APP_VERSION",
                            style = LuxuryTypography.LabelMedium,
                            color = LuxuryColors.Gold300
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.about_tagline),
                            style = LuxuryTypography.BodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(LuxurySpacing.SM))
                        Text(
                            stringResource(R.string.copyright),
                            style = LuxuryTypography.LabelSmall,
                            color = Color.White.copy(alpha = 0.55f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(LuxurySpacing.SM))
                        Row(horizontalArrangement = Arrangement.spacedBy(LuxurySpacing.SM)) {
                            AboutLinkChip(stringResource(R.string.about).uppercase(), "https://bubbles.ashwathai.online/about.html")
                            AboutLinkChip(stringResource(R.string.privacy).uppercase(), "https://bubbles.ashwathai.online/privacy.html")
                            AboutLinkChip(stringResource(R.string.link_delete_data).uppercase(), "https://bubbles.ashwathai.online/data-deletion.html")
                        }
                        Spacer(modifier = Modifier.height(LuxurySpacing.MD))
                        MusicCredits()
                    }
                }
            }
        }
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = LuxuryTypography.BodyMedium, color = Color.White.copy(alpha = 0.7f))
        Text(value, style = LuxuryTypography.BodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun AchievementRow(achievement: Achievement, unlocked: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassSurface(
            shape = RoundedCornerShape(LuxuryRadius.Pill),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = LuxuryIcons.Star,
                    contentDescription = stringResource(R.string.cd_unlocked).takeIf { unlocked } ?: stringResource(R.string.cd_locked),
                    tint = if (unlocked) LuxuryColors.Gold400 else Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (unlocked) UiText.title(achievement) else "?",
                style = LuxuryTypography.BodyLarge,
                color = if (unlocked) Color.White else Color.White.copy(alpha = 0.45f)
            )
            Text(
                text = if (unlocked) UiText.description(achievement) else stringResource(R.string.keep_playing_reveal),
                style = LuxuryTypography.BodySmall,
                color = Color.White.copy(alpha = 0.55f)
            )
        }
        if (unlocked) {
            Text(
                text = "+${achievement.rewardCoins}",
                style = LuxuryTypography.LabelMedium,
                color = LuxuryColors.Gold400
            )
        }
    }
}

@Composable
private fun AboutLinkChip(label: String, url: String) {
    val context = LocalContext.current
    GlassSurface(shape = RoundedCornerShape(LuxuryRadius.Pill)) {
        Box(
            modifier = Modifier
                .clickable(onClickLabel = label) { openUrl(context, url) }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                label,
                style = LuxuryTypography.LabelMedium,
                color = LuxuryColors.Gold300
            )
        }
    }
}

/** Display name for a Float track: ours are translated, songs keep their own titles. */
@Composable
fun trackLabel(track: MusicTrack): String = when (track) {
    MusicTrack.LOFI -> stringResource(R.string.track_lofi)
    MusicTrack.HOUSE -> stringResource(R.string.track_house)
    MusicTrack.CALM -> stringResource(R.string.track_calm)
    else -> track.credit?.title ?: track.name
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FloatMusicPicker(current: MusicTrack, onSelect: (MusicTrack) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LuxurySpacing.SM),
        verticalArrangement = Arrangement.spacedBy(LuxurySpacing.SM),
        modifier = Modifier.fillMaxWidth()
    ) {
        MusicTrack.floatChoices.forEach { track ->
            val on = track == current
            val label = trackLabel(track)
            val cd = if (on) stringResource(R.string.cd_track_selected, label) else label
            Box(
                modifier = Modifier
                    .testTag("music_${track.name}")
                    .border(
                        width = if (on) 1.5.dp else 1.dp,
                        color = if (on) LuxuryColors.Gold400 else Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(LuxuryRadius.Pill)
                    )
                    .background(
                        if (on) LuxuryColors.Gold400.copy(alpha = 0.16f) else Color.Transparent,
                        RoundedCornerShape(LuxuryRadius.Pill)
                    )
                    .clickable(role = Role.RadioButton, onClickLabel = label) { onSelect(track) }
                    .semantics { selected = on; contentDescription = cd }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    label,
                    style = LuxuryTypography.LabelLarge,
                    color = if (on) LuxuryColors.Gold300 else Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/** CC BY attribution: title, artist, licence; each line opens the song's page. */
@Composable
private fun MusicCredits() {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().testTag("music_credits")) {
        Text(stringResource(R.string.music_credits), style = LuxuryTypography.LabelLarge, color = Color.White)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            stringResource(R.string.music_credits_ours),
            style = LuxuryTypography.BodySmall,
            color = Color.White.copy(alpha = 0.6f)
        )
        MusicTrack.floatChoices.mapNotNull { it.credit }.forEach { c ->
            val line = stringResource(R.string.music_credit_line, c.title, c.artist)
            Text(
                line,
                style = LuxuryTypography.BodySmall,
                color = LuxuryColors.Gold300,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = line) { openUrl(context, c.url) }
                    .padding(vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        AboutLinkChip("${stringResource(R.string.license).uppercase()} · ${MusicCredit.LICENSE}", MusicCredit.LICENSE_URL)
    }
}
