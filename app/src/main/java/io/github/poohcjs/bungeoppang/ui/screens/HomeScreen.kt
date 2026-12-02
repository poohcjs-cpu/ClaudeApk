package io.github.poohcjs.bungeoppang.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import io.github.poohcjs.bungeoppang.ui.art.drawSeasonFall
import io.github.poohcjs.bungeoppang.ui.art.drawSticker
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Slot
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.CoinPill
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Mascot
import io.github.poohcjs.bungeoppang.ui.Pill
import io.github.poohcjs.bungeoppang.ui.RoundButton
import io.github.poohcjs.bungeoppang.ui.SpeechBubble
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.StallLayout
import io.github.poohcjs.bungeoppang.ui.art.StallScene
import io.github.poohcjs.bungeoppang.ui.art.drawAnimal
import io.github.poohcjs.bungeoppang.ui.art.drawFish
import io.github.poohcjs.bungeoppang.ui.iconGear
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.launch

/** 흐르는 시간 (초): 그림 움직임용 */
@Composable
fun rememberClock(): Float {
    var t by remember { mutableFloatStateOf(3.2f) }
    LaunchedEffect(Unit) {
        if (io.github.poohcjs.bungeoppang.ui.Motion.still) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - start) / 1e9f }
    }
    return t
}

private fun greetingsFor(nick: String) = listOf(
    "어서 와요! 오늘도 맛있는 붕어빵을 팔아 볼까요?",
    "나는 $nick! 같이 붕어빵 가게를 꾸려요.",
    "천천히 해도 괜찮아요. 하나씩 해 봐요!",
    "기억하고, 생각하고, 셈하면 가게가 쑥쑥 커져요!",
    "붕어빵 냄새가 솔솔~ 손님이 기다려요!",
    "놀이 방법이 궁금하면 놀이 화면의 ? 단추를 눌러 봐요.",
)

@Composable
fun HomeScreen(onDay: () -> Unit, onMenu: () -> Unit, onShop: () -> Unit, onFriends: () -> Unit, onReport: () -> Unit, onSettings: () -> Unit, onStickers: () -> Unit = {}, onCalendar: () -> Unit = {}) {
    val store = LocalStore.current!!
    val keeper = store.keeper ?: io.github.poohcjs.bungeoppang.game.Keeper.GIRL
    val greetings = remember(keeper) { greetingsFor(keeper.nick) }
    val t = rememberClock()
    val play = sfx()
    var line by remember { mutableIntStateOf(0) }
    var face by remember { mutableIntStateOf(0) }
    val jump = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val W = maxWidth; val H = maxHeight
        StallScene(
            Modifier.fillMaxSize(), t, store.equipped(Slot.AWNING), store.equipped(Slot.LIGHTS), store.equipped(Slot.FRIEND),
            keeper = keeper, keeperFace = listOf(Face.HAPPY, Face.CHEER, Face.WOW)[face], hat = store.equipped(Slot.HAT), lift = jump.value,
            sign = store.equipped(Slot.SIGN),
        )
        // 계절 날림 (겨울 눈·봄 꽃잎·여름 반딧불·가을 낙엽)
        val month = remember { java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1 }
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawSeasonFall(month, t) }

        // 가게 주인 (계산대 뒤). 누르면 폴짝 뛰며 말한다
        val mw = W * 0.4f
        val mh = H * 0.2f
        Box(
            Modifier.offset(x = W * 0.5f - mw / 2, y = H * StallLayout.COUNTER_Y - mh)
                .size(mw, mh)
                .clickable(remember { MutableInteractionSource() }, null) {
                    line = (line + 1) % greetings.size
                    face = (face + 1) % 3
                    play(Sfx.POP)
                    scope.launch { jump.snapTo(0f); jump.animateTo(1f, spring(0.4f, Spring.StiffnessMedium)); jump.animateTo(0f, spring(0.5f, Spring.StiffnessMediumLow)) }
                },
        )

        // 위: 제목, 돈, 출석, 설정
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 돈·연속·도전은 넘치면 옆으로 밀어 보게 (글씨를 키워도 음악·설정 단추는 늘 보이게)
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    CoinPill(store.coins)
                    Spacer(Modifier.width(6.dp))
                    val streak = store.streak()
                    if (streak > 0) { Pill("${streak}일 연속", Color(0xCCE8455F), fontSize = 14.sp); Spacer(Modifier.width(5.dp)) }
                    WeeklyPill(onCalendar)
                }
                Spacer(Modifier.width(6.dp))
                io.github.poohcjs.bungeoppang.ui.MusicToggle(42.dp)
                Spacer(Modifier.width(6.dp))
                RoundButton(size = 42.dp, onClick = onSettings) { iconGear(C.InkSoft) }
            }
            Spacer(Modifier.height(4.dp))
            // 여럿이 쓰는 기기: "민지네 붕어빵 가게" (누르면 학생 바꾸기)
            val host = LocalProfiles.current?.takeIf { it.many }
            val title = host?.let { "${it.currentName}네 붕어빵 가게" } ?: "냠냠 붕어빵 가게"
            Text(
                title, style = jua(if (title.length <= 9) 34.sp else if (title.length <= 13) 28.sp else 24.sp, Color(0xFFFFF4D6)).copy(shadow = Shadow(Color(0x88000000), Offset(0f, 4f), 8f)),
                modifier = Modifier.fillMaxWidth().then(if (host != null) Modifier.clickable { play(Sfx.TAP); host.picking = true }.testTag("home:student") else Modifier),
                textAlign = TextAlign.Center, maxLines = 1,
            )
        }

        // 말풍선 (가게 안쪽 위)
        SpeechBubble(
            greetings[line], Modifier.offset(x = W * 0.12f, y = H * 0.33f).width(W * 0.76f), fontSize = 18.sp, tailDown = true,
            color = Color(0xF7FFFFFF),
        )

        // 아래: 단추들
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChunkyButton("${store.daysDone + 1}일째 장사 시작!", C.Red, Modifier.fillMaxWidth(), height = 70.dp, fontSize = 28.sp, sound = Sfx.BELL, onClick = onDay)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeTile("놀이 고르기", C.Sky, Modifier.weight(1f), onMenu) { drawFish(Offset(size.width * 0.08f, size.height * 0.2f), size.width * 0.84f, 1f) }
                HomeTile("가게 꾸미기", C.Purple, Modifier.weight(1f), onShop) { drawAwningIcon() }
                HomeTile("손님 도감", C.Mint, Modifier.weight(1f), onFriends) { drawAnimal(Animal.RABBIT, Offset(size.width / 2, size.height), size.height * 1.05f, Mood.HAPPY) }
                HomeTile("칭찬 스티커", C.Gold, Modifier.weight(1f), onStickers, badge = store.stickers.size.takeIf { it > 0 }?.toString()) {
                    inset((size.width - size.height) / 2, 0f) { drawSticker(io.github.poohcjs.bungeoppang.game.Sticker.FIRST_STAR, false) }
                }
            }
            Text(
                "선생님·보호자: 학습 기록 보기", style = jua(15.sp, Color(0xFF6B5A8A)),
                modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(50)).background(Color(0xB3FFFFFF))
                    .clickable { play(Sfx.TAP); onReport() }.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun HomeTile(label: String, color: Color, modifier: Modifier, onClick: () -> Unit, badge: String? = null, icon: DrawScope.() -> Unit) {
    val play = sfx()
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Color(0xF7FFFBF3))
                .border(3.dp, color, RoundedCornerShape(22.dp)).clickable { play(Sfx.TAP); onClick() }.padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(58.dp, 42.dp)) { icon() }
            Spacer(Modifier.height(3.dp))
            Text(label, style = jua(15.sp, color.let { C.run { it.darker(0.72f) } }), maxLines = 1)
        }
        badge?.let {
            Box(Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(50)).background(C.Red).padding(horizontal = 7.dp, vertical = 1.dp)) {
                Text(it, style = jua(13.sp, Color.White))
            }
        }
    }
}

