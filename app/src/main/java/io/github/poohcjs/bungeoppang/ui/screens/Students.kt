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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Audio
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.data.GameStore
import io.github.poohcjs.bungeoppang.data.Profile
import io.github.poohcjs.bungeoppang.data.Profiles
import io.github.poohcjs.bungeoppang.game.Keeper
import io.github.poohcjs.bungeoppang.game.Slot
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.KitchenBackdrop
import io.github.poohcjs.bungeoppang.ui.Mascot
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx

/**
 * 학생 바꾸기를 앱 전체에서 쓰게: 지금 학생의 기록(store), 학생 고르기 화면을 보일지.
 * 학생이 한 명이면 예전처럼 바로 집 화면으로 간다.
 */
class ProfileHost(val profiles: Profiles, private val audio: Audio?) {
    var store: GameStore by mutableStateOf(profiles.storeFor(profiles.current))
        private set
    var picking by mutableStateOf(profiles.list.size > 1)
    /** 학생 목록이 바뀌면 화면을 다시 그리게 */
    var version by mutableIntStateOf(0)
        private set

    val currentName get() = profiles.name(profiles.current)
    val many get() = profiles.list.size > 1

    fun choose(id: String) {
        profiles.current = id
        store = profiles.storeFor(id)
        store.settings.let { s -> audio?.sfxOn = s.sfx; audio?.musicOn = s.music; io.github.poohcjs.bungeoppang.ui.Look.textScale = if (s.bigText) io.github.poohcjs.bungeoppang.ui.Look.BIG else 1f }
        picking = false
        version++
    }

    fun add(name: String): Profile = profiles.add(name).also { version++ }
    fun rename(id: String, name: String) { profiles.rename(id, name); version++ }
    fun remove(id: String) { val wasCurrent = id == profiles.current; if (profiles.remove(id)) { if (wasCurrent) choose(profiles.current); version++ } }
}

val LocalProfiles = staticCompositionLocalOf<ProfileHost?> { null }

/** 학생 카드의 그림: 그 학생이 고른 가게 주인 + 액세서리 */
@Composable
private fun StudentAvatar(store: GameStore, size: Int, cheer: Boolean = false) {
    Mascot(Modifier.size((size * 0.9f).dp, size.dp), if (cheer) Face.CHEER else Face.HAPPY, store.equipped(Slot.HAT), bounce = false, keeper = store.keeper ?: Keeper.GIRL)
}

/** 누가 장사할까요? (학생이 둘 이상일 때 앱을 켜면) */
@Composable
fun WhoScreen(host: ProfileHost, onManage: () -> Unit) {
    val play = sfx()
    var adding by remember { mutableStateOf(false) }
    val list = remember(host.version) { host.profiles.list }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Night1, C.Night2, Color(0xFF8A5A8E))))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(18.dp))
            Text("누가 장사할까요?", style = jua(32.sp, Color(0xFFFFF4D6)), textAlign = TextAlign.Center)
            Text("내 이름을 눌러요", style = jua(18.sp, Color(0xCCFFF4D6)))
            Spacer(Modifier.height(16.dp))
            (list.map { it as Profile? } + null).chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { p ->
                        if (p == null) {
                            // 새 학생
                            Column(
                                Modifier.weight(1f).height(196.dp).clip(RoundedCornerShape(26.dp)).background(Color(0x22FFFFFF))
                                    .border(3.dp, Color(0x88FFF4D6), RoundedCornerShape(26.dp)).clickable { play(Sfx.TAP); adding = true }.testTag("who:add"),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                Text("+", style = jua(56.sp, Color(0xFFFFF4D6)))
                                Text("새 학생", style = jua(22.sp, Color(0xFFFFF4D6)))
                            }
                        } else {
                            val st = remember(p.id, host.version) { host.profiles.storeFor(p.id) }
                            Column(
                                Modifier.weight(1f).height(196.dp).shadow(6.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp)).background(Color(0xF7FFFBF3))
                                    .border(3.dp, C.Gold, RoundedCornerShape(26.dp)).clickable { play(Sfx.BELL); host.choose(p.id) }.testTag("who:${p.name}").padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                StudentAvatar(st, 108)
                                Text(p.name, style = jua(24.sp), maxLines = 1)
                                Text(if (st.daysDone == 0) "처음이에요" else "${st.daysDone}일 장사했어요", style = jua(14.sp, C.InkSoft))
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("선생님: 학생 이름 바꾸기·지우기", style = jua(16.sp, Color(0xCCFFF4D6)),
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x22FFFFFF)).clickable { play(Sfx.TAP); onManage() }.padding(horizontal = 16.dp, vertical = 8.dp))
            Spacer(Modifier.height(24.dp))
        }
        if (adding) NameDialog("새 학생 이름", "", onCancel = { adding = false }) { name -> adding = false; val p = host.add(name); host.choose(p.id) }
    }
}

