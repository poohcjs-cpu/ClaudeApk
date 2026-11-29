package io.github.poohcjs.bungeoppang.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Clue
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.Jua
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 가게 그림에서 붕붕이(마스코트)가 설 자리 (전체 크기에 대한 비율) */
object StallLayout {
    const val COUNTER_Y = 0.585f
    const val MASCOT_W = 0.31f
    const val MASCOT_CX = 0.5f
}

fun awningColor(id: String): Color = when (id) {
    "awning:blue" -> Color(0xFF3D8BEA)
    "awning:green" -> Color(0xFF34B27D)
    "awning:pink" -> Color(0xFFFF7FA6)
    "awning:yellow" -> Color(0xFFF5B92E)
    "awning:purple" -> Color(0xFF9B6CF0)
    "awning:mint" -> Color(0xFF2EC4B6)
    "awning:dots" -> Color(0xFFFF7FA6)
    "awning:star" -> Color(0xFF2B3A7E)
    "awning:rainbow" -> Color(0xFFFF6B6B)
    else -> Color(0xFFEB5043)
}

private val RAINBOW = listOf(Color(0xFFFF6B6B), Color(0xFFFF9F43), Color(0xFFFFD34D), Color(0xFF5FD38D), Color(0xFF4FB3FF), Color(0xFF6C7CFF), Color(0xFFC08BFF))

/** 차양 줄 하나의 색 (줄무늬·물방울·밤하늘·무지개) */
fun awningStripe(id: String, k: Int): Color = when (id) {
    "awning:rainbow" -> RAINBOW[k % RAINBOW.size]
    "awning:dots" -> Color(0xFFFF7FA6)
    "awning:star" -> if (k % 2 == 0) Color(0xFF2B3A7E) else Color(0xFF3E52A3)
    else -> if (k % 2 == 0) awningColor(id) else Color(0xFFFFF6E8)
}

/** 차양 위 무늬 (물방울·별): 차양 모양으로 잘린 안쪽에서 부른다 */
fun DrawScope.awningPattern(id: String, left: Float, top: Float, w: Float, h: Float) {
    when (id) {
        "awning:dots" -> {
            val r = h * 0.13f
            var row = 0
            var y = top + h * 0.22f
            while (y < top + h + r) {
                var x = left + (if (row % 2 == 0) 0f else r * 2.2f)
                while (x < left + w + r) { drawCircle(Color(0xFFFFF6E8), r, Offset(x, y)); x += r * 4.4f }
                y += r * 2.6f; row++
            }
        }
        "awning:star" -> {
            val r = h * 0.14f
            var k = 0
            var x = left + r
            while (x < left + w) {
                val y = top + h * (if (k % 2 == 0) 0.32f else 0.7f)
                drawPath(io.github.poohcjs.bungeoppang.ui.starPath(Offset(x, y), r), Color(0xFFFFD34D))
                x += r * 2.8f; k++
            }
        }
        else -> {}
    }
}

private class Flake(val x: Float, val y: Float, val speed: Float, val r: Float, val phase: Float)
private val flakes = Random(7).let { r -> List(70) { Flake(r.nextFloat(), r.nextFloat(), 0.025f + r.nextFloat() * 0.05f, 1.2f + r.nextFloat() * 2.6f, r.nextFloat() * 6f) } }
private val stars = Random(11).let { r -> List(46) { Triple(r.nextFloat(), r.nextFloat() * 0.42f, r.nextFloat() * 6f) } }
private val bokeh = Random(21).let { r -> List(14) { Triple(r.nextFloat(), 0.15f + r.nextFloat() * 0.5f, r.nextFloat()) } }
private val buildings = Random(3).let { r -> List(9) { Triple(it / 9f + r.nextFloat() * 0.02f, 0.10f + r.nextFloat() * 0.12f, r.nextInt(1000)) } }

/**
 * 겨울 저녁 붕어빵 가게. t: 흐르는 시간(초) — 눈·김·별 반짝임.
 */
@Composable
fun StallScene(
    modifier: Modifier, t: Float, awning: String, lights: String, friend: String,
    /** 손님 예측 놀이: 그날 날씨·계절 (없으면 눈 내리는 겨울밤) */
    weather: Clue? = null,
    season: Clue? = null,
    /** 계산대 뒤 가게 주인 (없으면 그리지 않는다) */
    keeper: io.github.poohcjs.bungeoppang.game.Keeper? = null,
    keeperFace: Face = Face.HAPPY,
    hat: String = "",
    /** 폴짝 뛰는 높이 (0~1) */
    lift: Float = 0f,
    /** 간판 모양 */
    sign: String = "sign:wood",
) {
    val tm = rememberTextMeasurer()
    val warmSeason = season == Clue.SUMMER || season == Clue.SPRING
    val snowGround = !warmSeason && (weather == null || weather == Clue.COLD || weather == Clue.SNOW || season == Clue.WINTER)
    val snowing = weather == null || weather == Clue.SNOW
    val raining = weather == Clue.RAIN
    Canvas(modifier) {
        val W = size.width; val H = size.height
        // ── 하늘 ──
        val sky = when {
            raining -> listOf(Color(0xFF2B3346), Color(0xFF3E4A60), Color(0xFF59647A), Color(0xFF6E7A8E))
            weather == Clue.MILD || warmSeason -> listOf(Color(0xFF2C3570), Color(0xFF6A4B8C), Color(0xFFD9798A), Color(0xFFF5B07A))
            else -> listOf(C.Night1, C.Night2, C.Night3, Color(0xFFB66A7E))
        }
        drawRect(Brush.verticalGradient(sky, 0f, H * 0.7f))
        stars.forEach { (x, y, p) ->
            val a = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 1.6f + p))
            drawCircle(Color.White.copy(alpha = a * 0.9f), 1.3f + (p % 1f) * 1.4f, Offset(x * W, y * H))
        }
        // 달 (비 오는 날은 구름에 가려 안 보인다)
        val moon = Offset(W * 0.88f, H * 0.165f)
        if (weather != Clue.RAIN) {
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFF3C4), Color.Transparent), moon, W * 0.16f), W * 0.16f, moon)
            drawCircle(Color(0xFFFFF4CF), W * 0.05f, moon)
            drawCircle(Color(0x18B08A3A), W * 0.011f, moon + Offset(-W * 0.016f, -W * 0.01f))
            drawCircle(Color(0x18B08A3A), W * 0.007f, moon + Offset(W * 0.016f, W * 0.014f))
        } else {
            for ((cx, cy, k) in listOf(Triple(0.82f, 0.14f, 1f), Triple(0.18f, 0.1f, 0.8f), Triple(0.55f, 0.06f, 0.7f))) {
                val c = Offset(W * cx, H * cy); val r = W * 0.05f * k
                for ((dx, dy, rr) in listOf(Triple(-1.2f, 0.3f, 0.8f), Triple(0f, 0f, 1.1f), Triple(1.2f, 0.3f, 0.85f))) drawCircle(Color(0xCC4A5272), r * rr, c + Offset(dx * r, dy * r))
                drawRoundRect(Color(0xCC4A5272), c + Offset(-r * 1.9f, 0f), Size(r * 3.8f, r * 0.9f), CornerRadius(r * 0.45f))
            }
        }
        // 먼 건물
        buildings.forEach { (x, h, seed) ->
            val bw = W * 0.14f
            val top = H * (0.56f - h)
            drawRect(Color(0xFF2B2563), Offset(x * W - bw * 0.1f, top), Size(bw, H * 0.62f - top))
            val r = Random(seed)
            var wy = top + H * 0.02f
            while (wy < H * 0.6f) {
                var wx = x * W
                while (wx < x * W + bw * 0.75f) {
                    if (r.nextFloat() < 0.45f) drawRect(Color(0xFFFFD68A).copy(alpha = 0.35f + r.nextFloat() * 0.4f), Offset(wx, wy), Size(bw * 0.12f, H * 0.012f))
                    wx += bw * 0.22f
                }
                wy += H * 0.03f
            }
        }
        // ── 따뜻한 불빛 ──
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFC06A), Color(0x22FFB050), Color.Transparent), Offset(W * 0.5f, H * 0.5f), W * 0.75f), W * 0.75f, Offset(W * 0.5f, H * 0.5f))
        // ── 눈 쌓인 땅 ──
        val ground = Path().apply {
            moveTo(0f, H * 0.7f)
            cubicTo(W * 0.25f, H * 0.67f, W * 0.55f, H * 0.72f, W, H * 0.68f)
            lineTo(W, H); lineTo(0f, H); close()
        }
        drawPath(ground, Brush.verticalGradient(
            if (snowGround) listOf(Color(0xFFF3F1FF), Color(0xFFD7DBF5), Color(0xFFC3C6EA))
            else if (raining) listOf(Color(0xFF4A5468), Color(0xFF3A4254), Color(0xFF2E3444))
            else listOf(Color(0xFFB9A592), Color(0xFF9C8874), Color(0xFF7E6C5C)),
            H * 0.67f, H,
        ))
        if (raining) for (k in 0 until 4) drawOval(Color(0x335C7AA8), Offset(W * (0.05f + k * 0.26f), H * (0.8f + (k % 2) * 0.08f)), Size(W * 0.2f, H * 0.025f))
        drawOval(Color(0x33FFC06A), Offset(W * 0.12f, H * 0.735f), Size(W * 0.76f, H * 0.06f))

        // 흐릿한 불빛 방울 (보케)
        bokeh.forEach { (x, y, k) ->
            val a = 0.1f + 0.08f * sin(t * 0.8f + k * 7f)
            val c = Offset(x * W, y * H); val r = W * (0.02f + k * 0.035f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD58A).copy(alpha = a), Color.Transparent), c, r), r, c)
        }
        stall(W, H, t, awning, lights, tm, keeper, keeperFace, hat, lift, snowGround, sign)
        friendArt(friend, W, H, t)

        // ── 눈송이 / 빗줄기 ──
        if (snowing) flakes.forEach { f ->
            val y = ((f.y + t * f.speed) % 1f) * H
            val x = f.x * W + sin(t * 0.9f + f.phase) * W * 0.015f
            val r = f.r * density * 0.6f
            drawCircle(Brush.radialGradient(listOf(Color.White, Color(0x00FFFFFF)), Offset(x, y), r * 1.8f), r * 1.8f, Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.9f), r * 0.75f, Offset(x, y))
        }
        // 가장자리를 살짝 어둡게 (시선이 가게로)
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color(0x40000000)), Offset(W / 2, H * 0.45f), maxOf(W, H) * 0.75f))
        if (raining) flakes.forEach { f ->
            val y = ((f.y + t * f.speed * 6f) % 1f) * H
            val x = f.x * W
            drawLine(Color(0x88B9D4F5), Offset(x, y), Offset(x - W * 0.012f, y + H * 0.035f), 1.4f * density, StrokeCap.Round)
        }
    }
}

