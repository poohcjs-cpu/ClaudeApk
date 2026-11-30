package io.github.poohcjs.bungeoppang.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import io.github.poohcjs.bungeoppang.ui.art.drawFish
import io.github.poohcjs.bungeoppang.ui.art.drawIngredient
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Audio
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.data.GameStore
import io.github.poohcjs.bungeoppang.ui.C.darker
import io.github.poohcjs.bungeoppang.ui.C.lighter
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 화면 그림 시험에서는 끝없는 움직임(눈·김·통통 튀기)을 멈춘다 */
object Motion { @JvmStatic var still = false }

/** 저절로 뜨는 창 (시험에서는 끌 수 있게): 놀이 방법 카드, 칭찬 스티커 */
object Auto {
    @JvmStatic var howTo = true
    @JvmStatic var stickers = true
    /** 시험용: 정하면 새 놀이(가게 살피기·진열하기·단골손님·차림표·배달)가 늘 같은 문제를 낸다 */
    @JvmStatic var seed: Long? = null
    fun random() = kotlin.random.Random(seed ?: System.nanoTime())
}

val LocalAudio = staticCompositionLocalOf<Audio?> { null }
val LocalStore = staticCompositionLocalOf<GameStore?> { null }

@Composable
fun sfx(): (Sfx) -> Unit {
    val a = LocalAudio.current
    return { s -> a?.play(s) }
}

@Composable
fun say(): (String) -> Unit {
    val a = LocalAudio.current
    return { t -> a?.speak(t) }
}

