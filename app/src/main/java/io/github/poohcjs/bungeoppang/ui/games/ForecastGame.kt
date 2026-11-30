package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Clue
import io.github.poohcjs.bungeoppang.game.ClueGroup
import io.github.poohcjs.bungeoppang.game.DayRecord
import io.github.poohcjs.bungeoppang.game.Forecast
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.Jua
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Stepper
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.StallScene
import io.github.poohcjs.bungeoppang.ui.art.heart
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class FPhase { PLAN, OPEN, DAYEND, REFLECT, END }

private val ORDINAL_DAY = listOf("오늘", "내일")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForecastGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val rnd = remember { Random(System.nanoTime()) }
    val task = remember { Forecast.make(level, rnd) }
    val keeperAnimal = LocalStore.current?.keeper?.animal
    val crowd = remember { List(Forecast.MAX_CUSTOMERS + 2) { Animal.entries.filter { a -> a != keeperAnimal }.random(rnd) } }
    var phase by remember { mutableStateOf(FPhase.PLAN) }
    var day by remember { mutableIntStateOf(0) }
    val log = remember { mutableStateListOf<DayRecord>().apply { addAll(task.log) } }
    val predictions = remember { mutableStateListOf<Int>() }
    var guess by remember { mutableIntStateOf(task.log.map { it.customers }.average().toInt().coerceIn(1, Forecast.MAX_CUSTOMERS)) }
    var shown by remember { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    var hintDay by remember { mutableStateOf<DayRecord?>(null) }
    var picked by remember { mutableStateOf<Clue?>(null) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.FORECAST.argb)
    val today = task.days[day]
    val actual = task.actual[day]
    val scaffold = level <= 10

    LaunchedEffect(phase, day) {
        when (phase) {
            FPhase.PLAN -> talk("${ORDINAL_DAY[day]}은 ${today.joinToString(", ") { it.label }}이에요. 장사 일지를 보고, 손님이 몇 명 올지 예상해요.")
            FPhase.OPEN -> {
                shown = 0
                if (Motion.still) { shown = actual; return@LaunchedEffect }
                play(Sfx.BELL)
                for (i in 0 until actual) {
                    delay(480); shown = i + 1
                    play(if (i < predictions[day]) Sfx.COIN else Sfx.OOPS)
                }
                delay(700)
                phase = FPhase.DAYEND
            }
            FPhase.DAYEND -> {
                val p = predictions[day]
                talk("예상 ${p}명, 실제 ${actual}명이 왔어요. " + dayLine(p, actual, task.tolerance))
            }
            FPhase.REFLECT -> talk("다음 중 손님이 많아지는 단서는 무엇일까요?")
            FPhase.END -> {}
        }
    }

    GameFrame(Skill.FORECAST.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (phase) {
                    FPhase.PLAN -> {
                        MascotSays("${ORDINAL_DAY[day]} 손님은 몇 명 올까요? 일지에서 비슷한 날을 찾아봐요!", speak = false, fontSize = 19.sp)
                        Spacer(Modifier.height(8.dp))
                        // 오늘
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFFFF1C9), Color(0xFFFFE19A))))
                                .border(3.dp, C.Gold, RoundedCornerShape(26.dp)).padding(14.dp),
                        ) {
                            Text("${ORDINAL_DAY[day]}의 날씨와 일", style = jua(20.sp, C.GoldDeep))
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                today.forEach { ClueChip(it, big = true) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        // 장사 일지
                        Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFFDF6), padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Canvas(Modifier.size(30.dp)) { drawNotebook() }
                                Spacer(Modifier.width(8.dp))
                                Text("장사 일지", style = jua(22.sp, C.WoodDeep))
                            }
                            Spacer(Modifier.height(6.dp))
                            log.forEach { r ->
                                DiaryRow(r, today.takeIf { scaffold }, highlight = r == hintDay)
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                        if (level >= 8) {
                            Text(
                                if (hintDay == null) "단서 찾기 도움 받기" else "도움: 오늘과 가장 비슷한 날을 표시했어요. 무엇이 다른지 견줘 봐요!",
                                style = jua(17.sp, C.SkyDeep),
                                modifier = Modifier.clickable(enabled = hintDay == null) {
                                    hints++; play(Sfx.TAP)
                                    hintDay = log.minBy { r -> today.count { c -> r.get(c.group) != c } }
                                }.padding(10.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Panel(Modifier.fillMaxWidth()) {
                            Text("손님이 몇 명 올까요? 그만큼 붕어빵을 구워 둘게요.", style = jua(20.sp))
                            Spacer(Modifier.height(8.dp))
                            val choices = if (day == 0) task.choices else null
                            if (choices != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    choices.forEach { v -> ChunkyButton("${v}명", if (v == guess) C.Red else C.Gold, Modifier.weight(1f).testTag("guess:$v"), fontSize = 24.sp) { guess = v } }
                                }
                            } else {
                                Stepper("${guess}명", { guess = (guess - 1).coerceAtLeast(0) }, { guess = (guess + 1).coerceAtMost(Forecast.MAX_CUSTOMERS) },
                                    minusEnabled = guess > 0, plusEnabled = guess < Forecast.MAX_CUSTOMERS)
                            }
                            Spacer(Modifier.height(8.dp))
                            BreadStock(guess, 0)
                        }
                        Spacer(Modifier.height(12.dp))
                        ChunkyButton("${guess}개 굽고 가게 열기!", color, Modifier.fillMaxWidth(), sound = Sfx.BELL) {
                            if (predictions.size > day) predictions[day] = guess else predictions += guess
                            phase = FPhase.OPEN
                        }
                    }
                    FPhase.OPEN, FPhase.DAYEND -> {
                        val baked = predictions[day]
                        val sold = minOf(shown, baked)
                        // 오늘 날씨의 가게
                        Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(26.dp))) {
                            StallScene(Modifier.fillMaxSize(), 3.2f, "awning:red", "lights:warm", "friend:none", weather = today.firstOrNull { it.group == ClueGroup.WEATHER }, season = today.firstOrNull { it.group == ClueGroup.SEASON },
                                keeper = LocalStore.current?.keeper ?: io.github.poohcjs.bungeoppang.game.Keeper.GIRL, keeperFace = if (shown > baked) Face.WOW else Face.HAPPY)
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { today.forEach { ClueChip(it, big = false) } }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("온 손님 ", style = jua(22.sp))
                            Text("${shown}명", style = jua(32.sp, C.RedDeep))
                            Spacer(Modifier.weight(1f))
                            Text("남은 붕어빵 ${baked - sold}개", style = jua(19.sp, C.InkSoft))
                        }
                        BreadStock(baked, sold)
                        Spacer(Modifier.height(6.dp))
                        // 손님들: 산 손님은 웃고, 다 팔려 못 산 손님은 아쉬워한다
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (i in 0 until shown) {
                                AnimalArt(crowd[i % crowd.size], Modifier.size(56.dp, 60.dp), if (i < baked) Mood.HAPPY else Mood.SAD)
                            }
                        }
                        if (shown > baked && phase == FPhase.OPEN) Spacer(Modifier.height(6.dp))
                        if (shown > baked && phase == FPhase.OPEN) Text("앗, 다 팔렸어요!", style = jua(24.sp, C.RedDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        if (phase == FPhase.DAYEND) {
                            val p = predictions[day]
                            Spacer(Modifier.height(8.dp))
                            Panel(Modifier.fillMaxWidth(), color = Color(0xFFEFF6FF)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("내 예상 ", style = jua(21.sp)); Text("${p}명", style = jua(28.sp, C.SkyDeep))
                                    Text("  →  실제 ", style = jua(21.sp)); Text("${actual}명", style = jua(28.sp, C.RedDeep))
                                }
                                Text(dayLine(p, actual, task.tolerance), style = jua(20.sp, C.SkyDeep))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    when {
                                        p > actual -> "붕어빵이 ${p - actual}개 남았어요."
                                        p < actual -> "붕어빵이 모자라서 손님 ${actual - p}명이 그냥 갔어요."
                                        else -> "붕어빵이 딱 맞게 다 팔렸어요!"
                                    },
                                    style = jua(18.sp, C.InkSoft),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            ChunkyButton(if (day == 0) "내일 장사 준비하기" else "되돌아보기", color, Modifier.fillMaxWidth()) {
                                // 오늘 한 장사도 일지에 남는다 (내 경험)
                                log.add(0, DayRecord(today, actual, mine = true))
                                if (day == 0) {
                                    day = 1; hintDay = null; guess = actual; phase = FPhase.PLAN
                                } else phase = FPhase.REFLECT
                            }
                        }
                    }
                    FPhase.REFLECT, FPhase.END -> {
                        val (options, answer) = task.reflect
                        val right = picked?.let { it.effect > 0 } == true
                        MascotSays(
                            if (phase == FPhase.REFLECT) "일지를 떠올려 봐요. 다음 중 손님이 많아지는 단서는?"
                            else if (right) "맞아요! ${picked!!.why}." else "아쉬워요! ${answer.label}에 손님이 많았어요. ${answer.why}.",
                            speak = phase == FPhase.END, face = if (phase == FPhase.END && right) Face.CHEER else Face.THINK, fontSize = 19.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        if (phase == FPhase.REFLECT) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                options.forEach { c ->
                                    Column(
                                        Modifier.weight(1f).testTag("reflect:${c.name}").clip(RoundedCornerShape(22.dp)).background(Color.White).border(3.dp, C.Line, RoundedCornerShape(22.dp))
                                            .clickable { picked = c; phase = FPhase.END; play(if (c.effect > 0) Sfx.CORRECT else Sfx.OOPS) }.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Canvas(Modifier.size(56.dp)) { drawClue(c) }
                                        Text(c.label, style = jua(19.sp), textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        } else {
                            // 알게 된 것: 이번 놀이에 나온 단서들이 손님을 늘렸는지 줄였는지
                            Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E7)) {
                                Text("알게 된 것", style = jua(20.sp, C.GoldDeep))
                                Spacer(Modifier.height(4.dp))
                                (log.flatMap { it.clues } + task.days.flatten()).distinct().filter { it.effect != 0 }.sortedByDescending { it.effect }.forEach { c ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                                        Canvas(Modifier.size(34.dp)) { drawClue(c) }
                                        Spacer(Modifier.width(6.dp))
                                        Text(c.label, style = jua(19.sp), modifier = Modifier.weight(1f))
                                        Text(if (c.effect > 0) "손님 많아요 ▲" else "손님 적어요 ▼", style = jua(18.sp, if (c.effect > 0) C.MintDeep else C.RedDeep))
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            ChunkyButton("결과 보기", color, Modifier.fillMaxWidth()) {
                                val stars = Forecast.stars(task, predictions, right).let { if (hints > 0) minOf(it, 2) else it }
                                val acc = predictions.indices.map { i -> (1f - abs(predictions[i] - task.actual[i]).toFloat() / task.actual[i].coerceAtLeast(1)).coerceAtLeast(0f) }.average().toFloat()
                                val hits = predictions.indices.count { abs(predictions[it] - task.actual[it]) <= task.tolerance }
                                val sold = predictions.indices.sumOf { minOf(predictions[it], task.actual[it]) }
                                onDone(Outcome(
                                    stars, acc,
                                    "두 날 중 ${hits}번 잘 예상했어요." + if (right) " 손님을 늘리는 단서도 찾았어요!" else " 일지의 단서를 견줘 보면 더 잘 맞힐 수 있어요.",
                                    hints = hints, seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                                    met = crowd.take(3), bonusCoins = (sold * 20).coerceAtMost(300),
                                ))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Toast(if (phase == FPhase.DAYEND && abs(predictions[day] - actual) <= task.tolerance) "잘 예상했어요!" else null, C.Mint)
        }
    }
}

private fun dayLine(p: Int, a: Int, tol: Int): String = when {
    p == a -> "딱 맞혔어요! 일지를 잘 살펴봤어요."
    abs(p - a) <= tol -> "거의 맞혔어요! 잘 예상했어요."
    a > p -> "생각보다 많이 왔어요. 어떤 단서 때문일까요?"
    else -> "생각보다 적게 왔어요. 어떤 단서 때문일까요?"
}

/** 일지 한 줄: 단서들 + 손님 수 (오늘과 같은 단서는 초록 테두리) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryRow(r: DayRecord, today: List<Clue>?, highlight: Boolean) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (highlight) Color(0xFFE6F7FF) else if (r.mine) Color(0xFFFFF4DA) else Color.White)
            .border(if (highlight) 3.dp else 1.5.dp, if (highlight) C.Sky else C.Line, RoundedCornerShape(18.dp)).padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                r.clues.forEach { c -> ClueChip(c, big = false, same = today?.contains(c) == true) }
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (r.mine) Text("내 장사", style = jua(13.sp, C.GoldDeep))
                Text("${r.customers}명", style = jua(26.sp, C.RedDeep))
            }
        }
        // 손님 수 그림 (사람 머리 점)
        Row(Modifier.padding(top = 4.dp)) {
            repeat(r.customers) { Box(Modifier.padding(end = 2.dp).size(10.dp).clip(CircleShape).background(C.Gold)) }
        }
    }
}

/** 단서 칩: 그림 + 이름 */
@Composable
fun ClueChip(c: Clue, big: Boolean, same: Boolean = false, dark: Boolean = false) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (dark) Color(0xCC1E2558) else if (same) Color(0xFFE3F7EC) else Color(0xFFF6F0E6))
            .border(if (same) 2.dp else 0.dp, if (same) C.Mint else Color.Transparent, RoundedCornerShape(50))
            .padding(start = 4.dp, end = if (big) 14.dp else 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(if (big) 36.dp else 26.dp)) { drawClue(c) }
        Spacer(Modifier.width(4.dp))
        Text(c.label, style = jua(if (big) 21.sp else 15.sp, if (dark) Color.White else C.Ink))
    }
}

/** 구워 둔 붕어빵: 판 것은 흐리게 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreadStock(baked: Int, sold: Int) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until baked) BreadArt(Modifier.size(34.dp, 24.dp).graphicsLayer { alpha = if (i < sold) 0.22f else 1f }, 1f)
        if (baked == 0) Text("붕어빵을 하나도 굽지 않았어요", style = jua(16.sp, C.InkSoft))
    }
}

private fun DrawScope.drawNotebook() {
    val w = size.width
    drawRoundRect(Color(0xFFC98B4F), Offset(w * 0.12f, 0f), Size(w * 0.76f, w), CornerRadius(w * 0.1f))
    drawRoundRect(Color(0xFFFFF8E7), Offset(w * 0.22f, w * 0.08f), Size(w * 0.6f, w * 0.84f), CornerRadius(w * 0.06f))
    for (k in 1..3) drawLine(Color(0xFFD9C9AE), Offset(w * 0.3f, w * (0.25f + k * 0.15f)), Offset(w * 0.74f, w * (0.25f + k * 0.15f)), w * 0.05f, StrokeCap.Round)
    drawLine(Color(0xFFEB5043), Offset(w * 0.3f, w * 0.25f), Offset(w * 0.6f, w * 0.25f), w * 0.07f, StrokeCap.Round)
}

/** 단서 그림 (날씨·요일·행사·할인·계절) */
fun DrawScope.drawClue(c: Clue) {
    val w = size.minDimension
    val o = Offset((size.width - w) / 2, (size.height - w) / 2)
    fun p(x: Float, y: Float) = o + Offset(x * w, y * w)
    fun sun(cx: Float, cy: Float, r: Float, col: Color = Color(0xFFFFC234)) {
        for (k in 0 until 8) {
            val a = k * Math.PI.toFloat() / 4
            drawLine(col, p(cx + cos(a) * r * 1.25f, cy + sin(a) * r * 1.25f), p(cx + cos(a) * r * 1.7f, cy + sin(a) * r * 1.7f), w * 0.06f, StrokeCap.Round)
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0A0), col), p(cx - r * 0.3f, cy - r * 0.3f), r * w * 1.4f), r * w, p(cx, cy))
    }
    fun cloud(cy: Float, col: Color) {
        drawCircle(col, w * 0.17f, p(0.34f, cy)); drawCircle(col, w * 0.22f, p(0.52f, cy - 0.06f)); drawCircle(col, w * 0.16f, p(0.7f, cy))
        drawRoundRect(col, p(0.2f, cy), Size(w * 0.62f, w * 0.16f), CornerRadius(w * 0.08f))
    }
    when (c) {
        Clue.COLD -> {
            drawRoundRect(Color(0xFFDDE8F5), p(0.38f, 0.08f), Size(w * 0.24f, w * 0.62f), CornerRadius(w * 0.12f))
            drawRoundRect(Color(0xFF3D8BEA), p(0.44f, 0.4f), Size(w * 0.12f, w * 0.34f), CornerRadius(w * 0.06f))
            drawCircle(Color(0xFF3D8BEA), w * 0.17f, p(0.5f, 0.78f))
            drawCircle(Color(0x88FFFFFF), w * 0.05f, p(0.45f, 0.74f))
            for (k in 0 until 3) drawLine(Color(0xFF7A8AA0), p(0.62f, 0.2f + k * 0.12f), p(0.7f, 0.2f + k * 0.12f), w * 0.035f, StrokeCap.Round)
        }
        Clue.MILD -> { sun(0.42f, 0.42f, 0.2f); cloud(0.7f, Color(0xFFF2F5FA)) }
        Clue.RAIN -> {
            cloud(0.42f, Color(0xFFA7B4C8))
            for (k in 0 until 4) drawLine(Color(0xFF3D9BFF), p(0.28f + k * 0.15f, 0.66f), p(0.24f + k * 0.15f, 0.84f), w * 0.05f, StrokeCap.Round)
        }
        Clue.SNOW -> {
            cloud(0.4f, Color(0xFFE6ECF7))
            for ((x, y) in listOf(0.3f to 0.72f, 0.52f to 0.82f, 0.72f to 0.7f)) {
                for (k in 0 until 3) { val a = k * Math.PI.toFloat() / 3; drawLine(Color(0xFF7FB6F2), p(x - cos(a) * 0.07f, y - sin(a) * 0.07f), p(x + cos(a) * 0.07f, y + sin(a) * 0.07f), w * 0.035f, StrokeCap.Round) }
            }
        }
        Clue.WEEKDAY, Clue.WEEKEND -> {
            val red = c == Clue.WEEKEND
            drawRoundRect(Color.White, p(0.14f, 0.16f), Size(w * 0.72f, w * 0.7f), CornerRadius(w * 0.1f))
            drawRoundRect(if (red) Color(0xFFEB5043) else Color(0xFF6B8BD8), p(0.14f, 0.16f), Size(w * 0.72f, w * 0.2f), CornerRadius(w * 0.1f))
            drawRoundRect(Color(0x33000000), p(0.14f, 0.16f), Size(w * 0.72f, w * 0.7f), CornerRadius(w * 0.1f), style = Stroke(w * 0.03f))
            for (k in 0 until 2) drawLine(Color(0xFF5A5A66), p(0.32f + k * 0.36f, 0.08f), p(0.32f + k * 0.36f, 0.24f), w * 0.05f, StrokeCap.Round)
            for (r in 0 until 2) for (k in 0 until 3) {
                val on = red && k == 2
                drawRoundRect(if (on) Color(0xFFEB5043) else Color(0xFFD9DDE6), p(0.22f + k * 0.2f, 0.44f + r * 0.18f), Size(w * 0.14f, w * 0.12f), CornerRadius(w * 0.03f))
            }
        }
        Clue.NO_EVENT, Clue.REGULAR, Clue.SPRING -> when (c) {
            Clue.SPRING -> {
                for (k in 0 until 5) { val a = k * 2 * Math.PI.toFloat() / 5; drawCircle(Color(0xFFFF9EC0), w * 0.15f, p(0.5f + cos(a) * 0.17f, 0.42f + sin(a) * 0.17f)) }
                drawCircle(Color(0xFFFFD34D), w * 0.1f, p(0.5f, 0.42f))
                drawLine(Color(0xFF3FA66B), p(0.5f, 0.6f), p(0.5f, 0.92f), w * 0.05f, StrokeCap.Round)
            }
            Clue.REGULAR -> tag(p(0f, 0f), w, Color(0xFFD9CFC2), "값")
            else -> { drawCircle(Color(0xFFE2D8CA), w * 0.32f, p(0.5f, 0.5f), style = Stroke(w * 0.06f)); drawLine(Color(0xFFC9BCA9), p(0.34f, 0.5f), p(0.66f, 0.5f), w * 0.07f, StrokeCap.Round) }
        }
        Clue.FESTIVAL -> {
            listOf(Triple(0.32f, 0.36f, Color(0xFFFF6B6B)), Triple(0.56f, 0.28f, Color(0xFFFFC94A)), Triple(0.72f, 0.42f, Color(0xFF6BB8FF))).forEach { (x, y, col) ->
                drawLine(Color(0xFF8A7A6A), p(x, y + 0.18f), p(0.5f, 0.94f), w * 0.02f)
                drawOval(col, p(x - 0.13f, y - 0.17f), Size(w * 0.26f, w * 0.34f))
                drawCircle(Color(0x66FFFFFF), w * 0.04f, p(x - 0.05f, y - 0.07f))
            }
        }
        Clue.VACATION -> {
            drawRoundRect(Color(0xFFFF8A3D), p(0.22f, 0.24f), Size(w * 0.56f, w * 0.64f), CornerRadius(w * 0.16f))
            drawRoundRect(Color(0xFFE06A20), p(0.32f, 0.54f), Size(w * 0.36f, w * 0.24f), CornerRadius(w * 0.06f))
            drawArc(Color(0xFFB85414), 180f, 180f, false, p(0.34f, 0.08f), Size(w * 0.32f, w * 0.32f), style = Stroke(w * 0.06f))
            drawLine(Color(0xFF8A3A0A), p(0.18f, 0.18f), p(0.82f, 0.92f), w * 0.07f, StrokeCap.Round)
        }
        Clue.ONE_PLUS -> tag(p(0f, 0f), w, Color(0xFFEB5043), "1+1")
        Clue.WINTER -> {
            for (k in 0 until 3) { val a = k * Math.PI.toFloat() / 3; drawLine(Color(0xFF5DA9F0), p(0.5f - cos(a) * 0.36f, 0.5f - sin(a) * 0.36f), p(0.5f + cos(a) * 0.36f, 0.5f + sin(a) * 0.36f), w * 0.07f, StrokeCap.Round) }
            drawCircle(Color(0xFFCDE6FF), w * 0.1f, p(0.5f, 0.5f))
        }
        Clue.SUMMER -> {
            drawArc(Color(0xFF3FA66B), 0f, 180f, true, p(0.1f, 0.2f), Size(w * 0.8f, w * 0.8f))
            drawArc(Color(0xFFFF5A6E), 0f, 180f, true, p(0.17f, 0.27f), Size(w * 0.66f, w * 0.66f))
            for (k in 0 until 4) drawOval(Color(0xFF3A2A22), p(0.3f + k * 0.12f, 0.66f - (k % 2) * 0.05f), Size(w * 0.05f, w * 0.08f))
        }
    }
}