/** 학생 관리 (설정 · 학생 고르기 화면에서): 추가, 이름 바꾸기, 지우기, 바꾸기 */
@Composable
fun StudentsScreen(host: ProfileHost, onBack: () -> Unit) {
    val play = sfx()
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Profile?>(null) }
    var removing by remember { mutableStateOf<Profile?>(null) }
    val list = remember(host.version) { host.profiles.list }
    val current = remember(host.version) { host.profiles.current }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("학생 관리", onBack)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("한 기기를 여러 학생이 함께 써도 기록·단계·돈·가게 꾸미기가 학생마다 따로 저장돼요.", style = jua(16.sp, C.InkSoft))
                Spacer(Modifier.height(10.dp))
                list.forEach { p ->
                    val st = remember(p.id, host.version) { host.profiles.storeFor(p.id) }
                    val on = p.id == current
                    Panel(Modifier.fillMaxWidth().padding(vertical = 5.dp), color = if (on) Color(0xFFFFF4D6) else C.Paper, padding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StudentAvatar(st, 70, on)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, style = jua(23.sp))
                                    if (on) { Spacer(Modifier.width(6.dp)); Text("지금 학생", style = jua(13.sp, Color.White), modifier = Modifier.clip(RoundedCornerShape(50)).background(C.Mint).padding(horizontal = 8.dp, vertical = 2.dp)) }
                                }
                                Text("장사 ${st.daysDone}일 · 놀이 ${st.plays.size}판 · 스티커 ${st.stickers.size}개", style = jua(14.sp, C.InkSoft))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!on) ChunkyButton("이 학생으로", C.Mint, Modifier.weight(1f).testTag("student:use:${p.name}"), height = 46.dp, fontSize = 17.sp) { host.choose(p.id); onBack() }
                            ChunkyButton("이름 바꾸기", C.Sky, Modifier.weight(1f), height = 46.dp, fontSize = 17.sp) { renaming = p }
                            if (list.size > 1) ChunkyButton("지우기", C.Red, Modifier.weight(0.8f).testTag("student:del:${p.name}"), height = 46.dp, fontSize = 17.sp) { removing = p }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ChunkyButton("+ 학생 추가", C.Gold, Modifier.fillMaxWidth().testTag("student:add"), height = 58.dp, fontSize = 22.sp) { play(Sfx.TAP); adding = true }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (adding) NameDialog("새 학생 이름", "", onCancel = { adding = false }) { name -> adding = false; host.add(name) }
        renaming?.let { p -> NameDialog("이름 바꾸기", p.name, onCancel = { renaming = null }) { name -> renaming = null; host.rename(p.id, name) } }
        removing?.let { p ->
            Confirm("${p.name} 학생을 지울까요?", "이 학생의 놀이 기록·단계·돈·가게 꾸미기가 모두 지워지고 되돌릴 수 없어요.", "지우기",
                onCancel = { removing = null }) { removing = null; host.remove(p.id) }
        }
    }
}

/** 이름 넣기 (선생님이 입력) */
@Composable
private fun NameDialog(title: String, initial: String, onCancel: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), padding = 18.dp) {
            Text(title, style = jua(24.sp))
            Text("10글자까지 (예: 민지, 3반 하준)", style = jua(15.sp, C.InkSoft))
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                text, { text = it.take(10) }, Modifier.fillMaxWidth().testTag("name:input"), singleLine = true,
                textStyle = jua(22.sp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton("취소", Color(0xFFB9AFA3), Modifier.weight(1f), height = 54.dp, fontSize = 20.sp, onClick = onCancel)
                ChunkyButton("좋아요", C.Mint, Modifier.weight(1f).testTag("name:ok"), height = 54.dp, fontSize = 20.sp) { onOk(text) }
            }
        }
    }
}

@Composable
private fun Confirm(title: String, body: String, ok: String, onCancel: () -> Unit, onOk: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), padding = 18.dp) {
            Text(title, style = jua(23.sp))
            Spacer(Modifier.height(6.dp))
            Text(body, style = jua(16.sp, C.InkSoft))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton("취소", Color(0xFFB9AFA3), Modifier.weight(1f), height = 54.dp, fontSize = 20.sp, onClick = onCancel)
                ChunkyButton(ok, C.Red, Modifier.weight(1f).testTag("confirm:ok"), height = 54.dp, fontSize = 20.sp) { onOk() }
            }
        }
    }
}
