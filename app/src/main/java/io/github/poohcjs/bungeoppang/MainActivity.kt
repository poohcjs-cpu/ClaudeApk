package io.github.poohcjs.bungeoppang

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import io.github.poohcjs.bungeoppang.audio.Audio
import io.github.poohcjs.bungeoppang.data.GameStore
import io.github.poohcjs.bungeoppang.ui.App
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.LocalAudio
import io.github.poohcjs.bungeoppang.ui.LocalStore

class MainActivity : ComponentActivity() {
    private var audio: Audio? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val store = GameStore(this)
        val a = Audio(this, store.settings.voiceEngine).also { audio = it }
        store.settings.let { s -> a.sfxOn = s.sfx; a.musicOn = s.music; a.voiceOn = s.voice; a.applyVoice(s.voiceEngine, s.voiceName, s.voiceRate, s.voicePitch) }
        a.startMusic()
        // 화면 이동(테스트용): 처음 보여 줄 화면
        val start = intent?.getStringExtra("route") ?: "home"
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = C.Red, background = C.Cream, surface = C.Paper)) {
                CompositionLocalProvider(LocalStore provides store, LocalAudio provides a) {
                    App(start)
                }
            }
        }
    }

    override fun onResume() { super.onResume(); audio?.onForeground(true) }
    override fun onPause() { audio?.onForeground(false); super.onPause() }
    override fun onDestroy() { audio?.release(); audio = null; super.onDestroy() }
}