private fun DrawScope.stall(
    W: Float, H: Float, t: Float, awning: String, lights: String, tm: androidx.compose.ui.text.TextMeasurer,
    keeper: io.github.poohcjs.bungeoppang.game.Keeper?, keeperFace: Face, hat: String, lift: Float, snowCap: Boolean = true,
    sign: String = "sign:wood",
) {
    val sw = W * 0.8f
    val sx = (W - sw) / 2
    val counterY = H * StallLayout.COUNTER_Y
    val awnTop = H * 0.235f
    val awnBot = H * 0.315f
    // 바퀴 (수레 아래)
    for (wx in listOf(sx + sw * 0.18f, sx + sw * 0.82f)) {
        val c = Offset(wx, H * 0.745f)
        drawCircle(Color(0xFF3B2A22), W * 0.055f, c)
        drawCircle(Color(0xFF8A5A36), W * 0.04f, c)
        for (k in 0 until 6) {
            val a = k * PI.toFloat() / 3
            drawLine(Color(0xFF3B2A22), c, c + Offset(cos(a), sin(a)) * W * 0.04f, 2.2f * density)
        }
        drawCircle(Color(0xFF3B2A22), W * 0.012f, c)
    }
    // 안쪽 벽 (따뜻하고 어둑하게: 붕붕이가 돋보이게)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6E3B24), Color(0xFF8E5230)), awnBot, counterY), Offset(sx + sw * 0.04f, awnBot), Size(sw * 0.92f, counterY - awnBot))
    // 매달린 전등
    val lamp = Offset(W * 0.5f, awnBot + H * 0.04f)
    drawLine(Color(0xFF2B1A10), Offset(lamp.x, awnBot), lamp, 1.6f * density)
    drawCircle(Brush.radialGradient(listOf(Color(0xAAFFE19A), Color(0x00FFC86B)), lamp, W * 0.3f), W * 0.3f, lamp)
    drawCircle(Color(0xFFFFEBB5), W * 0.022f, lamp)
    // 기둥
    for (px in listOf(sx + sw * 0.05f, sx + sw * 0.95f)) drawRect(C.WoodDeep, Offset(px - W * 0.012f, awnTop), Size(W * 0.024f, counterY - awnTop))
    // 가게 주인 (계산대 뒤에 서서, 아래쪽은 계산대에 가려진다)
    if (keeper != null) {
        val kh = minOf(H * 0.27f, W * 0.5f)
        val breathe = sin(t * 2.2f) * kh * 0.006f
        drawOval(Color(0x33000000), Offset(W * 0.5f - kh * 0.4f, counterY - kh * 0.06f), Size(kh * 0.8f, kh * 0.1f))
        drawKeeper(keeper, Offset(W * 0.5f, counterY + kh * 0.1f - lift * kh * 0.35f + breathe), kh, keeperFace, hat)
    }
    // 수레 몸통
    val bodyTop = counterY + H * 0.02f
    val bodyBot = H * 0.74f
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD89A5B), Color(0xFFB57340)), bodyTop, bodyBot), Offset(sx, bodyTop), Size(sw, bodyBot - bodyTop), CornerRadius(W * 0.02f))
    for (k in 1..3) drawLine(Color(0x33000000), Offset(sx + sw * 0.03f, bodyTop + (bodyBot - bodyTop) * k / 4f), Offset(sx + sw * 0.97f, bodyTop + (bodyBot - bodyTop) * k / 4f), 1.2f * density)
    // 나뭇결
    for (k in 0 until 8) {
        val y = bodyTop + (bodyBot - bodyTop) * (0.08f + k * 0.12f)
        drawPath(Path().apply { moveTo(sx + sw * 0.04f, y); cubicTo(sx + sw * 0.3f, y - H * 0.004f, sx + sw * 0.6f, y + H * 0.005f, sx + sw * 0.96f, y - H * 0.002f) },
            Color(0x14000000), style = Stroke(1f * density))
    }
    drawRoundRect(Color(0x33FFFFFF), Offset(sx, bodyTop), Size(sw, H * 0.006f), CornerRadius(W * 0.02f))
    // 수레 앞 차림표
    val board = Offset(W * 0.5f - sw * 0.26f, bodyTop + (bodyBot - bodyTop) * 0.16f)
    val bs = Size(sw * 0.52f, (bodyBot - bodyTop) * 0.66f)
    drawRoundRect(Color(0xFF8B5530), board - Offset(4f, 4f), Size(bs.width + 8f, bs.height + 8f), CornerRadius(W * 0.02f))
    drawRoundRect(Color(0xFF2F4A3C), board, bs, CornerRadius(W * 0.016f))
    val menuStyle = TextStyle(fontFamily = Jua, fontSize = (bs.height * 0.3f / density).sp, color = Color(0xFFFFF4D6))
    val m = tm.measure("따끈따끈 붕어빵", menuStyle)
    drawText(m, topLeft = Offset(board.x + (bs.width - m.size.width) / 2, board.y + bs.height * 0.12f))
    val sub = TextStyle(fontFamily = Jua, fontSize = (bs.height * 0.2f / density).sp, color = Color(0xFFFFD27A))
    val m2 = tm.measure("팥 · 슈크림 · 고구마", sub)
    drawText(m2, topLeft = Offset(board.x + (bs.width - m2.size.width) / 2, board.y + bs.height * 0.58f))
    // 계산대 판
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE3A867), Color(0xFFA9683A)), counterY - H * 0.012f, counterY + H * 0.025f),
        Offset(sx - sw * 0.03f, counterY - H * 0.012f), Size(sw * 1.06f, H * 0.032f), CornerRadius(W * 0.012f))
    // 붕어빵 틀 (계산대 왼쪽)
    val moldL = Offset(sx + sw * 0.02f, counterY - H * 0.052f)
    val moldS = Size(sw * 0.32f, H * 0.042f)
    drawRoundRect(Color(0xFF2E2E34), moldL, moldS, CornerRadius(W * 0.012f))
    drawRoundRect(Color(0x33FFFFFF), moldL, moldS, CornerRadius(W * 0.012f), style = Stroke(1.2f * density))
    for (k in 0 until 2) {
        val fw = moldS.width * 0.42f
        val fx = moldL.x + moldS.width * (0.06f + k * 0.5f)
        drawFish(Offset(fx, moldL.y + moldS.height * 0.5f - fw * 0.3f), fw, 0.95f + k * 0.08f)
        // 김
        for (j in 0 until 3) {
            val ph = ((t * 0.45f + j / 3f + k * 0.17f) % 1f)
            val p = Offset(fx + fw * (0.3f + j * 0.2f) + sin(t * 2 + j + k) * W * 0.008f, moldL.y - ph * H * 0.12f)
            drawCircle(Color.White.copy(alpha = 0.45f * (1 - ph)), W * (0.012f + ph * 0.02f), p)
        }
    }
    // 쌓인 붕어빵 (계산대 오른쪽)
    val trayL = Offset(sx + sw * 0.68f, counterY - H * 0.018f)
    drawRoundRect(Color(0xFFEDE3D0), trayL - Offset(0f, H * 0.008f), Size(sw * 0.3f, H * 0.014f), CornerRadius(W * 0.01f))
    val fw = sw * 0.16f
    drawFish(Offset(trayL.x + sw * 0.01f, trayL.y - fw * 0.55f), fw, 1.05f)
    drawFish(Offset(trayL.x + sw * 0.13f, trayL.y - fw * 0.55f), fw, 0.98f, flip = true)
    drawFish(Offset(trayL.x + sw * 0.07f, trayL.y - fw * 0.95f), fw, 1.1f)
    // ── 차양 ──
    val aw = sw * 1.1f
    val ax = (W - aw) / 2
    val stripes = 8
    val top = Path().apply { moveTo(sx + sw * 0.02f, awnTop); lineTo(sx + sw * 0.98f, awnTop); lineTo(ax + aw, awnBot); lineTo(ax, awnBot); close() }
    clipPath(top) {
        for (k in 0 until stripes) {
            val x0 = ax + aw * k / stripes
            drawRect(awningStripe(awning, k), Offset(x0 - aw * 0.05f, awnTop), Size(aw / stripes + aw * 0.1f, awnBot - awnTop))
        }
        awningPattern(awning, ax, awnTop, aw, awnBot - awnTop)
        drawRect(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x22000000)), awnTop, awnBot), Offset(ax, awnTop), Size(aw, awnBot - awnTop))
    }
    // 물결 끝단
    val sc = aw / stripes
    for (k in 0 until stripes) {
        val c = Offset(ax + sc * (k + 0.5f), awnBot)
        drawArc(awningStripe(awning, k), 0f, 180f, true, c - Offset(sc / 2, sc * 0.42f), Size(sc, sc * 0.84f))
    }
    drawLine(Color(0x22000000), Offset(ax, awnBot), Offset(ax + aw, awnBot), 1f * density)
    if (snowCap) {
        val y = awnTop
        drawRoundRect(Color(0xFFF7F9FF), Offset(sx + sw * 0.01f, y - H * 0.008f), Size(sw * 0.98f, H * 0.014f), CornerRadius(H * 0.007f))
        for (k in 0 until 9) drawCircle(Color(0xFFF7F9FF), H * (0.008f + (k % 3) * 0.003f), Offset(sx + sw * (0.06f + k * 0.11f), y - H * 0.006f))
        drawRoundRect(Color(0x33A9B4D8), Offset(sx + sw * 0.01f, y + H * 0.003f), Size(sw * 0.98f, H * 0.003f), CornerRadius(H * 0.002f))
    }
    // 전구
    if (lights != "lights:none" && lights.isNotEmpty()) drawStallLights(lights, ax, aw, awnBot + sc * 0.42f + H * 0.008f, W, H, t, stripes * 2)
    // ── 간판 ──
    val signW = W * 0.62f; val signH = H * 0.08f
    val signL = Offset((W - signW) / 2, awnTop - signH - H * 0.006f)
    // 간판 줄
    drawLine(C.WoodDeep, Offset(signL.x + signW * 0.2f, signL.y + signH), Offset(signL.x + signW * 0.2f, awnTop), 2f * density)
    drawLine(C.WoodDeep, Offset(signL.x + signW * 0.8f, signL.y + signH), Offset(signL.x + signW * 0.8f, awnTop), 2f * density)
    drawSign(sign, signL, Size(signW, signH), t, tm)
    if (snowCap && sign != "sign:cloud") {
        drawRoundRect(Color(0xFFF7F9FF), Offset(signL.x + signW * 0.04f, signL.y - H * 0.007f), Size(signW * 0.92f, H * 0.012f), CornerRadius(H * 0.006f))
        for (k in 0 until 6) drawCircle(Color(0xFFF7F9FF), H * (0.007f + (k % 2) * 0.003f), Offset(signL.x + signW * (0.1f + k * 0.16f), signL.y - H * 0.005f))
    }
}