/** 두툼한 입체 단추: 누르면 쏙 들어간다 */
@Composable
fun ChunkyButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    enabled: Boolean = true,
    height: Dp = 64.dp,
    fontSize: TextUnit = 24.sp,
    sound: Sfx? = Sfx.TAP,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val play = sfx()
    val depth = 6.dp
    val down by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(70), label = "press")
    val face = if (enabled) color else Color(0xFFD9CFC2)
    Box(
        modifier
            .height(height + depth)
            .clickable(src, indication = null, enabled = enabled) { sound?.let(play); onClick() },
    ) {
        Box(Modifier.fillMaxWidth().height(height).offset(y = depth).clip(RoundedCornerShape(height / 2.6f)).background(face.darker(0.72f)))
        Box(
            Modifier.fillMaxWidth().height(height).offset(y = depth * down)
                .clip(RoundedCornerShape(height / 2.6f))
                .background(Brush.verticalGradient(listOf(face.lighter(0.18f), face)))
                .drawBehind {
                    drawRoundRect(Color(0x40FFFFFF), Offset(size.width * 0.06f, size.height * 0.1f), Size(size.width * 0.88f, size.height * 0.22f), CornerRadius(size.height * 0.12f))
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                leading?.let { it(); Spacer(Modifier.width(8.dp)) }
                Text(text, style = jua(fontSize, if (enabled) textColor else Color(0xFF9C8E7E)), textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

/** 둥근 그림 단추 (뒤로, 다시 듣기 등) */
@Composable
fun RoundButton(modifier: Modifier = Modifier, color: Color = C.Paper, size: Dp = 52.dp, onClick: () -> Unit, icon: DrawScope.() -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val play = sfx()
    Box(
        modifier.size(size).scale(if (pressed) 0.92f else 1f).shadow(4.dp, CircleShape).clip(CircleShape).background(color)
            .border(2.dp, C.Line, CircleShape).clickable(src, indication = null) { play(Sfx.TAP); onClick() },
        contentAlignment = Alignment.Center,
    ) { Canvas(Modifier.size(size * 0.5f)) { icon() } }
}

fun DrawScope.iconBack(color: Color = C.Ink) {
    val w = size.width
    drawPath(Path().apply { moveTo(w * 0.62f, w * 0.14f); lineTo(w * 0.26f, w * 0.5f); lineTo(w * 0.62f, w * 0.86f) }, color, style = Stroke(w * 0.15f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

fun DrawScope.iconClose(color: Color = C.Ink) {
    val w = size.width
    drawLine(color, Offset(w * 0.2f, w * 0.2f), Offset(w * 0.8f, w * 0.8f), w * 0.15f, StrokeCap.Round)
    drawLine(color, Offset(w * 0.8f, w * 0.2f), Offset(w * 0.2f, w * 0.8f), w * 0.15f, StrokeCap.Round)
}

fun DrawScope.iconSpeaker(color: Color = C.SkyDeep) {
    val w = size.width
    drawPath(Path().apply { moveTo(w * 0.08f, w * 0.36f); lineTo(w * 0.3f, w * 0.36f); lineTo(w * 0.56f, w * 0.12f); lineTo(w * 0.56f, w * 0.88f); lineTo(w * 0.3f, w * 0.64f); lineTo(w * 0.08f, w * 0.64f); close() }, color)
    drawArc(color, -45f, 90f, false, Offset(w * 0.5f, w * 0.3f), Size(w * 0.34f, w * 0.4f), style = Stroke(w * 0.09f, cap = StrokeCap.Round))
    drawArc(color, -50f, 100f, false, Offset(w * 0.46f, w * 0.12f), Size(w * 0.54f, w * 0.76f), style = Stroke(w * 0.09f, cap = StrokeCap.Round))
}

/** 음표 (배경 음악 켜고 끄기). 꺼지면 빗금 */
fun DrawScope.iconMusic(on: Boolean) {
    val w = size.width
    val c = if (on) C.PurpleDeep else Color(0xFF9C8E7E)
    drawLine(c, Offset(w * 0.36f, w * 0.72f), Offset(w * 0.36f, w * 0.16f), w * 0.09f, StrokeCap.Round)
    drawLine(c, Offset(w * 0.8f, w * 0.62f), Offset(w * 0.8f, w * 0.06f), w * 0.09f, StrokeCap.Round)
    drawLine(c, Offset(w * 0.36f, w * 0.16f), Offset(w * 0.8f, w * 0.06f), w * 0.14f, StrokeCap.Round)
    drawOval(c, Offset(w * 0.08f, w * 0.62f), Size(w * 0.32f, w * 0.24f))
    drawOval(c, Offset(w * 0.52f, w * 0.52f), Size(w * 0.32f, w * 0.24f))
    if (!on) drawLine(C.Red, Offset(w * 0.05f, w * 0.05f), Offset(w * 0.95f, w * 0.95f), w * 0.11f, StrokeCap.Round)
}

/** 배경 음악 켜고 끄기 단추 (어디서나 바로) */
@Composable
fun MusicToggle(size: Dp = 46.dp) {
    val store = LocalStore.current
    val audio = LocalAudio.current
    var on by remember { mutableStateOf(store?.settings?.music ?: true) }
    RoundButton(size = size, color = if (on) C.Paper else Color(0xFFE9E1D6), onClick = {
        on = !on
        store?.let { it.settings = it.settings.copy(music = on) }
        audio?.musicOn = on
    }) { iconMusic(on) }
}

/** 물음표 (놀이 방법) */
fun DrawScope.iconHelp(color: Color = C.SkyDeep) {
    val w = size.width; val h = size.height
    drawCircle(color, w * 0.36f, Offset(w / 2, h / 2), style = Stroke(w * 0.06f))
    drawPath(Path().apply {
        moveTo(w * 0.38f, h * 0.4f); cubicTo(w * 0.38f, h * 0.26f, w * 0.62f, h * 0.26f, w * 0.62f, h * 0.4f)
        cubicTo(w * 0.62f, h * 0.5f, w * 0.5f, h * 0.5f, w * 0.5f, h * 0.6f)
    }, color, style = Stroke(w * 0.07f, cap = StrokeCap.Round))
    drawCircle(color, w * 0.045f, Offset(w * 0.5f, h * 0.72f))
}

fun DrawScope.iconGear(color: Color = C.Ink) {
    val c = Offset(size.width / 2, size.height / 2); val r = size.width * 0.32f
    for (k in 0 until 8) {
        val a = k * PI.toFloat() / 4
        drawLine(color, c + Offset(cos(a), sin(a)) * r * 0.8f, c + Offset(cos(a), sin(a)) * r * 1.45f, size.width * 0.16f, StrokeCap.Round)
    }
    drawCircle(color, r, c)
    drawCircle(Color.White, r * 0.42f, c)
}

/** 별 모양 */
fun starPath(c: Offset, r: Float): Path = Path().apply {
    for (k in 0 until 10) {
        val a = -PI.toFloat() / 2 + k * PI.toFloat() / 5
        val rr = if (k % 2 == 0) r else r * 0.48f
        val p = c + Offset(cos(a), sin(a)) * rr
        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

fun DrawScope.drawStar(c: Offset, r: Float, on: Boolean) {
    drawPath(starPath(c + Offset(0f, r * 0.08f), r), Color(0x33000000))
    drawPath(starPath(c, r), if (on) Brush.verticalGradient(listOf(Color(0xFFFFE680), Color(0xFFF5A623)), c.y - r, c.y + r) else Brush.verticalGradient(listOf(Color(0xFFE9E1D6), Color(0xFFD3C7B6))))
    if (on) drawPath(starPath(c - Offset(r * 0.12f, r * 0.14f), r * 0.35f), Color(0x88FFFFFF))
}

/** 별 줄: 하나씩 퐁퐁 나타난다 */
@Composable
fun StarRow(stars: Int, modifier: Modifier = Modifier, size: Dp = 64.dp, animate: Boolean = true) {
    val play = sfx()
    val anims = remember { List(3) { Animatable(if (animate) 0f else 1f) } }
    LaunchedEffect(stars) {
        if (!animate) return@LaunchedEffect
        anims.forEachIndexed { i, a ->
            kotlinx.coroutines.delay(260)
            if (i < stars) play(Sfx.STAR)
            a.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 0 until 3) {
            val big = if (i == 1) 1.2f else 1f
            Canvas(Modifier.size(size * big).graphicsLayer { scaleX = anims[i].value; scaleY = anims[i].value; rotationZ = (1 - anims[i].value) * -40f }) {
                drawStar(Offset(this.size.width / 2, this.size.height / 2), this.size.width * 0.48f, i < stars)
            }
        }
    }
}

/** 하얀 종이 판 */
@Composable
fun Panel(modifier: Modifier = Modifier, color: Color = C.Paper, padding: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x40A0601E), spotColor = Color(0x40A0601E))
            .clip(RoundedCornerShape(28.dp)).background(color).border(2.dp, C.Line, RoundedCornerShape(28.dp)).padding(padding),
        content = content,
    )
}

/** 말풍선 (꼬리는 왼쪽) */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, fontSize: TextUnit = 21.sp, tailLeft: Boolean = true, color: Color = Color.White, tailDown: Boolean = false) {
    Box(
        modifier
            .drawBehind {
                val r = 22.dp.toPx()
                val tail = 14.dp.toPx()
                if (tailDown) {
                    val h = size.height - tail
                    drawRoundRect(Color(0x22000000), Offset(0f, 4f), Size(size.width, h), CornerRadius(r))
                    drawRoundRect(color, Offset.Zero, Size(size.width, h), CornerRadius(r))
                    val cx = size.width * 0.5f
                    drawPath(Path().apply { moveTo(cx - tail * 0.8f, h - 2f); lineTo(cx, size.height); lineTo(cx + tail * 0.8f, h - 2f); close() }, color)
                    return@drawBehind
                }
                val left = if (tailLeft) tail else 0f
                drawRoundRect(Color(0x22000000), Offset(left, 4f), Size(size.width - tail, size.height), CornerRadius(r))
                drawRoundRect(color, Offset(left, 0f), Size(size.width - tail, size.height), CornerRadius(r))
                val ty = size.height * 0.5f
                val p = if (tailLeft) Path().apply { moveTo(left + 2f, ty - tail * 0.7f); lineTo(0f, ty + tail * 0.2f); lineTo(left + 2f, ty + tail * 0.5f); close() }
                else Path().apply { moveTo(size.width - tail - 2f, ty - tail * 0.7f); lineTo(size.width, ty + tail * 0.2f); lineTo(size.width - tail - 2f, ty + tail * 0.5f); close() }
                drawPath(p, color)
            }
            .padding(
                start = if (tailDown) 18.dp else if (tailLeft) 30.dp else 16.dp, end = if (tailDown) 18.dp else if (tailLeft) 16.dp else 30.dp,
                top = 12.dp, bottom = if (tailDown) 26.dp else 14.dp,
            ),
    ) { Text(text, style = jua(fontSize), textAlign = if (tailDown) TextAlign.Center else TextAlign.Start, modifier = if (tailDown) Modifier.fillMaxWidth() else Modifier) }
}

/** 가게 주인 캐릭터 (학생이 고른 친구): 살랑살랑 움직인다 */
@Composable
fun Mascot(modifier: Modifier, face: Face = Face.HAPPY, hat: String = "", bounce: Boolean = true, keeper: io.github.poohcjs.bungeoppang.game.Keeper? = null) {
    val k = if (bounce && !Motion.still) {
        val inf = rememberInfiniteTransition(label = "mascot")
        val b by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "b")
        sin(b * 2 * PI.toFloat())
    } else 0f
    val who = keeper ?: LocalStore.current?.keeper ?: io.github.poohcjs.bungeoppang.game.Keeper.GIRL
    io.github.poohcjs.bungeoppang.ui.art.KeeperArt(
        who, modifier.graphicsLayer { translationY = -k * 3.dp.toPx(); rotationZ = k * 2f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) },
        face, hat,
    )
}

/** 고른 캐릭터 이름 (예: 하나) */
@Composable
fun keeperName(): String = (LocalStore.current?.keeper ?: io.github.poohcjs.bungeoppang.game.Keeper.GIRL).nick

/** 가게 주인이 말해요 (목소리로도 읽는다) */
@Composable
fun MascotSays(text: String, modifier: Modifier = Modifier, face: Face = Face.HAPPY, mascotSize: Dp = 92.dp, speak: Boolean = true, fontSize: TextUnit = 21.sp) {
    val talk = say()
    val store = LocalStore.current
    LaunchedEffect(text) { if (speak) talk(text) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Mascot(Modifier.size(mascotSize * 0.85f, mascotSize), face, store?.equipped(io.github.poohcjs.bungeoppang.game.Slot.HAT) ?: "")
        SpeechBubble(text, Modifier.weight(1f), fontSize)
        Spacer(Modifier.width(6.dp))
        RoundButton(size = 46.dp, onClick = { talk(text) }) { iconSpeaker() }
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, textColor: Color = Color.White, fontSize: TextUnit = 17.sp) {
    Box(modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(text, style = jua(fontSize, textColor))
    }
}

/** 동전 그림 + 금액 */
@Composable
fun CoinPill(coins: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0xCC2B1A10)).padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(26.dp)) { drawCoinIcon() }
        Spacer(Modifier.width(6.dp))
        Text("%,d".format(coins), style = jua(19.sp, Color(0xFFFFE08A)))
    }
}

