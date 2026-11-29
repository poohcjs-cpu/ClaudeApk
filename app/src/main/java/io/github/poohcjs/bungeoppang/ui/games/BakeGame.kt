package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Bake
import io.github.poohcjs.bungeoppang.game.Doneness
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Step
import io.github.poohcjs.bungeoppang.game.Tool
import io.github.poohcjs.bungeoppang.game.eulReul
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.MoldArt
import io.github.poohcjs.bungeoppang.ui.art.ToolArt
import io.github.poohcjs.bungeoppang.ui.art.breadColor
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val ORDINAL = listOf("첫째", "둘째", "셋째", "넷째", "다섯째", "여섯째")

private enum class BPhase { LEARN, PLAY, DONE }

@Composable
fun BakeGame(level: Int, slow: Boolean, fillings: List<Filling>, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val task = remember { Bake.make(level, Random(System.nanoTime()), fillings, slow) }
    var phase by remember { mutableStateOf(BPhase.LEARN) }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.BAKE.argb)
    val start = remember { System.currentTimeMillis() }

    // 놀이 상태
    var step by remember { mutableIntStateOf(0) }
    var errors by remember { mutableIntStateOf(0) }
    var missOnStep by remember { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    var oiled by remember { mutableStateOf(false) }
    var batter by remember { mutableIntStateOf(0) }
    var filled by remember { mutableStateOf(false) }
    var closed by remember { mutableStateOf(false) }
    var bagged by remember { mutableStateOf(false) }
    var cooking by remember { mutableStateOf(false) }
    var side by remember { mutableIntStateOf(0) }       // 0 앞면, 1 뒷면
    var done by remember { mutableFloatStateOf(0f) }
    val judged = remember { mutableStateListOf<Doneness>() }
    var message by remember { mutableStateOf("순서대로 도구를 눌러요. 첫 번째는 뭐였죠?") }
    var face by remember { mutableStateOf(Face.HAPPY) }
    var toast by remember { mutableStateOf<String?>(null) }
    var peek by remember { mutableStateOf(false) }
    val flip = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var t by remember { mutableFloatStateOf(0f) }

    // 굽는 시간: 화면이 그려질 때마다 익는다
    LaunchedEffect(cooking, side) {
        if (!cooking || Motion.still) return@LaunchedEffect
        var last = withFrameNanos { it }
        var warned = false
        // 다 타면(2.0) 더 굽지 않는다: 그래도 뒤집기·꺼내기는 할 수 있다
        while (cooking && done < 2f) {
            withFrameNanos { now ->
                val dt = (now - last) / 1e9f; last = now
                done = (done + task.cookPerSec * dt).coerceAtMost(2f)
                t += dt
            }
            if (!warned && done > task.window.endInclusive - 0.05f) { warned = true; message = "앗, 빨리! 타기 전에!"; face = Face.WOW }
        }
        if (cooking && done >= 2f) { message = if (side == 0) "앗, 탔어요! 그래도 뒤집어 봐요." else "앗, 탔어요! 꺼내 봐요."; face = Face.WOW }
    }

    fun nextExpected() = task.steps.getOrNull(step)

    fun advance() {
        step++; missOnStep = 0
        if (step >= task.steps.size) {
            scope.launch { delay(900); phase = BPhase.DONE }
        } else if (!cooking) {
            face = Face.HAPPY
        }
    }

    fun onTool(tool: Tool) {
        val want = nextExpected() ?: return
        if (tool != want.tool) {
            errors++; missOnStep++
            play(Sfx.OOPS)
            scope.launch { shake.snapTo(0f); repeat(3) { shake.animateTo(1f, tween(40)); shake.animateTo(-1f, tween(40)) }; shake.animateTo(0f, tween(40)) }
            message = when {
                tool == Tool.OTHER_SCOOP -> "앗, 그건 다른 맛이에요! 손님은 ${eulReul(task.filling.label)} 원해요."
                tool in listOf(Tool.SALT, Tool.SUGAR, Tool.WATER) -> "그건 굽는 순서에 없어요!"
                missOnStep >= 2 -> "반짝이는 도구를 눌러 봐요!"
                else -> "앗, 그 전에 할 일이 있어요. 다시 생각해 봐요!"
            }
            face = Face.THINK
            talk(message)
            return
        }
        when (want) {
            Step.OIL -> { oiled = true; play(Sfx.TAP); message = "기름을 쓱쓱! 반짝반짝해요." }
            Step.BATTER -> { batter = 1; play(Sfx.POUR); message = "반죽을 주르륵 부었어요." }
            Step.FILL -> { filled = true; play(Sfx.POP); message = "${eulReul(task.filling.label)} 듬뿍 넣었어요." }
            Step.COVER -> { batter = 2; filled = false; play(Sfx.POUR); message = "반죽으로 덮었어요." }
            Step.CLOSE -> { closed = true; play(Sfx.TAP); message = "틀을 꾹 닫았어요." }
            Step.BAG -> { bagged = true; play(Sfx.POP); message = "봉투에 쏙! 따끈할 때 드려요." }
            Step.FLIP, Step.TAKE -> {
                // 너무 일찍 누르면 기다리게 한다 (참는 연습): 틀린 순서로 치지 않는다
                if (done < 0.42f) {
                    play(Sfx.OOPS); message = "아직 반죽이 하얘요! 노릇노릇해질 때까지 기다려요."; face = Face.THINK; talk(message); return
                }
                val j = task.judge(done)
                judged += j
                if (want == Step.FLIP) {
                    play(Sfx.FLIP)
                    scope.launch { flip.snapTo(0f); flip.animateTo(1f, tween(520)); flip.snapTo(0f) }
                    scope.launch { delay(260); side = 1; done = 0.3f }
                    message = if (j == Doneness.GOOD) "딱 좋을 때 뒤집었어요! 이제 뒷면을 구워요." else "${j.label}. 뒷면은 잘 봐요!"
                } else {
                    cooking = false; closed = false
                    play(if (j == Doneness.GOOD) Sfx.CORRECT else Sfx.TAP)
                    message = if (j == Doneness.GOOD) "노릇노릇 맛있게 구워졌어요!" else "${j.label}."
                }
                face = if (j == Doneness.GOOD) Face.CHEER else Face.WOW
                toast = j.label
                scope.launch { delay(1100); toast = null }
            }
        }
        if (want == task.cookStartsAfter) { cooking = true; done = 0f; side = 0; play(Sfx.SIZZLE); message = "지글지글 굽고 있어요. 노릇해지면 뒤집어요!" }
        advance()
    }

    GameFrame(Skill.BAKE.title, level, color, onQuit) {
        when (phase) {
            BPhase.LEARN -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                MascotSays("붕어빵 굽는 순서예요. 잘 보고 기억해요!", speak = false)
                LaunchedEffect(Unit) {
                    talk("붕어빵 굽는 순서예요. " + task.steps.mapIndexed { i, s -> "${ORDINAL[i]}, ${s.label(task.filling)}" }.joinToString(". "))
                }
                Spacer(Modifier.height(10.dp))
                StepCards(task.steps, task.filling, highlight = -1)
                Spacer(Modifier.height(10.dp))
                Text("손님이 원하는 맛: ${task.filling.label}", style = jua(20.sp, C.RedDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                task.showSeconds?.let { s -> TimerBar((if (slow) s + 6 else s) * 1000L, color) { phase = BPhase.PLAY }; Spacer(Modifier.height(8.dp)) }
                ChunkyButton("다 외웠어요! 굽기 시작", color, Modifier.fillMaxWidth()) { phase = BPhase.PLAY }
                Spacer(Modifier.height(20.dp))
            }
            BPhase.PLAY -> Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    MascotSays(message, face = face, mascotSize = 80.dp, fontSize = 18.sp, speak = false)
                    Spacer(Modifier.height(6.dp))
                    // 몇 번째 단계인지 (점)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        task.steps.indices.forEach { i ->
                            Box(Modifier.padding(4.dp).size(if (i == step) 20.dp else 16.dp).clip(CircleShape).background(if (i < step) C.Mint else if (i == step) color else Color(0x33000000)))
                        }
                    }
                    Box(Modifier.fillMaxWidth().weight(1f).graphicsLayer { translationX = shake.value * 10.dp.toPx() }, contentAlignment = Alignment.Center) {
                        MoldArt(
                            Modifier.fillMaxWidth().aspectRatio(1.35f), oiled, batter, if (filled) task.filling else null,
                            if (cooking || judged.size >= 2) done else null, flip.value, t, heat = cooking, closed = closed, bagged = bagged,
                        )
                    }
                    if (cooking) DonenessGauge(done, task.window.start, task.window.endInclusive)
                    Spacer(Modifier.height(8.dp))
                    // 도구들
                    val glow = nextExpected()?.tool.takeIf { missOnStep >= 2 }
                    val perRow = when { task.tools.size <= 4 -> 2; task.tools.size <= 6 -> 3; else -> 4 }
                    task.tools.chunked(perRow).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { tool -> ToolButton(tool, task.filling, task.decoy, tool == glow, Modifier.weight(1f).testTag("tool:${tool.name}")) { onTool(tool) } }
                            repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Text(
                        "순서 다시 보기", style = jua(17.sp, C.SkyDeep),
                        modifier = Modifier.align(Alignment.CenterHorizontally).clickable { peek = true; hints++; play(Sfx.TAP) }.padding(10.dp),
                    )
                }
                if (peek) {
                    Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable { peek = false }, contentAlignment = Alignment.Center) {
                        StepCards(task.steps, task.filling, highlight = step)
                    }
                    LaunchedEffect(Unit) { delay(if (slow) 5000 else 3500); peek = false }
                }
                Toast(toast, if (toast == Doneness.GOOD.label) C.Mint else C.Gold)
            }
            BPhase.DONE -> {
                val good = judged.count { it == Doneness.GOOD }
                val stars = Bake.stars(errors, good)
                val avg = if (judged.isEmpty()) 1f else judged.map { when (it) { Doneness.UNDER -> 0.6f; Doneness.GOOD -> 1f; Doneness.OVER -> 1.55f } }.average().toFloat()
                LaunchedEffect(Unit) { play(Sfx.CORRECT) }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    MascotSays(if (stars == 3) "순서도 굽기도 완벽해요!" else "붕어빵 완성! 어땠는지 볼까요?", face = Face.CHEER)
                    Spacer(Modifier.height(12.dp))
                    Panel(Modifier.fillMaxWidth()) {
                        BreadArt(Modifier.fillMaxWidth().height(150.dp), avg, task.filling)
                        Spacer(Modifier.height(8.dp))
                        Text("순서 실수: ${errors}번", style = jua(22.sp, if (errors == 0) C.MintDeep else C.RedDeep))
                        judged.forEachIndexed { i, j -> Text("${if (i == 0) "앞면" else "뒷면"}: ${j.label}", style = jua(22.sp, if (j == Doneness.GOOD) C.MintDeep else C.GoldDeep)) }
                    }
                    Spacer(Modifier.height(14.dp))
                    ChunkyButton("결과 보기", color, Modifier.fillMaxWidth()) {
                        val acc = (task.steps.size - errors.coerceAtMost(task.steps.size)).toFloat() / task.steps.size * 0.6f + good / 2f * 0.4f
                        val note = when {
                            stars == 3 -> "순서를 정확히 기억하고, 알맞을 때 뒤집었어요!"
                            errors > 0 && good == 2 -> "굽기는 딱 좋았어요! 순서를 한 번 더 기억해 봐요."
                            errors == 0 -> "순서는 완벽! 색이 노릇할 때를 잘 기다려 봐요."
                            else -> "다음엔 순서 카드를 소리 내어 외워 봐요."
                        }
                        onDone(Outcome(stars, acc, note, hints = hints, seconds = ((System.currentTimeMillis() - start) / 1000).toInt()))
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun StepCards(steps: List<Step>, filling: Filling, highlight: Int) {
    Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E7), padding = 12.dp) {
        steps.chunked(2).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { c, s ->
                    val i = r * 2 + c
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (i == highlight) Color(0xFFFFE08A) else Color.White)
                            .border(2.dp, if (i == highlight) C.Gold else C.Line, RoundedCornerShape(18.dp)).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(C.Red), contentAlignment = Alignment.Center) { Text("${i + 1}", style = jua(18.sp, Color.White)) }
                        Spacer(Modifier.width(6.dp))
                        ToolArt(s.tool, filling, null, Modifier.size(40.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.label(filling), style = jua(17.sp), modifier = Modifier.weight(1f))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolButton(tool: Tool, filling: Filling, decoy: Filling?, glow: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pulse = if (glow && !Motion.still) {
        val inf = rememberInfiniteTransition(label = "glow")
        inf.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "g").value
    } else 0f
    val label = when (tool) { Tool.SCOOP -> "${filling.label} 숟가락"; Tool.OTHER_SCOOP -> "${(decoy ?: filling).label} 숟가락"; else -> tool.label }
    Column(
        modifier.graphicsLayer { scaleX = 1f + pulse * 0.06f; scaleY = 1f + pulse * 0.06f }
            .clip(RoundedCornerShape(22.dp)).background(if (glow) Color(0xFFFFF1B8) else Color.White)
            .border(3.dp, if (glow) C.Gold else C.Line, RoundedCornerShape(22.dp)).clickable { onClick() }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ToolArt(tool, filling, decoy, Modifier.size(58.dp))
        Text(label, style = jua(15.sp), textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** 익음 막대: 하얀 반죽 → 노릇 (초록 칸) → 탐 */
@Composable
private fun DonenessGauge(d: Float, lo: Float, hi: Float) {
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(34.dp)) {
            val w = size.width; val h = size.height * 0.55f; val top = size.height * 0.2f
            val stops = (0..20).map { breadColor(it / 10f) }
            drawRoundRect(Brush.horizontalGradient(stops), Offset(0f, top), Size(w, h), CornerRadius(h / 2))
            val x0 = w * lo / 2f; val x1 = w * hi / 2f
            drawRoundRect(Color(0x552FBF8F), Offset(x0, top - 3f), Size(x1 - x0, h + 6f), CornerRadius(8f))
            drawRoundRect(Color(0xFF2FBF8F), Offset(x0, top - 3f), Size(x1 - x0, h + 6f), CornerRadius(8f), style = Stroke(3.dp.toPx()))
            val x = (w * d / 2f).coerceIn(0f, w)
            drawPath(Path().apply { moveTo(x, top + h + 2f); lineTo(x - 10.dp.toPx(), size.height); lineTo(x + 10.dp.toPx(), size.height); close() }, C.Ink)
            drawCircle(Color.White, 7.dp.toPx(), Offset(x, top + h / 2)); drawCircle(C.Ink, 7.dp.toPx(), Offset(x, top + h / 2), style = Stroke(3.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth()) {
            Text("덜 익음", style = jua(14.sp, C.InkSoft), modifier = Modifier.weight(1f))
            Text("딱 좋아요", style = jua(15.sp, C.MintDeep), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("탐", style = jua(14.sp, C.InkSoft), modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }
}
