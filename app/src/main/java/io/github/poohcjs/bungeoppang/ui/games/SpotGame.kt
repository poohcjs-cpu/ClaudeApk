package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Spot
import io.github.poohcjs.bungeoppang.game.SpotTask
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Pill
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.drawShelf
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.random.Random

/** 가게 살피기: 아침 모습(위)과 지금 모습(아래)을 견주어 달라진 칸을 아래 그림에서 누른다 */
@Composable
fun SpotGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val tasks = remember { Spot.make(level, io.github.poohcjs.bungeoppang.ui.Auto.random()) }
    var round by remember { mutableIntStateOf(0) }
    val task = tasks[round]
    val found = remember(round) { mutableStateListOf<Int>() }
    var wrongCell by remember(round) { mutableStateOf<Int?>(null) }
    var wrongInRow by remember(round) { mutableIntStateOf(0) }
    var hintRow by remember(round) { mutableStateOf<Int?>(null) }
    var memo by remember(round) { mutableIntStateOf(task.memorySecs ?: 0) }
    var toast by remember { mutableStateOf<String?>(null) }
    var wrongTaps by remember { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    var revealed by remember(round) { mutableStateOf(false) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val color = C.of(Skill.SPOT.argb)
    val n = task.diffs.size
    val done = found.size >= n || revealed

    // 기억해서 찾기: 정해진 시간 동안 보여 준 뒤 가린다
    LaunchedEffect(round) { while (memo > 0) { delay(1000); memo-- } }
    LaunchedEffect(wrongCell) { if (wrongCell != null) { delay(700); wrongCell = null } }
    LaunchedEffect(toast) { if (toast != null) { delay(1100); toast = null } }

    fun hint() {
        val left = task.diffs.keys.firstOrNull { it !in found } ?: return
        hintRow = left / task.cols; hints++
        play(Sfx.POP)
    }

    fun tap(i: Int) {
        if (done || memo > 0) return
        if (i in found) return
        val kind = task.diffs[i]
        if (kind != null) {
            play(Sfx.CORRECT); found += i; wrongInRow = 0
            if (hintRow == i / task.cols) hintRow = null
            toast = kind.label
        } else {
            play(Sfx.OOPS); wrongCell = i; wrongTaps++; wrongInRow++
            // 세 번 잇달아 틀리면 저절로 도움 (좌절하지 않게), 여섯 번이면 남은 곳을 보여 준다
            if (wrongInRow == 3) hint()
            if (wrongInRow >= 6) revealed = true
        }
    }

    GameFrame(Skill.SPOT.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    repeat(tasks.size) { i ->
                        Box(Modifier.padding(horizontal = 5.dp).size(if (i == round) 16.dp else 12.dp).clip(CircleShape)
                            .background(if (i < round) color else if (i == round) color.copy(alpha = 0.6f) else Color(0x22000000)))
                    }
                }
                Spacer(Modifier.height(4.dp))
                MascotSays(
                    when {
                        memo > 0 -> "가게 모습을 잘 기억해요! ${memo}초 뒤에 가려져요."
                        revealed -> "괜찮아요! 남은 곳을 보여 줄게요. 천천히 견주어 봐요."
                        done -> "다 찾았어요! 눈이 아주 밝아요."
                        task.memorySecs != null -> "기억한 모습과 달라진 곳 ${n}군데를 아래 그림에서 찾아요."
                        else -> "위와 아래 그림에서 달라진 곳 ${n}군데를 찾아 아래 그림을 눌러요."
                    },
                    face = if (done) Face.CHEER else if (memo > 0) Face.WOW else Face.HAPPY, mascotSize = 70.dp, fontSize = 18.sp,
                )
                Spacer(Modifier.height(6.dp))
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val ratio = task.rows / task.cols.toFloat() * 1.08f
                    val avail = (maxHeight - 96.dp) / 2
                    val picW: Dp = minOf(maxWidth, avail / ratio)
                    val picH: Dp = picW * ratio
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Label(if (task.memorySecs != null) "기억할 모습" else "아침 모습", C.InkSoft)
                        Canvas(Modifier.size(picW, picH)) {
                            drawShelf(task.cols, task.rows, task.before, covered = task.memorySecs != null && memo <= 0)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Label("지금 모습", color)
                            Spacer(Modifier.width(8.dp))
                            repeat(n) { k ->
                                Box(Modifier.padding(horizontal = 2.dp).size(14.dp).clip(CircleShape).background(if (k < found.size) C.Mint else Color(0x22000000)))
                            }
                        }
                        Box(Modifier.size(picW, picH)) {
                            val marks = if (revealed) found.toSet() + task.diffs.keys else found.toSet()
                            Canvas(Modifier.fillMaxSize()) {
                                drawShelf(task.cols, task.rows, if (memo > 0) task.before else task.after, marks, hintRow, wrongCell, covered = false)
                            }
                            // 칸마다 누를 자리 (그림의 칸과 같은 자리)
                            if (memo <= 0) Column(
                                Modifier.fillMaxSize().padding(start = picW * 0.035f, end = picW * 0.035f, top = picW * 0.035f, bottom = picH * 0.02f + picW * 0.035f),
                            ) {
                                repeat(task.rows) { r ->
                                    Row(Modifier.fillMaxWidth().weight(1f)) {
                                        repeat(task.cols) { c ->
                                            val i = r * task.cols + c
                                            Box(Modifier.weight(1f).fillMaxSize().testTag(if (i in task.diffs) "spot:ok" else "spot:no")
                                                .clickable(enabled = !done && i !in found) { tap(i) })
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (done) {
                            val last = round == tasks.lastIndex
                            ChunkyButton(if (last) "결과 보기" else "다음 가게 보기", color, Modifier.fillMaxWidth().testTag("spot:next")) {
                                if (last) {
                                    val total = tasks.sumOf { it.diffs.size }
                                    val stars = if (revealed) 1 else Spot.stars(wrongTaps, hints)
                                    onDone(Outcome(stars, (total.toFloat() / (total + wrongTaps)).coerceIn(0f, 1f),
                                        "달라진 곳 ${total}군데를 찾았어요." + if (wrongTaps > 0) " 잘못 누른 곳 ${wrongTaps}번." else " 한 번도 틀리지 않았어요!",
                                        hints = hints, seconds = ((System.currentTimeMillis() - start) / 1000).toInt()))
                                } else round++
                            }
                        } else if (memo <= 0) {
                            ChunkyButton("도움: 어느 줄일까요?", C.Sky, Modifier.fillMaxWidth().testTag("spot:hint"), fontSize = 20.sp) { hint() }
                        }
                    }
                }
            }
            Toast(toast, C.Mint)
        }
    }
}

@Composable
private fun Label(text: String, color: Color) {
    Pill(text, color, fontSize = 15.sp)
    Spacer(Modifier.height(3.dp))
}
