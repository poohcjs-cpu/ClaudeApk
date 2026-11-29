package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Feel
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Timer
import io.github.poohcjs.bungeoppang.game.TimerMode
import io.github.poohcjs.bungeoppang.game.TimerRound
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.Jua
import io.github.poohcjs.bungeoppang.ui.LocalAudio
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.SpeechBubble
import io.github.poohcjs.bungeoppang.ui.StarRow
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.MoldArt
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.drawSparkle
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class TPhase { READY, GO, COUNT, FEEL, REVEAL, END }

private fun sec1(x: Float) = "%.1f".format(x)

private fun readyLine(r: TimerRound): String {
    val base = when (r.mode) {
        TimerMode.SEE -> "${r.seconds}초 동안 구워요. 숫자를 보며 함께 세다가, ${r.seconds}에서 화면을 톡!"
        TimerMode.FADE -> "${r.seconds}초 동안 구워요. 처음 ${r.visible}초만 숫자가 보여요. 그다음은 속으로 이어서 세어요!"
        TimerMode.HIDDEN -> "${r.seconds}초 동안 구워요. 뚜껑을 덮으면 속으로 세어요. 눈을 감아도 좋아요!"
    }
    return base + if (r.distractAt != null) " 손님이 말을 걸어도 계속 세어요!" else ""
}