/** 차양 아래 전구 줄 (모양: 동그라미·별·하트·눈송이·무지개, 또는 종이 등불) */
fun DrawScope.drawStallLights(lights: String, ax: Float, aw: Float, y0: Float, W: Float, H: Float, t: Float, n: Int) {
    if (lights == "lights:lantern") {
        for (k in 0 until 4) {
            val x = ax + aw * (0.14f + k * 0.24f)
            val sway = sin(t * 1.3f + k) * W * 0.004f
            val c = Offset(x + sway, y0 + H * 0.035f)
            val lw = W * 0.055f; val lh = W * 0.07f
            drawLine(Color(0xFF4A2C17), Offset(x, y0 - H * 0.01f), c - Offset(0f, lh / 2), 1.2f * density)
            drawCircle(Brush.radialGradient(listOf(Color(0x66FFB35A), Color.Transparent), c, lw * 1.6f), lw * 1.6f, c)
            drawOval(Brush.horizontalGradient(listOf(Color(0xFFC92D2D), Color(0xFFFF5A45), Color(0xFFC92D2D)), c.x - lw / 2, c.x + lw / 2), Offset(c.x - lw / 2, c.y - lh / 2), Size(lw, lh))
            for (r in listOf(-0.25f, 0f, 0.25f)) drawLine(Color(0x55801515), Offset(c.x + lw * r, c.y - lh * 0.45f), Offset(c.x + lw * r, c.y + lh * 0.45f), 1f * density)
            drawRect(Color(0xFFFFC94A), Offset(c.x - lw * 0.3f, c.y - lh * 0.56f), Size(lw * 0.6f, lh * 0.1f))
            drawRect(Color(0xFFFFC94A), Offset(c.x - lw * 0.3f, c.y + lh * 0.46f), Size(lw * 0.6f, lh * 0.1f))
            drawLine(Color(0xFFFFC94A), Offset(c.x, c.y + lh * 0.56f), Offset(c.x, c.y + lh * 0.85f), 1.6f * density)
        }
        return
    }
    drawPath(Path().apply {
        moveTo(ax, y0)
        for (k in 1..n) quadraticTo(ax + aw * (k - 0.5f) / n, y0 + H * 0.01f, ax + aw * k / n, y0)
    }, Color(0xFF4A3A2C), style = Stroke(1f * density))
    for (k in 0..n) {
        val x = ax + aw * k / n.toFloat()
        val y = y0 + H * 0.006f
        val on = 0.55f + 0.45f * (0.5f + 0.5f * sin(t * 3f + k * 1.3f))
        val col = when (lights) {
            "lights:rainbow" -> RAINBOW[k % RAINBOW.size]
            "lights:heart" -> Color(0xFFFF6FA6)
            "lights:snow" -> Color(0xFFBFE6FF)
            "lights:star" -> Color(0xFFFFD34D)
            else -> Color(0xFFFFE08A)
        }
        val c = Offset(x, y)
        drawCircle(col.copy(alpha = 0.32f * on), W * 0.022f, c)
        val r = W * 0.012f
        when (lights) {
            "lights:star" -> drawPath(io.github.poohcjs.bungeoppang.ui.starPath(c, r * 1.25f), lerp(col, Color.White, 0.25f * on))
            "lights:heart" -> heart(c, r * 1.05f, lerp(col, Color.White, 0.25f * on))
            "lights:snow" -> for (j in 0 until 3) {
                val a = j * PI.toFloat() / 3
                drawLine(lerp(col, Color.White, 0.4f * on), c - Offset(cos(a), sin(a)) * r * 1.3f, c + Offset(cos(a), sin(a)) * r * 1.3f, 1.6f * density, StrokeCap.Round)
            }
            else -> drawCircle(lerp(col, Color.White, 0.3f * on), W * 0.009f, c)
        }
    }
}

