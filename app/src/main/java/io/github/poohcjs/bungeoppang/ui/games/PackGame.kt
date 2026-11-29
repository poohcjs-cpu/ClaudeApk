package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import io.github.poohcjs.bungeoppang.game.Bakedness
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Pack
import io.github.poohcjs.bungeoppang.game.PackItem
import io.github.poohcjs.bungeoppang.game.PackRule
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.drawSparkle
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class KPhase { RULE, COUNT, PLAY, END }

private fun doneness(b: Bakedness) = when (b) { Bakedness.RAW -> 0.15f; Bakedness.GOLDEN -> 1f; Bakedness.BURNT -> 1.9f }

@Composable
fun PackGame(level: Int, slow: Boolean, fillings: List<Filling>, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val task = remember { Pack.make(level, Random(System.nanoTime()), fillings, slow) }
    var phase by remember { mutableStateOf(KPhase.RULE) }
    var count by remember { mutableIntStateOf(3) }
    var t by remember { mutableLongStateOf(0L) }
    val tapped = remember { mutableStateMapOf<Int, Long>() }   // 누른 붕어빵 → 누른 시각
    var packed by remember { mutableIntStateOf(0) }
    var ruleIdx by remember { mutableIntStateOf(0) }
    var banner by remember { mutableStateOf<String?>(null) }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.PACK.argb)
    val first = task.rules.first().second

    LaunchedEffect(phase) {
        when (phase) {
            KPhase.RULE -> talk(first.speak + ". 다른 건 누르지 말아요!" + if (task.rules.size > 1) " 중간에 규칙이 바뀌어요. 잘 들어요!" else "")
            KPhase.COUNT -> { for (k in 3 downTo 1) { count = k; play(Sfx.TAP); delay(700) }; phase = KPhase.PLAY }
            KPhase.PLAY -> {
                if (Motion.still) { t = 5200L; return@LaunchedEffect }
                val s = withFrameNanos { it }
                while (t < task.durationMs) {
                    withFrameNanos { now -> t = (now - s) / 1_000_000 }
                    val ri = task.rules.indexOfLast { it.first <= t }
                    if (ri != ruleIdx) {
                        ruleIdx = ri
                        val r = task.rules[ri].second
                        banner = "규칙이 바뀌었어요!\n이제는 ${r.text}"
                        play(Sfx.BELL); talk("규칙이 바뀌었어요! 이제는 ${r.speak}")
                    }
                    if (banner != null && t - task.rules[ruleIdx].first > 2600) banner = null
                }
                phase = KPhase.END
            }
            KPhase.END -> play(Sfx.LEVEL_UP)
        }
    }

    GameFrame(Skill.PACK.title, level, color, onQuit) {
        when (phase) {
            KPhase.RULE -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                MascotSays(first.text + " 다른 건 누르지 말아요!", speak = false)
                Spacer(Modifier.height(10.dp))
                RuleExamples(first, task.fillings)
                if (task.rules.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    Text("중간에 규칙이 바뀌어요! 잘 듣고 바꿔요.", style = jua(20.sp, C.RedDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(16.dp))
                ChunkyButton("준비됐어요!", color, Modifier.fillMaxWidth()) { phase = KPhase.COUNT }
            }
            KPhase.COUNT -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("$count", style = jua(140.sp, color))
            }
            KPhase.PLAY -> Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    val rule = task.ruleAt(t)
                    // 남은 시간
                    Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x22000000))) {
                        Box(Modifier.fillMaxWidth((1f - t.toFloat() / task.durationMs).coerceIn(0f, 1f)).height(14.dp).clip(RoundedCornerShape(7.dp)).background(color))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(Color.White).border(3.dp, color, RoundedCornerShape(20.dp)).padding(12.dp)) {
                            Text("규칙", style = jua(15.sp, C.InkSoft))
                            Text(rule.text, style = jua(26.sp))
                        }
                        Spacer(Modifier.width(10.dp))
                        PackedBox(packed)
                    }
                    Spacer(Modifier.height(14.dp))
                    // 붕어빵 틀 2×3
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(Color(0xFF4A4A52), Color(0xFF2A2A30)))).padding(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (r in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                for (c in 0 until 2) {
                                    val slot = r * 2 + c
                                    val i = task.items.indices.firstOrNull { k -> val it = task.items[k]; it.slot == slot && t >= it.at && t < it.at + it.life && k !in tapped }
                                    val recent = tapped.entries.firstOrNull { (k, at) -> task.items[k].slot == slot && t - at < 450 }
                                    Slot(
                                        i?.let { task.items[it] }, t, recent?.let { task.items[it.key].target }, Modifier.weight(1f).testTag("slot$slot"),
                                    ) {
                                        if (i != null) {
                                            tapped[i] = t
                                            if (task.items[i].target) { packed++; play(Sfx.POP) } else play(Sfx.OOPS)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                banner?.let { b ->
                    Box(Modifier.align(Alignment.TopCenter).padding(top = 90.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xEE7146C9)).padding(horizontal = 24.dp, vertical = 14.dp)) {
                        Text(b, style = jua(26.sp, Color.White), textAlign = TextAlign.Center)
                    }
                }
            }
            KPhase.END -> {
                val score = remember { Pack.score(task, tapped.keys) }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    MascotSays(if (score.stars == 3) "눈이 반짝반짝! 집중력 최고예요!" else "다 담았어요! 결과를 볼까요?", face = Face.CHEER)
                    Spacer(Modifier.height(12.dp))
                    Panel(Modifier.fillMaxWidth()) {
                        ScoreRow("알맞게 담았어요", score.hits, C.MintDeep)
                        ScoreRow("잘 참았어요 (안 누름)", score.rejects, C.SkyDeep)
                        ScoreRow("놓쳤어요", score.misses, C.GoldDeep)
                        ScoreRow("잘못 눌렀어요", score.falseTaps, C.RedDeep)
                    }
                    Spacer(Modifier.height(14.dp))
                    ChunkyButton("결과 보기", color, Modifier.fillMaxWidth()) {
                        val note = when {
                            score.falseTaps == 0 && score.misses == 0 -> "하나도 틀리지 않았어요! 집중력 최고!"
                            score.falseTaps == 0 -> "잘못 누른 게 하나도 없어요. 참기 대장!"
                            score.misses == 0 -> "하나도 안 놓쳤어요! 이번엔 누르기 전에 한 번 더 봐요."
                            else -> "규칙을 떠올리며 천천히 봐요. 다음엔 더 잘할 거예요!"
                        }
                        onDone(Outcome(score.stars, score.accuracy, note, seconds = (task.durationMs / 1000).toInt()))
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, n: Int, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = jua(22.sp), modifier = Modifier.weight(1f))
        Text("${n}개", style = jua(28.sp, color))
    }
}

/** 틀 한 칸: 붕어빵이 쏙 올라온다 */
@Composable
private fun Slot(item: PackItem?, t: Long, flash: Boolean?, modifier: Modifier, onTap: () -> Unit) {
    Box(
        modifier.aspectRatio(1.45f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF1C1C21))
            .border(2.dp, Color(0xFF55555E), RoundedCornerShape(22.dp))
            .clickable(remember { MutableInteractionSource() }, null) { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        if (item != null) {
            val age = t - item.at; val left = item.at + item.life - t
            val s = minOf(1f, age / 160f, left / 160f).coerceIn(0f, 1f)
            BreadArt(Modifier.fillMaxSize().padding(8.dp).graphicsLayer { scaleX = s; scaleY = s; translationY = (1 - s) * 30f }, doneness(item.bake), item.filling)
        }
        if (flash != null) Canvas(Modifier.fillMaxSize()) {
            if (flash) drawSparkle(Offset(size.width / 2, size.height / 2), 0.5f, Color(0xFFFFD34D), size.minDimension * 0.5f)
            else { drawRoundRect(Color(0x66EB5043), cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx())) }
        }
    }
}

@Composable
private fun PackedBox(n: Int) {
    Box(Modifier.size(96.dp, 84.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFFD9A066), Offset(0f, h * 0.3f), Size(w, h * 0.7f), androidx.compose.ui.geometry.CornerRadius(12f))
            drawPath(Path().apply { moveTo(0f, h * 0.3f); lineTo(w * 0.15f, h * 0.08f); lineTo(w * 0.85f, h * 0.08f); lineTo(w, h * 0.3f); close() }, Color(0xFFC08B52))
            drawRoundRect(Color(0xFFEB5043), Offset(w * 0.42f, h * 0.3f), Size(w * 0.16f, h * 0.7f))
        }
        Text("$n", style = jua(32.sp, Color.White), modifier = Modifier.padding(top = 22.dp))
    }
}

/** 규칙 보기: 담아요 / 담지 마요 그림 */
@Composable
private fun RuleExamples(rule: PackRule, fillings: List<Filling>) {
    val all = Bakedness.entries.flatMap { b -> fillings.map { b to it } }
    val yes = all.filter { (b, f) -> rule.test(b, f) }.take(3)
    val no = all.filter { (b, f) -> !rule.test(b, f) }.shuffled(Random(3)).take(3)
    Panel(Modifier.fillMaxWidth()) {
        Text("이런 건 담아요", style = jua(22.sp, C.MintDeep))
        Row { yes.forEach { (b, f) -> BreadArt(Modifier.weight(1f).height(70.dp).padding(4.dp), doneness(b), f) } }
        Spacer(Modifier.height(8.dp))
        Text("이런 건 담지 마요", style = jua(22.sp, C.RedDeep))
        Row {
            no.forEach { (b, f) ->
                Box(Modifier.weight(1f).height(70.dp).padding(4.dp)) {
                    BreadArt(Modifier.fillMaxSize().graphicsLayer { alpha = 0.8f }, doneness(b), f)
                    Canvas(Modifier.size(28.dp).align(Alignment.TopEnd)) { drawCross() }
                }
            }
        }
    }
}