private fun diffLine(target: Int, tap: Float, slow: Boolean): String {
    val e = tap - target
    return when {
        Timer.grade(target, tap, slow) == 3 && abs(e) < 0.25f -> "딱 ${target}초에 꺼냈어요!"
        Timer.grade(target, tap, slow) == 3 -> "${sec1(abs(e))}초 ${if (e < 0) "일찍" else "늦게"}, 거의 딱 맞았어요!"
        e < 0 -> "${sec1(-e)}초 일찍 꺼냈어요. 조금 더 기다려요."
        else -> "${sec1(e)}초 늦게 꺼냈어요. 조금 더 빨리 꺼내요."
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerGame(level: Int, slow: Boolean, fillings: List<Filling>, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val rnd = remember { Random(System.nanoTime()) }
    val task = remember { Timer.make(level, rnd, slow) }
    val breads = remember { List(Timer.ROUNDS) { fillings.random(rnd) } }
    val keeperAnimal = LocalStore.current?.keeper?.animal
    val visitors = remember { List(Timer.ROUNDS) { Animal.entries.filter { it != keeperAnimal }.random(rnd) } }
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(TPhase.READY) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var t by remember { mutableFloatStateOf(0f) }
    val taps = remember { mutableStateListOf<Float>() }
    val feels = remember { mutableStateListOf<Feel?>() }
    var distracting by remember { mutableStateOf(false) }
    val lid = remember { Animatable(0f) }
    val audio = LocalAudio.current
    val play = sfx()
    val color = C.of(Skill.TIMER.argb)
    val r = task.rounds[round]
    val start = remember { System.currentTimeMillis() }

    // 놀이를 그만두면 음악을 되돌린다
    DisposableEffect(Unit) { onDispose { audio?.hold(false) } }

    fun takeOut(ms: Long) {
        if (phase != TPhase.COUNT || taps.size > round) return
        // 0.1초 단위로 (보이는 숫자와 계산이 늘 맞게)
        taps += (ms / 100f).roundToInt() / 10f
        audio?.hold(false)
        play(Sfx.POP)
        phase = if (task.askFeel(r)) TPhase.FEEL else TPhase.REVEAL
    }

    LaunchedEffect(phase, round) {
        when (phase) {
            TPhase.READY -> lid.snapTo(0f)
            TPhase.GO -> {
                audio?.stopVoice()
                audio?.hold(true)
                play(Sfx.SIZZLE)
                lid.animateTo(1f, tween(450))
                delay(750)
                play(Sfx.BELL)
                phase = TPhase.COUNT
            }
            TPhase.COUNT -> {
                elapsed = 0
                // 그림 찍기(시험): 세는 도중의 한 장면에 멈춘다
                if (Motion.still) { elapsed = r.seconds * 450L; t = 1f; distracting = r.distractAt != null; return@LaunchedEffect }
                val t0 = withFrameMillis { it }
                var ticked = 0
                var distracted = false
                val limit = (r.seconds * 2 + 3) * 1000L
                while (true) {
                    val now = withFrameMillis { it }
                    elapsed = now - t0
                    t = elapsed / 1000f
                    val sec = (elapsed / 1000).toInt()
                    if (sec > ticked) { ticked = sec; if (sec <= r.visible) play(Sfx.TICK) }
                    r.distractAt?.let { d ->
                        if (!distracted && elapsed >= d * 1000) { distracted = true; distracting = true; play(Sfx.BELL) }
                        if (distracting && elapsed >= (d + 1.8f) * 1000) distracting = false
                    }
                    if (elapsed >= limit) { distracting = false; takeOut(elapsed); break }
                }
            }
            TPhase.FEEL -> {}
            TPhase.REVEAL -> {
                distracting = false
                lid.animateTo(0f, tween(600))
                play(if (Timer.grade(r.seconds, taps[round], slow) == 3) Sfx.CORRECT else Sfx.TAP)
            }
            TPhase.END -> {}
        }
    }

    GameFrame("마음속 시계", level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                RoundRow(task.rounds.map { it.seconds }, taps, round, phase == TPhase.END, slow)
                Spacer(Modifier.height(8.dp))
                val tap = taps.getOrNull(round)
                when (phase) {
                    TPhase.READY -> MascotSays(readyLine(r), fontSize = 19.sp)
                    TPhase.GO -> MascotSays("준비…", speak = false, face = Face.WOW)
                    TPhase.COUNT -> MascotSays(
                        when {
                            elapsed < 900 -> "시작!"
                            r.mode == TimerMode.SEE -> "함께 세어요!"
                            r.mode == TimerMode.FADE && elapsed < r.visible * 1000L -> "함께 세어요! 곧 숫자가 사라져요."
                            r.mode == TimerMode.FADE -> "이제 속으로 이어서 세어요!"
                            else -> "속으로 세어요… 눈을 감아도 좋아요."
                        },
                        speak = false, face = if (r.mode == TimerMode.HIDDEN || (r.mode == TimerMode.FADE && elapsed >= r.visible * 1000L)) Face.SLEEPY else Face.HAPPY,
                    )
                    TPhase.FEEL -> MascotSays("뚜껑을 열기 전에! 어땠을 것 같아요?", face = Face.THINK)
                    TPhase.REVEAL -> MascotSays(
                        Timer.label(r.seconds, tap!!, slow) + " " + diffLine(r.seconds, tap, slow),
                        face = if (Timer.grade(r.seconds, tap, slow) == 3) Face.CHEER else Face.THINK, fontSize = 19.sp,
                    )
                    TPhase.END -> MascotSays(Timer.tendencyText(Timer.tendency(task.rounds.map { it.seconds }, taps, slow)), face = Face.CHEER, fontSize = 19.sp)
                }
                Spacer(Modifier.height(10.dp))

                if (phase != TPhase.END) {
                    // 굽는 자리: 불 위의 붕어빵 틀
                    Box(
                        Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(28.dp))
                            .background(Brush.radialGradient(listOf(Color(0xFFFFE2B0), Color(0xFFF7C98A), Color(0xFFE9A866)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        val cook = if (phase == TPhase.REVEAL) Timer.doneness(r.seconds, tap!!, slow) else null
                        MoldArt(
                            Modifier.fillMaxWidth(0.92f).height(200.dp), oiled = true, batter = 2, filling = if (cook == null) breads[round] else null,
                            cook = cook, flip = 0f, t = t, heat = phase == TPhase.GO || phase == TPhase.COUNT, lid = lid.value,
                        )
                        if (phase == TPhase.REVEAL && Timer.grade(r.seconds, tap!!, slow) == 3) {
                            Canvas(Modifier.fillMaxSize()) { drawSparkle(Offset(size.width / 2, size.height / 2), 0.6f, r = size.minDimension * 0.4f) }
                        }
                        if (phase == TPhase.GO) Text("준비…", style = jua(44.sp, Color.White), modifier = Modifier.align(Alignment.Center))
                        if (phase == TPhase.COUNT && distracting) {
                            Row(Modifier.align(Alignment.TopEnd).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                SpeechBubble("붕어빵 다 됐어요?", Modifier.width(150.dp), 16.sp, tailLeft = false)
                                AnimalArt(visitors[round], Modifier.size(64.dp, 70.dp), Mood.WAIT)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                when (phase) {
                    TPhase.READY -> {
                        TargetCard(r, level, color)
                        Spacer(Modifier.height(12.dp))
                        ChunkyButton("뚜껑 덮고 굽기 시작!", color, Modifier.fillMaxWidth().testTag("timer:start"), sound = null) { phase = TPhase.GO }
                    }
                    TPhase.GO, TPhase.COUNT -> {
                        CountDisplay(r, if (phase == TPhase.COUNT) elapsed else 0L, color)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "다 익었다 싶으면\n아무 곳이나 톡!", style = jua(28.sp, C.RedDeep), textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    TPhase.FEEL -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Feel.entries.forEach { f ->
                                Column(
                                    Modifier.weight(1f).testTag("feel:${f.name}").clip(RoundedCornerShape(22.dp)).background(Color.White)
                                        .border(3.dp, C.Line, RoundedCornerShape(22.dp))
                                        .clickable { play(Sfx.TAP); feels += f; phase = TPhase.REVEAL }.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    BreadArt(Modifier.size(76.dp, 50.dp), when (f) { Feel.EARLY -> 0.35f; Feel.RIGHT -> 1f; Feel.LATE -> 1.6f })
                                    Spacer(Modifier.height(4.dp))
                                    Text(f.short, style = jua(22.sp, when (f) { Feel.EARLY -> C.SkyDeep; Feel.RIGHT -> C.MintDeep; Feel.LATE -> C.RedDeep }))
                                    Text("꺼낸 것 같아요", style = jua(15.sp, C.InkSoft), textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                    TPhase.REVEAL -> {
                        Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
                            Timeline(r.seconds, tap!!, slow, color)
                            val f = feels.getOrNull(round)
                            if (f != null) {
                                val real = Timer.feel(r.seconds, tap, slow)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("내 느낌 ", style = jua(19.sp, C.InkSoft)); Text(f.short, style = jua(22.sp, C.SkyDeep))
                                    Text("  →  실제 ", style = jua(19.sp, C.InkSoft)); Text(real.short, style = jua(22.sp, C.RedDeep))
                                }
                                Text(
                                    if (f == real) "내 느낌이 맞았어요! 스스로 잘 알아차렸어요." else "느낌과 달랐어요. 다음엔 어떨지 살펴봐요.",
                                    style = jua(18.sp, if (f == real) C.MintDeep else C.InkSoft),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val last = round == task.rounds.lastIndex
                        ChunkyButton(if (last) "다 구웠어요!" else "다음 붕어빵 굽기", color, Modifier.fillMaxWidth().testTag("timer:next")) {
                            if (last) phase = TPhase.END else { round++; phase = TPhase.READY }
                        }
                    }
                    TPhase.END -> {
                        val targets = task.rounds.map { it.seconds }
                        val grades = targets.indices.map { Timer.grade(targets[it], taps[it], slow) }
                        Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
                            Text("세 번 구운 붕어빵", style = jua(21.sp, C.GoldDeep))
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                targets.indices.forEach { i ->
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        BreadArt(Modifier.size(84.dp, 56.dp), Timer.doneness(targets[i], taps[i], slow), breads[i])
                                        Text("목표 ${targets[i]}초", style = jua(15.sp, C.InkSoft))
                                        Text("${sec1(taps[i])}초", style = jua(22.sp, if (grades[i] == 3) C.MintDeep else C.GoldDeep))
                                        StarRow(grades[i], size = 18.dp, animate = false)
                                    }
                                }
                            }
                            val asked = feels.size
                            if (asked > 0) {
                                val hit = feels.indices.count { i -> feels[i] == Timer.feel(targets[i], taps[i], slow) }
                                Spacer(Modifier.height(8.dp))
                                Text("내 느낌이 맞은 횟수: ${asked}번 중 ${hit}번", style = jua(18.sp, C.SkyDeep))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Panel(Modifier.fillMaxWidth(), color = Color(0xFFE6FBF6), padding = 14.dp) {
                            Text("속으로 잘 세는 비법", style = jua(19.sp, C.MintDeep))
                            Text("'붕어빵 하나, 붕어빵 둘…' 하고 세면 한 번에 1초쯤 걸려요. 손가락을 하나씩 접으며 세어도 좋아요.", style = jua(17.sp, C.Ink))
                        }
                        Spacer(Modifier.height(12.dp))
                        ChunkyButton("결과 보기", color, Modifier.fillMaxWidth()) {
                            val stars = Timer.stars(grades)
                            val acc = targets.indices.map { i -> (1f - abs(taps[i] - targets[i]) / targets[i]).coerceAtLeast(0f) }.average().toFloat()
                            val good = grades.count { it == 3 }
                            val hit = feels.indices.count { i -> feels[i] == Timer.feel(targets[i], taps[i], slow) }
                            onDone(Outcome(
                                stars, acc,
                                "세 번 중 ${good}번 딱 맞게 꺼냈어요." + if (feels.isNotEmpty()) " 내 느낌도 ${hit}번 맞았어요." else "",
                                seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                                met = if (task.rounds.any { it.distractAt != null }) visitors.distinct() else emptyList(),
                                bonusCoins = hit * 30,
                            ))
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            // 세는 동안: 화면 어디를 눌러도 꺼낸다
            if (phase == TPhase.COUNT) {
                Box(
                    Modifier.matchParentSize().testTag("timer:tap")
                        .clickable(remember { MutableInteractionSource() }, indication = null) { if (elapsed >= 300 || Motion.still) takeOut(elapsed) },
                )
            }
            var toast by remember { mutableStateOf(false) }
            LaunchedEffect(phase, round) {
                toast = phase == TPhase.REVEAL && Timer.grade(r.seconds, taps[round], slow) == 3
                if (toast) { delay(1200); toast = false }
            }
            Toast(if (toast) "노릇노릇!" else null, C.Mint)
        }
    }
}

/** 위 줄: 이번 판의 붕어빵 셋 (구운 것은 색으로) */
@Composable
private fun RoundRow(targets: List<Int>, taps: List<Float>, round: Int, ended: Boolean, slow: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        targets.indices.forEach { i ->
            val now = i == round && !ended
            Box(
                Modifier.padding(horizontal = 5.dp).size(64.dp, 44.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (now) Color.White else Color(0x66FFFFFF))
                    .border(if (now) 3.dp else 1.5.dp, if (now) C.of(Skill.TIMER.argb) else C.Line, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val tp = taps.getOrNull(i)
                if (tp != null && (i < round || ended)) BreadArt(Modifier.size(52.dp, 34.dp), Timer.doneness(targets[i], tp, slow))
                else Text("${i + 1}", style = jua(20.sp, if (now) C.Ink else C.InkSoft))
            }
        }
    }
}

/** 시작 전: 목표 시간과 세는 방법 */
@Composable
private fun TargetCard(r: TimerRound, level: Int, color: Color) {
    Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(54.dp)) { drawStopwatch(color) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${r.seconds}초에 꺼내요", style = jua(30.sp, C.Ink))
                Text(
                    when (r.mode) {
                        TimerMode.SEE -> "숫자와 똑딱 소리를 따라 세어요"
                        TimerMode.FADE -> "처음 ${r.visible}초만 보여요, 나머지는 속으로"
                        TimerMode.HIDDEN -> "처음부터 끝까지 속으로 세어요"
                    },
                    style = jua(17.sp, C.InkSoft),
                )
            }
        }
        if (level >= 3) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE6FBF6)).padding(10.dp)) {
                Text("비법: '붕어빵 하나, 붕어빵 둘…' 하고 세면 1초씩 맞출 수 있어요.", style = jua(17.sp, C.MintDeep))
            }
        }
    }
}

/** 세는 동안: 보이는 동안은 숫자와 점, 그다음은 물음표 점 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountDisplay(r: TimerRound, elapsed: Long, color: Color) {
    val sec = (elapsed / 1000).toInt()
    val visible = elapsed < r.visible * 1000L
    Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
        Box(Modifier.fillMaxWidth().height(70.dp), contentAlignment = Alignment.Center) {
            when {
                visible && sec >= 1 -> Text("${sec.coerceAtMost(r.seconds)}", style = jua(60.sp, color))
                visible || elapsed < 900 -> Text("시작!", style = jua(40.sp, color))
                else -> Text("속으로 세는 중…", style = jua(28.sp, C.InkSoft))
            }
        }
        if (r.mode != TimerMode.HIDDEN) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in 1..r.seconds) {
                    val shown = k <= r.visible
                    val on = shown && visible && sec >= k || shown && !visible
                    Box(
                        Modifier.size(26.dp).clip(CircleShape).background(if (on) color else Color.White)
                            .border(2.dp, if (shown) color else C.Line, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (shown) "$k" else "?", style = jua(13.sp, if (on) Color.White else C.InkSoft))
                    }
                }
            }
        }
    }
}

/** 꺼낸 뒤: 시간 막대 (목표와 내가 꺼낸 때) */
@Composable
private fun Timeline(target: Int, tap: Float, slow: Boolean, color: Color) {
    val tm = rememberTextMeasurer()
    Canvas(Modifier.fillMaxWidth().height(92.dp)) {
        val w = size.width; val h = size.height
        val max = maxOf(target * 1.6f, tap + 1f)
        fun x(s: Float) = w * 0.04f + (w * 0.92f) * (s / max)
        val y = h * 0.52f; val bh = h * 0.16f
        drawRoundRect(Color(0xFFF0E4D2), Offset(x(0f), y - bh / 2), Size(x(max) - x(0f), bh), CornerRadius(bh / 2))
        val o = Timer.ok(target, slow); val g = Timer.good(target, slow)
        drawRoundRect(Color(0xFFFFE6A6), Offset(x((target - o).coerceAtLeast(0f)), y - bh / 2), Size(x(target + o) - x((target - o).coerceAtLeast(0f)), bh), CornerRadius(bh / 2))
        drawRoundRect(Color(0xFF8FE0B8), Offset(x(target - g), y - bh / 2), Size(x(target + g) - x(target - g), bh), CornerRadius(bh / 2))
        // 1초 눈금
        var s = 1
        while (s < max) { drawLine(Color(0x33000000), Offset(x(s.toFloat()), y + bh / 2 + 2f), Offset(x(s.toFloat()), y + bh / 2 + (if (s % 5 == 0) 12f else 6f)), 2f); s++ }
        // 목표 깃발
        val tx = x(target.toFloat())
        drawLine(C.MintDeep, Offset(tx, y - bh * 1.6f), Offset(tx, y + bh * 0.8f), 4f)
        drawPath(Path().apply { moveTo(tx, y - bh * 1.6f); lineTo(tx + 26f, y - bh * 1.3f); lineTo(tx, y - bh); close() }, C.Mint)
        val lt = tm.measure("목표 ${target}초", TextStyle(fontFamily = Jua, fontSize = 14.sp, color = C.MintDeep))
        drawText(lt, topLeft = Offset((tx - lt.size.width / 2f).coerceIn(0f, w - lt.size.width), 0f))
        // 내가 꺼낸 때
        val px = x(tap)
        drawPath(Path().apply { moveTo(px, y + bh * 0.7f); lineTo(px - 16f, y + bh * 1.9f); lineTo(px + 16f, y + bh * 1.9f); close() }, color)
        drawCircle(color, 9f, Offset(px, y))
        drawCircle(Color.White, 4f, Offset(px, y))
        val lp = tm.measure("내가 꺼낸 때 ${sec1(tap)}초", TextStyle(fontFamily = Jua, fontSize = 14.sp, color = color))
        drawText(lp, topLeft = Offset((px - lp.size.width / 2f).coerceIn(0f, w - lp.size.width), h - lp.size.height))
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStopwatch(color: Color) {
    val w = size.minDimension; val c = Offset(size.width / 2, size.height * 0.56f); val r = w * 0.4f
    drawRoundRect(Color(0xFF5A5A66), Offset(c.x - w * 0.08f, c.y - r - w * 0.14f), Size(w * 0.16f, w * 0.12f), CornerRadius(w * 0.03f))
    drawCircle(color, r + w * 0.05f, c)
    drawCircle(Color.White, r * 0.86f, c)
    for (k in 0 until 12) {
        val a = k * Math.PI.toFloat() / 6
        drawLine(Color(0x66000000), c + Offset(kotlin.math.cos(a) * r * 0.7f, kotlin.math.sin(a) * r * 0.7f), c + Offset(kotlin.math.cos(a) * r * 0.8f, kotlin.math.sin(a) * r * 0.8f), w * 0.025f)
    }
    drawLine(C.RedDeep, c, c + Offset(r * 0.42f, -r * 0.42f), w * 0.05f)
    drawCircle(C.Ink, w * 0.04f, c)
    drawCircle(color, r + w * 0.05f, c, style = Stroke(w * 0.02f))
}
