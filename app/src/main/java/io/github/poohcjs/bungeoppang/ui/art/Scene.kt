package io.github.poohcjs.bungeoppang.ui.art

import androidx.compose.foundation.Canvas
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
    else -> Color(0xFFEB5043)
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
        // 달
        val moon = Offset(W * 0.88f, H * 0.165f)
        drawCircle(Brush.radialGradient(listOf(Color(0x55FFF3C4), Color.Transparent), moon, W * 0.16f), W * 0.16f, moon)
        drawCircle(Color(0xFFFFF4CF), W * 0.05f, moon)
        drawCircle(Color(0x18B08A3A), W * 0.011f, moon + Offset(-W * 0.016f, -W * 0.01f))
        drawCircle(Color(0x18B08A3A), W * 0.007f, moon + Offset(W * 0.016f, W * 0.014f))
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
        stall(W, H, t, awning, lights, tm, keeper, keeperFace, hat, lift, snowGround)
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
    val ac = awningColor(awning)
    val aw = sw * 1.1f
    val ax = (W - aw) / 2
    val stripes = 8
    val top = Path().apply { moveTo(sx + sw * 0.02f, awnTop); lineTo(sx + sw * 0.98f, awnTop); lineTo(ax + aw, awnBot); lineTo(ax, awnBot); close() }
    clipPath(top) {
        for (k in 0 until stripes) {
            val x0 = ax + aw * k / stripes
            drawRect(if (k % 2 == 0) ac else Color(0xFFFFF6E8), Offset(x0 - aw * 0.05f, awnTop), Size(aw / stripes + aw * 0.1f, awnBot - awnTop))
        }
        drawRect(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x22000000)), awnTop, awnBot), Offset(ax, awnTop), Size(aw, awnBot - awnTop))
    }
    // 물결 끝단
    val sc = aw / stripes
    for (k in 0 until stripes) {
        val c = Offset(ax + sc * (k + 0.5f), awnBot)
        drawArc(if (k % 2 == 0) ac else Color(0xFFFFF6E8), 0f, 180f, true, c - Offset(sc / 2, sc * 0.42f), Size(sc, sc * 0.84f))
    }
    drawLine(Color(0x22000000), Offset(ax, awnBot), Offset(ax + aw, awnBot), 1f * density)
    if (snowCap) {
        val y = awnTop
        drawRoundRect(Color(0xFFF7F9FF), Offset(sx + sw * 0.01f, y - H * 0.008f), Size(sw * 0.98f, H * 0.014f), CornerRadius(H * 0.007f))
        for (k in 0 until 9) drawCircle(Color(0xFFF7F9FF), H * (0.008f + (k % 3) * 0.003f), Offset(sx + sw * (0.06f + k * 0.11f), y - H * 0.006f))
        drawRoundRect(Color(0x33A9B4D8), Offset(sx + sw * 0.01f, y + H * 0.003f), Size(sw * 0.98f, H * 0.003f), CornerRadius(H * 0.002f))
    }
    // 전구
    if (lights != "lights:none" && lights.isNotEmpty()) {
        val rainbow = listOf(Color(0xFFFF6B6B), Color(0xFFFFC94A), Color(0xFF6BD68A), Color(0xFF6BB8FF), Color(0xFFC08BFF))
        for (k in 0..stripes * 2) {
            val x = ax + aw * k / (stripes * 2f)
            val y = awnBot + sc * 0.42f + sin(k * PI.toFloat() / 2) * H * 0.006f + H * 0.008f
            val on = 0.55f + 0.45f * (0.5f + 0.5f * sin(t * 3f + k * 1.3f))
            val col = if (lights == "lights:rainbow") rainbow[k % rainbow.size] else Color(0xFFFFE08A)
            drawCircle(col.copy(alpha = 0.35f * on), W * 0.022f, Offset(x, y))
            drawCircle(lerp(col, Color.White, 0.3f * on), W * 0.009f, Offset(x, y))
        }
    }
    // ── 간판 ──
    val signW = W * 0.62f; val signH = H * 0.08f
    val signL = Offset((W - signW) / 2, awnTop - signH - H * 0.006f)
    drawRoundRect(Color(0x55000000), signL + Offset(0f, 4f), Size(signW, signH), CornerRadius(signH * 0.35f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9C5B2E), Color(0xFF6E3C1C)), signL.y, signL.y + signH), signL, Size(signW, signH), CornerRadius(signH * 0.35f))
    drawRoundRect(Color(0xFFFFD27A), signL + Offset(5f, 5f), Size(signW - 10f, signH - 10f), CornerRadius(signH * 0.3f), style = Stroke(2.2f * density))
    val title = TextStyle(fontFamily = Jua, fontSize = (signH * 0.5f / density).sp, color = Color(0xFFFFF1C9))
    val tl = tm.measure("붕어빵", title)
    val tp = Offset(signL.x + (signW - tl.size.width) / 2, signL.y + (signH - tl.size.height) / 2)
    drawText(tm.measure("붕어빵", title.copy(color = Color(0xFF3A1E0C))), topLeft = tp + Offset(0f, 3f))
    drawText(tl, topLeft = tp)
    if (snowCap) {
        drawRoundRect(Color(0xFFF7F9FF), Offset(signL.x + signW * 0.04f, signL.y - H * 0.007f), Size(signW * 0.92f, H * 0.012f), CornerRadius(H * 0.006f))
        for (k in 0 until 6) drawCircle(Color(0xFFF7F9FF), H * (0.007f + (k % 2) * 0.003f), Offset(signL.x + signW * (0.1f + k * 0.16f), signL.y - H * 0.005f))
    }
    val sfw = signH * 0.95f
    drawFish(Offset(signL.x + signW * 0.05f, signL.y + signH / 2 - sfw * 0.3f), sfw, 1f, flip = true)
    drawFish(Offset(signL.x + signW * 0.95f - sfw, signL.y + signH / 2 - sfw * 0.3f), sfw, 1f)
    // 간판 줄
    drawLine(C.WoodDeep, Offset(signL.x + signW * 0.2f, signL.y + signH), Offset(signL.x + signW * 0.2f, awnTop), 2f * density)
    drawLine(C.WoodDeep, Offset(signL.x + signW * 0.8f, signL.y + signH), Offset(signL.x + signW * 0.8f, awnTop), 2f * density)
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
        // 불꽃 (굽는 중)
        if (heat) for (k in 0 until 7) {
            val x = W * (0.2f + k * 0.1f)
            val fh = H * (0.08f + 0.03f * sin(t * 9f + k * 1.7f))
            drawPath(Path().apply { moveTo(x - W * 0.025f, H * 0.93f); quadraticTo(x, H * 0.93f - fh * 2.2f, x + W * 0.025f, H * 0.93f); close() },
                Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFFF8A3D), Color(0xFF3D7BFF)), H * 0.93f - fh * 2, H * 0.93f))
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
    // 손잡이
    val hw = W * 0.2f; val hx = W / 2 - hw / 2; val hy = o.y + sz.height * 0.5f - H * 0.05f
    for (px in listOf(hx + hw * 0.08f, hx + hw * 0.92f)) drawCircle(Color(0xFF1E1E23).copy(alpha = a), H * 0.035f, Offset(px, hy + H * 0.05f))
    drawRoundRect(Color(0x55000000).copy(alpha = 0.33f * a), Offset(hx, hy + H * 0.02f), Size(hw, H * 0.1f), CornerRadius(H * 0.05f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD9A066), Color(0xFF9A5E30)), hy, hy + H * 0.1f), Offset(hx, hy), Size(hw, H * 0.1f), CornerRadius(H * 0.05f), alpha = a)
    drawRoundRect(Color(0x55FFFFFF), Offset(hx + hw * 0.12f, hy + H * 0.015f), Size(hw * 0.76f, H * 0.025f), CornerRadius(H * 0.02f), alpha = a)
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