fun DrawScope.drawCoinIcon() {
    val c = Offset(size.width / 2, size.height / 2); val r = size.width / 2
    drawCircle(Color(0xFFC98A1E), r, c)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0A8), Color(0xFFF5B82E)), c - Offset(r * 0.3f, r * 0.3f), r * 1.3f), r * 0.82f, c)
    drawRoundRect(Color(0xFFC98A1E), Offset(c.x - r * 0.12f, c.y - r * 0.42f), Size(r * 0.24f, r * 0.84f), CornerRadius(r * 0.1f))
}

/** 놀이 화면 바탕: 꽃무늬 벽지 · 타일 벽 · 나무 조리대와 찬장 · 따뜻한 조명 */
@Composable
fun KitchenBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val u = 1.dp.toPx()
        val top = h * 0.86f
        val tileTop = h * 0.64f
        // 벽지: 따뜻한 크림색 + 작은 꽃무늬 (은은하게)
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF7E8), Color(0xFFFFEBCB)), 0f, tileTop))
        val step = 46f * u
        var row = 0
        var y = step * 0.5f
        while (y < tileTop - 10f * u) {
            var x = if (row % 2 == 0) step * 0.5f else step
            while (x < w) {
                val c = Offset(x, y)
                for (k in 0 until 4) {
                    val a = k * PI.toFloat() / 2 + PI.toFloat() / 4
                    drawCircle(Color(0x14E08A5A), 3.2f * u, c + Offset(cos(a), sin(a)) * 3.6f * u)
                }
                drawCircle(Color(0x1FD99A3E), 2f * u, c)
                x += step
            }
            y += step * 0.75f; row++
        }
        // 위에서 비추는 따뜻한 빛
        drawCircle(Brush.radialGradient(listOf(Color(0x55FFF4D0), Color.Transparent), Offset(w / 2, -h * 0.05f), w * 0.9f), w * 0.9f, Offset(w / 2, -h * 0.05f))
        // 벽지와 타일 사이 몰딩
        drawRect(Brush.verticalGradient(listOf(Color(0xFFE9C79A), Color(0xFFD3A56E)), tileTop - 5f * u, tileTop + 3f * u), Offset(0f, tileTop - 5f * u), Size(w, 8f * u))
        drawRect(Color(0x55FFFFFF), Offset(0f, tileTop - 5f * u), Size(w, 1.5f * u))
        // 조리대 뒤 타일 (엇갈린 벽돌 타일)
        drawRect(Color(0xFFF3E6D3), Offset(0f, tileTop + 3f * u), Size(w, top - tileTop))
        val tw = 34f * u; val th = 17f * u
        var ty = tileTop + 3f * u; var tr = 0
        while (ty < top) {
            var tx = if (tr % 2 == 0) -tw / 2 else 0f
            while (tx < w) {
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFFDF8), Color(0xFFF6ECDD)), ty, ty + th), Offset(tx + 1.5f * u, ty + 1.5f * u), Size(tw - 3f * u, th - 3f * u), CornerRadius(4f * u))
                tx += tw
            }
            ty += th; tr++
        }
        // 조리대 아래 따뜻한 조명
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x33FFC86B)), top - 40f * u, top), Offset(0f, top - 40f * u), Size(w, 40f * u))
        // 조리대 상판 + 앞 테두리
        drawRect(Brush.verticalGradient(listOf(Color(0xFFE6B47C), Color(0xFFC98B4F)), top, top + 14f * u), Offset(0f, top), Size(w, 14f * u))
        drawRect(Color(0x66FFFFFF), Offset(0f, top), Size(w, 2f * u))
        drawRect(Brush.verticalGradient(listOf(Color(0x30000000), Color.Transparent), top - 8f * u, top), Offset(0f, top - 8f * u), Size(w, 8f * u))
        // 찬장 문 (손잡이)
        val cabTop = top + 14f * u
        drawRect(Brush.verticalGradient(listOf(Color(0xFFB97B45), Color(0xFF9E6334)), cabTop, h), Offset(0f, cabTop), Size(w, h - cabTop))
        val doors = 3
        for (k in 0 until doors) {
            val dw = w / doors
            val dl = Offset(k * dw + 8f * u, cabTop + 8f * u)
            val ds = Size(dw - 16f * u, h - cabTop + 20f * u)
            drawRoundRect(Color(0x1FFFFFFF), dl, ds, CornerRadius(8f * u))
            drawRoundRect(Color(0x26000000), dl, ds, CornerRadius(8f * u), style = Stroke(1.5f * u))
            drawRoundRect(Color(0xFFE9C79A), Offset(k * dw + dw / 2 - 12f * u, cabTop + 18f * u), Size(24f * u, 5f * u), CornerRadius(2.5f * u))
        }
        // 조리대 위 살림: 왼쪽엔 밀가루 자루·설탕 통, 오른쪽엔 갓 구운 붕어빵 접시
        inset(w * 0.03f, top - 62 * u, w - w * 0.03f - 58 * u, h - top - 4 * u) {
            drawIngredient(io.github.poohcjs.bungeoppang.game.Ingredient.FLOUR)
        }
        inset(w * 0.03f + 46 * u, top - 44 * u, w - w * 0.03f - 88 * u, h - top - 4 * u) {
            drawIngredient(io.github.poohcjs.bungeoppang.game.Ingredient.SUGAR)
        }
        val px = w * 0.97f - 92 * u; val py = top - 6 * u
        drawOval(Color(0x33000000), Offset(px + 2 * u, py + 2 * u), Size(92 * u, 14 * u))
        drawOval(Color(0xFFFFFDF8), Offset(px, py - 2 * u), Size(92 * u, 14 * u))
        drawOval(Color(0xFFE6DCCB), Offset(px + 8 * u, py), Size(76 * u, 9 * u), style = Stroke(1.2f * u))
        for ((dx, dy) in listOf(10f to -12f, 40f to -14f, 25f to -26f)) {
            drawFish(Offset(px + dx * u, py + dy * u), 44 * u, 1.05f)
        }
        // 가장자리를 살짝 어둡게
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color(0x22A0601E)), Offset(w / 2, h * 0.4f), maxOf(w, h) * 0.8f))
    }
}

