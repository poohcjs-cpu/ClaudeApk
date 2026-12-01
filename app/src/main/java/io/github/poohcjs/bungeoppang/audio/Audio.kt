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
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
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

/** 설정 화면에 보여 줄 목소리 하나 */
data class VoiceChoice(val name: String, val label: String, val detail: String)

/** 설정 화면에 보여 줄 읽기 엔진 하나 (Google 음성 서비스, 삼성 TTS 등) */
data class EngineChoice(val pkg: String, val label: String)

/**
 * 효과음·배경 음악·목소리 안내.
 * 목소리는 기기의 '글 읽어 주기(TTS)' 엔진으로 읽는다 (글을 읽기 어려운 학생도 놀 수 있게).
 * 기기에 있는 한국어 목소리 가운데 가장 자연스러운 것을 고르고, 글은 미리 말로 다듬어(KoreanSpeech) 문장마다 잠깐 쉬며 읽는다.
 */
class Audio(private val context: Context, engine: String = "") {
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
    private var enginePref = engine
    private var voicePref = ""
    private var rate = 0.95f
    private var pitch = 1f
    private var autoSwitched = false
    private var seq = 0
    @Volatile private var lastId = ""
    /** 목소리 목록이 바뀌면 설정 화면이 다시 그려지게 */
    var voiceVersion by mutableIntStateOf(0)
        private set
    private var foreground = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }.getOrNull()

    init {
        Sfx.entries.forEach { s -> runCatching { ids[s] = pool.load(context, s.res, 1) } }
        startTts()
    }

    // ── 목소리 ───────────────────────────────────────────────
    private fun startTts() {
        runCatching { tts?.shutdown() }
        tts = null; ttsReady = false
        runCatching {
            val listener = TextToSpeech.OnInitListener { status -> main.post { onInit(status) } }
            tts = if (enginePref.isNotEmpty()) TextToSpeech(context.applicationContext, listener, enginePref)
            else TextToSpeech(context.applicationContext, listener)
        }
    }

    private fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            // 고른 엔진을 지웠으면 기본 엔진으로
            if (enginePref.isNotEmpty()) { enginePref = ""; startTts() }
            return
        }
        val r = runCatching { t.setLanguage(Locale.KOREAN) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        // 처음(엔진을 고르지 않았을 때): 기본 엔진의 한국어 목소리가 '좋음'보다 낮고 Google 음성 서비스가 있으면 그쪽으로
        if (enginePref.isEmpty() && !autoSwitched) {
            val best = koreanVoices(t).firstOrNull()
            val hasGoogle = runCatching { t.engines.any { it.name == GOOGLE } }.getOrDefault(false)
            val isGoogle = runCatching { t.defaultEngine == GOOGLE }.getOrDefault(false)
            if (hasGoogle && !isGoogle && (!ttsReady || best == null || best.quality < Voice.QUALITY_HIGH)) {
                autoSwitched = true; enginePref = GOOGLE; startTts(); return
            }
        }
        t.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) { main.post { ducked = true; applyVolume() } }
            override fun onDone(id: String?) { if (id == lastId) main.post { ducked = false; applyVolume() } }
            @Deprecated("old API") override fun onError(id: String?) { if (id == lastId) main.post { ducked = false; applyVolume() } }
        })
        configure()
        voiceVersion++
        pending?.let { speak(it) }; pending = null
    }

    /** 이 엔진의 한국어 목소리: 기기에 깔린 것 먼저, 품질 높은 순 */
    private fun koreanVoices(t: TextToSpeech): List<Voice> =
        runCatching { t.voices }.getOrNull().orEmpty()
            .filter { it.locale.language == "ko" && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
            .sortedWith(compareBy<Voice>({ it.isNetworkConnectionRequired }, { -it.quality }, { it.name }))

    private fun configure() {
        val t = tts ?: return
        if (!ttsReady) return
        val list = koreanVoices(t)
        val v = list.firstOrNull { it.name == voicePref } ?: list.firstOrNull()
        if (v != null) runCatching { t.voice = v }
        t.setSpeechRate(rate)
        t.setPitch(pitch)
    }

    /** 설정을 목소리에 반영 (엔진이 바뀌면 다시 연결) */
    fun applyVoice(engine: String, voice: String, rateLevel: Int, pitchLevel: Int) {
        rate = listOf(0.82f, 0.95f, 1.08f)[rateLevel.coerceIn(0, 2)]
        pitch = listOf(0.92f, 1f, 1.1f)[pitchLevel.coerceIn(0, 2)]
        voicePref = voice
        if (engine.isNotEmpty() && engine != enginePref) { enginePref = engine; startTts() } else configure()
    }

    /** 지금 쓰는 엔진 */
    fun currentEngine(): String = enginePref.ifEmpty { runCatching { tts?.defaultEngine }.getOrNull().orEmpty() }

    /** 지금 쓰는 목소리 이름 */
    fun currentVoice(): String = runCatching { tts?.voice?.name }.getOrNull().orEmpty()

    fun engineChoices(): List<EngineChoice> =
        runCatching { tts?.engines }.getOrNull().orEmpty().map { EngineChoice(it.name, it.label?.toString() ?: it.name) }

    fun voiceChoices(): List<VoiceChoice> {
        val t = tts ?: return emptyList()
        if (!ttsReady) return emptyList()
        var other = 0
        return koreanVoices(t).map { v ->
            val code = Regex("ko-kr-x-([a-z]{3})").find(v.name.lowercase())?.groupValues?.get(1)
            val label = when (code) {
                "ism" -> "여자 목소리 1"; "kob" -> "여자 목소리 2"; "koc" -> "남자 목소리 1"; "kod" -> "남자 목소리 2"
                else -> if (v.name.lowercase().endsWith("language")) "기본 목소리" else "목소리 ${++other}"
            }
            val q = when { v.quality >= Voice.QUALITY_VERY_HIGH -> "아주 자연스러움"; v.quality >= Voice.QUALITY_HIGH -> "자연스러움"; else -> "보통" }
            VoiceChoice(v.name, label, q + if (v.isNetworkConnectionRequired) " · 인터넷 필요" else "")
        }.distinctBy { it.label }
    }

    /** 휴대폰의 '글 읽어 주기' 설정 화면 / 한국어 목소리 내려받기 */
    fun openSystemTtsSettings(): Boolean = runCatching {
        context.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    fun installVoiceData(): Boolean = runCatching {
        context.startActivity(android.content.Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(currentEngine().ifEmpty { null })
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    fun play(s: Sfx, volume: Float = 1f) {
        if (!sfxOn) return
        ids[s]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }

    /** 맞았을 때 살짝 '톡' (진동 모터가 있으면) */
    fun buzz(ms: Long = 18) {
        if (!sfxOn) return
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(ms, 80)) }
    }

    /** 말하기: 말로 다듬고(우리말 수·셈 기호) 문장마다 살짝 쉬며 읽는다. force: 목소리를 꺼 두어도 (설정의 '들어 보기') */
    fun speak(text: String, force: Boolean = false) {
        if (!voiceOn && !force) return
        val t = tts
        if (t == null || !ttsReady) { pending = text; return }
        val parts = KoreanSpeech.sentences(KoreanSpeech.normalize(text))
        if (parts.isEmpty()) return
        seq++
        lastId = "say$seq-${parts.lastIndex}"
        parts.forEachIndexed { i, p ->
            if (i > 0) t.playSilentUtterance(170, TextToSpeech.QUEUE_ADD, "gap$seq-$i")
            t.speak(p, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "say$seq-$i")
        }
    }

    fun stopVoice() { tts?.stop(); ducked = false; applyVolume() }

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

    companion object { const val GOOGLE = "com.google.android.tts" }

    fun release() {
        main.removeCallbacksAndMessages(null)
        fading.forEach { runCatching { it.release() } }; fading.clear()
        runCatching { music?.release() }; music = null
        runCatching { tts?.shutdown() }; tts = null
        pool.release()
    }
}
