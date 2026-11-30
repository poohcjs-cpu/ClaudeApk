package io.github.poohcjs.bungeoppang.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.SelfFeeling
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Sticker
import io.github.poohcjs.bungeoppang.game.howTo
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.KitchenBackdrop
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Mascot
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.drawConfetti
import io.github.poohcjs.bungeoppang.ui.art.drawSelfFace
import io.github.poohcjs.bungeoppang.ui.art.drawSticker
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ═══ 마음 날씨 ═══════════════════════════════════════════════
/** 기분 고르기 (얼굴 + 작은 날씨 7가지) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodPicker(question: String, picked: SelfFeeling?, onPick: (SelfFeeling) -> Unit) {
    val play = sfx()
    Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
        Text(question, style = jua(22.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp), maxItemsInEachRow = 4) {
            SelfFeeling.entries.forEach { f ->
                val on = f == picked
                Column(
                    Modifier.width(78.dp).testTag("mood:${f.name}").clip(RoundedCornerShape(20.dp))
                        .background(if (on) Color(0xFFFFF1D6) else Color.White)
                        .border(if (on) 3.dp else 1.5.dp, if (on) C.Gold else C.Line, RoundedCornerShape(20.dp))
                        .clickable { play(Sfx.TAP); onPick(f) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(54.dp)) { drawSelfFace(f) }
                    Text(f.label, style = jua(15.sp), textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}

// ═══ 숨 고르기 ═══════════════════════════════════════════════
/**
 * 붕어빵 반죽 숨쉬기: 반죽이 부풀 때 들이쉬고(4초), 가라앉을 때 내쉬어요(4초) × 3번.
 * 속상하거나 화날 때 스스로 마음을 가라앉히는 연습.
 */