/** 간판 (나무·칠판·구름·네온·황금). 상점 아이콘에서도 쓴다 */
fun DrawScope.drawSign(style: String, signL: Offset, ss: Size, t: Float, tm: androidx.compose.ui.text.TextMeasurer) {
    val signW = ss.width; val signH = ss.height
    val cr = CornerRadius(signH * 0.35f)
    fun text(color: Color, shadow: Color?, scale: Float = 0.5f): Pair<androidx.compose.ui.text.TextLayoutResult, Offset> {
        val st = TextStyle(fontFamily = Jua, fontSize = (signH * scale / density).sp, color = color)
        val l = tm.measure("붕어빵", st)
        val p = Offset(signL.x + (signW - l.size.width) / 2, signL.y + (signH - l.size.height) / 2)
        if (shadow != null) drawText(tm.measure("붕어빵", st.copy(color = shadow)), topLeft = p + Offset(0f, signH * 0.05f))
        drawText(l, topLeft = p)
        return l to p
    }
    when (style) {
        "sign:chalk" -> {
            drawRoundRect(Color(0x55000000), signL + Offset(0f, 4f), ss, cr)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD6A26A), Color(0xFFB57A43)), signL.y, signL.y + signH), signL, ss, cr)
            val inset = signH * 0.12f
            drawRoundRect(Brush.radialGradient(listOf(Color(0xFF3C6B57), Color(0xFF2A4E40)), signL + Offset(signW / 2, signH / 2), signW * 0.6f),
                signL + Offset(inset, inset), Size(signW - inset * 2, signH - inset * 2), CornerRadius(signH * 0.2f))
            text(Color(0xFFF6F3E6), Color(0x55FFFFFF))
            // 분필 낙서: 하트와 별
            heart(signL + Offset(signW * 0.86f, signH * 0.5f), signH * 0.15f, Color(0xFFFFB3C8))
            drawPath(io.github.poohcjs.bungeoppang.ui.starPath(signL + Offset(signW * 0.14f, signH * 0.5f), signH * 0.17f), Color(0xFFFFF2A8), style = Stroke(1.5f * density))
            drawLine(Color(0x88FFFFFF), signL + Offset(signW * 0.3f, signH * 0.8f), signL + Offset(signW * 0.7f, signH * 0.8f), 1.2f * density, StrokeCap.Round)
        }
        "sign:cloud" -> {
            val c = signL + Offset(signW / 2, signH * 0.55f)
            val bumps = listOf(Triple(-0.36f, 0.05f, 0.42f), Triple(-0.16f, -0.18f, 0.55f), Triple(0.08f, -0.22f, 0.6f), Triple(0.3f, -0.08f, 0.5f), Triple(0.42f, 0.1f, 0.38f), Triple(-0.44f, 0.18f, 0.3f))
            for ((dx, dy, r) in bumps) drawCircle(Color(0x33467AB8), signH * r, c + Offset(signW * dx, signH * dy + 4f))
            drawRoundRect(Color(0x33467AB8), signL + Offset(signW * 0.06f, signH * 0.22f + 4f), Size(signW * 0.88f, signH * 0.72f), CornerRadius(signH * 0.36f))
            for ((dx, dy, r) in bumps) drawCircle(Color.White, signH * r, c + Offset(signW * dx, signH * dy))
            drawRoundRect(Color.White, signL + Offset(signW * 0.06f, signH * 0.22f), Size(signW * 0.88f, signH * 0.72f), CornerRadius(signH * 0.36f))
            drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x22467AB8)), signL.y, signL.y + signH), signL + Offset(signW * 0.06f, signH * 0.22f), Size(signW * 0.88f, signH * 0.72f), CornerRadius(signH * 0.36f))
            val st = TextStyle(fontFamily = Jua, fontSize = (signH * 0.48f / density).sp, color = Color(0xFF4C7BD9))
            val l = tm.measure("붕어빵", st)
            drawText(l, topLeft = Offset(signL.x + (signW - l.size.width) / 2, signL.y + signH * 0.58f - l.size.height / 2))
            heart(signL + Offset(signW * 0.18f, signH * 0.58f), signH * 0.14f, Color(0xFFFF8FB0))
            heart(signL + Offset(signW * 0.82f, signH * 0.58f), signH * 0.14f, Color(0xFFFF8FB0))
        }
        "sign:neon" -> {
            val flick = if (sin(t * 7.3f) > 0.97f) 0.55f else 1f
            drawRoundRect(Color(0x55000000), signL + Offset(0f, 4f), ss, cr)
            drawRoundRect(Color(0xFF17143A), signL, ss, cr)
            val blue = Color(0xFF4FE3FF)
            for ((w, a) in listOf(9f to 0.12f, 5f to 0.25f, 2.2f to 1f)) drawRoundRect(blue.copy(alpha = a * flick), signL + Offset(signH * 0.12f, signH * 0.12f), Size(signW - signH * 0.24f, signH * 0.76f), CornerRadius(signH * 0.28f), style = Stroke(w * density))
            val pink = Color(0xFFFF5FC8)
            val st = TextStyle(fontFamily = Jua, fontSize = (signH * 0.5f / density).sp, color = pink.copy(alpha = 0.22f * flick))
            val l = tm.measure("붕어빵", st)
            val p = Offset(signL.x + (signW - l.size.width) / 2, signL.y + (signH - l.size.height) / 2)
            for (k in 0 until 8) { val a = k * PI.toFloat() / 4; drawText(l, topLeft = p + Offset(cos(a), sin(a)) * signH * 0.06f) }
            drawText(tm.measure("붕어빵", st.copy(color = lerp(pink, Color.White, 0.35f).copy(alpha = flick))), topLeft = p)
            for (x in listOf(0.12f, 0.88f)) drawPath(io.github.poohcjs.bungeoppang.ui.starPath(signL + Offset(signW * x, signH * 0.5f), signH * 0.16f), Color(0xFFFFE45E).copy(alpha = flick))
        }
        "sign:gold" -> {
            drawRoundRect(Color(0x55000000), signL + Offset(0f, 4f), ss, cr)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFF1A8), Color(0xFFF5C542), Color(0xFFD99A1E)), signL.y, signL.y + signH), signL, ss, cr)
            drawRoundRect(Color(0xFFB97A12), signL, ss, cr, style = Stroke(2f * density))
            drawRoundRect(Color(0xAAFFFFFF), signL + Offset(5f, 5f), Size(signW - 10f, signH - 10f), CornerRadius(signH * 0.3f), style = Stroke(1.4f * density))
            text(Color(0xFF6A3A10), Color(0x66FFFFFF))
            val sfw = minOf(signH * 0.95f, signW * 0.16f)
            drawFish(Offset(signL.x + signW * 0.05f, signL.y + signH / 2 - sfw * 0.3f), sfw, 1.35f, flip = true)
            drawFish(Offset(signL.x + signW * 0.95f - sfw, signL.y + signH / 2 - sfw * 0.3f), sfw, 1.35f)
            for ((k, pos) in listOf(0.03f to -0.1f, 0.97f to 0.0f, 0.5f to -0.22f).withIndex()) {
                val tw = 0.5f + 0.5f * sin(t * 4f + k * 2f)
                drawSparkle(signL + Offset(signW * pos.first, signH * (0.1f + pos.second)), tw, Color(0xFFFFF6C8), signH * 0.35f)
            }
        }
        else -> {
            drawRoundRect(Color(0x55000000), signL + Offset(0f, 4f), ss, cr)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9C5B2E), Color(0xFF6E3C1C)), signL.y, signL.y + signH), signL, ss, cr)
            drawRoundRect(Color(0xFFFFD27A), signL + Offset(5f, 5f), Size(signW - 10f, signH - 10f), CornerRadius(signH * 0.3f), style = Stroke(2.2f * density))
            text(Color(0xFFFFF1C9), Color(0xFF3A1E0C))
            val sfw = minOf(signH * 0.95f, signW * 0.16f)
            drawFish(Offset(signL.x + signW * 0.05f, signL.y + signH / 2 - sfw * 0.3f), sfw, 1f, flip = true)
            drawFish(Offset(signL.x + signW * 0.95f - sfw, signL.y + signH / 2 - sfw * 0.3f), sfw, 1f)
        }
    }
}

