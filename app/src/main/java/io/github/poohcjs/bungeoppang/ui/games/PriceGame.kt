package io.github.poohcjs.bungeoppang.ui.games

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Pricing
import io.github.poohcjs.bungeoppang.game.RoundResult
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Weather
import io.github.poohcjs.bungeoppang.game.won
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Stepper
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private enum class PPhase { SET, PREDICT, SELL, ROUND, REFLECT, END }

@Composable
fun PriceGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val day = remember { Pricing.make(level, Random(System.nanoTime())) }
    val rounds = remember { mutableStateListOf<RoundResult>() }
    var phase by remember { mutableStateOf(PPhase.SET) }
    var price by remember { mutableIntStateOf(day.choices?.get(1) ?: 800) }
    var predicted by remember { mutableIntStateOf(day.shoppers.size / 2) }
    var shown by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.PRICE.argb)
    val n = day.shoppers.size
    val hasCost = day.unitCost > 0
    fun profitOf(p: Int, sold: Int) = sold * (p - day.unitCost)
    val moneyWord = if (hasCost) "남은 돈" else "번 돈"

    LaunchedEffect(phase) {
        when (phase) {
            PPhase.SET -> talk(if (rounds.isEmpty()) "오늘은 붕어빵을 얼마에 팔아 볼까요? 가격을 정해요." else "이번엔 다른 가격도 해 볼까요? 기록장을 보며 생각해요.")
            PPhase.PREDICT -> talk("${won(price)}이면 손님 ${n}명 중에 몇 명이 살까요?")
            PPhase.SELL -> {
                shown = 0
                if (Motion.still) { shown = n; return@LaunchedEffect }
                val buys = Pricing.buys(day, price)
                for (i in 0 until n) { delay(650); shown = i + 1; play(if (buys[i]) Sfx.COIN else Sfx.TAP) }
                delay(500)
                rounds += RoundResult(price, buys, predicted)
                phase = PPhase.ROUND
            }
            PPhase.REFLECT -> talk("기록장을 보고 골라요. 어느 가격일 때 가장 많이 벌었나요?")
            else -> {}
        }
    }

    GameFrame("가격 정하기", level, color, onQuit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            when (phase) {
                PPhase.SET -> {
                    MascotSays(if (rounds.isEmpty()) "붕어빵 1개를 얼마에 팔아 볼까요?" else "이번엔 얼마로 해 볼까요? 기록장을 보며 생각해요.", speak = false)
                    Spacer(Modifier.height(10.dp))
                    Text("장사 ${rounds.size + 1}번째 / ${day.rounds}번", style = jua(18.sp, C.InkSoft))
                    InfoCards(day.weather, day.rival, day.unitCost)
                    if (rounds.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Notebook(rounds, hasCost, ::profitOf) }
                    Spacer(Modifier.height(12.dp))
                    Panel(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BreadArt(Modifier.size(80.dp, 56.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("1개 가격", style = jua(22.sp))
                        }
                        Spacer(Modifier.height(8.dp))
                        val choices = day.choices
                        if (choices != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                choices.forEach { c -> PriceTag(c, c == price, Modifier.weight(1f)) { price = c; play(Sfx.TAP) } }
                            }
                        } else {
                            Stepper(won(price), { price = (price - Pricing.STEP).coerceAtLeast(Pricing.MIN) }, { price = (price + Pricing.STEP).coerceAtMost(Pricing.MAX) },
                                minusEnabled = price > Pricing.MIN, plusEnabled = price < Pricing.MAX)
                            if (hasCost) Text("하나 팔면 ${won(price - day.unitCost)}이 남아요", style = jua(18.sp, if (price > day.unitCost) C.MintDeep else C.RedDeep), modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ChunkyButton("이 가격으로 정했어요!", color, Modifier.fillMaxWidth()) { phase = PPhase.PREDICT }
                }
                PPhase.PREDICT -> {
                    MascotSays("${won(price)}이면 손님 ${n}명 중에 몇 명이 살까요? 예상해 봐요!", speak = false, face = Face.THINK)
                    Spacer(Modifier.height(12.dp))
                    Panel(Modifier.fillMaxWidth()) {
                        Text("내 예상", style = jua(20.sp, C.InkSoft))
                        Spacer(Modifier.height(6.dp))
                        Stepper("${predicted}명", { predicted = (predicted - 1).coerceAtLeast(0) }, { predicted = (predicted + 1).coerceAtMost(n) },
                            minusEnabled = predicted > 0, plusEnabled = predicted < n)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            repeat(n) { i -> Box(Modifier.padding(2.dp).size(18.dp).clip(RoundedCornerShape(50)).background(if (i < predicted) C.Gold else Color(0x22000000))) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("맞히지 못해도 괜찮아요. 예상해 보고 결과와 견주는 게 중요해요!", style = jua(17.sp, C.InkSoft), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    ChunkyButton("가게 문 열기!", color, Modifier.fillMaxWidth(), sound = Sfx.BELL) { phase = PPhase.SELL }
                }
                PPhase.SELL, PPhase.ROUND -> {
                    val buys = remember(rounds.size, phase) { Pricing.buys(day, price) }
                    val soldSoFar = buys.take(shown).count { it }
                    Text("${won(price)}에 팔고 있어요", style = jua(24.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    // 손님들
                    day.shoppers.chunked(if (n > 10) 4 else 5).forEachIndexed { r, row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { c, s ->
                                val i = r * (if (n > 10) 4 else 5) + c
                                val seen = i < shown
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimalArt(s.animal, Modifier.size(62.dp, 66.dp).graphicsLayer { alpha = if (seen) 1f else 0.25f },
                                        if (!seen) Mood.NORMAL else if (buys[i]) Mood.HAPPY else Mood.SAD)
                                    Text(if (!seen) " " else if (buys[i]) "살래요!" else "비싸요…", style = jua(14.sp, if (buys.getOrElse(i) { false }) C.MintDeep else C.InkSoft))
                                }
                            }
                            repeat((if (n > 10) 4 else 5) - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Panel(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("팔린 붕어빵", style = jua(22.sp), modifier = Modifier.weight(1f))
                            Text("${soldSoFar}개", style = jua(30.sp, C.RedDeep))
                        }
                        if (phase == PPhase.ROUND) {
                            val r = rounds.last()
                            Spacer(Modifier.height(6.dp))
                            Text("번 돈: ${won(price)} × ${r.sold}개 = ${won(price * r.sold)}", style = jua(20.sp))
                            if (hasCost) {
                                Text("재료비: ${won(day.unitCost)} × ${r.sold}개 = ${won(day.unitCost * r.sold)}", style = jua(20.sp, C.InkSoft))
                                Text("남은 돈: ${won(profitOf(price, r.sold))}", style = jua(26.sp, if (profitOf(price, r.sold) > 0) C.MintDeep else C.RedDeep))
                            }
                            Spacer(Modifier.height(8.dp))
                            val diff = abs(r.predicted - r.sold)
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFEFF6FF)).padding(12.dp)) {
                                Text(
                                    "내 예상 ${r.predicted}명 → 실제 ${r.sold}명\n" + when {
                                        diff == 0 -> "딱 맞혔어요! 생각하는 힘이 대단해요."
                                        diff <= 1 -> "거의 맞혔어요! 예상을 잘했어요."
                                        r.sold > r.predicted -> "생각보다 많이 샀어요. 이 가격이 손님에게 괜찮았나 봐요."
                                        else -> "생각보다 적게 샀어요. 손님에게 조금 비쌌나 봐요."
                                    },
                                    style = jua(19.sp, C.SkyDeep),
                                )
                            }
                        }
                    }
                    if (phase == PPhase.ROUND) {
                        Spacer(Modifier.height(8.dp))
                        Notebook(rounds, hasCost, ::profitOf)
                        Spacer(Modifier.height(12.dp))
                        ChunkyButton(if (rounds.size < day.rounds) "다른 가격으로 또 팔기" else "기록장 살펴보기", color, Modifier.fillMaxWidth()) {
                            phase = if (rounds.size < day.rounds) PPhase.SET else PPhase.REFLECT
                        }
                    }
                }
                PPhase.REFLECT, PPhase.END -> {
                    val tried = rounds.map { it.price }.distinct()
                    val bestProfit = rounds.maxOf { profitOf(it.price, it.sold) }
                    val bestTried = rounds.filter { profitOf(it.price, it.sold) == bestProfit }.map { it.price }.toSet()
                    MascotSays(
                        if (phase == PPhase.REFLECT) "기록장을 보고 골라요. 어느 가격일 때 $moneyWord 이 가장 많았나요?"
                        else if (picked in bestTried) "맞아요! 기록을 보고 잘 찾았어요!" else "아쉬워요! 기록장을 다시 볼까요?",
                        speak = phase == PPhase.END, face = if (phase == PPhase.END && picked in bestTried) Face.CHEER else Face.THINK,
                    )
                    Spacer(Modifier.height(10.dp))
                    Notebook(rounds, hasCost, ::profitOf, highlight = if (phase == PPhase.END) bestTried else emptySet())
                    Spacer(Modifier.height(12.dp))
                    if (phase == PPhase.REFLECT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tried.forEach { p -> PriceTag(p, false, Modifier.weight(1f).testTag("reflect:$p")) { picked = p; phase = PPhase.END; play(if (p in bestTried) Sfx.CORRECT else Sfx.OOPS) } }
                        }
                    } else {
                        val best = Pricing.best(day)
                        Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E7)) {
                            Text("알게 된 것", style = jua(18.sp, C.GoldDeep))
                            Text("너무 싸면 많이 팔아도 남는 게 적고, 너무 비싸면 손님이 적어요. 알맞은 가격을 찾는 게 중요해요!", style = jua(19.sp))
                            Spacer(Modifier.height(6.dp))
                            Text("오늘 손님들에게는 ${won(best)}쯤이 가장 좋았어요.", style = jua(19.sp, C.RedDeep))
                        }
                        Spacer(Modifier.height(12.dp))
                        ChunkyButton("결과 보기", color, Modifier.fillMaxWidth()) {
                            val right = picked in bestTried
                            val stars = Pricing.stars(day, rounds, right)
                            val hits = Pricing.predictionHits(rounds)
                            val ratio = bestProfit.toFloat() / Pricing.profit(day, best).coerceAtLeast(1)
                            onDone(Outcome(
                                stars, ratio.coerceIn(0f, 1f),
                                (if (right) "기록을 보고 가장 많이 번 가격을 찾았어요! " else "") + "예상이 ${rounds.size}번 중 ${hits}번 잘 맞았어요.",
                                seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                                met = day.shoppers.map { it.animal }.distinct().take(3),
                                bonusCoins = (bestProfit / 20).coerceIn(0, 300),
                            ))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InfoCards(weather: Weather?, rival: Int?, cost: Int) {
    if (weather == null && rival == null && cost == 0) return
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        weather?.let { InfoCard(it.label, it.note, if (it == Weather.COLD) Color(0xFFE3F0FF) else Color(0xFFFFF1D6), Modifier.weight(1f)) }
        rival?.let { InfoCard("옆 가게 ${won(it)}", "더 비싸면 손님이 옆 가게로 가요", Color(0xFFFCE7EC), Modifier.weight(1f)) }
        if (cost > 0) InfoCard("재료비 ${won(cost)}", "1개 만드는 데 드는 돈", Color(0xFFEAF7EF), Modifier.weight(1f))
    }
}

@Composable
private fun InfoCard(title: String, desc: String, bg: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(bg).padding(10.dp)) {
        Text(title, style = jua(19.sp))
        Text(desc, style = jua(14.sp, C.InkSoft))
    }
}

@Composable
private fun PriceTag(price: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    ChunkyButton(won(price), if (selected) C.Red else C.Gold, modifier, fontSize = 22.sp, onClick = onClick)
}

/** 장사 기록장: 가격 · 팔린 개수 · 번(남은) 돈, 막대로도 */
@Composable
private fun Notebook(rounds: List<RoundResult>, hasCost: Boolean, profit: (Int, Int) -> Int, highlight: Set<Int> = emptySet()) {
    val maxP = rounds.maxOfOrNull { profit(it.price, it.sold) }?.coerceAtLeast(1) ?: 1
    Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFFDF5), padding = 14.dp) {
        Text("장사 기록장", style = jua(22.sp, C.GoldDeep))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("가격", style = jua(16.sp, C.InkSoft), modifier = Modifier.weight(1f))
            Text("팔린 수", style = jua(16.sp, C.InkSoft), modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
            Text(if (hasCost) "남은 돈" else "번 돈", style = jua(16.sp, C.InkSoft), modifier = Modifier.weight(1.6f))
        }
        rounds.forEach { r ->
            val p = profit(r.price, r.sold)
            val hl = r.price in highlight
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (hl) Color(0xFFFFE9A8) else Color.Transparent)
                    .border(if (hl) 2.dp else 0.dp, if (hl) C.Gold else Color.Transparent, RoundedCornerShape(12.dp)).padding(vertical = 5.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(won(r.price), style = jua(20.sp), modifier = Modifier.weight(1f))
                Text("${r.sold}개", style = jua(20.sp), modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
                Row(Modifier.weight(1.6f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight((p.coerceAtLeast(0).toFloat() / maxP).coerceAtLeast(0.02f)).height(16.dp).clip(RoundedCornerShape(8.dp)).background(if (p >= 0) C.Mint else C.Red))
                    Spacer(Modifier.weight((1f - p.coerceAtLeast(0).toFloat() / maxP).coerceAtLeast(0.02f)))
                    Text(" ${won(p)}", style = jua(17.sp))
                }
            }
        }
    }
}