@Composable
fun BreathOverlay(onDone: (finished: Boolean) -> Unit) {
    val talk = say()
    val grow = remember { Animatable(0f) }
    var phase by remember { mutableIntStateOf(0) }   // 0 준비, 1 들이쉬기, 2 내쉬기, 3 끝
    var count by remember { mutableIntStateOf(0) }
    var cycle by remember { mutableIntStateOf(0) }
    val cycles = 3
    LaunchedEffect(Unit) {
        talk("붕어빵 반죽처럼 숨을 쉬어 봐요. 반죽이 부풀면 코로 들이쉬고, 가라앉으면 입으로 후 내쉬어요.")
        if (Motion.still) { phase = 1; grow.snapTo(0.6f); count = 3; return@LaunchedEffect }
        delay(5500)
        repeat(cycles) { k ->
            cycle = k + 1
            phase = 1; talk("들이쉬고")
            launch { for (n in 1..4) { count = n; delay(1000) } }
            grow.animateTo(1f, tween(4000, easing = FastOutSlowInEasing))
            phase = 2; talk("내쉬고")
            grow.animateTo(0f, tween(4000, easing = FastOutSlowInEasing))
        }
        phase = 3
        talk("잘했어요! 마음이 조금 편안해졌나요?")
    }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2B3A6E), Color(0xFF5A4B8C), Color(0xFFC97A8A))))
            .clickable(remember { MutableInteractionSource() }, null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("숨 고르기", style = jua(34.sp, Color.White))
            Text(
                when (phase) { 0 -> "반죽이 부풀면 들이쉬고, 가라앉으면 내쉬어요"; 1 -> "코로 들이쉬어요"; 2 -> "입으로 후— 내쉬어요"; else -> "잘했어요!" },
                style = jua(22.sp, Color(0xFFFFE9B5)), textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Canvas(Modifier.size(260.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                val g = grow.value
                val r = size.minDimension * (0.22f + 0.2f * g)
                // 은은한 빛
                drawCircle(Brush.radialGradient(listOf(Color(0x66FFE9A8), Color.Transparent), c, r * 1.8f), r * 1.8f, c)
                // 반죽 그릇
                val bowlTop = c.y + size.minDimension * 0.18f
                drawCircle(Color(0x33000000), r * 0.98f, c + Offset(0f, r * 0.08f))
                // 반죽 (부푸는 공)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEF), Color(0xFFF6E2B4), Color(0xFFE9C98C)), c - Offset(r * 0.3f, r * 0.35f), r * 1.4f), r, c)
                drawArc(Color(0x88FFFFFF), 200f, 60f, false, c - Offset(r * 0.7f, r * 0.7f), Size(r * 1.4f, r * 1.4f), style = Stroke(r * 0.08f, cap = StrokeCap.Round))
                // 반죽 얼굴 (편안한 눈)
                val ink = Color(0xFF6E4A2E)
                for (sx in listOf(-1f, 1f)) drawArc(ink, if (phase == 2) 0f else 180f, 180f, false, c + Offset(sx * r * 0.3f - r * 0.1f, -r * 0.12f), Size(r * 0.2f, r * 0.14f), style = Stroke(r * 0.05f, cap = StrokeCap.Round))
                if (phase == 2) drawOval(ink, c + Offset(-r * 0.07f, r * 0.12f), Size(r * 0.14f, r * 0.16f))
                else drawArc(ink, 0f, 180f, false, c + Offset(-r * 0.12f, r * 0.08f), Size(r * 0.24f, r * 0.14f), style = Stroke(r * 0.05f, cap = StrokeCap.Round))
                for (sx in listOf(-1f, 1f)) drawOval(Color(0x55FF8A8A), c + Offset(sx * r * 0.48f - r * 0.1f, r * 0.02f), Size(r * 0.2f, r * 0.11f))
                // 그릇 앞면
                val bw = size.minDimension * 0.62f
                drawPath(Path().apply {
                    moveTo(c.x - bw / 2, bowlTop); lineTo(c.x + bw / 2, bowlTop)
                    quadraticTo(c.x + bw * 0.46f, bowlTop + bw * 0.42f, c.x, bowlTop + bw * 0.42f)
                    quadraticTo(c.x - bw * 0.46f, bowlTop + bw * 0.42f, c.x - bw / 2, bowlTop); close()
                }, Brush.verticalGradient(listOf(Color(0xFFFF9C7A), Color(0xFFE8604A)), bowlTop, bowlTop + bw * 0.42f))
                drawLine(Color(0xFFFFB79E), Offset(c.x - bw / 2, bowlTop), Offset(c.x + bw / 2, bowlTop), size.minDimension * 0.025f, StrokeCap.Round)
                // 숨결 (내쉴 때)
                if (phase == 2) for (k in 0 until 3) {
                    val a = (k - 1) * 0.5f - PI.toFloat() / 2
                    drawArc(Color(0x99FFFFFF), 200f + k * 20f, 80f, false, c + Offset(cos(a) * r * 1.3f - r * 0.2f, sin(a) * r * 1.3f - r * 0.2f), Size(r * 0.4f, r * 0.4f), style = Stroke(size.minDimension * 0.015f, cap = StrokeCap.Round))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(cycles) { k -> Box(Modifier.size(16.dp).clip(CircleShape).background(if (k < cycle) Color(0xFFFFD34D) else Color(0x55FFFFFF))) }
            }
            if (phase == 1) Text("$count", style = jua(30.sp, Color.White))
            Spacer(Modifier.height(18.dp))
            if (phase == 3) ChunkyButton("마음이 편해졌어요", C.Mint, Modifier.fillMaxWidth().testTag("breath:done")) { onDone(true) }
            else Text("그만하기", style = jua(19.sp, Color(0xCCFFFFFF)), modifier = Modifier.clickable { onDone(false) }.padding(10.dp))
        }
    }
}

// ═══ 칭찬 스티커 ═════════════════════════════════════════════
/** 새 스티커를 받았을 때: 크게 붙는 스티커 + 색종이 */
@Composable
fun StickerPopup(s: Sticker, onClose: () -> Unit) {
    val talk = say()
    val play = sfx()
    val pop = remember { Animatable(if (Motion.still) 1f else 0f) }
    val confetti = remember { Animatable(0f) }
    LaunchedEffect(s) {
        play(Sfx.STAR)
        talk("칭찬 스티커를 받았어요! ${s.title}. ${s.how}.")
        if (Motion.still) return@LaunchedEffect
        pop.snapTo(0f)
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        confetti.animateTo(1f, tween(2200, easing = LinearEasing))
    }
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(remember { MutableInteractionSource() }, null) { onClose() }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawConfetti(confetti.value, s.ordinal + 3) }
        Column(Modifier.padding(28.dp).clip(RoundedCornerShape(32.dp)).background(C.Paper).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("새 칭찬 스티커!", style = jua(28.sp, C.RedDeep))
            Spacer(Modifier.height(10.dp))
            Canvas(Modifier.size(170.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * -30f }) { drawSticker(s, false) }
            Spacer(Modifier.height(10.dp))
            Text(s.title, style = jua(30.sp))
            Text(s.how, style = jua(19.sp, C.InkSoft), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            ChunkyButton("붙였어요!", C.Gold, Modifier.fillMaxWidth().testTag("sticker:ok"), onClick = onClose)
        }
    }
}