private fun DrawScope.drawAwningIcon() {
    // 작은 가게: 빨강·하양 줄무늬 차양 + 나무 계산대 + 반짝 (꾸미기)
    val d = minOf(size.width, size.height * 1.1f)
    val ox = (size.width - d) / 2; val oy = (size.height - d / 1.1f) / 2
    fun p(x: Float, y: Float) = Offset(ox + x * d, oy + y * d)
    // 계산대
    drawRoundRect(Color(0xFFC98B4F), p(0.14f, 0.56f), androidx.compose.ui.geometry.Size(d * 0.72f, d * 0.3f), androidx.compose.ui.geometry.CornerRadius(d * 0.04f))
    drawRoundRect(Color(0xFF94592C), p(0.14f, 0.56f), androidx.compose.ui.geometry.Size(d * 0.72f, d * 0.3f), androidx.compose.ui.geometry.CornerRadius(d * 0.04f), style = androidx.compose.ui.graphics.drawscope.Stroke(d * 0.02f))
    drawRect(Color(0xFFE6B27A), p(0.1f, 0.52f), androidx.compose.ui.geometry.Size(d * 0.8f, d * 0.06f))
    for (x in listOf(0.18f, 0.78f)) drawRect(Color(0xFF8E5730), p(x, 0.2f), androidx.compose.ui.geometry.Size(d * 0.04f, d * 0.34f))
    // 차양
    val n = 5; val sw = 0.84f / n
    for (k in 0 until n) {
        val col = if (k % 2 == 0) Color(0xFFE8574B) else Color.White
        drawRect(col, p(0.08f + k * sw, 0.1f), androidx.compose.ui.geometry.Size(d * sw + 1f, d * 0.2f))
        drawArc(col, 0f, 180f, true, p(0.08f + k * sw, 0.22f), androidx.compose.ui.geometry.Size(d * sw, d * 0.14f))
        drawArc(Color(0x33000000), 0f, 180f, false, p(0.08f + k * sw, 0.22f), androidx.compose.ui.geometry.Size(d * sw, d * 0.14f), style = androidx.compose.ui.graphics.drawscope.Stroke(d * 0.012f))
    }
    drawRoundRect(Color(0xFFB8352B), p(0.06f, 0.06f), androidx.compose.ui.geometry.Size(d * 0.88f, d * 0.06f), androidx.compose.ui.geometry.CornerRadius(d * 0.03f))
    // 반짝
    val c = p(0.86f, 0.06f); val r = d * 0.1f
    drawPath(androidx.compose.ui.graphics.Path().apply {
        moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r); quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
    }, Color(0xFFFFC23D))
}