private fun DrawScope.friendArt(friend: String, W: Float, H: Float, t: Float) {
    when (friend) {
        "friend:snowman" -> {
            val base = Offset(W * 0.075f, H * 0.765f)
            drawCircle(Color(0xFFFDFDFF), W * 0.07f, base)
            drawCircle(Color(0xFFF6F7FF), W * 0.05f, base - Offset(0f, W * 0.1f))
            val head = base - Offset(0f, W * 0.1f)
            drawCircle(Color(0xFF2B2B2B), W * 0.006f, head + Offset(-W * 0.016f, -W * 0.008f))
            drawCircle(Color(0xFF2B2B2B), W * 0.006f, head + Offset(W * 0.016f, -W * 0.008f))
            drawPath(Path().apply { moveTo(head.x, head.y + W * 0.002f); lineTo(head.x + W * 0.04f, head.y + W * 0.008f); lineTo(head.x, head.y + W * 0.014f); close() }, Color(0xFFFF8A3D))
            drawRoundRect(Color(0xFFE8455F), head + Offset(-W * 0.045f, W * 0.035f), Size(W * 0.09f, W * 0.018f), CornerRadius(W * 0.008f))
            drawRect(Color(0xFF2B2B33), head + Offset(-W * 0.035f, -W * 0.075f), Size(W * 0.07f, W * 0.035f))
            drawRect(Color(0xFF2B2B33), head + Offset(-W * 0.05f, -W * 0.045f), Size(W * 0.1f, W * 0.012f))
        }
        "friend:cat" -> {
            withTransform({ translate(W * 0.73f, H * StallLayout.COUNTER_Y - H * 0.09f) }) {
                drawAnimal(Animal.CAT, Offset(W * 0.06f, H * 0.08f), W * 0.12f, if ((t % 6f) < 0.4f) Mood.HAPPY else Mood.NORMAL)
            }
        }
        "friend:puppy" -> {
            withTransform({ translate(W * 0.73f, H * StallLayout.COUNTER_Y - H * 0.09f) }) {
                drawAnimal(Animal.DOG, Offset(W * 0.06f, H * 0.08f), W * 0.12f, if ((t % 5f) < 0.5f) Mood.LOVE else Mood.HAPPY)
            }
        }
        "friend:penguins" -> {
            val hop = maxOf(0f, sin(t * 3f)) * H * 0.008f
            drawOval(Color(0x22000000), Offset(W * 0.015f, H * 0.785f), Size(W * 0.18f, H * 0.012f))
            drawAnimal(Animal.PENGUIN, Offset(W * 0.065f, H * 0.79f), W * 0.12f, Mood.HAPPY)
            drawAnimal(Animal.PENGUIN, Offset(W * 0.15f, H * 0.795f - hop), W * 0.085f, if ((t % 4f) < 2f) Mood.HAPPY else Mood.NORMAL)
        }
        "friend:lamp" -> {
            val x = W * 0.055f
            drawRect(Color(0xFF2E3446), Offset(x - W * 0.008f, H * 0.36f), Size(W * 0.016f, H * 0.42f))
            drawRoundRect(Color(0xFF2E3446), Offset(x - W * 0.022f, H * 0.765f), Size(W * 0.044f, H * 0.02f), CornerRadius(W * 0.006f))
            val lamp = Offset(x, H * 0.34f)
            drawCircle(Brush.radialGradient(listOf(Color(0x88FFE29A), Color.Transparent), lamp, W * 0.16f), W * 0.16f, lamp)
            drawPath(Path().apply { moveTo(lamp.x - W * 0.03f, lamp.y - H * 0.02f); lineTo(lamp.x + W * 0.03f, lamp.y - H * 0.02f); lineTo(lamp.x + W * 0.022f, lamp.y + H * 0.03f); lineTo(lamp.x - W * 0.022f, lamp.y + H * 0.03f); close() }, Color(0xFFFFE9A8))
            drawPath(Path().apply { moveTo(lamp.x - W * 0.04f, lamp.y - H * 0.02f); lineTo(lamp.x, lamp.y - H * 0.045f); lineTo(lamp.x + W * 0.04f, lamp.y - H * 0.02f); close() }, Color(0xFF2E3446))
            drawRoundRect(Color(0xFFF7F9FF), Offset(lamp.x - W * 0.035f, lamp.y - H * 0.05f), Size(W * 0.07f, H * 0.01f), CornerRadius(H * 0.005f))
        }
        "friend:balloons" -> {
            val knot = Offset(W * 0.14f, H * StallLayout.COUNTER_Y - H * 0.01f)
            val cols = listOf(Color(0xFFFF6B8B), Color(0xFFFFC94A), Color(0xFF6BB8FF), Color(0xFF7ED68A))
            cols.forEachIndexed { k, col ->
                val bob = sin(t * 1.4f + k * 1.7f) * H * 0.006f
                val c = Offset(W * (0.035f + k * 0.045f), H * (0.34f + (k % 2) * 0.05f) + bob)
                drawPath(Path().apply { moveTo(knot.x, knot.y); quadraticTo((knot.x + c.x) / 2 + W * 0.02f, (knot.y + c.y) / 2, c.x, c.y + W * 0.035f) }, Color(0xAA8A7A6A), style = Stroke(1f * density))
                drawOval(Brush.radialGradient(listOf(lerp(col, Color.White, 0.45f), col), c - Offset(W * 0.01f, W * 0.015f), W * 0.05f), Offset(c.x - W * 0.028f, c.y - W * 0.035f), Size(W * 0.056f, W * 0.07f))
                drawOval(Color(0x88FFFFFF), Offset(c.x - W * 0.016f, c.y - W * 0.026f), Size(W * 0.012f, W * 0.02f))
            }
        }
        "friend:flowers" -> {
            for ((x, sc) in listOf(W * 0.06f to 1f, W * 0.15f to 0.8f)) {
                val base = Offset(x, H * 0.785f); val pw = W * 0.06f * sc
                drawPath(Path().apply { moveTo(base.x - pw / 2, base.y - pw * 0.9f); lineTo(base.x + pw / 2, base.y - pw * 0.9f); lineTo(base.x + pw * 0.38f, base.y); lineTo(base.x - pw * 0.38f, base.y); close() }, Color(0xFFC8683A))
                drawRect(Color(0xFFB0552C), Offset(base.x - pw * 0.55f, base.y - pw * 1.0f), Size(pw * 1.1f, pw * 0.2f))
                for (k in 0 until 5) {
                    val a = -PI.toFloat() / 2 + (k - 2) * 0.45f
                    drawLine(Color(0xFF2E9E62), Offset(base.x, base.y - pw * 0.9f), Offset(base.x + cos(a) * pw * 0.9f, base.y - pw * 0.9f + sin(a) * pw * 0.9f), pw * 0.14f, StrokeCap.Round)
                }
                val fc = Offset(base.x, base.y - pw * 1.75f)
                for (k in 0 until 6) {
                    val a = k * PI.toFloat() / 3 + 0.3f
                    drawOval(Color(0xFFE53935), Offset(fc.x + cos(a) * pw * 0.32f - pw * 0.2f, fc.y + sin(a) * pw * 0.32f - pw * 0.13f), Size(pw * 0.4f, pw * 0.26f))
                }
                drawCircle(Color(0xFFFFD34D), pw * 0.12f, fc)
            }
        }
        "friend:tree" -> {
            val b = Offset(W * 0.07f, H * 0.78f)
            drawRect(Color(0xFF7A4A2A), b - Offset(W * 0.01f, W * 0.04f), Size(W * 0.02f, W * 0.04f))
            for (k in 0 until 3) {
                val w = W * (0.13f - k * 0.03f); val y = b.y - W * 0.04f - k * W * 0.055f
                drawPath(Path().apply { moveTo(b.x - w / 2, y); lineTo(b.x + w / 2, y); lineTo(b.x, y - W * 0.08f); close() }, Color(0xFF2E9E62))
            }
            val cols = listOf(Color(0xFFFF6B6B), Color(0xFFFFC94A), Color(0xFF6BB8FF))
            for (k in 0 until 6) {
                val on = 0.5f + 0.5f * sin(t * 3 + k)
                drawCircle(cols[k % 3].copy(alpha = 0.6f + 0.4f * on), W * 0.007f, Offset(b.x + (k % 3 - 1) * W * 0.025f, b.y - W * (0.07f + (k / 3) * 0.06f)))
            }
            drawCircle(Color(0xFFFFE27A), W * 0.012f, Offset(b.x, b.y - W * 0.2f))
        }
    }
}

