package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.BunShape
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.PLATE_NAMES
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Sort
import io.github.poohcjs.bungeoppang.game.SortMode
import io.github.poohcjs.bungeoppang.game.SortRule
import io.github.poohcjs.bungeoppang.game.SortRun
import io.github.poohcjs.bungeoppang.game.hasBatchim
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.drawPlateCard
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** 진열하기: 쟁반의 빵 접시를 규칙에 맞는 진열칸에 놓는다. 높은 단계는 규칙을 스스로 찾고, 규칙이 바뀌면 알아챈다 */
@Composable
fun DisplayGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val run = remember { val r = io.github.poohcjs.bungeoppang.ui.Auto.random(); SortRun(Sort.make(level, r), r) }
    val task = run.task
    // 화면에 보이는 것은 상태로 (run은 보통 객체라 바뀌어도 다시 그려지지 않는다)
    var card by remember { mutableStateOf(run.card) }
    var rule by remember { mutableStateOf(run.rule) }
    var index by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<Boolean?>(null) }
    var showRight by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    var hints by remember { mutableIntStateOf(0) }
    val placed = remember { androidx.compose.runtime.mutableStateListOf(*Array(task.keys.size) { 0 }) }
    val pop = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val color = C.of(Skill.DISPLAY.argb)
    val hidden = Sort.hidden(task)
    val busy = showRight != null

    LaunchedEffect(toast) { if (toast != null) { delay(1300); toast = null } }

    fun ruleLine(r: SortRule) = "규칙: ${r.how} 놓아요"

    fun pick(b: Int) {
        if (finished || busy) return
        val right = run.basketFor(card)
        val was = rule
        val (ok, switched) = run.answer(b)
        if (ok) {
            play(Sfx.CORRECT); placed[b]++; feedback = true
            message = null
        } else {
            play(Sfx.OOPS); feedback = false
            scope.launch { shake.snapTo(0f); repeat(3) { shake.animateTo(1f, tween(40)); shake.animateTo(-1f, tween(40)) }; shake.animateTo(0f, tween(40)) }
            message = when {
                !hidden -> valueText(card.value(was), was).let { v -> "이 접시는 '$v'${if (hasBatchim(v)) "이라서" else "라서"} 반짝이는 칸이에요." }
                run.wrongInRow >= 4 -> { hints++; "도움: 지금 규칙은 '${run.rule.label}'이에요. ${run.rule.how} 놓아 봐요!" }
                run.wrongInRow >= 2 -> "모양, 접시 색, 개수 중에서 다른 것으로 생각해 봐요."
                else -> "아니에요! 다른 규칙일까요?"
            }
            // 알려 주는 단계는 맞는 칸을 잠깐 보여 준다 (틀린 채로 기억하지 않게)
            if (!hidden) { showRight = right; scope.launch { delay(1100); showRight = null } }
        }
        if (switched) {
            when (task.mode) {
                SortMode.SWITCH -> { play(Sfx.BELL); toast = "규칙이 바뀌었어요!"; message = ruleLine(run.rule) }
                SortMode.HIDDEN_CUED -> { play(Sfx.BELL); toast = "규칙이 바뀌었어요!"; message = "새 규칙을 찾아봐요!" }
                else -> {}
            }
        }
        if (run.done) finished = true
        card = run.card; rule = run.rule; index = run.index
        scope.launch { pop.snapTo(0.6f); pop.animateTo(1f, spring(dampingRatio = 0.5f)) }
    }

    GameFrame(Skill.DISPLAY.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // 몇 번째 접시
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x1A000000))) {
                    Box(Modifier.fillMaxWidth(index / task.cards.size.toFloat()).height(12.dp).clip(RoundedCornerShape(6.dp)).background(color))
                }
                Spacer(Modifier.height(8.dp))
                MascotSays(
                    when {
                        finished -> "진열 끝! ${task.cards.size}접시 중 ${run.correct}접시를 알맞게 놓았어요."
                        message != null -> message!!
                        hidden && run.index == 0 -> "이번엔 규칙을 알려 주지 않아요. 놓아 보고 '맞아요/아니에요'를 보고 규칙을 찾아요!"
                        hidden -> if (feedback == true) "맞아요! 그 규칙대로 계속해요." else "규칙을 찾아봐요!"
                        else -> ruleLine(rule)
                    },
                    face = when { finished -> Face.CHEER; feedback == false -> Face.THINK; else -> Face.HAPPY }, mascotSize = 76.dp, fontSize = 19.sp,
                )
                Spacer(Modifier.height(8.dp))
                // 규칙 표 (알려 주는 단계) 또는 물음표 (찾는 단계)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    task.varying.forEach { r ->
                        val on = !hidden && r == rule
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) color else Color.White)
                                .border(2.dp, if (on) color else C.Line, RoundedCornerShape(14.dp)).padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (hidden) "${r.label}?" else r.label, style = jua(18.sp, if (on) Color.White else C.InkSoft)) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                // 쟁반 위 지금 접시
                if (!finished) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(200.dp, 132.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
                            drawTray(size.width, size.height)
                            drawPlateCard(card, Rect(Offset(size.width * 0.12f, size.height * 0.02f), Size(size.width * 0.76f, size.height * 0.86f)))
                        }
                    }
                    Text("이 접시는 어디에 놓을까요?", style = jua(19.sp, C.InkSoft), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                }
                // 진열장
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.verticalGradient(listOf(Color(0xFFC98B4F), Color(0xFF94592C)))).padding(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(Color(0xFFEFF9FF), Color(0xFFD7EEF9)))).padding(6.dp)
                            .graphicsLayer { translationX = shake.value * 8.dp.toPx() },
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        task.keys.forEachIndexed { i, key ->
                            val right = !finished && i == run.basketFor(card, rule)
                            val glow = showRight == i
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                    .background(if (glow) Color(0xFFDFF7EA) else Color(0x66FFFFFF))
                                    .border(if (glow) 4.dp else 2.dp, if (glow) C.Mint else Color(0x553D9BFF), RoundedCornerShape(14.dp))
                                    .testTag(if (right) "sort:ok" else "sort:no$i")
                                    .clickable(enabled = !finished && !busy) { pick(i) }.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Canvas(Modifier.fillMaxWidth().aspectRatio(1.25f)) { drawPlateCard(key, Rect(Offset.Zero, size)) }
                                Spacer(Modifier.height(4.dp))
                                // 놓인 접시 수 (쌓인 접시)
                                Canvas(Modifier.fillMaxWidth().height(34.dp)) { drawStack(placed[i], size.width, size.height) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (finished) {
                    val acc = run.accuracy
                    ChunkyButton("결과 보기", color, Modifier.fillMaxWidth().testTag("sort:done")) {
                        onDone(Outcome(
                            Sort.stars(task, acc), acc,
                            "${task.cards.size}접시 중 ${run.correct}접시를 알맞게 놓았어요." + if (run.switches > 0) " 바뀐 규칙을 ${run.switches}번 따라갔어요." else "",
                            hints = hints, seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                        ))
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            Toast(toast, C.Gold)
        }
    }
}

private fun valueText(v: Int, r: SortRule) = when (r) {
    SortRule.SHAPE -> BunShape.entries[v].label
    SortRule.COLOR -> "${PLATE_NAMES[v]} 접시"
    SortRule.COUNT -> "${v}개"
}

/** 쟁반 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTray(w: Float, h: Float) {
    drawRoundRect(Color(0x30000000), Offset(w * 0.04f, h * 0.62f), Size(w * 0.92f, h * 0.34f), CornerRadius(h * 0.17f))
    drawRoundRect(Color(0xFF8A5A30), Offset(w * 0.03f, h * 0.56f), Size(w * 0.94f, h * 0.34f), CornerRadius(h * 0.17f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE2B07A), Color(0xFFC98B4F)), h * 0.58f, h * 0.88f), Offset(w * 0.05f, h * 0.58f), Size(w * 0.9f, h * 0.29f), CornerRadius(h * 0.15f))
}

/** 진열칸 아래: 놓은 접시가 차곡차곡 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStack(n: Int, w: Float, h: Float) {
    val k = n.coerceAtMost(8)
    for (j in 0 until k) {
        val y = h - 6f - j * (h - 10f) / 8f
        drawOval(Color(0xFFB9C4CE), Offset(w * 0.18f, y - 5f), Size(w * 0.64f, 9f))
        drawOval(Color.White, Offset(w * 0.2f, y - 6f), Size(w * 0.6f, 7f))
    }
    if (n == 0) drawLine(Color(0x33000000), Offset(w * 0.25f, h - 6f), Offset(w * 0.75f, h - 6f), 2f)
}
