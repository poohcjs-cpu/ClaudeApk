package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.PItem
import io.github.poohcjs.bungeoppang.game.PKind
import io.github.poohcjs.bungeoppang.game.Pattern
import io.github.poohcjs.bungeoppang.game.PatternTask
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.drawFish
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.launch
import kotlin.random.Random

/** 묶음 도움말 색 (번갈아) */
private val CHUNK = listOf(Color(0xFFFFE3EE), Color(0xFFE2F0FF))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatternGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val keeperAnimal = LocalStore.current?.keeper?.animal
    val tasks = remember { Pattern.make(level, Random(System.nanoTime()), keeperAnimal) }
    var round by remember { mutableIntStateOf(0) }
    var tries by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf<Boolean?>(null) }   // null 푸는 중, true 맞힘, false 정답 보여 줌
    val wrong = remember { mutableStateListOf<Int>() }
    var firstTry by remember { mutableIntStateOf(0) }
    var retried by remember { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val color = C.of(Skill.PATTERN.argb)
    val task = tasks[round]

    fun pick(i: Int) {
        if (solved != null || i in wrong) return
        if (task.options[i] == task.answer) {
            play(Sfx.CORRECT)
            if (tries == 0) firstTry++ else retried++
            solved = true
        } else {
            play(Sfx.OOPS)
            scope.launch { shake.snapTo(0f); repeat(3) { shake.animateTo(1f, tween(40)); shake.animateTo(-1f, tween(40)) }; shake.animateTo(0f, tween(40)) }
            wrong += i
            tries++
            if (tries == 1) { hint = true; hints++ } else solved = false
        }
    }

    GameFrame(Skill.PATTERN.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // 몇 번째 문제
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(Pattern.ROUNDS) { i ->
                        Box(
                            Modifier.padding(horizontal = 5.dp).size(if (i == round) 18.dp else 13.dp).clip(CircleShape)
                                .background(if (i < round) color else if (i == round) color.copy(alpha = 0.6f) else Color(0x22000000)),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                MascotSays(
                    when (solved) {
                        null -> if (hint) hintLine(task) else task.question
                        true -> "맞아요! ${task.rule}"
                        false -> "정답은 이거예요. ${task.rule}"
                    },
                    face = when (solved) { true -> Face.CHEER; false -> Face.THINK; null -> if (hint) Face.THINK else Face.HAPPY },
                    fontSize = 19.sp,
                )
                Spacer(Modifier.height(10.dp))
                // 줄 선 손님
                Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFFDF6), padding = 10.dp) {
                    Text(if (task.seq.any { it.animal != null }) "줄 선 손님" else if (task.seq.any { it.count > 0 }) "손님이 산 붕어빵" else "나오는 붕어빵", style = jua(19.sp, C.WoodDeep))
                    Spacer(Modifier.height(6.dp))
                    Queue(task, hint && solved == null, revealed = solved != null, chunkHint = hint || solved != null)
                    if ((hint || solved != null) && (task.kind == PKind.TWO_COUNT || task.kind == PKind.TWO_CYCLE)) {
                        Spacer(Modifier.height(8.dp))
                        Split(task, solved != null)
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (solved == null) {
                    Text("어느 것일까요?", style = jua(20.sp, C.InkSoft))
                    Spacer(Modifier.height(6.dp))
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val n = task.options.size
                        val w = (maxWidth - 10.dp * (n - 1)) / n
                        Row(Modifier.fillMaxWidth().graphicsLayer { translationX = shake.value * 10.dp.toPx() }, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            task.options.forEachIndexed { i, o ->
                                val off = i in wrong
                                Box(
                                    Modifier.width(w).height(w.coerceAtMost(120.dp) * 1.18f)
                                        .testTag(if (o == task.answer) "popt:ok" else "popt:no$i")
                                        .graphicsLayer { alpha = if (off) 0.35f else 1f }
                                        .clip(RoundedCornerShape(22.dp)).background(Color.White)
                                        .border(3.dp, if (off) C.Line else color, RoundedCornerShape(22.dp))
                                        .clickable(enabled = !off) { pick(i) }.padding(6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ItemArt(o, Modifier.fillMaxSize())
                                    if (off) Text("✕", style = jua(40.sp, C.RedDeep))
                                }
                            }
                        }
                    }
                } else {
                    Panel(Modifier.fillMaxWidth(), color = if (solved == true) Color(0xFFE6FBF0) else Color(0xFFFFF4E6), padding = 14.dp) {
                        Text("찾은 규칙", style = jua(19.sp, if (solved == true) C.MintDeep else C.GoldDeep))
                        Text(task.rule, style = jua(20.sp))
                    }
                    Spacer(Modifier.height(12.dp))
                    val last = round == tasks.lastIndex
                    ChunkyButton(if (last) "결과 보기" else "다음 손님 보기", color, Modifier.fillMaxWidth().testTag("pattern:next")) {
                        if (last) {
                            val stars = Pattern.stars(firstTry, retried)
                            onDone(Outcome(
                                stars, (firstTry + retried * 0.5f) / Pattern.ROUNDS,
                                "네 문제 중 ${firstTry}번 바로 맞혔어요." + if (retried > 0) " 도움말을 보고 ${retried}번 더 찾았어요." else "",
                                hints = hints, seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                                met = tasks.flatMap { t -> t.seq.mapNotNull { it.animal } }.distinct().take(3),
                            ))
                        } else {
                            round++; tries = 0; hint = false; solved = null; wrong.clear()
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            var toast by remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(solved, round) { if (solved == true) { toast = true; kotlinx.coroutines.delay(1100); toast = false } else toast = false }
            Toast(if (toast) "맞아요!" else null, C.Mint)
        }
    }
}

private fun hintLine(t: PatternTask): String = when (t.kind) {
    PKind.COUNT -> "앗, 다시 생각해 봐요! 손님마다 몇 개씩 달라지는지 아래 숫자를 봐요."
    PKind.GROW -> "앗, 다시 생각해 봐요! 묶음마다 무엇이 늘어나는지 봐요."
    PKind.TWO_COUNT, PKind.TWO_CYCLE -> "앗, 다시 생각해 봐요! 손님과 붕어빵을 따로따로 살펴봐요."
    PKind.REPEAT -> "앗, 다시 생각해 봐요! 같은 색 묶음이 되풀이돼요."
}

/** 줄: 5칸씩, 물어보는 칸은 '?' */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Queue(t: PatternTask, countHint: Boolean, revealed: Boolean, chunkHint: Boolean) {
    // 묶음 번호 (도움말 색)
    val chunkOf = IntArray(t.seq.size).also { arr ->
        var i = 0
        t.chunks.forEachIndexed { k, len -> repeat(len) { if (i < arr.size) arr[i++] = k } }
        while (i < arr.size) arr[i++] = -1
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val per = if (t.seq.size <= 6) t.seq.size else 5
        val gap = 5.dp
        val w = (maxWidth - gap * (per - 1) - 1.dp) / per
        FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
            t.seq.forEachIndexed { i, p ->
                val ask = i == t.ask
                val bg = if (chunkHint && t.chunks.isNotEmpty() && chunkOf[i] >= 0) CHUNK[chunkOf[i] % 2] else Color.White
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.width(w).height(w * 1.22f).clip(RoundedCornerShape(16.dp)).background(if (ask && !revealed) Color(0xFFFFF0F5) else bg)
                            .then(if (ask) Modifier.dashed(C.of(Skill.PATTERN.argb), revealed) else Modifier.border(1.5.dp, C.Line, RoundedCornerShape(16.dp)))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (ask && !revealed) QuestionMark() else ItemArt(p, Modifier.fillMaxSize())
                    }
                    // 개수 규칙 도움말: 앞 칸보다 몇 개 많은지
                    if (t.kind == PKind.COUNT || t.kind == PKind.TWO_COUNT) {
                        val known = i > 0 && (revealed || (i != t.ask && i - 1 != t.ask))
                        Text(
                            if ((countHint || revealed) && known) diffText(p.count - t.seq[i - 1].count) else " ",
                            style = jua(15.sp, C.SkyDeep), modifier = Modifier.height(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun diffText(d: Int) = if (d >= 0) "+$d" else "−${-d}"

/** 두 가지가 따로 바뀌는 줄: 손님만, 붕어빵만 나눠 보기 */
@Composable
private fun Split(t: PatternTask, revealed: Boolean) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF3F8FF)).padding(8.dp)) {
        Text("손님만 보면", style = jua(15.sp, C.SkyDeep))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            t.seq.forEachIndexed { i, p ->
                Box(Modifier.size(32.dp, 34.dp), contentAlignment = Alignment.Center) {
                    if (i == t.ask && !revealed) Text("?", style = jua(22.sp, C.RedDeep)) else p.animal?.let { AnimalArt(it, Modifier.fillMaxSize()) }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(if (t.kind == PKind.TWO_COUNT) "붕어빵 개수만 보면" else "붕어빵 맛만 보면", style = jua(15.sp, C.SkyDeep))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            t.seq.forEachIndexed { i, p ->
                Box(Modifier.size(32.dp, 34.dp), contentAlignment = Alignment.Center) {
                    when {
                        i == t.ask && !revealed -> Text("?", style = jua(22.sp, C.RedDeep))
                        t.kind == PKind.TWO_COUNT -> Text("${p.count}", style = jua(20.sp, C.Ink))
                        else -> p.filling?.let { FillingBadge(it, 28.dp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionMark() {
    val k = if (Motion.still) 0f else {
        val inf = rememberInfiniteTransition(label = "q")
        inf.animateFloat(0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "qq").value
    }
    Text("?", style = jua(38.sp, C.of(Skill.PATTERN.argb)), modifier = Modifier.graphicsLayer { scaleX = 1f + k * 0.12f; scaleY = 1f + k * 0.12f })
}

private fun Modifier.dashed(color: Color, solid: Boolean): Modifier = drawBehind {
    drawRoundRect(
        color, Offset(2f, 2f), Size(size.width - 4f, size.height - 4f), CornerRadius(16.dp.toPx()),
        style = Stroke(3.dp.toPx(), pathEffect = if (solid) null else PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
    )
}

/** 한 칸 그림: 손님 · 붕어빵 맛 · 산 개수 (둘이 함께일 수도) */
@Composable
fun ItemArt(p: PItem, modifier: Modifier) {
    when {
        p.animal != null && p.count > 0 -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AnimalArt(p.animal, Modifier.fillMaxWidth().weight(1f), Mood.HAPPY)
            Spacer(Modifier.height(2.dp))
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFF1D6)).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BreadArt(Modifier.size(18.dp, 12.dp), 1f)
                Text("${p.count}개", style = jua(14.sp, C.Ink))
            }
        }
        p.animal != null && p.filling != null -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AnimalArt(p.animal, Modifier.fillMaxWidth().weight(1f), Mood.HAPPY)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BreadArt(Modifier.size(22.dp, 15.dp), 1f)
                Spacer(Modifier.width(2.dp))
                FillingBadge(p.filling, 22.dp)
            }
        }
        p.animal != null -> AnimalArt(p.animal, modifier, Mood.NORMAL)
        p.filling != null -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BreadArt(Modifier.fillMaxWidth().weight(1f), 1f)
            FillingBadge(p.filling, 28.dp)
            Spacer(Modifier.height(2.dp))
        }
        else -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.fillMaxWidth().weight(1f)) { drawBreadGrid(p.count) }
            Text("${p.count}개", style = jua(16.sp, C.Ink), textAlign = TextAlign.Center)
        }
    }
}

/** 붕어빵 맛: 맛 색 동그라미 + 첫 글자 (작은 칸에서도 또렷하게) */
@Composable
fun FillingBadge(f: io.github.poohcjs.bungeoppang.game.Filling, size: androidx.compose.ui.unit.Dp) {
    val light = f == io.github.poohcjs.bungeoppang.game.Filling.CUSTARD || f == io.github.poohcjs.bungeoppang.game.Filling.CHEESE
    Box(
        Modifier.size(size).clip(CircleShape).background(C.of(f.argb)).border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(f.short, style = jua((size.value * 0.52f).sp, if (light) C.Ink else Color.White)) }
}

/** 산 붕어빵 n개를 칸칸이 (세어 볼 수 있게) */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBreadGrid(n: Int) {
    if (n <= 0) return
    val cols = when { n <= 2 -> n; n <= 4 -> 2; n <= 9 -> 3; else -> 4 }
    val rows = (n + cols - 1) / cols
    val cw = size.width / cols
    val ch = size.height / rows
    val fw = minOf(cw * 0.92f, ch * 0.92f / 0.6f)
    for (k in 0 until n) {
        val c = k % cols; val r = k / cols
        val x = c * cw + (cw - fw) / 2
        val y = r * ch + (ch - fw * 0.6f) / 2
        drawFish(Offset(x, y), fw, 1f)
    }
}