/**
 * 붕어빵 틀 (굽기 놀이, 위에서 본 모습).
 * batter: 0 없음, 1 조금, 2 가득 · cook: 굽는 중이면 익은 정도 · flip: 뒤집는 중 (0~1)
 */
@Composable
fun MoldArt(
    modifier: Modifier,
    oiled: Boolean,
    batter: Int,
    filling: Filling?,
    cook: Float?,
    flip: Float,
    t: Float,
    heat: Boolean,
    closed: Boolean = false,
    bagged: Boolean = false,
    /** 속이 보이지 않는 무쇠 뚜껑: 0 열림 → 1 꼭 닫힘 (마음속 시계) */
    lid: Float = 0f,
) {
    Canvas(modifier) {
        val W = size.width; val H = size.height
        // 가스레인지: 틀 아래 받침 (불을 켜면 틀 가장자리로 따뜻한 빛과 파란 불꽃이 보인다)
        val bl = Offset(W * 0.09f, H * 0.045f); val bs = Size(W * 0.82f, H * 0.91f)
        drawRoundRect(Color(0x33000000), bl + Offset(0f, H * 0.02f), bs, CornerRadius(W * 0.08f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF7A7D88), Color(0xFF4A4C55)), bl.y, bl.y + bs.height), bl, bs, CornerRadius(W * 0.08f))
        drawRoundRect(Color(0xFF34353C), bl, bs, CornerRadius(W * 0.08f), style = Stroke(2f * density))
        drawRoundRect(Color(0x33FFFFFF), bl + Offset(4f, 4f), Size(bs.width - 8f, bs.height * 0.3f), CornerRadius(W * 0.07f), style = Stroke(1.2f * density))
        if (heat) {
            drawRoundRect(Brush.radialGradient(listOf(Color(0x88FF9A3D), Color(0x00FF9A3D)), Offset(W / 2, H * 0.5f), W * 0.5f), bl, bs, CornerRadius(W * 0.08f))
            for (k in 0 until 9) {
                val x = W * (0.2f + k * 0.075f)
                val fh = H * (0.055f + 0.015f * sin(t * 11f + k * 1.9f))
                val fw = W * 0.016f
                val base = H * 0.935f
                val flame = Path().apply {
                    moveTo(x, base - fh)
                    cubicTo(x + fw * 1.2f, base - fh * 0.5f, x + fw, base, x, base)
                    cubicTo(x - fw, base, x - fw * 1.2f, base - fh * 0.5f, x, base - fh)
                    close()
                }
                drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFDDF0FF), Color(0xFF7FC0FF), Color(0xFF2F6FE0)), base - fh, base))
            }
        }
        // 손잡이
        drawRoundRect(Color(0xFF3A3A40), Offset(0f, H * 0.42f), Size(W, H * 0.07f), CornerRadius(H * 0.03f))
        for (x in listOf(0f, W * 0.88f)) drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFC88A52), Color(0xFF8E5730)), H * 0.38f, H * 0.53f), Offset(x, H * 0.385f), Size(W * 0.12f, H * 0.14f), CornerRadius(H * 0.05f))
        // 철판
        val pl = Offset(W * 0.13f, H * 0.08f); val ps = Size(W * 0.74f, H * 0.78f)
        drawRoundRect(Color(0x44000000), pl + Offset(0f, H * 0.025f), ps, CornerRadius(W * 0.06f))
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFF57575F), Color(0xFF2C2C32)), pl, pl + Offset(ps.width, ps.height)), pl, ps, CornerRadius(W * 0.06f))
        drawRoundRect(Color(0x30FFFFFF), pl + Offset(3f, 3f), Size(ps.width - 6f, ps.height - 6f), CornerRadius(W * 0.055f), style = Stroke(2f * density))
        // 붕어빵 자리
        val fw = ps.width * 0.84f
        val fl = Offset(W / 2 - fw / 2, pl.y + ps.height / 2 - fw * 0.3f)
        val s = fw / Fish.W
        withTransform({ translate(fl.x, fl.y); scale(s, s, Offset.Zero) }) {
            drawPath(Fish.path, Color(0xFF1C1C21))
            drawPath(Fish.path, Color(0xFF45454D), style = Stroke(5f))
            if (oiled) {
                drawPath(Fish.path, Color(0x22FFE9A0))
                drawPath(Path().apply { moveTo(40f, 36f); quadraticTo(90f, 22f, 150f, 40f) }, Color(0x55FFF3C4), style = Stroke(5f, cap = StrokeCap.Round))
                drawPath(Path().apply { moveTo(50f, 92f); quadraticTo(100f, 100f, 140f, 84f) }, Color(0x33FFF3C4), style = Stroke(4f, cap = StrokeCap.Round))
            }
        }
        val showCook = cook != null
        if (!showCook) {
            if (batter >= 1) {
                val k = if (batter == 1) 0.86f else 0.97f
                val bw = fw * k
                val bl = Offset(W / 2 - bw / 2, pl.y + ps.height / 2 - bw * 0.3f)
                withTransform({ translate(bl.x, bl.y); scale(bw / Fish.W, bw / Fish.W, Offset.Zero) }) {
                    drawPath(Fish.path, Brush.radialGradient(listOf(Color(0xFFFFF4D8), Color(0xFFF3DDA8)), Offset(90f, 50f), 120f), alpha = if (batter == 1) 0.85f else 1f)
                    drawPath(Path().apply { moveTo(50f, 40f); quadraticTo(90f, 30f, 130f, 42f) }, Color(0x66FFFFFF), style = Stroke(4f, cap = StrokeCap.Round))
                }
            }
            if (filling != null) {
                val c = Offset(W / 2 + fw * 0.02f, pl.y + ps.height / 2)
                val col = C.of(filling.argb)
                val r = fw * 0.07f
                for ((dx, dy) in listOf(0f to 0f, -1.1f to 0.3f, 1.1f to 0.2f, -0.5f to -0.7f, 0.6f to -0.6f, 0.1f to 0.9f)) drawCircle(col, r, c + Offset(dx * r, dy * r))
                drawCircle(Color(0x44FFFFFF), r * 0.4f, c + Offset(-r * 0.6f, -r * 0.5f))
            }
        } else {
            // 뒤집는 중: 가로로 접혔다 펴지는 모습
            val sx = abs(cos(flip * PI.toFloat())).coerceAtLeast(0.04f)
            withTransform({ scale(sx, 1f, Offset(W / 2, H / 2)); translate(0f, -sin(flip * PI.toFloat()) * H * 0.18f) }) {
                drawFish(fl + Offset(fw * 0.015f, fw * 0.009f), fw * 0.97f, cook!!)
            }
            // 닫은 뚜껑 (빵 색이 비쳐 보이게 반투명)
            if (closed) {
                drawRoundRect(Color(0x99303036), pl, ps, CornerRadius(W * 0.06f))
                drawRoundRect(Color(0x55FFFFFF), pl + Offset(6f, 6f), Size(ps.width - 12f, ps.height - 12f), CornerRadius(W * 0.05f), style = Stroke(2f * density))
                drawRoundRect(Color(0xFF2A2A30), Offset(W * 0.44f, pl.y - H * 0.06f), Size(W * 0.12f, H * 0.1f), CornerRadius(H * 0.03f))
            }
            if (bagged) {
                val bw = W * 0.34f; val bh = H * 0.5f; val bx = W / 2 - bw / 2; val by = pl.y + ps.height * 0.25f
                drawPath(Path().apply { moveTo(bx, by); lineTo(bx + bw, by); lineTo(bx + bw * 1.06f, by + bh); lineTo(bx - bw * 0.06f, by + bh); close() },
                    Brush.verticalGradient(listOf(Color(0xFFE2B880), Color(0xFFC08B52)), by, by + bh))
                drawFish(Offset(bx + bw * 0.1f, by - bw * 0.28f), bw * 0.8f, cook!!)
                drawRect(Color(0xFFEB5043), Offset(bx, by + bh * 0.42f), Size(bw * 1.02f, bh * 0.14f))
            }
            // 김
            if (cook!! > 0.25f) for (j in 0 until 5) {
                val ph = ((t * 0.5f + j / 5f) % 1f)
                val p = Offset(W * (0.3f + j * 0.1f) + sin(t * 2 + j) * W * 0.02f, pl.y + ps.height * 0.3f - ph * H * 0.3f)
                drawCircle(Color.White.copy(alpha = 0.35f * (1 - ph) * (cook / 1.2f).coerceAtMost(1f)), W * (0.02f + ph * 0.03f), p)
            }
        }
        if (lid > 0f) drawLid(pl, ps, W, H, lid, t)
    }
}

