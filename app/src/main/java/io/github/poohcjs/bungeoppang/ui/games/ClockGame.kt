package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Clock
import io.github.poohcjs.bungeoppang.game.ClockAsk
import io.github.poohcjs.bungeoppang.game.ClockTime
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.durationText
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.Jua
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Stepper
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val HourRed = Color(0xFFE8574B)
private val MinuteBlue = Color(0xFF3D8BEA)

@Composable
fun ClockGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val qs = remember { Clock.make(level, Random(System.nanoTime())) }
    var round by remember { mutableIntStateOf(0) }
    var tries by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf<Boolean?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val wrong = remember { mutableStateListOf<Int>() }
    var firstTry by remember { mutableIntStateOf(0) }
    var retried by remember { mutableIntStateOf(0) }
    var toast by remember { mutableStateOf<String?>(null) }
    val start = remember { System.currentTimeMillis() }
    val q = qs[round]
    // 맞추기: 지금 맞춘 시각
    var setH by remember { mutableIntStateOf(q.shown.h) }
    var setM by remember { mutableIntStateOf(q.shown.m) }
    // 바늘이 부드럽게 돌아가게 (총 분)
    val shownMin = remember { Animatable(q.shown.total.toFloat()) }
    val scope = rememberCoroutineScope()
    val play = sfx()
    val color = C.of(Skill.CLOCK.argb)
    val legend = level <= 5

    LaunchedEffect(round) {
        setH = q.shown.h; setM = q.shown.m
        shownMin.snapTo(q.shown.total.toFloat())
    }
    LaunchedEffect(toast) { if (toast != null) { delay(1000); toast = null } }

    fun moveTo(t: ClockTime) {
        scope.launch {
            // 늘 앞으로 (시계 방향으로) 돌아가게
            var target = t.total.toFloat()
            while (target < shownMin.value - 360f) target += 720f
            if (Motion.still) shownMin.snapTo(target) else shownMin.animateTo(target, tween(if (q.ask == ClockAsk.LATER) 1400 else 350, easing = FastOutSlowInEasing))
        }
    }

    fun answer(ok: Boolean, i: Int) {
        if (solved != null) return
        if (ok) {
            play(Sfx.CORRECT)
            if (tries == 0) firstTry++ else retried++
            solved = true; toast = "맞아요!"; message = null
            if (q.ask == ClockAsk.LATER) moveTo(q.target)
        } else {
            play(Sfx.OOPS)
            wrong += i; tries++
            if (tries >= 2) {
                solved = false; message = null
                if (q.ask == ClockAsk.LATER || q.ask == ClockAsk.SET) moveTo(q.target)
            } else message = hint(q.ask)
        }
    }

    GameFrame(Skill.CLOCK.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(Clock.ROUNDS) { i ->
                        Box(Modifier.padding(horizontal = 5.dp).size(if (i == round) 18.dp else 13.dp).clip(CircleShape)
                            .background(if (i < round) color else if (i == round) color.copy(alpha = 0.6f) else Color(0x22000000)))
                    }
                }
                Spacer(Modifier.height(6.dp))
                MascotSays(
                    when {
                        solved == true -> "맞아요! ${q.explain}"
                        solved == false -> "정답을 볼까요? ${q.explain}"
                        message != null -> message!!
                        else -> q.story
                    },
                    face = when (solved) { true -> Face.CHEER; false -> Face.THINK; null -> if (message != null) Face.THINK else Face.HAPPY },
                    fontSize = 19.sp,
                )
                Spacer(Modifier.height(8.dp))
                // 시계
                if (q.ask == ClockAsk.SPAN) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("문 연 시각" to q.shown, "문 닫은 시각" to q.target).forEach { (label, t) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ShopClock(t.total.toFloat(), q.minuteNumbers, Modifier.size(156.dp))
                                Text(label, style = jua(18.sp, C.InkSoft))
                                if (solved != null) Text(t.text, style = jua(22.sp, C.Ink))
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ShopClock(shownMin.value, q.minuteNumbers, Modifier.size(236.dp))
                    }
                }
                if (legend) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                        LegendChip(HourRed, "짧은 바늘 = 시")
                        Spacer(Modifier.width(8.dp))
                        LegendChip(MinuteBlue, "긴 바늘 = 분")
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (solved == null) {
                    when (q.ask) {
                        ClockAsk.SET -> {
                            Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
                                Text("지금 맞춘 시각: ${ClockTime(setH, setM).text}", style = jua(22.sp, C.Ink), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("시", style = jua(22.sp, HourRed), modifier = Modifier.width(30.dp))
                                    Stepper("${setH}시", {
                                        setH = if (setH == 1) 12 else setH - 1; moveTo(ClockTime(setH, setM))
                                    }, {
                                        setH = setH % 12 + 1; moveTo(ClockTime(setH, setM))
                                    }, Modifier.weight(1f))
                                }
                                if (q.step > 0) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("분", style = jua(22.sp, MinuteBlue), modifier = Modifier.width(30.dp))
                                        Stepper("${setM}분", {
                                            setM = Math.floorMod(setM - q.step, 60); moveTo(ClockTime(setH, setM))
                                        }, {
                                            setM = (setM + q.step) % 60; moveTo(ClockTime(setH, setM))
                                        }, Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            ChunkyButton("다 맞췄어요!", color, Modifier.fillMaxWidth().testTag("clock:done")) {
                                answer(setH == q.target.h && setM == q.target.m, -1)
                            }
                        }
                        ClockAsk.SPAN -> OptionGrid(q.spanOptions.map { durationText(it) }, q.spanOptions.indexOf(q.minutes), wrong, color) { i -> answer(q.spanOptions[i] == q.minutes, i) }
                        else -> OptionGrid(q.timeOptions.map { it.text }, q.timeOptions.indexOf(q.target), wrong, color) { i -> answer(q.timeOptions[i] == q.target, i) }
                    }
                } else {
                    val last = round == qs.lastIndex
                    ChunkyButton(if (last) "결과 보기" else "다음 문제", color, Modifier.fillMaxWidth().testTag("clock:next")) {
                        if (last) {
                            onDone(Outcome(
                                Clock.stars(firstTry, retried), (firstTry + retried * 0.5f) / Clock.ROUNDS,
                                "네 문제 중 ${firstTry}번 바로 맞혔어요." + if (retried > 0) " 도움말을 보고 ${retried}번 더 맞혔어요." else "",
                                hints = retried + (Clock.ROUNDS - firstTry - retried), seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                            ))
                        } else { round++; tries = 0; solved = null; message = null; wrong.clear() }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Toast(toast, C.Mint)
        }
    }
}

