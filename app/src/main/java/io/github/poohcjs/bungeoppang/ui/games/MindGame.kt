package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Channel
import io.github.poohcjs.bungeoppang.game.Feeling
import io.github.poohcjs.bungeoppang.game.Mind
import io.github.poohcjs.bungeoppang.game.MindScene
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Prop
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.RoundButton
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.drawAnimal
import io.github.poohcjs.bungeoppang.ui.art.drawCustomerProps
import io.github.poohcjs.bungeoppang.ui.art.drawFeelingFace
import io.github.poohcjs.bungeoppang.ui.art.heart
import io.github.poohcjs.bungeoppang.ui.art.propAnchor
import io.github.poohcjs.bungeoppang.ui.iconSpeaker
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class MStep { FEEL, CLUE, SAY, DONE }

/** 얼굴에 보이는 마음 → 손님 표정 */
fun moodOf(f: Feeling?): Mood = when (f) {
    null -> Mood.NORMAL
    Feeling.HAPPY -> Mood.HAPPY; Feeling.SAD -> Mood.SAD; Feeling.ANGRY -> Mood.ANGRY
    Feeling.WORRIED -> Mood.WORRIED; Feeling.HURRY -> Mood.HURRY; Feeling.SICK -> Mood.SICK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val keeperAnimal = LocalStore.current?.keeper?.animal
    val tasks = remember { Mind.make(level, Random(System.nanoTime()), keeperAnimal) }
    var round by remember { mutableIntStateOf(0) }
    var step by remember { mutableStateOf(MStep.FEEL) }
    var message by remember { mutableStateOf<String?>(null) }
    var hint by remember { mutableStateOf(emptySet<Channel>()) }
    val wrong = remember { mutableStateListOf<Int>() }
    var errors by remember { mutableIntStateOf(0) }
    var roundErrors by remember { mutableIntStateOf(0) }
    var perfect by remember { mutableIntStateOf(0) }
    var firstTries by remember { mutableIntStateOf(0) }
    var questions by remember { mutableIntStateOf(1) }
    var toast by remember { mutableStateOf<String?>(null) }
    val slide = remember { Animatable(1f) }
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val talk = say()
    val color = C.of(Skill.MIND.argb)
    val task = tasks[round]
    val s = task.scene

    LaunchedEffect(round) {
        slide.snapTo(1f)
        play(Sfx.BELL)
        slide.animateTo(0f, tween(450))
        val lines = listOfNotNull(s.says?.let { "손님이 말해요. $it" }, s.call?.let { "손님이 통화해요. $it" })
        talk(if (lines.isEmpty()) "손님 표정을 잘 봐요. 손님 마음이 어떨까요?" else lines.joinToString(" ") + " 손님 마음이 어떨까요?")
    }
    LaunchedEffect(toast) { if (toast != null) { delay(1100); toast = null } }

    fun next(to: MStep) { step = to; wrong.clear(); hint = emptySet(); message = null; if (to != MStep.DONE) questions++ }
    fun miss(i: Int, text: String, show: Set<Channel>) {
        play(Sfx.OOPS); wrong += i; errors++; roundErrors++; message = text; hint = show
    }
    fun hit() { if (wrong.isEmpty()) firstTries++ }

    GameFrame("손님 마음", level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(Mind.ROUNDS) { i ->
                        Box(Modifier.padding(horizontal = 5.dp).size(if (i == round) 18.dp else 13.dp).clip(CircleShape)
                            .background(if (i < round) color else if (i == round) color.copy(alpha = 0.6f) else Color(0x22000000)))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Stage(s, task.animal, done = step == MStep.DONE, hint = hint, slide = slide.value, onSpeak = talk)
                Spacer(Modifier.height(10.dp))
                val question = when (step) {
                    MStep.FEEL -> "손님 마음이 어떨까요?"
                    MStep.CLUE -> "맞아요, 손님은 ${s.feeling.label}. 무엇을 보고 알았어요?"
                    MStep.SAY -> "손님에게 뭐라고 말하면 좋을까요?"
                    MStep.DONE -> "잘했어요! ${s.why}"
                }
                MascotSays(
                    message ?: question,
                    face = if (message != null) Face.THINK else if (step == MStep.DONE) Face.CHEER else Face.HAPPY,
                    speak = message != null || step != MStep.FEEL, fontSize = 19.sp,
                )
                Spacer(Modifier.height(10.dp))
                when (step) {
                    MStep.FEEL -> FlowRow(
                        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3,
                    ) {
                        task.feelOptions.forEachIndexed { i, f ->
                            val off = i in wrong
                            val tag = when (f) { s.feeling -> "mindf:ok"; in s.alsoOk -> "mindf:also"; else -> "mindf:no$i" }
                            Column(
                                Modifier.weight(1f).testTag(tag).graphicsLayer { alpha = if (off) 0.35f else 1f }
                                    .clip(RoundedCornerShape(22.dp)).background(Color.White).border(3.dp, if (off) C.Line else color.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                                    .clickable(enabled = !off) {
                                        when (f) {
                                            s.feeling -> { play(Sfx.CORRECT); hit(); next(if (task.clueOptions != null) MStep.CLUE else MStep.SAY) }
                                            in s.alsoOk -> {
                                                play(Sfx.CORRECT); hit(); next(if (task.clueOptions != null) MStep.CLUE else MStep.SAY)
                                                message = "그럴 수도 있어요! 더 꼭 맞는 마음은 '${s.feeling.label}'예요. " + if (task.clueOptions != null) "무엇을 보고 알았어요?" else "뭐라고 말하면 좋을까요?"
                                            }
                                            else -> miss(i, "'${f.label}'는 아닌 것 같아요. ${Mind.feelHint(s)}", s.keys)
                                        }
                                    }.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Canvas(Modifier.size(58.dp)) { drawFeelingFace(f) }
                                Text(f.label, style = jua(20.sp))
                            }
                        }
                    }
                    MStep.CLUE -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val opts = task.clueOptions!!
                        val firstKey = opts.first { it in s.keys }
                        opts.forEachIndexed { i, ch ->
                            val off = i in wrong
                            val tag = if (ch == firstKey) "mindc:ok" else if (ch in s.keys) "mindc:ok$i" else "mindc:no$i"
                            Column(
                                Modifier.weight(1f).testTag(tag).graphicsLayer { alpha = if (off) 0.35f else 1f }
                                    .clip(RoundedCornerShape(22.dp)).background(Color.White).border(3.dp, if (off) C.Line else color.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                                    .clickable(enabled = !off) {
                                        if (ch in s.keys) { play(Sfx.CORRECT); hit(); next(MStep.SAY) }
                                        else miss(i, Mind.clueHint(s, ch), s.keys)
                                    }.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Canvas(Modifier.size(44.dp)) { drawChannel(ch) }
                                Spacer(Modifier.height(4.dp))
                                Text(ch.label, style = jua(18.sp), textAlign = TextAlign.Center)
                            }
                        }
                    }
                    MStep.SAY -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        task.sayOptions.forEachIndexed { i, o ->
                            val off = i in wrong
                            Row(
                                Modifier.fillMaxWidth().testTag(if (o.ok) "minds:ok" else "minds:no$i").graphicsLayer { alpha = if (off) 0.4f else 1f }
                                    .clip(RoundedCornerShape(20.dp)).background(if (off) Color(0xFFF3EEE6) else Color.White)
                                    .border(3.dp, if (off) C.Line else color.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                    .clickable(enabled = !off) {
                                        if (o.ok) { play(Sfx.COIN); hit(); toast = "알맞은 말!"; if (roundErrors == 0) perfect++; next(MStep.DONE) }
                                        else miss(i, o.why, emptySet())
                                    }.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("“${o.text}”", style = jua(19.sp, if (off) C.InkSoft else C.Ink), modifier = Modifier.weight(1f))
                                RoundButton(size = 40.dp, onClick = { talk(o.text) }) { iconSpeaker() }
                            }
                        }
                    }
                    MStep.DONE -> {
                        Panel(Modifier.fillMaxWidth(), color = Color(0xFFEFF1FF), padding = 14.dp) {
                            Text("손님 마음", style = jua(18.sp, C.of(Skill.MIND.argb)))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Canvas(Modifier.size(40.dp)) { drawFeelingFace(s.feeling) }
                                Spacer(Modifier.width(8.dp))
                                Text(s.feeling.label, style = jua(24.sp))
                                Spacer(Modifier.width(12.dp))
                                Text("단서: " + s.keys.joinToString(", ") { it.label }, style = jua(17.sp, C.InkSoft))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("내가 한 말: “${s.good}”", style = jua(18.sp, C.Ink))
                        }
                        Spacer(Modifier.height(12.dp))
                        val last = round == tasks.lastIndex
                        ChunkyButton(if (last) "결과 보기" else "다음 손님 맞이하기", color, Modifier.fillMaxWidth().testTag("mind:next")) {
                            if (last) {
                                onDone(Outcome(
                                    Mind.stars(errors), firstTries.toFloat() / questions.coerceAtLeast(1),
                                    "손님 ${tasks.size}명 중 ${perfect}명의 마음을 바로 알아챘어요." + if (errors > 0) " 단서를 하나씩 살펴보면 더 잘 알 수 있어요." else "",
                                    hints = errors, seconds = ((System.currentTimeMillis() - start) / 1000).toInt(),
                                    met = tasks.map { it.animal }, bonusCoins = perfect * 30,
                                ))
                            } else {
                                round++; roundErrors = 0; next(MStep.FEEL)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Toast(toast, C.Mint)
        }
    }
}

/** 가게 안: 손님 + 손님이 하는 말·통화 풍선 + 계산대 */
@Composable
private fun Stage(s: MindScene, animal: io.github.poohcjs.bungeoppang.game.Animal, done: Boolean, hint: Set<Channel>, slide: Float, onSpeak: (String) -> Unit) {
    val pulse = if (Motion.still || hint.isEmpty()) 1f else {
        val inf = rememberInfiniteTransition(label = "hint")
        inf.animateFloat(0.4f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p").value
    }
    val tm = rememberTextMeasurer()
    val glow = Color(0xFFFFC23D)
    Box(
        Modifier.fillMaxWidth().height(290.dp).clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF3DD), Color(0xFFFFE1BC)))),
    ) {
        // 벽 장식: 창문과 따뜻한 빛
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFFCFE8FF), Offset(w * 0.06f, h * 0.06f), Size(w * 0.26f, h * 0.26f), androidx.compose.ui.geometry.CornerRadius(14f))
            drawRoundRect(Color(0xFFB98A5A), Offset(w * 0.06f, h * 0.06f), Size(w * 0.26f, h * 0.26f), androidx.compose.ui.geometry.CornerRadius(14f), style = Stroke(6f))
            drawLine(Color(0xFFB98A5A), Offset(w * 0.19f, h * 0.06f), Offset(w * 0.19f, h * 0.32f), 5f)
            drawLine(Color(0xFFB98A5A), Offset(w * 0.06f, h * 0.19f), Offset(w * 0.32f, h * 0.19f), 5f)
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFF6D0), Color.Transparent), Offset(w * 0.3f, 0f), w * 0.6f), w * 0.6f, Offset(w * 0.3f, 0f))
        }
        Row(Modifier.fillMaxSize()) {
            // 손님
            Canvas(Modifier.weight(0.5f).fillMaxHeight().graphicsLayer { translationX = -slide * size.width * 1.2f }) {
                val h = minOf(size.height * 0.66f, size.width * 0.8f)
                val bc = Offset(size.width * 0.5f, size.height * 0.92f)
                val mood = if (done) Mood.LOVE else moodOf(s.face)
                val phone = s.call != null && !done
                drawAnimal(animal, bc, h, mood, io.github.poohcjs.bungeoppang.ui.art.propHands(s.prop, phone))
                drawCustomerProps(s.prop, phone, bc, h, tm, io.github.poohcjs.bungeoppang.ui.art.pawColor(animal))
                val k = h / 100f
                fun at(p: Offset) = Offset(bc.x - 50f * k + p.x * k, bc.y - 100f * k + p.y * k)
                if (Channel.FACE in hint) drawCircle(glow.copy(alpha = pulse), 36f * k, at(Offset(50f, 42f)), style = Stroke(5.dp.toPx()))
                if (Channel.PROP in hint && s.prop != Prop.NONE) drawCircle(glow.copy(alpha = pulse), 20f * k, at(propAnchor(s.prop)), style = Stroke(5.dp.toPx()))
                if (done) { heart(at(Offset(18f, 14f)), 7f * k); heart(at(Offset(86f, 22f)), 5f * k, Color(0xFFFF8FB0)) }
            }
            // 말풍선
            Column(Modifier.weight(0.5f).fillMaxHeight().padding(top = 14.dp, end = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (done) {
                    Bubble(s.feeling.thanks, "손님", Color(0xFFFFEEF4), Color(0xFFFF8FB0), false, null, onSpeak)
                } else {
                    s.says?.let { Bubble(it, "손님이 하는 말", Color.White, if (Channel.SAYS in hint) glow.copy(alpha = pulse) else C.Line, Channel.SAYS in hint, null, onSpeak) }
                    s.call?.let { Bubble(it, "통화 중", Color(0xFFE9F3FF), if (Channel.CALL in hint) glow.copy(alpha = pulse) else Color(0xFFB9D4F2), Channel.CALL in hint, "phone", onSpeak) }
                    if (s.says == null && s.call == null) {
                        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x99FFFFFF)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(if (s.prop == Prop.NONE) "말없이 서 있어요.\n표정을 잘 봐요!" else "말없이 서 있어요.\n모습을 잘 봐요!", style = jua(16.sp, C.InkSoft))
                        }
                    }
                }
            }
        }
        // 계산대 (손님 앞)
        Canvas(Modifier.fillMaxWidth().height(34.dp).align(Alignment.BottomCenter)) {
            val w = size.width; val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFFDDA56B), Color(0xFFB97B45))), Offset.Zero, size)
            drawRect(Color(0x55FFFFFF), Offset.Zero, Size(w, 3.dp.toPx()))
            for (k in 1..3) drawLine(Color(0x22000000), Offset(0f, h * k / 4f), Offset(w, h * k / 4f + 2f), 1.5f)
        }
    }
}