/** 무쇠 뚜껑: 위에서 내려와 덮인다. 덮인 동안 틈으로 김이 샌다 */
private fun DrawScope.drawLid(pl: Offset, ps: Size, W: Float, H: Float, lid: Float, t: Float) {
    val k = lid.coerceIn(0f, 1f)
    val dy = -(1f - k) * H * 0.55f
    val o = pl + Offset(-W * 0.015f, dy - H * 0.01f)
    val sz = Size(ps.width + W * 0.03f, ps.height + H * 0.02f)
    val a = (k * 1.6f).coerceAtMost(1f)
    drawRoundRect(Color(0x55000000).copy(alpha = 0.33f * a), o + Offset(0f, H * 0.03f), sz, CornerRadius(W * 0.065f))
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF6A6A74), Color(0xFF3A3A42), Color(0xFF26262C)), o, o + Offset(sz.width, sz.height)), o, sz, CornerRadius(W * 0.065f), alpha = a)
    drawRoundRect(Color(0x40FFFFFF), o + Offset(4f, 4f), Size(sz.width - 8f, sz.height - 8f), CornerRadius(W * 0.06f), style = Stroke(2.5f * density), alpha = a)
    // 뚜껑에 새긴 붕어빵 무늬
    val fw = sz.width * 0.62f
    val fl = Offset(o.x + sz.width / 2 - fw / 2, o.y + sz.height / 2 - fw * 0.3f)
    withTransform({ translate(fl.x, fl.y); scale(fw / Fish.W, fw / Fish.W, Offset.Zero) }) {
        drawPath(Fish.path, Color(0x33000000).copy(alpha = 0.2f * a), style = Stroke(9f))
        drawPath(Fish.path, Color(0x22FFFFFF).copy(alpha = 0.13f * a), style = Stroke(3f))
    }
    // 동그란 손잡이 (나무 꼭지)
    val kc = Offset(W / 2, o.y + sz.height * 0.5f); val kr = minOf(W, H) * 0.075f
    drawCircle(Color(0x55000000).copy(alpha = 0.35f * a), kr * 1.15f, kc + Offset(kr * 0.15f, kr * 0.25f))
    drawCircle(Color(0xFF2A2A30).copy(alpha = a), kr * 1.12f, kc)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFE2AE74), Color(0xFFB57A43), Color(0xFF8A5530)), kc - Offset(kr * 0.35f, kr * 0.35f), kr * 1.4f), kr * 0.9f, kc, alpha = a)
    drawCircle(Color(0x66FFFFFF).copy(alpha = 0.4f * a), kr * 0.3f, kc - Offset(kr * 0.32f, kr * 0.32f))
    // 틈으로 새는 김
    if (k >= 1f) for (j in 0 until 4) {
        val ph = ((t * 0.45f + j / 4f) % 1f)
        val x = o.x + sz.width * (0.15f + j * 0.23f) + sin(t * 1.7f + j * 2f) * W * 0.015f
        drawCircle(Color.White.copy(alpha = 0.28f * (1 - ph)), W * (0.018f + ph * 0.03f), Offset(x, o.y - ph * H * 0.16f))
    }
}

