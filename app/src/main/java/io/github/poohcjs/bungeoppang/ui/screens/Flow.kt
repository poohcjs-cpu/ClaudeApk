package io.github.poohcjs.bungeoppang.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import io.github.poohcjs.bungeoppang.ui.starPath
import io.github.poohcjs.bungeoppang.ui.art.drawTierBadge
import io.github.poohcjs.bungeoppang.ui.art.drawThing
import io.github.poohcjs.bungeoppang.ui.art.drawPlateCard
import io.github.poohcjs.bungeoppang.ui.art.drawBuilding
import io.github.poohcjs.bungeoppang.ui.art.drawScooter
import io.github.poohcjs.bungeoppang.ui.art.drawSticker
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.DayPlan
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Ingredient
import io.github.poohcjs.bungeoppang.game.LevelChange
import io.github.poohcjs.bungeoppang.game.LevelTier
import io.github.poohcjs.bungeoppang.game.Shop
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Tool
import io.github.poohcjs.bungeoppang.game.won
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.CoinPill
import io.github.poohcjs.bungeoppang.ui.DayRun
import io.github.poohcjs.bungeoppang.ui.KitchenBackdrop
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Mascot
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Pill
import io.github.poohcjs.bungeoppang.ui.RoundButton
import io.github.poohcjs.bungeoppang.ui.Route
import io.github.poohcjs.bungeoppang.ui.StarRow
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.IngredientArt
import io.github.poohcjs.bungeoppang.ui.art.MoneyArt
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.ToolArt
import io.github.poohcjs.bungeoppang.ui.art.drawConfetti
import io.github.poohcjs.bungeoppang.ui.art.drawFish
import io.github.poohcjs.bungeoppang.ui.iconBack
import io.github.poohcjs.bungeoppang.ui.drawCoinIcon
import io.github.poohcjs.bungeoppang.ui.games.drawCheck
import io.github.poohcjs.bungeoppang.ui.games.drawClue
import io.github.poohcjs.bungeoppang.ui.games.drawStopwatch
import io.github.poohcjs.bungeoppang.ui.art.drawFeelingFace
import io.github.poohcjs.bungeoppang.ui.art.heart
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.poohcjs.bungeoppang.ui.Jua
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx

/** 놀이마다 그림 */
@Composable
fun SkillIcon(s: Skill, modifier: Modifier) {
    when (s) {
        Skill.RECIPE -> IngredientArt(Ingredient.FLOUR, modifier)
        Skill.BAKE -> ToolArt(Tool.FLIP, Filling.RED_BEAN, null, modifier)
        Skill.ORDER -> AnimalArt(Animal.CAT, modifier, Mood.HAPPY)
        Skill.CHANGE -> MoneyArt(500, modifier)
        Skill.PACK -> BreadArt(modifier, 1f, Filling.CUSTARD)
        Skill.FORECAST -> Canvas(modifier) { drawClue(io.github.poohcjs.bungeoppang.game.Clue.MILD) }
        Skill.TIMER -> Canvas(modifier) { drawStopwatch(C.of(Skill.TIMER.argb)) }
        Skill.CLOCK -> io.github.poohcjs.bungeoppang.ui.games.ShopClock(10 * 60f + 10f, false, modifier)
        Skill.MIND -> Canvas(modifier) {
            val w = size.minDimension
            withTransform({ translate(-w * 0.1f, w * 0.08f); scale(0.82f, 0.82f, Offset(size.width / 2, size.height / 2)) }) { drawFeelingFace(io.github.poohcjs.bungeoppang.game.Feeling.HAPPY) }
            heart(Offset(size.width * 0.8f, size.height * 0.24f), w * 0.13f)
        }
        Skill.SPOT -> Canvas(modifier) {
            val w = size.minDimension
            drawThing(io.github.poohcjs.bungeoppang.game.ShelfItem(io.github.poohcjs.bungeoppang.game.Thing.KETTLE, 1), androidx.compose.ui.geometry.Rect(0f, w * 0.05f, w * 0.78f, w * 0.83f))
            drawCircle(Color.White, w * 0.24f, Offset(w * 0.68f, w * 0.66f))
            drawCircle(Color(0xFF1E9BD7), w * 0.2f, Offset(w * 0.68f, w * 0.66f), style = Stroke(w * 0.07f))
            drawLine(Color(0xFF1E9BD7), Offset(w * 0.82f, w * 0.8f), Offset(w * 0.96f, w * 0.95f), w * 0.09f, StrokeCap.Round)
        }
        Skill.REGULAR -> Box(modifier) {
            AnimalArt(Animal.RABBIT, Modifier.fillMaxSize(), Mood.HAPPY)
            Text("이름?", style = jua(15.sp, Color.White), modifier = Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(8.dp)).background(C.of(Skill.REGULAR.argb)).padding(horizontal = 4.dp))
        }
        Skill.MENU -> Canvas(modifier) {
            val w = size.minDimension
            drawRoundRect(Color(0xFF8A5A30), Offset(w * 0.06f, w * 0.1f), androidx.compose.ui.geometry.Size(w * 0.88f, w * 0.8f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
            drawRoundRect(Color(0xFF2F5D46), Offset(w * 0.12f, w * 0.16f), androidx.compose.ui.geometry.Size(w * 0.76f, w * 0.68f), androidx.compose.ui.geometry.CornerRadius(w * 0.07f))
            for (k in 0 until 3) {
                val y = w * (0.32f + k * 0.18f)
                drawLine(Color(0xEEFFFDF2), Offset(w * 0.2f, y), Offset(w * 0.5f, y), w * 0.05f, StrokeCap.Round)
                drawLine(Color(0xFFFFE27A), Offset(w * 0.6f, y), Offset(w * 0.78f, y), w * 0.05f, StrokeCap.Round)
            }
        }
        Skill.DISPLAY -> Canvas(modifier) {
            val w = size.minDimension
            drawPlateCard(io.github.poohcjs.bungeoppang.game.BunCard(1, 0, 2), androidx.compose.ui.geometry.Rect(0f, w * 0.02f, w * 0.7f, w * 0.5f))
            drawPlateCard(io.github.poohcjs.bungeoppang.game.BunCard(0, 2, 1), androidx.compose.ui.geometry.Rect(w * 0.3f, w * 0.48f, w, w * 0.96f))
        }
        Skill.DELIVERY -> Canvas(modifier) {
            val w = size.minDimension
            drawBuilding(io.github.poohcjs.bungeoppang.game.Place.BLUE, Offset(w * 0.66f, w * 0.38f), w * 0.62f)
            drawScooter(Offset(w * 0.34f, w * 0.68f), w * 0.5f, io.github.poohcjs.bungeoppang.game.Dir.RIGHT)
        }
        Skill.PATTERN -> Box(modifier) {
            AnimalArt(Animal.DOG, Modifier.fillMaxHeight(0.82f).fillMaxWidth(0.56f).align(Alignment.BottomStart), Mood.HAPPY)
            AnimalArt(Animal.CAT, Modifier.fillMaxHeight(0.82f).fillMaxWidth(0.56f).align(Alignment.BottomEnd), Mood.HAPPY)
            Text("?", style = jua(26.sp, C.of(Skill.PATTERN.argb)), modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
fun PriceTagArt(modifier: Modifier) {
    val tm = rememberTextMeasurer()
    Canvas(modifier) {
        val w = size.minDimension; val o = Offset((size.width - w) / 2, (size.height - w) / 2)
        val tag = Path().apply {
            moveTo(o.x + w * 0.1f, o.y + w * 0.3f); lineTo(o.x + w * 0.3f, o.y + w * 0.12f); lineTo(o.x + w * 0.92f, o.y + w * 0.12f)
            lineTo(o.x + w * 0.92f, o.y + w * 0.88f); lineTo(o.x + w * 0.3f, o.y + w * 0.88f); lineTo(o.x + w * 0.1f, o.y + w * 0.7f); close()
        }
        drawPath(tag, Color(0xFFF2B045))
        drawPath(tag, Color(0xFFC98A1E), style = Stroke(w * 0.04f))
        drawCircle(Color.White, w * 0.06f, o + Offset(w * 0.26f, w * 0.5f))
        val m = tm.measure("?원", TextStyle(fontFamily = Jua, fontSize = (w * 0.3f / density).sp, color = Color(0xFF6E3C1C)))
        drawText(m, topLeft = o + Offset(w * 0.6f - m.size.width / 2f, w * 0.5f - m.size.height / 2f))
    }
}

/** 화면 위 줄: 뒤로 + 제목 + 돈 */
@Composable
fun TopBar(title: String, onBack: () -> Unit, coins: Int? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(onClick = onBack) { iconBack() }
        Spacer(Modifier.width(12.dp))
        Text(title, style = jua(28.sp), modifier = Modifier.weight(1f))
        coins?.let { CoinPill(it) }
    }
}

// ═══ 놀이 고르기 ═══════════════════════════════════════════
@Composable
fun MenuScreen(onBack: () -> Unit, onPick: (Skill) -> Unit) {
    val store = LocalStore.current!!
    val play = sfx()
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("놀이 고르기", onBack, store.coins)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("가게 일을 골라요. 잘하면 단계가 올라가요!", style = jua(19.sp, C.InkSoft))
                Spacer(Modifier.height(6.dp))
                io.github.poohcjs.bungeoppang.game.Stage.entries.forEachIndexed { si, stage ->
                    StageHeader(si + 1, stage)
                    Skill.entries.filter { it.stage == stage }.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { s -> SkillCard(s, store.level(s).level, Modifier.weight(1f)) { play(Sfx.TAP); onPick(s) } }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** 가게 일의 차례 머리글: 번호 + 이름 + 한 줄 설명 */
@Composable
private fun StageHeader(no: Int, stage: io.github.poohcjs.bungeoppang.game.Stage) {
    val c = C.of(stage.argb)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { Text("$no", style = jua(20.sp, Color.White)) }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(stage.label, style = jua(24.sp, C.run { c.darker(0.85f) }))
            Text(stage.desc, style = jua(15.sp, C.InkSoft))
        }
    }
}

/** 가게 일 카드 */
@Composable
private fun SkillCard(s: Skill, level: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = C.of(s.argb)
    Column(
        modifier.shadow(6.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp)).background(C.Paper)
            .border(3.dp, c, RoundedCornerShape(26.dp)).clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(92.dp).background(c.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            SkillIcon(s, Modifier.size(80.dp))
        }
        Column(Modifier.padding(12.dp)) {
            Text(s.title, style = jua(23.sp))
            Spacer(Modifier.height(4.dp))
            Text(s.desc, style = jua(15.sp, C.InkSoft), minLines = 2)
            Spacer(Modifier.height(6.dp))
            LevelDots(level, c, label = false)
        }
    }
}

/** 단계: 마디 배지(새싹·잎새·꽃·열매·별·왕관) + "13단계" + 마디 안 다섯 칸 (+ 마디 이름) */
@Composable
fun LevelDots(level: Int, color: Color, label: Boolean = true) {
    val tier = LevelTier.of(level)
    val step = LevelTier.step(level)
    val tc = Color(tier.argb)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(if (label) 22.dp else 20.dp)) { drawTierBadge(tier) }
        Text(" ${level}단계 ", style = jua(if (label) 16.sp else 15.sp, color.let { C.run { it.darker(0.8f) } }), maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(if (label) 3.dp else 2.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(LevelTier.PER) { i ->
                Box(Modifier.size(width = if (label) 13.dp else 8.dp, height = if (label) 10.dp else 8.dp).clip(RoundedCornerShape(5.dp))
                    .background(if (i < step) tc else Color(0x1A000000)))
            }
        }
        if (label) Text(" ${tier.label}", style = jua(13.sp, C.run { tc.darker(0.8f) }), maxLines = 1)
    }
}

// ═══ 오늘의 장사: 놀이 사이 ════════════════════════════════════
@Composable
fun DayIntroScreen(day: DayRun, onQuit: () -> Unit, onMood: (io.github.poohcjs.bungeoppang.game.SelfFeeling) -> Unit = {}, onBreathe: () -> Unit = {}, onGo: () -> Unit) {
    val store = LocalStore.current!!
    val s = day.current
    val c = C.of(s.argb)
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("${store.daysDone + 1}일째 장사", style = jua(32.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            // 오늘 할 일 길 (가게 일 순서)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                day.plan.forEachIndexed { i, k ->
                    if (i > 0) Box(Modifier.weight(0.4f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (i <= day.index) C.Mint else Color(0x26000000)))
                    val now = i == day.index
                    val bounce = remember { Animatable(if (now && !Motion.still) 0.6f else 1f) }
                    LaunchedEffect(Unit) { if (now) bounce.animateTo(1f, spring(0.35f, Spring.StiffnessLow)) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(if (now) 78.dp else 60.dp).graphicsLayer { scaleX = bounce.value; scaleY = bounce.value }
                            .shadow(if (now) 8.dp else 2.dp, CircleShape).clip(CircleShape)
                            .background(if (i < day.index) Color(0xFFE6F7EF) else Color.White)
                            .border(if (now) 4.dp else 2.dp, if (i < day.index) C.Mint else if (now) C.of(k.argb) else C.Line, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        SkillIcon(k, Modifier.size(if (now) 50.dp else 38.dp).graphicsLayer { alpha = if (i > day.index) 0.45f else 1f })
                        if (i < day.index) Canvas(Modifier.size(24.dp).align(Alignment.BottomEnd)) { drawCheck() }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(k.title, style = jua(13.sp, if (now) C.Ink else C.InkSoft), maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            // 하루를 시작하며: 오늘 내 마음 날씨 (정서 알아차림)
            if (day.index == 0 && day.mood == null) {
                MascotSays("장사를 시작하기 전에! 오늘 내 마음 날씨는 어때요?", fontSize = 20.sp)
                Spacer(Modifier.height(10.dp))
                MoodPicker("오늘 내 마음은?", null, onMood)
                Spacer(Modifier.height(24.dp))
                return@Column
            }
            MascotSays(if (day.index == 0 && day.mood != null) day.mood.reply else DayPlan.intro(s), fontSize = 20.sp)
            Spacer(Modifier.height(14.dp))
            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkillIcon(s, Modifier.size(72.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = jua(28.sp))
                        Row { Pill(s.stage.label, C.of(s.stage.argb), fontSize = 15.sp) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(s.desc, style = jua(20.sp, C.InkSoft))
                Spacer(Modifier.height(6.dp))
                LevelDots(store.level(s).level, c)
            }
            Spacer(Modifier.height(18.dp))
            if (day.index == 0 && day.mood?.negative == true) {
                ChunkyButton("숨 고르기 먼저 할래요", C.Mint, Modifier.fillMaxWidth().testTag("intro:breathe"), fontSize = 22.sp, onClick = onBreathe)
                Spacer(Modifier.height(8.dp))
            }
            ChunkyButton("${day.index + 1}번째 놀이 시작!", c, Modifier.fillMaxWidth(), height = 70.dp, fontSize = 27.sp, onClick = onGo)
            Spacer(Modifier.height(8.dp))
            Text("오늘은 그만하기", style = jua(18.sp, C.InkSoft), modifier = Modifier.align(Alignment.CenterHorizontally).clickable { onQuit() }.padding(10.dp))
        }
    }
}

// ═══ 결과 ════════════════════════════════════════════════
@Composable
fun ResultScreen(r: Route.Result, onNext: () -> Unit, onStop: () -> Unit, onBreathe: () -> Unit = {}) {
    val store = LocalStore.current!!
    val play = sfx()
    val talk = say()
    val o = r.outcome
    val c = C.of(r.skill.argb)
    val confetti = remember { Animatable(0f) }
    val coinUp = remember { Animatable(0f) }
    val head = when (o.stars) { 3 -> "최고예요!"; 2 -> "잘했어요!"; else -> "괜찮아요, 연습하면 늘어요!" }
    LaunchedEffect(Unit) {
        talk("$head ${o.note}")
        if (o.stars == 3 && !Motion.still) confetti.animateTo(1f, tween(2800, easing = LinearEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1100)
        if (Motion.still) { coinUp.snapTo(1f); return@LaunchedEffect }
        coinUp.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        play(Sfx.COIN)
        if (r.change == LevelChange.UP) { kotlinx.coroutines.delay(300); play(Sfx.LEVEL_UP) }
    }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkillIcon(r.skill, Modifier.size(46.dp)); Spacer(Modifier.width(8.dp)); Text(r.skill.title, style = jua(24.sp, C.InkSoft))
            }
            Spacer(Modifier.height(10.dp))
            StarRow(o.stars, size = 78.dp)
            Spacer(Modifier.height(8.dp))
            Text(head, style = jua(38.sp, c.let { C.run { it.darker(0.85f) } }))
            Spacer(Modifier.height(10.dp))
            Mascot(Modifier.size(124.dp, 136.dp), if (o.stars >= 2) Face.CHEER else Face.HAPPY, store.equipped(io.github.poohcjs.bungeoppang.game.Slot.HAT))
            Spacer(Modifier.height(10.dp))
            Panel(Modifier.fillMaxWidth()) {
                Text(o.note, style = jua(22.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(34.dp)) { drawCoinIcon() }
                    Spacer(Modifier.width(8.dp))
                    Text("+${won((r.coins * coinUp.value).toInt())}", style = jua(32.sp, C.GoldDeep))
                }
                Text("별 하나에 100원씩 벌었어요", style = jua(15.sp, C.InkSoft), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(10.dp))
            when (r.change) {
                LevelChange.UP -> LevelUpBadge(r.level + 1, c)
                LevelChange.DOWN -> Pill("다음엔 ${r.level - 1}단계로 차근차근 연습해요", C.Sky, fontSize = 19.sp)
                LevelChange.SAME -> Pill("지금 ${r.level}단계", c, fontSize = 19.sp)
            }
            Spacer(Modifier.height(18.dp))
            if (r.day != null) {
                ChunkyButton(if (r.day.last) "오늘 장사 마치기" else "다음 놀이로!", c, Modifier.fillMaxWidth(), height = 68.dp, fontSize = 26.sp, onClick = onNext)
                Text("오늘은 그만하기", style = jua(18.sp, C.InkSoft), modifier = Modifier.clickable { onStop() }.padding(12.dp))
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChunkyButton("그만하기", C.Sky, Modifier.weight(1f), onClick = onStop)
                    ChunkyButton("한 번 더!", c, Modifier.weight(1f), onClick = onNext)
                }
            }
            // 잘 안 됐을 때: 마음을 가라앉히는 방법을 권한다
            if (o.stars == 1) {
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFE6FBF6)).clickable { onBreathe() }.padding(horizontal = 16.dp, vertical = 8.dp).testTag("result:breathe"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(26.dp)) { drawSticker(io.github.poohcjs.bungeoppang.game.Sticker.CALM, false) }
                    Spacer(Modifier.width(6.dp))
                    Text("속상하면 잠깐 숨 고르기", style = jua(18.sp, C.MintDeep))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        Canvas(Modifier.fillMaxSize()) { drawConfetti(confetti.value, r.round + 3) }
    }
}

// ═══ 하루 끝 ═══════════════════════════════════════════════
@Composable
fun DayEndScreen(day: DayRun, onMood: (io.github.poohcjs.bungeoppang.game.SelfFeeling) -> Unit = {}, onDone: () -> Unit) {
    val store = LocalStore.current!!
    val play = sfx()
    val talk = say()
    val dayNo = remember { store.daysDone + 1 }
    var funPick by remember { mutableStateOf<Skill?>(null) }
    var hardPick by remember { mutableStateOf<Skill?>(null) }
    var endMood by remember { mutableStateOf<io.github.poohcjs.bungeoppang.game.SelfFeeling?>(null) }
    val stamp = remember { Animatable(if (Motion.still) 1f else 0f) }
    LaunchedEffect(Unit) {
        // 장사를 마친 날로 센다 (출석 도장)
        store.daysDone = store.daysDone + 1
        store.stampToday()
        talk("${dayNo}일째 장사 끝! 정말 수고했어요. 오늘 번 돈은 ${won(day.coins)}이에요.")
        kotlinx.coroutines.delay(500)
        play(Sfx.POP)
        stamp.animateTo(1f, spring(0.45f, Spring.StiffnessMediumLow))
        play(Sfx.LEVEL_UP)
    }
    val cheapest = Shop.items.filter { it.id !in store.owned && it.price > 0 }.minOfOrNull { it.price }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${dayNo}일째 장사 끝!", style = jua(36.sp))
            Spacer(Modifier.height(8.dp))
            Box(Modifier.size(170.dp).graphicsLayer { val s = 2.2f - 1.2f * stamp.value; scaleX = s; scaleY = s; alpha = stamp.value; rotationZ = -12f }) {
                StampArt(Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(8.dp))
            Panel(Modifier.fillMaxWidth()) {
                day.results.forEach { (s, o) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        SkillIcon(s, Modifier.size(40.dp)); Spacer(Modifier.width(8.dp))
                        Text(s.title, style = jua(21.sp), modifier = Modifier.weight(1f))
                        StarRow(o.stars, size = 26.dp, animate = false)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("오늘 번 돈 ", style = jua(22.sp)); Text(won(day.coins), style = jua(30.sp, C.GoldDeep))
                }
                if (cheapest != null && store.coins >= cheapest) Text("가게 꾸미기에서 새 물건을 살 수 있어요!", style = jua(18.sp, C.PurpleDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(12.dp))
            // 하루를 마치며: 지금 내 마음 (시작할 때와 견주기)
            Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF6E6), padding = 10.dp) {
                MoodPicker("지금 내 마음은 어때요?", endMood) { m -> endMood = m; onMood(m) }
                endMood?.let { m ->
                    Spacer(Modifier.height(6.dp))
                    Text(io.github.poohcjs.bungeoppang.game.moodChangeLine(day.mood, m), style = jua(19.sp, C.SkyDeep), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(12.dp))
            // 하루 되돌아보기 (메타인지)
            Panel(Modifier.fillMaxWidth(), color = Color(0xFFEFF6FF)) {
                Text("오늘 가장 재미있었던 놀이는?", style = jua(21.sp))
                PickRow(day.results.map { it.first }.distinct(), funPick) { funPick = it; play(Sfx.TAP) }
                Spacer(Modifier.height(8.dp))
                Text("가장 어려웠던 놀이는?", style = jua(21.sp))
                PickRow(day.results.map { it.first }.distinct(), hardPick) { hardPick = it; play(Sfx.TAP) }
                if (hardPick != null) Text("어려운 걸 아는 것도 실력이에요! 다음엔 그 놀이를 천천히 해 봐요.", style = jua(17.sp, C.SkyDeep), modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(16.dp))
            ChunkyButton("가게로 돌아가기", C.Red, Modifier.fillMaxWidth(), height = 68.dp, fontSize = 26.sp) {
                store.reflect(funPick, hardPick); onDone()
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PickRow(skills: List<Skill>, picked: Skill?, onPick: (Skill) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        skills.forEach { s ->
            val on = s == picked
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) C.of(s.argb).copy(alpha = 0.22f) else Color.White)
                    .border(if (on) 3.dp else 2.dp, if (on) C.of(s.argb) else C.Line, RoundedCornerShape(18.dp)).clickable { onPick(s) }.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SkillIcon(s, Modifier.size(40.dp))
                Text(s.title, style = jua(13.sp), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

/** '참 잘했어요' 도장 */
@Composable
fun StampArt(modifier: Modifier) {
    val tm = rememberTextMeasurer()
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2); val r = size.minDimension / 2 * 0.94f
        val red = Color(0xFFE23A3A)
        drawCircle(red.copy(alpha = 0.1f), r, c)
        drawCircle(red, r, c, style = Stroke(r * 0.08f))
        drawCircle(red, r * 0.84f, c, style = Stroke(r * 0.03f))
        drawFish(Offset(c.x - r * 0.42f, c.y - r * 0.62f), r * 0.84f, 1f)
        val m = tm.measure("참 잘했어요", TextStyle(fontFamily = Jua, fontSize = (r * 0.3f / density).sp, color = red))
        drawText(m, topLeft = Offset(c.x - m.size.width / 2f, c.y + r * 0.08f))
    }
}

// ═══ 쉬는 시간 ═════════════════════════════════════════════
@Composable
fun BreakOverlay(onBreathe: () -> Unit = {}, onDone: () -> Unit) {
    val talk = say()
    var left by remember { mutableIntStateOf(10) }
    LaunchedEffect(Unit) {
        talk("잠깐 쉬어 가요! 먼 곳을 바라보고, 어깨를 쭉 펴고, 숨을 크게 쉬어요.")
        if (Motion.still) return@LaunchedEffect
        while (left > 0) { kotlinx.coroutines.delay(1000); left-- }
    }
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth()) {
            Mascot(Modifier.size(112.dp, 124.dp).align(Alignment.CenterHorizontally), Face.SLEEPY)
            Text("잠깐 쉬어 가요!", style = jua(32.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            listOf("먼 곳을 바라봐요", "어깨를 쭉 펴요", "숨을 크게 쉬어요").forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(C.Sky), contentAlignment = Alignment.Center) { Text("${i + 1}", style = jua(18.sp, Color.White)) }
                    Spacer(Modifier.width(10.dp)); Text(s, style = jua(23.sp))
                }
            }
            Spacer(Modifier.height(14.dp))
            ChunkyButton(if (left > 0) "${left}초만 쉬어요" else "다 쉬었어요!", C.Mint, Modifier.fillMaxWidth(), enabled = left == 0, onClick = onDone)
            Spacer(Modifier.height(6.dp))
            ChunkyButton("숨 고르기 할래요", C.Sky, Modifier.fillMaxWidth(), fontSize = 20.sp, onClick = onBreathe)
        }
    }
}

/** 단계가 올랐을 때: 빙글 도는 빛살 + 별 배지 */
@Composable
private fun LevelUpBadge(level: Int, color: Color) {
    val pop = remember { Animatable(if (Motion.still) 1f else 0f) }
    val spin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (Motion.still) return@LaunchedEffect
        kotlinx.coroutines.delay(1300)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
        spin.animateTo(360f, tween(9000, easing = LinearEasing))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(150.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2, size.height / 2)
                rotate(spin.value, c) {
                    for (k in 0 until 12) {
                        val a = k * 30f * kotlin.math.PI.toFloat() / 180f
                        val p = Path().apply {
                            moveTo(c.x, c.y)
                            lineTo(c.x + kotlin.math.cos(a - 0.12f) * size.width * 0.5f, c.y + kotlin.math.sin(a - 0.12f) * size.width * 0.5f)
                            lineTo(c.x + kotlin.math.cos(a + 0.12f) * size.width * 0.5f, c.y + kotlin.math.sin(a + 0.12f) * size.width * 0.5f)
                            close()
                        }
                        drawPath(p, Color(0x44FFD34D))
                    }
                }
                drawPath(starPath(c, size.width * 0.36f), Brush.radialGradient(listOf(Color(0xFFFFF3A8), Color(0xFFF5B92E)), c - Offset(10f, 10f), size.width * 0.4f))
                drawPath(starPath(c, size.width * 0.36f), Color(0xFFD08626), style = Stroke(3.dp.toPx()))
            }
            Text("$level", style = jua(40.sp, Color(0xFF8A4B10)))
        }
        Text("단계 업! ${level}단계가 됐어요", style = jua(24.sp, C.run { color.darker(0.8f) }))
    }
}
