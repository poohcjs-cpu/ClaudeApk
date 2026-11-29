package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Ingredient
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Recipe
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.countWord
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.ConfidencePicker
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.IngredientArt
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class RPhase { LOOK, SURE, MIX, CHECK }

@Composable
fun RecipeGame(level: Int, slow: Boolean, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val task = remember { Recipe.make(level, Random(System.nanoTime())) }
    val tip = remember { Recipe.tips.random() }
    var phase by remember { mutableStateOf(RPhase.LOOK) }
    var confidence by remember { mutableIntStateOf(-1) }
    var peeked by remember { mutableStateOf(false) }
    var peeking by remember { mutableStateOf(false) }
    val given = remember { mutableStateMapOf<Ingredient, Int>() }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.RECIPE.argb)
    val spoken = remember { task.items.joinToString(", ") { (i, n) -> "${i.label} ${countWord(n)} ${i.unit}" } }

    GameFrame(Skill.RECIPE.title, level, color, onQuit) {
        when (phase) {
            RPhase.LOOK -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                MascotSays("비밀 레시피예요! 재료와 양을 잘 기억해요.", speak = false)
                LaunchedEffect(Unit) { talk("비밀 레시피예요! 잘 기억해요. $spoken") }
                Spacer(Modifier.height(12.dp))
                RecipeCard(task.items)
                Spacer(Modifier.height(12.dp))
                TipCard(tip)
                Spacer(Modifier.height(14.dp))
                val secs = task.viewSeconds?.let { if (slow) it + 6 else it }
                if (secs != null) {
                    TimerBar(secs * 1000L, color) { phase = RPhase.SURE }
                    Spacer(Modifier.height(8.dp))
                }
                ChunkyButton("다 외웠어요!", color, Modifier.fillMaxWidth()) { phase = RPhase.SURE }
                Spacer(Modifier.height(20.dp))
            }
            RPhase.SURE -> Column {
                Spacer(Modifier.height(20.dp))
                ConfidencePicker("레시피를 얼마나 잘 기억했나요?") { confidence = it; phase = RPhase.MIX }
                Spacer(Modifier.height(16.dp))
                Text("내 기억을 스스로 점검해 보는 연습이에요. 솔직하게 골라요!", style = jua(17.sp, C.InkSoft), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            RPhase.MIX -> Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    MascotSays("기억한 만큼 재료를 그릇에 넣어요! 많이 넣었으면 − 를 눌러요.", fontSize = 19.sp)
                    Spacer(Modifier.height(8.dp))
                    MixingBowl(given)
                    Spacer(Modifier.height(8.dp))
                    task.shelf.chunked(if (task.shelf.size > 4) 3 else 2).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { ing ->
                                IngredientButton(ing, given[ing] ?: 0, Modifier.weight(1f).testTag("ing:${ing.name}"),
                                    onAdd = { if ((given[ing] ?: 0) < 9) { given[ing] = (given[ing] ?: 0) + 1; play(Sfx.POP) } },
                                    onRemove = { given[ing] = ((given[ing] ?: 0) - 1).coerceAtLeast(0); play(Sfx.TAP) })
                            }
                            repeat((if (task.shelf.size > 4) 3 else 2) - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChunkyButton("레시피 다시 보기", C.Sky, Modifier.weight(1f), fontSize = 18.sp) {
                            peeked = true; peeking = true; talk(spoken)
                        }
                        ChunkyButton("다 넣었어요!", color, Modifier.weight(1.3f)) { phase = RPhase.CHECK }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                if (peeking) {
                    Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable { peeking = false }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RecipeCard(task.items)
                            Spacer(Modifier.height(10.dp))
                            Text("힌트를 썼어요 (별이 하나 줄어요)", style = jua(17.sp, Color.White))
                        }
                    }
                    LaunchedEffect(Unit) { delay(if (slow) 5000 else 3500); peeking = false }
                }
            }
            RPhase.CHECK -> {
                val check = remember { Recipe.check(task, given.toMap()) }
                val stars = remember { Recipe.stars(check, peeked) }
                val note = remember { metaNote(confidence, check.perfect) }
                LaunchedEffect(Unit) { play(if (check.perfect) Sfx.CORRECT else Sfx.OOPS) }
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        MascotSays(if (check.perfect) "완벽해요! 레시피를 모두 기억했어요!" else "거의 다 왔어요! 어디가 달랐는지 볼까요?", face = if (check.perfect) Face.CHEER else Face.THINK)
                        Spacer(Modifier.height(10.dp))
                        Panel(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth()) {
                                Text("재료", style = jua(17.sp, C.InkSoft), modifier = Modifier.weight(2f))
                                Text("레시피", style = jua(17.sp, C.InkSoft), modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                                Text("내가 넣은 것", style = jua(17.sp, C.InkSoft), modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                                Spacer(Modifier.width(36.dp))
                            }
                            check.rows.forEach { (ing, want, got) ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(Modifier.weight(2f), verticalAlignment = Alignment.CenterVertically) {
                                        IngredientArt(ing, Modifier.size(40.dp)); Spacer(Modifier.width(6.dp))
                                        Text(ing.label, style = jua(if (ing.label.length >= 5) 15.sp else 20.sp), maxLines = 1, softWrap = false)
                                    }
                                    Text(if (want == 0) "없음" else "$want${ing.unit}", style = jua(19.sp), modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                                    Text(if (got == 0) "안 넣음" else "$got${ing.unit}", style = jua(19.sp, if (want == got) C.MintDeep else C.RedDeep), modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                                    Canvas(Modifier.size(32.dp)) { if (want == got) drawCheck() else drawCross() }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (confidence >= 0) Panel(Modifier.fillMaxWidth(), color = Color(0xFFEFF6FF)) {
                            Text("내 기억 점검", style = jua(18.sp, C.SkyDeep))
                            Text(note, style = jua(19.sp))
                        }
                        Spacer(Modifier.height(14.dp))
                        ChunkyButton("결과 보기", color, Modifier.fillMaxWidth()) {
                            val right = check.rows.count { it.second == it.third }
                            onDone(Outcome(stars, right.toFloat() / check.rows.size, if (check.perfect) "레시피를 모두 기억했어요!" else "${check.errors}가지가 달랐어요. 다음엔 소리 내어 외워 봐요.",
                                confidence, if (peeked) 1 else 0, ((System.currentTimeMillis() - start) / 1000).toInt()))
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                    Toast(if (check.perfect) "완벽해요!" else null, C.Mint)
                }
            }
        }
    }
}

/** 자신감과 실제 결과를 견주어 주는 말 (메타인지) */
private fun metaNote(conf: Int, perfect: Boolean): String = when {
    conf == 2 && perfect -> "자신 있다고 했는데 정말 다 맞혔어요! 내 기억을 잘 알고 있네요."
    conf == 2 -> "자신 있었는데 조금 달랐어요. 다음엔 넣기 전에 한 번 더 떠올려 봐요."
    conf == 1 && perfect -> "조금 헷갈린다고 했지만 다 맞혔어요! 나를 더 믿어도 돼요."
    conf == 1 -> "헷갈린다고 한 게 맞았어요. 헷갈릴 땐 두 개씩 묶어서 외워 봐요."
    conf == 0 && perfect -> "잘 모르겠다고 했는데 다 맞혔어요! 생각보다 기억력이 좋아요."
    else -> "잘 모르겠다고 한 게 맞았어요. 그럴 땐 소리 내어 따라 말하며 외워 봐요."
}

@Composable
private fun RecipeCard(items: List<Pair<Ingredient, Int>>) {
    Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E7)) {
        Text("비밀 레시피", style = jua(26.sp, C.RedDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        items.forEach { (ing, n) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                IngredientArt(ing, Modifier.size(56.dp))
                Spacer(Modifier.width(10.dp))
                Text(ing.label, style = jua(24.sp), modifier = Modifier.weight(1f))
                // 양을 동그라미로도 보여 준다 (숫자와 그림 함께)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(n) { Box(Modifier.size(14.dp).clip(CircleShape).background(C.Gold)) } }
                Spacer(Modifier.width(10.dp))
                Text("$n${ing.unit}", style = jua(28.sp, C.RedDeep))
            }
        }
    }
}

@Composable
private fun TipCard(tip: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFF0B3)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(36.dp)) { drawBulb() }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("기억 꿀팁", style = jua(16.sp, C.GoldDeep))
            Text(tip, style = jua(19.sp))
        }
    }
}