private fun DrawScope.tag(o: Offset, w: Float, col: Color, text: String) {
    val path = Path().apply {
        moveTo(o.x + w * 0.08f, o.y + w * 0.5f); lineTo(o.x + w * 0.3f, o.y + w * 0.2f); lineTo(o.x + w * 0.92f, o.y + w * 0.2f)
        lineTo(o.x + w * 0.92f, o.y + w * 0.8f); lineTo(o.x + w * 0.3f, o.y + w * 0.8f); close()
    }
    drawPath(path, col)
    drawCircle(Color.White, w * 0.06f, o + Offset(w * 0.28f, w * 0.5f))
    // 글자는 굵은 흰 막대로 (그림 속 글씨)
    if (text == "1+1") {
        val y0 = w * 0.36f; val y1 = w * 0.64f
        drawLine(Color.White, o + Offset(w * 0.46f, y0), o + Offset(w * 0.46f, y1), w * 0.06f, StrokeCap.Round)
        drawLine(Color.White, o + Offset(w * 0.56f, w * 0.5f), o + Offset(w * 0.7f, w * 0.5f), w * 0.05f, StrokeCap.Round)
        drawLine(Color.White, o + Offset(w * 0.63f, w * 0.43f), o + Offset(w * 0.63f, w * 0.57f), w * 0.05f, StrokeCap.Round)
        drawLine(Color.White, o + Offset(w * 0.8f, y0), o + Offset(w * 0.8f, y1), w * 0.06f, StrokeCap.Round)
    } else {
        drawCircle(Color(0x88FFFFFF), w * 0.08f, o + Offset(w * 0.62f, w * 0.5f))
    }
}