/** 놀이 화면 틀: 위에 닫기·제목·단계, 아래에 내용 */
@Composable
fun GameFrame(
    title: String,
    level: Int,
    color: Color,
    onQuit: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val store = LocalStore.current
    val skill = remember(title) { io.github.poohcjs.bungeoppang.game.Skill.entries.firstOrNull { it.title == title } }
    // 처음 하는 놀이는 놀이 방법 카드를 먼저 보여 준다
    var help by remember { mutableStateOf(Auto.howTo && skill != null && store != null && !store.seenHowTo(skill)) }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton(onClick = onQuit) { iconClose() }
                Spacer(Modifier.width(10.dp))
                Text(title, style = jua(26.sp), modifier = Modifier.weight(1f), maxLines = 1)
                if (skill != null) {
                    RoundButton(size = 42.dp, onClick = { help = true }) { iconHelp() }
                    Spacer(Modifier.width(6.dp))
                }
                MusicToggle(42.dp)
                Spacer(Modifier.width(6.dp))
                Pill("${level}단계", color)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
        if (help && skill != null) io.github.poohcjs.bungeoppang.ui.screens.HowToOverlay(skill) { help = false; store?.markHowTo(skill) }
    }
}

/** 화면 가운데 큰 알림 (맞아요! 등) */
@Composable
fun BoxScope.Toast(text: String?, color: Color) {
    if (text == null) return
    val a = remember(text) { Animatable(0f) }
    LaunchedEffect(text) { a.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) }
    Box(
        Modifier.align(Alignment.Center).graphicsLayer { scaleX = a.value; scaleY = a.value; alpha = a.value.coerceIn(0f, 1f) }
            .shadow(12.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(color).padding(horizontal = 30.dp, vertical = 18.dp),
    ) { Text(text, style = jua(32.sp, Color.White), textAlign = TextAlign.Center) }
}

