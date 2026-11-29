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

/** 배경 음악: 화면마다 알맞게 (가게 · 생각하는 놀이 · 신나는 놀이) */
enum class Track(val res: Int, val volume: Float) {
    HOME(R.raw.bgm_home, 0.42f),
    PLAY(R.raw.bgm_play, 0.26f),
    RUSH(R.raw.bgm_rush, 0.36f),
}

enum class Sfx(val res: Int) {
    TAP(R.raw.sfx_tap), CORRECT(R.raw.sfx_correct), OOPS(R.raw.sfx_oops), COIN(R.raw.sfx_coin), STAR(R.raw.sfx_star),
    POP(R.raw.sfx_pop), POUR(R.raw.sfx_pour), SIZZLE(R.raw.sfx_sizzle), FLIP(R.raw.sfx_flip), LEVEL_UP(R.raw.sfx_levelup), BELL(R.raw.sfx_bell),
    TICK(R.raw.sfx_tick),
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
    private var track: Track = Track.HOME
    /** 목소리로 읽는 동안 음악을 줄인다 */
    private var ducked = false
    /** 속으로 세는 동안은 음악을 멈춘 듯 줄인다 (박자에 기대지 않고 스스로 세게) */
    private var held = false
    private var fade = 1f
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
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
                    t.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(id: String?) { main.post { ducked = true; applyVolume() } }
                        override fun onDone(id: String?) { main.post { ducked = false; applyVolume() } }
                        @Deprecated("old API") override fun onError(id: String?) { main.post { ducked = false; applyVolume() } }
                    })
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

    fun hold(on: Boolean) {
        if (held == on) return
        held = on
        applyVolume()
    }

    private fun applyVolume() {
        val v = if (held) 0f else track.volume * fade * (if (ducked) 0.35f else 1f)
        runCatching { music?.setVolume(v, v) }
    }

    fun startMusic() {
        if (music == null) music = runCatching { MediaPlayer.create(context, track.res)?.apply { isLooping = true } }.getOrNull()
        applyVolume()
        if (musicOn && foreground) runCatching { if (music?.isPlaying != true) music?.start() }
    }

    /** 줄어들고 있는 이전 곡들 (곡을 빨리 바꿔도 남지 않게) */
    private val fading = ArrayList<MediaPlayer>()

    /** 곡 바꾸기: 지금 곡을 살며시 줄이고 새 곡을 살며시 키운다 */
    fun setTrack(t: Track) {
        if (t == track && music != null) return
        main.removeCallbacksAndMessages(FADE)
        fading.forEach { runCatching { it.release() } }; fading.clear()
        val old = music
        val oldVol = track.volume
        track = t
        music = null
        val now = android.os.SystemClock.uptimeMillis()
        if (old != null) {
            fading += old
            for (k in 1..8) main.postAtTime({ runCatching { val v = oldVol * (1 - k / 8f); old.setVolume(v, v) } }, FADE, now + k * 50L)
            main.postAtTime({ runCatching { old.release() }; fading.remove(old) }, FADE, now + 460L)
        }
        fade = 0f
        startMusic()
        for (k in 1..10) main.postAtTime({ fade = k / 10f; applyVolume() }, FADE, now + 300L + k * 60L)
    }

    private fun pauseMusic() { runCatching { if (music?.isPlaying == true) music?.pause() } }
    private fun resumeMusic() { if (foreground) startMusic() }

    fun onForeground(fg: Boolean) {
        foreground = fg
        if (fg) resumeMusic() else { pauseMusic(); tts?.stop() }
    }

    private val FADE = Any()

    fun release() {
        main.removeCallbacksAndMessages(null)
        fading.forEach { runCatching { it.release() } }; fading.clear()
        runCatching { music?.release() }; music = null
        runCatching { tts?.shutdown() }; tts = null
        pool.release()
    }
}
