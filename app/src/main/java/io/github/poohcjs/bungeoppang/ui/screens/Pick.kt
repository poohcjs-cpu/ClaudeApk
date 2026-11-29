package io.github.poohcjs.bungeoppang.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Keeper
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Mascot
import io.github.poohcjs.bungeoppang.ui.SpeechBubble
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx

/** 함께 가게를 할 친구 고르기 (처음 한 번, 설정에서 바꿀 수 있다) */
@Composable
fun PickScreen(first: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    val store = LocalStore.current!!
    var picked by remember { mutableStateOf(store.keeper ?: Keeper.GIRL) }
    val talk = say()
    val play = sfx()
    val hello = "안녕! 나는 ${picked.nick}${if (io.github.poohcjs.bungeoppang.game.hasBatchim(picked.nick)) "이" else ""}야. 같이 붕어빵 가게를 해 보자!"
    LaunchedEffect(picked) { talk(if (first && picked == (store.keeper ?: Keeper.GIRL)) "누구와 함께 가게를 할까요? 마음에 드는 친구를 골라요." else hello) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Night1, C.Night2, Color(0xFF8A5A8E))))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!first) Row(Modifier.fillMaxWidth()) { TopBar("캐릭터 바꾸기", onBack) }
            Text("누구와 함께 가게를 할까요?", style = jua(30.sp, Color(0xFFFFF4D6)), textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            // 고른 친구 크게
            Box(
                Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(30.dp))
                    .background(Brush.radialGradient(listOf(Color(0x66FFC46B), Color(0x00FFC46B)))),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Mascot(Modifier.size(190.dp, 210.dp), Face.CHEER, keeper = picked)
                SpeechBubble(hello, Modifier.align(Alignment.TopCenter).padding(horizontal = 24.dp), fontSize = 18.sp, tailDown = true)
            }
            Spacer(Modifier.height(10.dp))
            Keeper.entries.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { k ->
                        val on = k == picked
                        Column(
                            Modifier.weight(1f).testTag("keeper:${k.name}").shadow(if (on) 10.dp else 3.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                                .background(if (on) Color(0xFFFFF4D6) else Color(0xF2FFFBF3))
                                .border(if (on) 4.dp else 2.dp, if (on) C.Gold else C.Line, RoundedCornerShape(24.dp))
                                .clickable { picked = k; play(Sfx.POP) }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Mascot(Modifier.size(84.dp, 92.dp), if (on) Face.CHEER else Face.HAPPY, bounce = on, keeper = k)
                            Spacer(Modifier.height(4.dp))
                            Text(k.nick, style = jua(21.sp))
                            Text(k.label, style = jua(14.sp, C.InkSoft))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            ChunkyButton("${picked.nick}${if (io.github.poohcjs.bungeoppang.game.hasBatchim(picked.nick)) "이" else ""}와 함께할래요!",
                C.Red, Modifier.fillMaxWidth(), height = 68.dp, fontSize = 26.sp, sound = Sfx.LEVEL_UP) {
                store.keeper = picked; onDone()
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
