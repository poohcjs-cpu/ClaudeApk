package io.github.poohcjs.bungeoppang.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import io.github.poohcjs.bungeoppang.R
import java.util.Locale

enum class Sfx(val res: Int) {
    TAP(R.raw.sfx_tap), CORRECT(R.raw.sfx_correct), OOPS(R.raw.sfx_oops), COIN(R.raw.sfx_coin), STAR(R.raw.sfx_star),
    POP(R.raw.sfx_pop), POUR(R.raw.sfx_pour), SIZZLE(R.raw.sfx_sizzle), FLIP(R.raw.sfx_flip), LEVEL_UP(R.raw.sfx_levelup), BELL(R.raw.sfx_bell),
}

/**
 * 효과음·배경 음악·목소리 안내.
 * 목소리는 기기의 '글 읽어 주기(TTS)' 엔진으로 읽는다 (글을 읽기 어려운 학생도 놀 수 있게).
 */
class Audio(private val context: Context) {
    var sfxOn = true
    var musicOn = true
        set(v) { field = v; if (v) resumeMusic() else pauseMusic() }
    var voiceOn = true
        set(v) { field = v; if (!v) tts?.stop() }

    private val pool: SoundPool = SoundPool.Builder().setMaxStreams(6)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val ids = HashMap<Sfx, Int>()
    private var music: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pending: String? = null
    private var foreground = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }.getOrNull()

    init {
        Sfx.entries.forEach { s -> runCatching { ids[s] = pool.load(context, s.res, 1) } }
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val t = tts ?: return@TextToSpeech
                    val r = t.setLanguage(Locale.KOREAN)
                    ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                    t.setSpeechRate(0.92f)   // 또박또박
                    t.setPitch(1.08f)
                    pending?.let { speak(it) }; pending = null
                }
            }
        }
    }

    fun play(s: Sfx, volume: Float = 1f) {
        if (!sfxOn) return
        ids[s]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }

    /** 맞았을 때 살짝 '톡' (진동 모터가 있으면) */
    fun buzz(ms: Long = 18) {
        if (!sfxOn) return
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(ms, 80)) }
    }

    fun speak(text: String) {
        if (!voiceOn) return
        val t = tts
        if (t == null || !ttsReady) { pending = text; return }
        // 그림 글자(이모지)는 읽지 않게
        val clean = text.replace(Regex("[\\p{So}\\p{Cn}]"), " ").replace("×", " ").trim()
        t.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "say")
    }

    fun stopVoice() { tts?.stop() }

    fun startMusic() {
        if (music == null) music = runCatching { MediaPlayer.create(context, R.raw.bgm_stall)?.apply { isLooping = true; setVolume(0.32f, 0.32f) } }.getOrNull()
        if (musicOn && foreground) runCatching { music?.start() }
    }

    private fun pauseMusic() { runCatching { if (music?.isPlaying == true) music?.pause() } }
    private fun resumeMusic() { if (foreground) startMusic() }

    fun onForeground(fg: Boolean) {
        foreground = fg
        if (fg) resumeMusic() else { pauseMusic(); tts?.stop() }
    }

    fun release() {
        runCatching { music?.release() }; music = null
        runCatching { tts?.shutdown() }; tts = null
        pool.release()
    }
}