@Composable
private fun IngredientButton(ing: Ingredient, count: Int, modifier: Modifier, onAdd: () -> Unit, onRemove: () -> Unit) {
    val bump = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White)
                .border(3.dp, if (count > 0) C.Gold else C.Line, RoundedCornerShape(22.dp))
                .clickable { onAdd(); scope.launch { bump.snapTo(1.15f); bump.animateTo(1f, spring(0.4f, Spring.StiffnessMedium)) } }
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IngredientArt(ing, Modifier.size(64.dp).graphicsLayer { scaleX = bump.value; scaleY = bump.value })
            Text(ing.label, style = jua(19.sp))
            Text("+1 ${ing.unit}", style = jua(14.sp, C.InkSoft))
        }
        if (count > 0) {
            Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(34.dp).clip(CircleShape).background(C.Red), contentAlignment = Alignment.Center) {
                Text("$count", style = jua(20.sp, Color.White))
            }
            Box(
                Modifier.align(Alignment.TopStart).padding(4.dp).size(34.dp).clip(CircleShape).background(C.Sky).clickable { onRemove() },
                contentAlignment = Alignment.Center,
            ) { Text("−", style = jua(24.sp, Color.White)) }
        }
    }
}

/** 반죽 그릇: 넣은 재료가 알록달록 쌓인다 */
@Composable
private fun MixingBowl(given: Map<Ingredient, Int>) {
    val total = given.values.sum()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(230.dp, 130.dp)) {
            val w = size.width; val h = size.height
            val rim = h * 0.42f
            drawOval(Color(0x22000000), Offset(w * 0.12f, h * 0.88f), Size(w * 0.76f, h * 0.12f))
            // 그릇 안쪽
            drawOval(Color(0xFFE8604A), Offset(w * 0.06f, rim - h * 0.09f), Size(w * 0.88f, h * 0.18f))
            drawOval(Color(0xFFF3E2BE), Offset(w * 0.1f, rim - h * 0.07f), Size(w * 0.8f, h * 0.14f))
            // 넣은 재료가 소복이 쌓인다 (많이 넣을수록 높이)
            if (total > 0) {
                val mh = h * (0.12f + 0.025f * minOf(total, 10))
                val dome = Path().apply { moveTo(w * 0.14f, rim + h * 0.02f); cubicTo(w * 0.18f, rim - mh * 1.33f, w * 0.82f, rim - mh * 1.33f, w * 0.86f, rim + h * 0.02f); close() }
                drawPath(dome, Brush.verticalGradient(listOf(Color(0xFFFFF8E6), Color(0xFFEBD3A0)), rim - mh, rim))
                drawPath(Path().apply { moveTo(w * 0.3f, rim - mh * 0.75f); quadraticTo(w * 0.5f, rim - mh * 1.02f, w * 0.66f, rim - mh * 0.8f) }, Color(0x88FFFFFF), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                var k = 0
                given.forEach { (ing, n) ->
                    repeat(n) {
                        val fx = ((k * 37) % 60) / 60f
                        val fy = ((k * 23) % 10) / 10f
                        val x = w * (0.24f + fx * 0.52f)
                        val top = rim - mh * (1f - 2.4f * (fx - 0.5f) * (fx - 0.5f))
                        val y = top + (rim - top) * (0.25f + fy * 0.55f)
                        drawCircle(dotColor(ing), w * 0.03f, Offset(x, y))
                        drawCircle(Color(0x40000000), w * 0.03f, Offset(x, y), style = Stroke(1.dp.toPx()))
                        k++
                    }
                }
            }
            val bowl = Path().apply { moveTo(w * 0.06f, rim); quadraticTo(w * 0.08f, h * 0.98f, w * 0.5f, h * 0.98f); quadraticTo(w * 0.92f, h * 0.98f, w * 0.94f, rim); quadraticTo(w * 0.5f, rim + h * 0.16f, w * 0.06f, rim); close() }
            drawPath(bowl, Brush.verticalGradient(listOf(Color(0xFFFF9C7A), Color(0xFFE8604A)), rim, h))
            drawPath(Path().apply { moveTo(w * 0.16f, rim + h * 0.2f); quadraticTo(w * 0.5f, rim + h * 0.32f, w * 0.84f, rim + h * 0.2f) }, Color(0x55FFFFFF), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(w * 0.06f, rim); quadraticTo(w * 0.5f, rim + h * 0.16f, w * 0.94f, rim) }, Color(0xFFFFB79E), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(if (total == 0) "그릇이 비어 있어요" else "재료 ${total}번 넣었어요", style = jua(17.sp, C.InkSoft))
    }
}

