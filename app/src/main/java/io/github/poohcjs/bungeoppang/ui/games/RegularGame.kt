package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.RegAsk
import io.github.poohcjs.bungeoppang.game.Regular
import io.github.poohcjs.bungeoppang.game.Regulars
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.hasBatchim
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Pill
import io.github.poohcjs.bungeoppang.ui.SpeechBubble
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.CounterStage
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.drawAnimal
import io.github.poohcjs.bungeoppang.ui.art.heart
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.random.Random

/** 단골손님: 손님이 자기소개를 하면 기억해 두었다가, 다시 왔을 때 이름·좋아하는 맛·개수를 알아맞힌다 */
@Composable
fun RegularGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val keeperAnimal = LocalStore.current?.keeper?.animal
    val task = remember { Regulars.make(level, io.github.poohcjs.bungeoppang.ui.Auto.random(), keeperAnimal) }
    var learning by remember { mutableIntStateOf(0) }       // 소개받는 손님 번호 (regulars.size면 끝)
    var pause by remember { mutableStateOf(false) }          // 소개와 다시 오기 사이
    var visit by remember { mutableIntStateOf(0) }
    var q by remember { mutableIntStateOf(0) }
    val wrong = remember { mutableStateListOf<Int>() }
    var shown by remember { mutableStateOf(false) }          // 두 번 틀려 정답을 보여 줌
    var answered by remember { mutableStateOf(false) }       // 이 손님의 물음을 다 풀었는지
    var firstTry by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(0) }
    var toast by remember { mutableStateOf<String?>(null) }
    val slide = remember { Animatable(0f) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.REGULAR.argb)
    val inLearn = learning < task.regulars.size

    LaunchedEffect(toast) { if (toast != null) { delay(900); toast = null } }
    // 소개: 말로도 들려주고, 정해진 시간이 있는 단계는 저절로 다음 손님
    LaunchedEffect(learning) {
        if (!inLearn) return@LaunchedEffect
        slide.snapTo(1f); slide.animateTo(0f, tween(450))
        talk(task.regulars[learning].intro(task.asks))
        task.showSecs?.let { s -> left = s; while (left > 0) { delay(1000); left-- }; learning++; if (learning >= task.regulars.size) pause = true }
    }
    LaunchedEffect(visit, pause) { if (!inLearn && !pause) { slide.snapTo(1f); slide.animateTo(0f, tween(450)) } }

    GameFrame(Skill.REGULAR.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (inLearn) {
                    val r = task.regulars[learning]
                    Dots(task.regulars.size, learning, color)
                    MascotSays("단골손님이 인사해요. 잘 듣고 기억해요!", face = Face.HAPPY, mascotSize = 70.dp, fontSize = 18.sp, speak = false)
                    Spacer(Modifier.height(6.dp))
                    Guest(r.animal, slide.value, Mood.HAPPY, love = false) {
                        if (RegAsk.NAME in task.asks) Pill(r.name, color, fontSize = 22.sp)
                        SpeechBubble(r.intro(task.asks), fontSize = 19.sp, tailLeft = true)
                        if (RegAsk.FLAVOR in task.asks || RegAsk.COUNT in task.asks) Row(verticalAlignment = Alignment.CenterVertically) {
                            BreadArt(Modifier.size(64.dp, 42.dp), 1f, if (RegAsk.FLAVOR in task.asks) r.likes else null)
                            if (RegAsk.COUNT in task.asks) Text(" × ${r.count}", style = jua(24.sp, C.Ink))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (task.showSecs != null) {
                        Text("${left}초 뒤에 다음 손님이 와요", style = jua(18.sp, C.InkSoft), modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else {
                        ChunkyButton(if (learning == task.regulars.lastIndex) "다 기억했어요!" else "기억했어요! 다음 손님", color, Modifier.fillMaxWidth().testTag("reg:learned")) {
                            learning++; if (learning >= task.regulars.size) pause = true
                        }
                    }
                } else if (pause) {
                    MascotSays("손님들이 동네를 한 바퀴 돌고 다시 와요. 누가 누구였는지 떠올려 봐요!", face = Face.THINK, mascotSize = 86.dp)
                    Spacer(Modifier.height(16.dp))
                    ChunkyButton("다시 온 손님 맞이하기", color, Modifier.fillMaxWidth().testTag("reg:start")) { pause = false; play(Sfx.BELL) }
                } else {
                    val v = task.visits[visit]
                    val question = v.questions.getOrNull(q)
                    Dots(task.visits.size, visit, color)
                    MascotSays(
                        when {
                            answered && v.regular == null -> "처음 온 손님이에요. 이제 단골이 될지도 몰라요!"
                            answered && RegAsk.NAME in task.asks -> v.regular!!.name.let { n -> "맞아요! ${n}${if (hasBatchim(n)) "이었어요" else "였어요"}. 기억해 줘서 고마워요!" }
                            answered -> "맞아요! 기억해 줘서 고마워요!"
                            shown -> "정답은 반짝이는 것이에요. 다음엔 꼭 기억해요!"
                            wrong.isNotEmpty() -> "앗, 다시 떠올려 봐요!"
                            else -> question?.question ?: ""
                        },
                        face = if (answered) Face.CHEER else if (wrong.isNotEmpty()) Face.THINK else Face.HAPPY, mascotSize = 70.dp, fontSize = 19.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Guest(v.animal, slide.value, if (answered) Mood.LOVE else Mood.NORMAL, love = answered) {
                        if (answered && v.regular != null && RegAsk.NAME in task.asks) Pill(v.regular.name, color, fontSize = 22.sp)
                        SpeechBubble(
                            if (answered) (if (v.regular == null) "안녕하세요! 오늘 처음 왔어요." else "고마워요! 오늘도 맛있게 먹을게요.")
                            else "안녕하세요! 붕어빵 주세요.",
                            fontSize = 19.sp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (!answered && question != null) {
                        Text(question.question, style = jua(22.sp, C.Ink))
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            question.options.indices.chunked(2).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { i ->
                                        val off = i in wrong
                                        val glow = shown && i == question.answer
                                        ChunkyButton(
                                            question.options[i], if (glow) C.Mint else if (off) Color(0xFFD9CFC2) else color,
                                            Modifier.weight(1f).testTag(if (i == question.answer) "reg:ok" else "reg:no$i"),
                                            enabled = !off && !shown || glow, fontSize = if (question.options[i].length > 7) 19.sp else 22.sp, sound = null,
                                        ) {
                                            if (shown) {
                                                // 정답을 본 뒤 눌러서 넘어간다
                                                shown = false; wrong.clear()
                                                if (q + 1 < v.questions.size) q++ else answered = true
                                                return@ChunkyButton
                                            }
                                            if (i == question.answer) {
                                                play(Sfx.CORRECT)
                                                if (wrong.isEmpty()) firstTry++
                                                total++
                                                toast = "맞아요!"
                                                wrong.clear()
                                                if (q + 1 < v.questions.size) q++ else answered = true
                                            } else {
                                                play(Sfx.OOPS); wrong += i
                                                if (wrong.size >= 2 || question.options.size - wrong.size <= 1) { shown = true; total++ }
                                            }
                                        }
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else if (answered) {
                        val last = visit == task.visits.lastIndex
                        ChunkyButton(if (last) "결과 보기" else "다음 손님", color, Modifier.fillMaxWidth().testTag("reg:next")) {
                            if (last) {
                                onDone(Outcome(
                                    Regulars.stars(firstTry, total), if (total == 0) 0f else firstTry.toFloat() / total,
                                    "물음 ${total}개 중 ${firstTry}개를 바로 기억해 냈어요." + if (task.visits.any { it.regular == null }) " 처음 온 손님도 알아보았어요." else "",
                                    seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                                    met = task.regulars.map { it.animal }.take(3),
                                ))
                            } else { visit++; q = 0; answered = false; wrong.clear(); shown = false }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            Toast(toast, C.Mint)
        }
    }
}

@Composable
private fun Dots(n: Int, at: Int, color: Color) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.Center) {
        repeat(n) { i ->
            Box(Modifier.padding(horizontal = 4.dp).size(if (i == at) 16.dp else 12.dp).clip(CircleShape)
                .background(if (i < at) color else if (i == at) color.copy(alpha = 0.6f) else Color(0x22000000)))
        }
    }
}

/** 계산대 앞 손님 + 오른쪽에 이름표·말풍선 */
@Composable
private fun Guest(a: Animal, slide: Float, mood: Mood, love: Boolean, side: @Composable () -> Unit) {
    CounterStage(Modifier.fillMaxWidth().height(250.dp)) {
        Row(Modifier.fillMaxSize()) {
            Canvas(Modifier.weight(0.46f).fillMaxHeight().graphicsLayer { translationX = slide * size.width * 1.2f }) {
                val h = minOf(size.height - 40.dp.toPx(), size.width * 0.98f)
                val bc = Offset(size.width * 0.52f, size.height - 26.dp.toPx())
                drawAnimal(a, bc, h, mood)
                if (love) { val k = h / 100f; heart(Offset(bc.x - 32f * k, bc.y - 86f * k), 7f * k); heart(Offset(bc.x + 36f * k, bc.y - 78f * k), 5f * k, Color(0xFFFF8FB0)) }
            }
            Column(Modifier.weight(0.54f).fillMaxHeight().padding(top = 12.dp, end = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { side() }
        }
    }
}
