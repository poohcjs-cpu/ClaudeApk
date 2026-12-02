package io.github.poohcjs.bungeoppang

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import io.github.poohcjs.bungeoppang.audio.Audio
import io.github.poohcjs.bungeoppang.data.Profiles
import io.github.poohcjs.bungeoppang.ui.screens.LocalProfiles
import io.github.poohcjs.bungeoppang.ui.screens.ProfileHost
import io.github.poohcjs.bungeoppang.ui.screens.StudentsScreen
import io.github.poohcjs.bungeoppang.ui.screens.WhoScreen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.poohcjs.bungeoppang.ui.App
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.LocalAudio
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Look
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

class MainActivity : ComponentActivity() {
    private var audio: Audio? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val a = Audio(this).also { audio = it }
        // 학생마다 기록을 따로 (학생이 한 명이면 예전처럼)
        val host = ProfileHost(Profiles(this), a)
        host.store.settings.let { s -> a.sfxOn = s.sfx; a.musicOn = s.music; Look.textScale = if (s.bigText) Look.BIG else 1f }
        a.startMusic()
        // 화면 이동(테스트용): 처음 보여 줄 화면
        val start = intent?.getStringExtra("route") ?: "home"
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = C.Red, background = C.Cream, surface = C.Paper)) {
                val d = LocalDensity.current
                CompositionLocalProvider(
                    LocalProfiles provides host, LocalStore provides host.store, LocalAudio provides a,
                    LocalDensity provides Density(d.density, d.fontScale * Look.textScale),
                ) {
                    var manage by remember { mutableStateOf(false) }
                    when {
                        manage -> StudentsScreen(host) { manage = false }
                        host.picking -> WhoScreen(host) { manage = true }
                        // 학생이 바뀌면 화면 흐름을 처음부터
                        else -> key(host.store) { App(start) }
                    }
                }
            }
        }
    }

    override fun onResume() { super.onResume(); audio?.onForeground(true) }
    override fun onPause() { audio?.onForeground(false); super.onPause() }
    override fun onDestroy() { audio?.release(); audio = null; super.onDestroy() }
}