/** 숫자 + − 고르기 */
@Composable
fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier, minusEnabled: Boolean = true, plusEnabled: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChunkyButton("−", C.Sky, Modifier.width(72.dp), enabled = minusEnabled, fontSize = 34.sp, onClick = onMinus)
        Box(Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).border(2.dp, C.Line, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
            Text(value, style = jua(30.sp))
        }
        ChunkyButton("+", C.Sky, Modifier.width(72.dp), enabled = plusEnabled, fontSize = 34.sp, onClick = onPlus)
    }
}

/** 자신감 고르기 (메타인지): 캐릭터 얼굴 셋 */
@Composable
fun ConfidencePicker(question: String, onPick: (Int) -> Unit) {
    Panel(Modifier.fillMaxWidth()) {
        Text(question, style = jua(24.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple(2, "자신 있어요", Face.CHEER), Triple(1, "조금 헷갈려요", Face.THINK), Triple(0, "잘 모르겠어요", Face.WOW)).forEach { (v, label, face) ->
                val play = sfx()
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(C.Cream).border(2.dp, C.Line, RoundedCornerShape(22.dp))
                        .clickable { play(Sfx.TAP); onPick(v) }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Mascot(Modifier.size(66.dp, 72.dp), face, bounce = false)
                    Spacer(Modifier.height(4.dp))
                    Text(label, style = jua(16.sp), textAlign = TextAlign.Center)
                }
            }
        }
    }
}
