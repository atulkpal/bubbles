package com.ashwathai.bubbles.data.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.ashwathai.bubbles.R
import com.ashwathai.bubbles.domain.model.AudioConfig
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryHaptics
import kotlin.random.Random

class SoundManager(private val context: Context) {

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(12)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val popSounds = IntArray(3) { -1 }
    private var bigPopSound: Int = -1
    private var splitSound: Int = -1
    private var powerUpSound: Int = -1
    private var levelUpSound: Int = -1
    private var gameOverSound: Int = -1
    private var comboSound: Int = -1
    private var bossSound: Int = -1
    private var crackSound: Int = -1
    private var coinSound: Int = -1
    private var clickSound: Int = -1
    private val soapPops = IntArray(5) { -1 }
    private var blowLoopSound: Int = -1
    private var blowReleaseSound: Int = -1
    private var blowStream: Int = 0
    private var soundsLoaded = 0
    private val totalSounds = 13

    var soundEnabled = true
        private set
    var hapticsEnabled = true
        private set
    var sfxVolume: Float = AudioConfig.DEFAULT_SFX_VOLUME
        private set

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        loadSounds()
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    fun setSfxVolume(volume: Float) {
        sfxVolume = AudioConfig.coerceVolume(volume)
    }

    private fun loadSounds() {
        soundPool.setOnLoadCompleteListener { _, soundId, status ->
            if (status == 0) {
                soundsLoaded++
            } else {
                Log.w("SoundManager", "Failed to load sound: $soundId")
            }
        }

        popSounds[0] = soundPool.load(context, R.raw.pop1, 1)
        popSounds[1] = soundPool.load(context, R.raw.pop2, 1)
        popSounds[2] = soundPool.load(context, R.raw.pop3, 1)
        bigPopSound = soundPool.load(context, R.raw.bigpop, 1)
        splitSound = soundPool.load(context, R.raw.split, 1)
        powerUpSound = soundPool.load(context, R.raw.powerup, 1)
        levelUpSound = soundPool.load(context, R.raw.levelup, 1)
        gameOverSound = soundPool.load(context, R.raw.gameover, 1)
        comboSound = soundPool.load(context, R.raw.combo, 1)
        bossSound = soundPool.load(context, R.raw.boss, 1)
        crackSound = soundPool.load(context, R.raw.crack, 1)
        coinSound = soundPool.load(context, R.raw.coin, 1)
        clickSound = soundPool.load(context, R.raw.click, 1)
        soapPops[0] = soundPool.load(context, R.raw.soap_pop1, 1)
        soapPops[1] = soundPool.load(context, R.raw.soap_pop2, 1)
        soapPops[2] = soundPool.load(context, R.raw.soap_pop3, 1)
        soapPops[3] = soundPool.load(context, R.raw.soap_pop4, 1)
        soapPops[4] = soundPool.load(context, R.raw.soap_pop5, 1)
        blowLoopSound = soundPool.load(context, R.raw.blow_loop, 1)
        blowReleaseSound = soundPool.load(context, R.raw.blow_release, 1)
    }

    /** Soft wet soap pop; [rate] comes from SoapPopPitch (size + pentatonic step). */
    fun playSoapPop(rate: Float) {
        val i = Random.nextInt(soapPops.size)
        com.ashwathai.bubbles.CaptureMode.log("POP", "sample=${i + 1} rate=$rate vol=0.9")
        play(soapPops[i], 0.9f, rate)
    }

    fun playPop() {
        val i = Random.nextInt(3)
        val rate = 0.9f + Random.nextFloat() * 0.25f
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=pop${i + 1} rate=$rate vol=1.0")
        play(popSounds[i], 1f, rate)
    }

    fun playBigPop() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=bigpop rate=0.7 vol=1")
        play(bigPopSound, 1f, 0.7f)
    }

    fun playSplit() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=split rate=1 vol=0.7")
        play(splitSound, 0.7f, 1f)
    }

    fun playPowerUp() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=powerup rate=1.2 vol=1")
        play(powerUpSound, 1f, 1.2f)
    }

    fun playCombo() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=combo rate=1.4 vol=1")
        play(comboSound, 1f, 1.4f)
    }

    fun playBoss() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=boss rate=0.6 vol=1")
        play(bossSound, 1f, 0.6f)
    }

    fun playCrack() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=crack rate=0.8 vol=0.8")
        play(crackSound, 0.8f, 0.8f)
    }

    fun playCoin() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=coin rate=1.6 vol=0.9")
        play(coinSound, 0.9f, 1.6f)
    }

    fun playLevelUp() {
        com.ashwathai.bubbles.CaptureMode.log("SFX", "file=levelup rate=1 vol=1")
        play(levelUpSound, 1f, 1f)
    }

    fun playGameOver() {
        play(gameOverSound, 1f, 1f)
    }

    fun playClick() {
        play(clickSound, 0.8f, 1f)
    }

    private fun play(soundId: Int, volume: Float, rate: Float) {
        if (!soundEnabled) return
        if (soundId != -1) {
            val v = (volume * sfxVolume).coerceIn(0f, 1f)
            soundPool.play(soundId, v, v, 1, 0, rate)
        }
    }

    fun vibratePop() {
        vibratePattern(LuxuryHaptics.PopPattern)
    }

    fun vibrateBigPop() {
        vibratePattern(LuxuryHaptics.BigPopPattern)
    }

    fun vibrateCombo() {
        vibratePattern(LuxuryHaptics.ComboPattern)
    }

    fun vibrateBossHit() {
        vibratePattern(LuxuryHaptics.BossHitPattern)
    }

    fun vibrateLevelUp() {
        vibratePattern(LuxuryHaptics.LevelUpPattern)
    }

    @Suppress("NOTHING_TO_INLINE")
    private inline fun vibratePattern(pattern: LongArray) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amplitudes = IntArray(pattern.size) { if (it % 2 == 0) VibrationEffect.DEFAULT_AMPLITUDE else 0 }
            v.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(pattern, -1)
        }
    }

    // ── Hold-to-blow: a breathy loop whose pitch rises as the bubble grows ──
    fun playBlowStart() {
        stopBlow()
        if (!soundEnabled || blowLoopSound == -1) return
        val v = (0.55f * sfxVolume).coerceIn(0f, 1f)
        com.ashwathai.bubbles.CaptureMode.log("BLOW_START")
        blowStream = soundPool.play(blowLoopSound, v, v, 1, -1, 0.8f)
    }

    /** [progress] 0..1 = how full the bubble is. */
    fun setBlowProgress(progress: Float) {
        if (blowStream != 0) soundPool.setRate(blowStream, 0.8f + 0.5f * progress.coerceIn(0f, 1f))
    }

    fun stopBlow() {
        if (blowStream != 0) {
            com.ashwathai.bubbles.CaptureMode.log("BLOW_STOP")
            soundPool.stop(blowStream)
            blowStream = 0
        }
    }

    fun playBlowRelease() {
        com.ashwathai.bubbles.CaptureMode.log("BLOW_RELEASE")
        play(blowReleaseSound, 0.8f, 1f)
    }

    fun release() {
        soundPool.release()
    }
}