/** 축하 색종이 (p: 0→1 진행) */
fun DrawScope.drawConfetti(p: Float, seed: Int = 1) {
    if (p <= 0f || p >= 1f) return
    val r = Random(seed)
    val cols = listOf(Color(0xFFFF6B6B), Color(0xFFFFC94A), Color(0xFF6BD68A), Color(0xFF6BB8FF), Color(0xFFC08BFF), Color(0xFFFF8FB8))
    repeat(80) {
        val x0 = r.nextFloat() * size.width
        val vy = 0.55f + r.nextFloat() * 0.6f
        val y = -size.height * 0.1f + p * size.height * 1.2f * vy - r.nextFloat() * size.height * 0.25f
        val x = x0 + sin(p * 9f + it) * size.width * 0.04f
        val rot = p * 720f * (if (it % 2 == 0) 1 else -1) + it * 30
        val c = cols[it % cols.size].copy(alpha = (1f - p).coerceIn(0f, 1f) * 1.4f.coerceAtMost(1f))
        withTransform({ rotate(rot, Offset(x, y)) }) {
            if (it % 3 == 0) drawCircle(c, 5f * density, Offset(x, y))
            else drawRect(c, Offset(x - 5f * density, y - 3f * density), Size(10f * density, 6f * density))
        }
    }
}

/** 반짝 터짐 (맞았을 때) */
fun DrawScope.drawSparkle(center: Offset, p: Float, color: Color = Color(0xFFFFD34D), r: Float = 60f) {
    if (p <= 0f || p >= 1f) return
    val a = 1f - p
    for (k in 0 until 10) {
        val ang = k * PI.toFloat() / 5
        val d0 = r * (0.3f + p * 0.7f); val d1 = d0 + r * 0.35f * a
        drawLine(color.copy(alpha = a), center + Offset(cos(ang), sin(ang)) * d0, center + Offset(cos(ang), sin(ang)) * d1, 4f * density * a + 1f, StrokeCap.Round)
    }
}

/**
 * 가게 안 계산대 앞 (손님 인사·주문 받기): 따뜻한 벽, 눈 오는 밤 창문과 커튼, 손님 앞 계산대.
 * content는 벽과 계산대 사이에 그려진다 (손님은 계산대 뒤에 선다).
 */
@Composable
fun CounterStage(modifier: Modifier, windowLeft: Boolean = true, window: Boolean = true, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF3DD), Color(0xFFFFE1BC)))),
    ) {
        Canvas(androidx.compose.ui.Modifier.matchParentSize()) {
            val w = size.width; val h = size.height; val u = density
            // 벽 아랫단 나무 판자
            drawRect(Color(0x14A0601E), Offset(0f, h * 0.62f), Size(w, h * 0.38f))
            drawLine(Color(0x22A0601E), Offset(0f, h * 0.62f), Offset(w, h * 0.62f), 2f * u)
            // 창문
            if (window) {
            val ww = minOf(w * 0.3f, 130f * u); val wh = minOf(h * 0.34f, 110f * u)
            val wx = if (windowLeft) w * 0.06f else w * 0.94f - ww; val wy = h * 0.07f
            drawRoundRect(Color(0x33000000), Offset(wx + 3f * u, wy + 4f * u), Size(ww, wh), CornerRadius(10f * u))
            drawRoundRect(Color(0xFFB98A5A), Offset(wx - 5f * u, wy - 5f * u), Size(ww + 10f * u, wh + 10f * u), CornerRadius(12f * u))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF233071), Color(0xFF4B3C86), Color(0xFF7C5A92)), wy, wy + wh), Offset(wx, wy), Size(ww, wh), CornerRadius(7f * u))
            val r = Random(7)
            repeat(14) { drawCircle(Color.White.copy(alpha = 0.5f + r.nextFloat() * 0.5f), (0.8f + r.nextFloat() * 1.4f) * u, Offset(wx + r.nextFloat() * ww, wy + r.nextFloat() * wh)) }
            drawCircle(Color(0xFFFFF2C0), wh * 0.12f, Offset(wx + ww * 0.74f, wy + wh * 0.24f))
            drawCircle(Color(0xFF3B3A82), wh * 0.11f, Offset(wx + ww * 0.78f, wy + wh * 0.21f))
            // 눈 덮인 지붕들
            drawRoundRect(Color(0xFF2C2858), Offset(wx, wy + wh * 0.7f), Size(ww, wh * 0.3f), CornerRadius(4f * u))
            for (k in 0 until 3) drawRect(Color(0xFFFFD873).copy(alpha = 0.8f), Offset(wx + ww * (0.12f + k * 0.3f), wy + wh * 0.8f), Size(ww * 0.08f, wh * 0.08f))
            drawLine(Color(0xFFB98A5A), Offset(wx + ww / 2, wy), Offset(wx + ww / 2, wy + wh), 5f * u)
            drawLine(Color(0xFFB98A5A), Offset(wx, wy + wh / 2), Offset(wx + ww, wy + wh / 2), 5f * u)
            // 창턱
            drawRoundRect(Color(0xFF9E6E40), Offset(wx - 9f * u, wy + wh + 3f * u), Size(ww + 18f * u, 7f * u), CornerRadius(3f * u))
            // 커튼 (양쪽으로 묶은)
            for (sx in listOf(-1f, 1f)) {
                val cx = if (sx < 0) wx - 6f * u else wx + ww + 6f * u
                val curtain = Path().apply {
                    moveTo(cx, wy - 8f * u)
                    lineTo(cx - sx * ww * 0.24f, wy - 8f * u)
                    quadraticTo(cx - sx * ww * 0.12f, wy + wh * 0.45f, cx - sx * ww * 0.04f, wy + wh * 0.62f)
                    quadraticTo(cx - sx * ww * 0.12f, wy + wh * 0.85f, cx - sx * ww * 0.08f, wy + wh + 2f * u)
                    lineTo(cx + sx * 4f * u, wy + wh + 2f * u)
                    close()
                }
                drawPath(curtain, Brush.horizontalGradient(listOf(Color(0xFFE8574B), Color(0xFFC63A31)), cx - ww * 0.24f, cx + ww * 0.24f))
                drawCircle(Color(0xFFFFD34D), 3.2f * u, Offset(cx - sx * ww * 0.06f, wy + wh * 0.62f))
            }
            drawRoundRect(Color(0xFF8A5A30), Offset(wx - ww * 0.3f, wy - 11f * u), Size(ww * 1.6f, 4f * u), CornerRadius(2f * u))
            }
            // 천장 등의 따뜻한 빛
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFF6D0), Color.Transparent), Offset(w * 0.5f, 0f), w * 0.6f), w * 0.6f, Offset(w * 0.5f, 0f))
        }
        content()
        // 계산대 (손님 앞)
        Canvas(androidx.compose.ui.Modifier.fillMaxWidth().height(34.dp).align(androidx.compose.ui.Alignment.BottomCenter)) {
            val w = size.width; val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFFDDA56B), Color(0xFFB97B45))), Offset.Zero, size)
            drawRect(Color(0x55FFFFFF), Offset.Zero, Size(w, 3.dp.toPx()))
            drawRect(Brush.verticalGradient(listOf(Color(0x33000000), Color.Transparent), 0f, 6.dp.toPx()), Offset(0f, 3.dp.toPx()), Size(w, 6.dp.toPx()))
            for (k in 1..3) drawLine(Color(0x22000000), Offset(0f, h * k / 4f), Offset(w, h * k / 4f + 2f), 1.5f)
        }
    }
}