/** 칭찬 스티커 모음 */
@Composable
fun StickersScreen(onBack: () -> Unit) {
    val store = LocalStore.current!!
    val have = remember { store.stickers }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("칭찬 스티커", onBack)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Mascot(Modifier.size(64.dp, 70.dp), Face.CHEER)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("모은 스티커 ${have.size} / ${Sticker.entries.size}", style = jua(24.sp))
                        Text("해낸 일마다 스티커가 붙어요. 회색은 아직 못 받은 것!", style = jua(16.sp, C.InkSoft))
                    }
                }
                Spacer(Modifier.height(10.dp))
                // 스티커판 (코르크 판)
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFE3B98A), Color(0xFFD5A574)))).border(4.dp, Color(0xFFB57A43), RoundedCornerShape(26.dp)).padding(10.dp),
                ) {
                    Sticker.entries.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { s ->
                                val got = s in have
                                Column(Modifier.weight(1f).padding(4.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x66FFFFFF)).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Canvas(Modifier.size(78.dp)) { drawSticker(s, !got) }
                                        if (!got) Text("?", style = jua(30.sp, Color(0xFFFFFFFF)))
                                    }
                                    Text(s.title, style = jua(15.sp, if (got) C.Ink else C.InkSoft), textAlign = TextAlign.Center, maxLines = 1)
                                    Text(s.how, style = jua(12.sp, C.InkSoft), textAlign = TextAlign.Center, minLines = 2, lineHeight = 15.sp)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ═══ 놀이 방법 ═══════════════════════════════════════════════
/** 놀이 방법 카드 세 장 (처음 할 때 저절로, ? 단추로 언제든) */
@Composable
fun HowToOverlay(skill: Skill, onClose: () -> Unit) {
    val talk = say()
    val steps = howTo(skill)
    LaunchedEffect(skill) { talk("${skill.title}, 이렇게 해요. " + steps.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString(" ")) }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(remember { MutableInteractionSource() }, null) {}, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(20.dp).shadow(16.dp, RoundedCornerShape(30.dp)).clip(RoundedCornerShape(30.dp)).background(C.Paper).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkillIcon(skill, Modifier.size(56.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("놀이 방법", style = jua(16.sp, C.InkSoft))
                    Text(skill.title, style = jua(28.sp))
                }
            }
            Spacer(Modifier.height(10.dp))
            steps.forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(C.of(skill.argb).copy(alpha = 0.1f)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(C.of(skill.argb)), contentAlignment = Alignment.Center) { Text("${i + 1}", style = jua(22.sp, Color.White)) }
                    Spacer(Modifier.width(10.dp))
                    Text(s, style = jua(20.sp), modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            ChunkyButton("알겠어요!", C.of(skill.argb), Modifier.fillMaxWidth().testTag("howto:ok"), onClick = onClose)
        }
    }
}