/** 말풍선: 위에 작은 이름표(손님이 하는 말 / 통화 중), 듣기 단추 */
@Composable
private fun Bubble(text: String, label: String, bg: Color, border: Color, strong: Boolean, icon: String?, onSpeak: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg)
            .border(if (strong) 4.dp else 2.dp, border, RoundedCornerShape(18.dp)).padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon == "phone") { Canvas(Modifier.size(18.dp)) { drawChannel(Channel.CALL) }; Spacer(Modifier.width(4.dp)) }
            Text(label, style = jua(13.sp, C.InkSoft), modifier = Modifier.weight(1f))
            RoundButton(size = 30.dp, onClick = { onSpeak(text) }) { iconSpeaker() }
        }
        Text(text, style = jua(17.sp, C.Ink))
    }
}

/** 단서 그림: 표정(얼굴) · 하는 말(말풍선) · 통화(휴대폰) · 물건(가방) */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChannel(ch: Channel) {
    val w = size.minDimension
    val o = Offset((size.width - w) / 2, (size.height - w) / 2)
    fun p(x: Float, y: Float) = o + Offset(x * w, y * w)
    val ink = Color(0xFF3A2418)
    when (ch) {
        Channel.FACE -> {
            drawCircle(Color(0xFFFFD34D), w * 0.42f, p(0.5f, 0.5f))
            drawCircle(ink, w * 0.05f, p(0.36f, 0.42f)); drawCircle(ink, w * 0.05f, p(0.64f, 0.42f))
            drawArc(ink, 20f, 140f, false, p(0.32f, 0.46f), Size(w * 0.36f, w * 0.24f), style = Stroke(w * 0.06f))
        }
        Channel.SAYS -> {
            drawRoundRect(Color(0xFF6A72E8), p(0.08f, 0.14f), Size(w * 0.84f, w * 0.56f), androidx.compose.ui.geometry.CornerRadius(w * 0.2f))
            drawPath(Path().apply { moveTo(p(0.28f, 0.66f).x, p(0.28f, 0.66f).y); lineTo(p(0.22f, 0.9f).x, p(0.22f, 0.9f).y); lineTo(p(0.46f, 0.68f).x, p(0.46f, 0.68f).y); close() }, Color(0xFF6A72E8))
            for (k in 0 until 3) drawCircle(Color.White, w * 0.06f, p(0.3f + k * 0.2f, 0.42f))
        }
        Channel.CALL -> {
            drawRoundRect(Color(0xFF2E3550), p(0.3f, 0.06f), Size(w * 0.4f, w * 0.88f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
            drawRoundRect(Color(0xFF7FB6F2), p(0.35f, 0.14f), Size(w * 0.3f, w * 0.62f), androidx.compose.ui.geometry.CornerRadius(w * 0.04f))
            drawCircle(Color(0xFF9AA4C0), w * 0.04f, p(0.5f, 0.85f))
        }
        Channel.PROP -> {
            drawRoundRect(Color(0xFFFF6B8B), p(0.16f, 0.36f), Size(w * 0.68f, w * 0.54f), androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
            drawRect(Color(0xFFFFD34D), p(0.45f, 0.36f), Size(w * 0.1f, w * 0.54f))
            drawRoundRect(Color(0xFFFF8FA8), p(0.12f, 0.28f), Size(w * 0.76f, w * 0.14f), androidx.compose.ui.geometry.CornerRadius(w * 0.04f))
            drawOval(Color(0xFFFFD34D), p(0.28f, 0.12f), Size(w * 0.22f, w * 0.18f), style = Stroke(w * 0.06f))
            drawOval(Color(0xFFFFD34D), p(0.5f, 0.12f), Size(w * 0.22f, w * 0.18f), style = Stroke(w * 0.06f))
        }
    }
}