private fun dotColor(i: Ingredient) = when (i) {
    Ingredient.FLOUR -> Color(0xFFFFFFFF); Ingredient.SUGAR -> Color(0xFFE6F3FF); Ingredient.SALT -> Color(0xFFD8DEE8)
    Ingredient.MILK -> Color(0xFFBFE0FF); Ingredient.EGG -> Color(0xFFFFD24D); Ingredient.BUTTER -> Color(0xFFFFE07A)
    Ingredient.HONEY -> Color(0xFFF0A92B); Ingredient.BEAN -> Color(0xFF7A2E2A)
    Ingredient.WATER -> Color(0xFF8CCBFF); Ingredient.OIL -> Color(0xFFF2C230); Ingredient.POWDER -> Color(0xFFF8F0E4); Ingredient.CINNAMON -> Color(0xFF9A5428)
}

fun DrawScope.drawCheck(color: Color = C.Mint) {
    val w = size.width
    drawCircle(color, w / 2)
    drawPath(Path().apply { moveTo(w * 0.27f, w * 0.52f); lineTo(w * 0.44f, w * 0.68f); lineTo(w * 0.74f, w * 0.34f) }, Color.White, style = Stroke(w * 0.12f, cap = StrokeCap.Round))
}

fun DrawScope.drawCross(color: Color = C.Red) {
    val w = size.width
    drawCircle(color, w / 2)
    drawLine(Color.White, Offset(w * 0.32f, w * 0.32f), Offset(w * 0.68f, w * 0.68f), w * 0.12f, StrokeCap.Round)
    drawLine(Color.White, Offset(w * 0.68f, w * 0.32f), Offset(w * 0.32f, w * 0.68f), w * 0.12f, StrokeCap.Round)
}

fun DrawScope.drawBulb() {
    val w = size.width
    drawCircle(Color(0x55FFD34D), w * 0.5f, Offset(w / 2, w * 0.42f))
    drawCircle(Color(0xFFFFD34D), w * 0.3f, Offset(w / 2, w * 0.4f))
    drawRect(Color(0xFFB0B8C4), Offset(w * 0.38f, w * 0.66f), Size(w * 0.24f, w * 0.2f))
    drawLine(Color(0xFFFFF6C8), Offset(w * 0.42f, w * 0.3f), Offset(w * 0.46f, w * 0.48f), w * 0.05f, StrokeCap.Round)
}

/** 남은 시간 막대: 다 되면 onEnd */
@Composable
fun TimerBar(ms: Long, color: Color, onEnd: () -> Unit) {
    val p = remember { Animatable(1f) }
    LaunchedEffect(Unit) { p.animateTo(0f, tween(ms.toInt(), easing = LinearEasing)); onEnd() }
    Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x22000000))) {
        Box(Modifier.fillMaxWidth(p.value).height(14.dp).clip(RoundedCornerShape(7.dp)).background(color))
    }
}
