package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Order
import io.github.poohcjs.bungeoppang.game.OrderTask
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.SpeechBubble
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class OPhase { LISTEN, PACK, REACT }

private const val CUSTOMERS = 2

@Composable
fun OrderGame(level: Int, slow: Boolean, fillings: List<Filling>, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val rnd = remember { Random(System.nanoTime()) }
    val keeperAnimal = io.github.poohcjs.bungeoppang.ui.LocalStore.current?.keeper?.animal
    val tasks = remember {
        // 같은 손님이 잇달아 오지 않게 (가게 주인과 같은 동물도 손님으로 오지 않게)
        val a = Order.make(level, rnd, fillings, slow, keeperAnimal)
        var b = Order.make(level, rnd, fillings, slow, keeperAnimal)
        while (b.animal == a.animal) b = b.copy(animal = Animal.entries.filter { it != keeperAnimal }.random(rnd))
        listOf(a, b)
    }
    var idx by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(OPhase.LISTEN) }
    var bubble by remember { mutableStateOf(true) }
    var replays by remember { mutableIntStateOf(0) }
    var totalErrors by remember { mutableIntStateOf(0) }
    val given = remember { mutableStateMapOf<Filling, Int>() }
    val met = remember { mutableStateListOf<Animal>() }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.ORDER.argb)
    val task = tasks[idx]
    val walk = remember(idx) { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val freeReplays = if (level <= 3) 99 else CUSTOMERS

    LaunchedEffect(idx) {
        bubble = true; given.clear(); phase = OPhase.LISTEN
        play(Sfx.BELL)
        walk.animateTo(0f, spring(0.7f, Spring.StiffnessLow))
        talk(task.speech())
    }

    GameFrame(Skill.ORDER.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Text("손님 ${idx + 1} / $CUSTOMERS", style = jua(17.sp, C.InkSoft))
                // 손님 + 말풍선
                io.github.poohcjs.bungeoppang.ui.art.CounterStage(Modifier.fillMaxWidth().height(if (phase == OPhase.LISTEN) 250.dp else 200.dp), window = false) {
                Row(Modifier.fillMaxSize().padding(start = 6.dp, end = 10.dp, bottom = 24.dp), verticalAlignment = Alignment.Bottom) {
                    val mood = when (phase) {
                        OPhase.REACT -> if (Order.errors(task, given) == 0) Mood.LOVE else Mood.SAD
                        OPhase.PACK -> Mood.WAIT
                        else -> Mood.HAPPY
                    }
                    AnimalArt(task.animal, Modifier.width(140.dp).fillMaxHeight(0.92f).graphicsLayer { translationX = walk.value * 600f }, mood)
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.weight(1f).fillMaxHeight().padding(top = 4.dp)) {
                        when {
                            phase == OPhase.REACT -> SpeechBubble(
                                if (Order.errors(task, given) == 0) "고마워요! 맛있게 먹을게요!" else "음… 제가 주문한 건 ${task.short()}예요.",
                                fontSize = 20.sp,
                            )
                            bubble -> OrderBubble(task)
                            else -> SpeechBubble("…\n주문을 기억해 봐요!", fontSize = 21.sp, color = Color(0xFFF3EEE6))
                        }
                    }
                }
                }
                Spacer(Modifier.height(8.dp))
                if (phase == OPhase.LISTEN) {
                    val hide = task.hideAfter
                    if (hide != null) {
                        Text("말풍선이 곧 사라져요. 잘 기억해요!", style = jua(18.sp, C.InkSoft), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        TimerBar(hide * 1000L, color) { if (phase == OPhase.LISTEN) { bubble = false; phase = OPhase.PACK } }
                    }
                    Spacer(Modifier.height(14.dp))
                    ChunkyButton("다 들었어요!", color, Modifier.fillMaxWidth()) { bubble = hide == null; phase = OPhase.PACK }
                }
                if (phase == OPhase.PACK || phase == OPhase.REACT) {
                    Spacer(Modifier.height(4.dp))
                    BagView(given, enabled = phase == OPhase.PACK) { f -> given[f] = ((given[f] ?: 0) - 1).coerceAtLeast(0); play(Sfx.TAP) }
                    Spacer(Modifier.height(10.dp))
                    Text("쟁반에서 눌러 봉투에 담아요", style = jua(18.sp, C.InkSoft), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        task.tray.forEach { f ->
                            Column(
                                Modifier.weight(1f).testTag("tray:${f.name}").clip(RoundedCornerShape(22.dp)).background(Color.White).border(3.dp, C.Line, RoundedCornerShape(22.dp))
                                    .clickable(enabled = phase == OPhase.PACK) { if ((given[f] ?: 0) < 9) { given[f] = (given[f] ?: 0) + 1; play(Sfx.POP) } }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                BreadArt(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 6.dp), 1f, f)
                                Text(f.label, style = jua(20.sp))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (phase == OPhase.PACK) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (task.hideAfter != null) ChunkyButton("다시 말해 주세요", C.Sky, Modifier.weight(1f), fontSize = 18.sp) {
                                replays++; bubble = true; talk(task.speech())
                                scope.launch { delay(if (slow) 5000 else 3500); bubble = false }
                            }
                            ChunkyButton("드리기", color, Modifier.weight(1f), enabled = given.values.sum() > 0) {
                                val e = Order.errors(task, given)
                                totalErrors += e
                                met += task.animal
                                phase = OPhase.REACT; bubble = false
                                play(if (e == 0) Sfx.CORRECT else Sfx.OOPS)
                                talk(if (e == 0) "고마워요! 맛있게 먹을게요!" else "음, 제가 주문한 건 ${task.short()}예요.")
                            }
                        }
                    } else {
                        ChunkyButton(if (idx < CUSTOMERS - 1) "다음 손님 받기" else "결과 보기", color, Modifier.fillMaxWidth()) {
                            if (idx < CUSTOMERS - 1) idx++ else {
                                val want = tasks.sumOf { t -> t.items.sumOf { it.second } }
                                val stars = Order.stars(totalErrors, replays, freeReplays)
                                onDone(Outcome(
                                    stars, (1f - totalErrors.toFloat() / want).coerceIn(0f, 1f),
                                    when {
                                        totalErrors == 0 && replays <= freeReplays -> "손님 주문을 하나도 틀리지 않았어요!"
                                        totalErrors == 0 -> "다시 들어서 모두 맞혔어요. 다음엔 한 번에 기억해 봐요!"
                                        else -> "${totalErrors}개가 달랐어요. 주문을 소리 내어 따라 말해 봐요."
                                    },
                                    hints = (replays - freeReplays).coerceAtLeast(0), seconds = ((System.currentTimeMillis() - start) / 1000).toInt(), met = met.toList(),
                                ))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            Toast(if (phase == OPhase.REACT && Order.errors(task, given) == 0) "딩동! 맞아요!" else null, C.Mint)
        }
    }
}

/** 주문 말풍선: 그림 + 수 + 글 */
@Composable
private fun OrderBubble(task: OrderTask) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).border(2.dp, C.Line, RoundedCornerShape(24.dp)).padding(12.dp),
    ) {
        task.chat?.let { Text(it, style = jua(17.sp, C.InkSoft)) }
        task.items.forEach { (f, n) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                BreadArt(Modifier.size(62.dp, 42.dp), 1f, f)
                Spacer(Modifier.width(6.dp))
                Text("${f.label} ", style = jua(22.sp))
                Text("${n}개", style = jua(28.sp, C.RedDeep))
            }
        }
        Text("주세요!", style = jua(20.sp))
    }
}