private fun hint(a: ClockAsk) = when (a) {
    ClockAsk.READ -> "다시 봐요! 짧은 빨간 바늘이 '시', 긴 파란 바늘이 '분'이에요."
    ClockAsk.SET -> "다시 맞춰 봐요! 짧은 빨간 바늘은 시, 긴 파란 바늘은 분을 나타내요."
    ClockAsk.LATER -> "다시 생각해 봐요! 1시간이 지나면 짧은 바늘이 숫자 한 칸을 가요. 손가락으로 한 칸씩 세어 봐요."
    ClockAsk.SPAN -> "다시 생각해 봐요! 짧은 바늘이 숫자 몇 칸을 지나갔는지 세어 봐요."
}

@Composable
private fun LegendChip(c: Color, label: String) {
    Row(Modifier.clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(18.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(c))
        Spacer(Modifier.width(6.dp))
        Text(label, style = jua(15.sp, C.Ink))
    }
}

@Composable
private fun OptionGrid(labels: List<String>, answerIndex: Int, wrong: List<Int>, color: Color, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.indices.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { i ->
                    val off = i in wrong
                    ChunkyButton(labels[i], if (off) Color(0xFFD9CFC2) else color, Modifier.weight(1f).testTag(if (i == answerIndex) "clock:ok" else "clock:no$i"),
                        enabled = !off, fontSize = 24.sp, sound = null) { onPick(i) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** 가게 벽시계: 나무 테두리 + 줄무늬 차양 장식, 빨간 시침·파란 분침. totalMin: 12시 기준 지난 분 */
@Composable
fun ShopClock(totalMin: Float, minuteNumbers: Boolean, modifier: Modifier) {
    val tm = rememberTextMeasurer()
    Canvas(modifier) { drawShopClock(totalMin, minuteNumbers, tm) }
}

fun DrawScope.drawShopClock(totalMin: Float, minuteNumbers: Boolean, tm: androidx.compose.ui.text.TextMeasurer) {
    val R = size.minDimension * 0.42f
    val c = Offset(size.width / 2, size.height / 2 + R * 0.08f)
    // 벽에 건 끈과 못
    drawLine(Color(0xFF8A5A30), c - Offset(R * 0.45f, R * 0.88f), c - Offset(0f, R * 1.16f), R * 0.03f)
    drawLine(Color(0xFF8A5A30), c + Offset(R * 0.45f, -R * 0.88f), c - Offset(0f, R * 1.16f), R * 0.03f)
    drawCircle(Color(0xFF5A4636), R * 0.05f, c - Offset(0f, R * 1.16f))
    // 그림자 + 나무 테두리
    drawCircle(Color(0x33000000), R * 1.04f, c + Offset(R * 0.03f, R * 0.06f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFE6B47C), Color(0xFFC98B4F), Color(0xFF94592C)), c - Offset(R * 0.3f, R * 0.4f), R * 1.5f), R * 1.04f, c)
    drawCircle(Color(0x55FFFFFF), R * 0.99f, c, style = Stroke(R * 0.02f))
    // 줄무늬 차양 장식 (가게 시계)
    val aw = R * 1.0f; val ah = R * 0.2f; val ax = c.x - aw / 2; val ay = c.y - R * 1.12f
    clipPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(ax, ay, ax + aw, ay + ah, CornerRadius(ah * 0.3f))) }) {
        for (k in 0 until 6) drawRect(if (k % 2 == 0) Color(0xFFEB5043) else Color(0xFFFFF6E8), Offset(ax + aw * k / 6f, ay), Size(aw / 6f + 1f, ah))
    }
    for (k in 0 until 6) drawArc(if (k % 2 == 0) Color(0xFFEB5043) else Color(0xFFFFF6E8), 0f, 180f, true, Offset(ax + aw * k / 6f, ay + ah * 0.6f), Size(aw / 6f, ah * 0.7f))
    // 시계 판
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFDF6), Color(0xFFFFF1D8)), c - Offset(R * 0.2f, R * 0.25f), R), R * 0.86f, c)
    drawCircle(Color(0x22A0601E), R * 0.86f, c, style = Stroke(R * 0.02f))
    // 눈금
    for (k in 0 until 60) {
        val a = (k * 6f - 90f) * PI.toFloat() / 180f
        val big = k % 5 == 0
        val r1 = R * (if (big) 0.72f else 0.77f); val r2 = R * 0.82f
        drawLine(if (big) Color(0xFF6E4A2E) else Color(0x66A0601E), c + Offset(cos(a), sin(a)) * r1, c + Offset(cos(a), sin(a)) * r2, R * (if (big) 0.025f else 0.012f), StrokeCap.Round)
    }
    // 숫자 (시) · 분 숫자 도움
    val hs = TextStyle(fontFamily = Jua, fontSize = (R * 0.19f / density).sp, color = Color(0xFF4A2C17))
    for (n in 1..12) {
        val a = (n * 30f - 90f) * PI.toFloat() / 180f
        val l = tm.measure("$n", hs)
        val p = c + Offset(cos(a), sin(a)) * (R * 0.58f)
        drawText(l, topLeft = p - Offset(l.size.width / 2f, l.size.height / 2f))
    }
    if (minuteNumbers) {
        val ms = TextStyle(fontFamily = Jua, fontSize = (R * 0.085f / density).sp, color = Color.White)
        for (n in 0 until 12) {
            val a = (n * 30f - 90f) * PI.toFloat() / 180f
            val p = c + Offset(cos(a), sin(a)) * (R * 0.95f)
            drawCircle(MinuteBlue, R * 0.075f, p)
            val l = tm.measure("${n * 5}", ms)
            drawText(l, topLeft = p - Offset(l.size.width / 2f, l.size.height / 2f))
        }
    }
    // 바늘 (그림자 → 시침 → 분침)
    val hourDeg = (totalMin / 60f) * 30f
    val minDeg = (totalMin % 60f) * 6f
    fun hand(deg: Float, len: Float, w: Float, col: Color, shadow: Boolean) {
        rotate(deg, c) {
            val off = if (shadow) Offset(R * 0.025f, R * 0.04f) else Offset.Zero
            val p = Path().apply {
                moveTo(c.x - w / 2 + off.x, c.y + R * 0.1f + off.y)
                lineTo(c.x - w * 0.4f + off.x, c.y - len + w + off.y)
                quadraticTo(c.x + off.x, c.y - len - w * 0.4f + off.y, c.x + w * 0.4f + off.x, c.y - len + w + off.y)
                lineTo(c.x + w / 2 + off.x, c.y + R * 0.1f + off.y)
                close()
            }
            drawPath(p, if (shadow) Color(0x33000000) else col)
        }
    }
    hand(hourDeg, R * 0.44f, R * 0.11f, HourRed, true)
    hand(minDeg, R * 0.7f, R * 0.075f, MinuteBlue, true)
    hand(hourDeg, R * 0.44f, R * 0.11f, HourRed, false)
    hand(minDeg, R * 0.7f, R * 0.075f, MinuteBlue, false)
    drawCircle(Color(0xFF4A2C17), R * 0.07f, c)
    drawCircle(Color(0xFFFFD34D), R * 0.035f, c)
    // 유리 반사
    drawArc(Color(0x40FFFFFF), 200f, 70f, false, Offset(c.x - R * 0.7f, c.y - R * 0.7f), Size(R * 1.4f, R * 1.4f), style = Stroke(R * 0.06f, cap = StrokeCap.Round))
}
