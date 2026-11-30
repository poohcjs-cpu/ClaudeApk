package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.MenuBoard
import io.github.poohcjs.bungeoppang.game.Menus
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.won
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlin.random.Random

private val Chalk = Color(0xFFFFFDF2)
private val ChalkYellow = Color(0xFFFFE27A)

/** 차림표 읽기: 손님이 물어보면 차림표와 안내문을 보고 알려 준다 */
@Composable
fun MenuGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val task = remember { Menus.make(level, io.github.poohcjs.bungeoppang.ui.Auto.random()) }
    var qi by remember { mutableIntStateOf(0) }
    val wrong = remember { mutableStateListOf<Int>() }
    var result by remember { mutableStateOf<Boolean?>(null) }   // null 푸는 중 · true 맞힘 · false 정답 보여 줌
    var firstTry by remember { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val color = C.of(Skill.MENU.argb)
    val q = task.questions[qi]
    val hint = wrong.isNotEmpty() || result != null

    GameFrame(Skill.MENU.title, level, color, onQuit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(task.questions.size) { i ->
                    Box(Modifier.padding(horizontal = 5.dp).size(if (i == qi) 16.dp else 12.dp).clip(CircleShape)
                        .background(if (i < qi) color else if (i == qi) color.copy(alpha = 0.6f) else Color(0x22000000)))
                }
            }
            Spacer(Modifier.height(4.dp))
            MascotSays(
                when (result) {
                    true -> "맞아요! ${q.explain}"
                    false -> "정답을 알려 줄게요. ${q.explain}"
                    null -> if (wrong.isNotEmpty()) (if (q.notice) "아래 안내문을 다시 읽어 봐요." else "반짝이는 줄을 다시 읽어 봐요.") else "손님: \"${q.text}\""
                },
                face = when (result) { true -> Face.CHEER; false -> Face.THINK; null -> if (wrong.isNotEmpty()) Face.THINK else Face.HAPPY },
                mascotSize = 72.dp, fontSize = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            Board(task.board, if (hint) q.rows.toSet() else emptySet())
            if (task.board.open != null || task.board.bundle != null) {
                Spacer(Modifier.height(8.dp))
                Notice(task.board, glow = hint && q.notice)
            }
            Spacer(Modifier.height(10.dp))
            if (result == null) {
                Text(q.text, style = jua(20.sp, C.Ink))
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.options.indices.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { i ->
                                val off = i in wrong
                                ChunkyButton(q.options[i], if (off) Color(0xFFD9CFC2) else color, Modifier.weight(1f).testTag(if (i == q.answer) "menu:ok" else "menu:no$i"),
                                    enabled = !off, fontSize = if (q.options[i].length > 7) 18.sp else 22.sp, height = 60.dp, sound = null) {
                                    if (i == q.answer) {
                                        play(Sfx.CORRECT); if (wrong.isEmpty()) firstTry++; result = true
                                    } else {
                                        play(Sfx.OOPS); wrong += i
                                        if (wrong.size == 1) hints++
                                        if (wrong.size >= 2 || q.options.size - wrong.size <= 1) result = false
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Panel(Modifier.fillMaxWidth(), color = if (result == true) Color(0xFFE6FBF0) else Color(0xFFFFF4E6), padding = 14.dp) {
                    Text("정답: ${q.options[q.answer]}", style = jua(22.sp, if (result == true) C.MintDeep else C.GoldDeep))
                    Text(q.explain, style = jua(18.sp))
                }
                Spacer(Modifier.height(10.dp))
                val last = qi == task.questions.lastIndex
                ChunkyButton(if (last) "결과 보기" else "다음 손님", color, Modifier.fillMaxWidth().testTag("menu:next")) {
                    if (last) {
                        val n = task.questions.size
                        onDone(Outcome(Menus.stars(firstTry, n), firstTry.toFloat() / n,
                            "손님 물음 ${n}개 중 ${firstTry}개를 바로 찾아 알려 주었어요.", hints = hints,
                            seconds = ((System.currentTimeMillis() - start) / 1000).toInt()))
                    } else { qi++; wrong.clear(); result = null }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** 칠판 차림표: 나무 틀, 분필 글씨, 줄마다 이름 ··· 값. 품절·할인 표시 */
@Composable
private fun Board(b: MenuBoard, glow: Set<Int>) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFFB0743E), Color(0xFF7E4A22)))).padding(9.dp)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Brush.verticalGradient(listOf(Color(0xFF35684F), Color(0xFF244A38))))) {
            // 분필 얼룩
            Canvas(Modifier.matchParentSize()) {
                for (k in 0 until 14) {
                    val x = ((k * 61) % 100) / 100f * size.width; val y = ((k * 29 + 7) % 100) / 100f * size.height
                    drawCircle(Color(0x0DFFFFFF), size.minDimension * (0.08f + (k % 3) * 0.03f), Offset(x, y))
                }
                drawLine(Color(0x22FFFFFF), Offset(size.width * 0.06f, size.height - 10f), Offset(size.width * 0.4f, size.height - 12f), 6f)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("차림표", style = jua(26.sp, ChalkYellow))
                    Spacer(Modifier.width(8.dp))
                    Text("붕어빵 1개 값", style = jua(15.sp, Chalk.copy(alpha = 0.7f)))
                }
                Spacer(Modifier.height(6.dp))
                b.rows.forEachIndexed { i, r ->
                    val lit = i in glow
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (lit) Color(0x55FFE27A) else Color.Transparent)
                            .then(if (lit) Modifier.border(2.dp, ChalkYellow, RoundedCornerShape(10.dp)) else Modifier).padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (b.pictures) { BreadArt(Modifier.size(46.dp, 30.dp), 1f, r.filling); Spacer(Modifier.width(6.dp)) }
                        Text(r.filling.label, style = jua(21.sp, if (r.soldOut) Chalk.copy(alpha = 0.45f) else Chalk),
                            textDecoration = if (r.soldOut) TextDecoration.LineThrough else null)
                        // 점선 (이름과 값을 잇는다)
                        Canvas(Modifier.weight(1f).height(4.dp).padding(horizontal = 6.dp)) {
                            drawLine(Chalk.copy(alpha = 0.35f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 7f)))
                        }
                        if (r.sale > 0) {
                            Text(won(r.price), style = jua(16.sp, Chalk.copy(alpha = 0.5f)), textDecoration = TextDecoration.LineThrough)
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(won(r.now), style = jua(21.sp, if (r.soldOut) ChalkYellow.copy(alpha = 0.45f) else ChalkYellow))
                        if (r.soldOut) Tag("다 팔렸어요", Color(0xFFE5533D), -8f)
                        if (r.sale > 0) Tag("${won(r.sale)} 할인!", Color(0xFFFF6FA6), 6f)
                    }
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String, color: Color, tilt: Float) {
    Spacer(Modifier.width(4.dp))
    Box(Modifier.rotate(tilt).clip(RoundedCornerShape(6.dp)).background(color).padding(horizontal = 5.dp, vertical = 1.dp)) {
        Text(text, style = jua(13.sp, Color.White))
    }
}

/** 안내문: 압정으로 붙인 종이 (여는·닫는 시간, 쉬는 날, 묶음 값) */
@Composable
private fun Notice(b: MenuBoard, glow: Boolean) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Column(
            Modifier.fillMaxWidth().rotate(-1.2f).clip(RoundedCornerShape(6.dp)).background(if (glow) Color(0xFFFFF4C2) else Color(0xFFFFFDF6))
                .border(if (glow) 3.dp else 1.dp, if (glow) C.Gold else C.Line, RoundedCornerShape(6.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text("안내", style = jua(18.sp, C.RedDeep))
            if (b.open != null && b.close != null) {
                Text("여는 시간: ${Menus.timeText(b.open)}", style = jua(18.sp))
                Text("닫는 시간: ${Menus.timeText(b.close)}", style = jua(18.sp))
            }
            b.closedDay?.let { Text("쉬는 날: $it", style = jua(18.sp)) }
            b.bundle?.let { (k, v) -> Text("★ 가장 싼 맛 ${k}개 묶음: ${won(v)}", style = jua(18.sp, C.SkyDeep)) }
        }
        Box(Modifier.align(Alignment.TopCenter).size(14.dp).clip(CircleShape).background(C.Red))
    }
}
