package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Change
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.won
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.SpeechBubble
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.MoneyArt
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlin.random.Random

private enum class CStep { TOTAL, CHANGE, DONE }

private const val PROBLEMS = 2

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChangeGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val rnd = remember { Random(System.nanoTime()) }
    val store = io.github.poohcjs.bungeoppang.ui.LocalStore.current
    val tasks = remember { List(PROBLEMS) { Change.make(level, rnd, store?.fillings ?: io.github.poohcjs.bungeoppang.game.Filling.entries.take(4)) } }
    val animals = remember { Animal.entries.filter { it != store?.keeper?.animal }.shuffled(rnd).take(PROBLEMS) }
    /** 주문 말: "팥 붕어빵 2개랑 슈크림 붕어빵 1개 주세요!" */
    fun orderText(t: io.github.poohcjs.bungeoppang.game.ChangeTask) = t.lines.joinToString("랑 ") { "${it.filling.label} 붕어빵 ${it.qty}개" } + " 주세요!"
    var idx by remember { mutableIntStateOf(0) }
    val task = tasks[idx]
    var step by remember { mutableStateOf(CStep.TOTAL) }
    val choices = remember(idx) { Change.totalChoices(task, rnd) }
    val given = remember { mutableStateListOf<Int>() }
    var tries by remember { mutableIntStateOf(0) }
    var errors by remember { mutableIntStateOf(0) }
    var firstTry by remember { mutableIntStateOf(0) }
    var hintUsed by remember { mutableStateOf(false) }
    var hintOpen by remember(idx) { mutableStateOf(task.hintOpen) }
    var message by remember { mutableStateOf<String?>(null) }
    var solved by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.CHANGE.argb)

    LaunchedEffect(idx) {
        step = if (task.askTotal) CStep.TOTAL else CStep.CHANGE
        given.clear(); tries = 0; message = null; solved = false; toast = null
        play(Sfx.BELL)
        talk(orderText(task) + " 여기 ${won(task.paidSum)}이요." + if (task.askTotal) " 모두 얼마일까요?" else " 거스름돈을 주세요.")
    }

    GameFrame(Skill.CHANGE.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Text("손님 ${idx + 1} / $PROBLEMS", style = jua(17.sp, C.InkSoft))
                Row(Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.CenterVertically) {
                    AnimalArt(animals[idx], Modifier.width(110.dp).height(140.dp), if (solved) Mood.LOVE else Mood.HAPPY)
                    SpeechBubble(orderText(task) + "\n여기 ${won(task.paidSum)}이요.", Modifier.weight(1f), fontSize = 19.sp)
                }
                // 값과 낸 돈
                Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
                    task.lines.forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            BreadArt(Modifier.size(64.dp, 44.dp), 1f, line.filling)
                            Text(" ${line.filling.label} 1개  ", style = jua(19.sp))
                            Text(won(line.unit), style = jua(25.sp, C.RedDeep))
                            Spacer(Modifier.weight(1f))
                            Text("× ${line.qty}개", style = jua(23.sp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("손님이 낸 돈", style = jua(17.sp, C.InkSoft))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        task.paid.forEach { MoneyArt(it, if (it >= 1000) Modifier.size(96.dp, 54.dp) else Modifier.size(54.dp)) }
                        Spacer(Modifier.weight(1f))
                        Text(won(task.paidSum), style = jua(24.sp, C.SkyDeep))
                    }
                }
                Spacer(Modifier.height(10.dp))
                when (step) {
                    CStep.TOTAL -> {
                        Text("① 붕어빵 값은 모두 얼마일까요?", style = jua(24.sp))
                        Spacer(Modifier.height(6.dp))
                        if (hintOpen) HintBox(task.lines.flatMap { l -> List(l.qty) { won(l.unit) } }.joinToString(" + ") + " = ?")
                        else Text("힌트 보기", style = jua(18.sp, C.SkyDeep), modifier = Modifier.clickable { hintOpen = true; hintUsed = true; play(Sfx.TAP) }.padding(6.dp))
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            choices.forEach { v ->
                                ChunkyButton(won(v), C.Sky, Modifier.weight(1f), fontSize = 21.sp) {
                                    if (v == task.total) {
                                        play(Sfx.CORRECT); toast = "맞아요! ${won(v)}"; step = CStep.CHANGE; message = null
                                        talk("맞아요! ${won(v)}이에요. 이제 거스름돈을 주세요.")
                                    } else {
                                        play(Sfx.OOPS); errors++; tries++; hintOpen = true
                                        message = "다시 세어 봐요! " + task.lines.joinToString(", ") { "${won(it.unit)}짜리 ${it.qty}개" } + "예요."
                                        talk(message!!)
                                    }
                                }
                            }
                        }
                    }
                    CStep.CHANGE, CStep.DONE -> {
                        Text(if (task.askTotal) "② 거스름돈을 주세요" else "거스름돈을 주세요", style = jua(24.sp))
                        Spacer(Modifier.height(6.dp))
                        if (hintOpen) HintBox("낸 돈 ${won(task.paidSum)} − 값 ${won(task.total)} = ?")
                        else Text("힌트 보기", style = jua(18.sp, C.SkyDeep), modifier = Modifier.clickable { hintOpen = true; hintUsed = true; play(Sfx.TAP) }.padding(6.dp))
                        Spacer(Modifier.height(8.dp))
                        // 내준 돈 (누르면 다시 가져온다)
                        Panel(Modifier.fillMaxWidth().heightIn(min = 90.dp), color = Color(0xFFEFFAF5), padding = 10.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("내줄 돈", style = jua(17.sp, C.MintDeep), modifier = Modifier.weight(1f))
                                if (task.showRunning || step == CStep.DONE) Text("지금 ${won(given.sum())}", style = jua(22.sp, C.MintDeep))
                            }
                            if (given.isEmpty()) Text("아래 돈을 눌러 담아요", style = jua(18.sp, C.InkSoft))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                given.forEachIndexed { i, v ->
                                    MoneyArt(v, (if (v >= 1000) Modifier.size(80.dp, 46.dp) else Modifier.size(46.dp)).clickable(enabled = step == CStep.CHANGE) { given.removeAt(i); play(Sfx.TAP) })
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (step == CStep.CHANGE) {
                            Text("돈통", style = jua(17.sp, C.InkSoft))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                task.coins.forEach { v ->
                                    Box(
                                        Modifier.weight(if (v >= 1000) 1.6f else 1f).testTag("money:$v").clip(RoundedCornerShape(18.dp)).background(Color.White)
                                            .border(2.dp, C.Line, RoundedCornerShape(18.dp)).clickable { if (given.size < 20) { given += v; play(Sfx.COIN) } }.padding(6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { MoneyArt(v, if (v >= 1000) Modifier.size(90.dp, 54.dp) else Modifier.size(62.dp)) }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            ChunkyButton("다 줬어요!", color, Modifier.fillMaxWidth(), enabled = given.isNotEmpty()) {
                                val sum = given.sum()
                                if (sum == task.change) {
                                    play(Sfx.CORRECT); solved = true; step = CStep.DONE
                                    if (tries == 0) firstTry++
                                    val fewest = Change.fewestCoins(task.change, task.coins) == given.size
                                    message = "고마워요! 거스름돈 ${won(task.change)} 딱 맞아요!" + if (fewest && given.size > 1) " 돈 개수도 가장 적게 썼어요!" else ""
                                    toast = "딱 맞아요!"
                                    talk(message!!)
                                } else {
                                    play(Sfx.OOPS); errors++; tries++
                                    if (tries >= 2) {
                                        step = CStep.DONE
                                        message = "괜찮아요! 거스름돈은 ${won(task.change)}이었어요. 다음엔 꼭 맞힐 거예요."
                                        given.clear(); given.addAll(greedy(task.change, task.coins))
                                    } else {
                                        val d = task.change - sum
                                        message = if (level <= 4) (if (d > 0) "${won(d)} 더 줘야 해요!" else "${won(-d)} 많아요! 조금 빼요.") else "다시 세어 봐요!"
                                    }
                                    talk(message!!)
                                }
                            }
                        } else {
                            ChunkyButton(if (idx < PROBLEMS - 1) "다음 손님" else "결과 보기", color, Modifier.fillMaxWidth()) {
                                if (idx < PROBLEMS - 1) { idx++; toast = null } else {
                                    val stars = when { errors == 0 && !hintUsed -> 3; errors <= 1 -> 2; else -> 1 }
                                    onDone(Outcome(
                                        stars, firstTry.toFloat() / PROBLEMS,
                                        when { errors == 0 -> "거스름돈을 한 번에 딱 맞게 줬어요!"; errors <= 1 -> "거의 다 맞혔어요! 한 번 더 세어 보면 완벽해요."; else -> "돈 세기를 더 연습해 봐요. 힌트를 보며 천천히!" },
                                        hints = if (hintUsed) 1 else 0, seconds = ((System.currentTimeMillis() - start) / 1000).toInt(), met = animals,
                                    ))
                                }
                            }
                        }
                    }
                }
                message?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, style = jua(21.sp, if (solved) C.MintDeep else C.RedDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(24.dp))
            }
            Toast(toast, C.Mint)
            LaunchedEffect(toast) { if (toast != null) { kotlinx.coroutines.delay(1000); toast = null } }
        }
    }
}

@Composable
private fun HintBox(text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFF0B3)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("힌트 ", style = jua(17.sp, C.GoldDeep))
        Text(text, style = jua(22.sp))
    }
}

/** 가장 적은 개수로 */
private fun greedy(amount: Int, coins: List<Int>): List<Int> {
    var left = amount
    val out = ArrayList<Int>()
    for (c in coins.sortedDescending()) while (left >= c) { out += c; left -= c }
    return out
}