/** 종이 봉투: 담은 붕어빵 (− 로 빼기) */
@Composable
private fun BagView(given: Map<Filling, Int>, enabled: Boolean, onRemove: (Filling) -> Unit) {
    Panel(Modifier.fillMaxWidth(), color = Color(0xFFF4E2C4), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(54.dp, 60.dp)) {
                val w = size.width; val h = size.height
                drawPath(Path().apply { moveTo(w * 0.1f, h * 0.2f); lineTo(w * 0.9f, h * 0.2f); lineTo(w * 0.96f, h); lineTo(w * 0.04f, h); close() },
                    Brush.verticalGradient(listOf(Color(0xFFD9AE77), Color(0xFFC08B52))))
                drawPath(Path().apply { moveTo(w * 0.1f, h * 0.2f); lineTo(w * 0.2f, 0f); lineTo(w * 0.8f, 0f); lineTo(w * 0.9f, h * 0.2f); close() }, Color(0xFFB57D45))
                drawCircle(Color(0x66FFFFFF), w * 0.14f, Offset(w * 0.5f, h * 0.58f))
            }
            Spacer(Modifier.width(10.dp))
            val items = given.filter { it.value > 0 }
            if (items.isEmpty()) Text("봉투가 비었어요", style = jua(20.sp, C.InkSoft))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (f, n) ->
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.White).padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${f.label} ${n}", style = jua(20.sp))
                        if (enabled) {
                            Spacer(Modifier.width(4.dp))
                            Box(Modifier.size(30.dp).clip(CircleShape).background(C.Sky).clickable { onRemove(f) }, contentAlignment = Alignment.Center) {
                                Text("−", style = jua(20.sp, Color.White))
                            }
                        }
                    }
                }
            }
        }
    }
}
