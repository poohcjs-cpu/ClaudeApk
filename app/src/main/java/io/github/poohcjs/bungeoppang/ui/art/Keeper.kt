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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import io.github.poohcjs.bungeoppang.game.Keeper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * 가게 주인 캐릭터 (남자아이·여자아이·고양이·곰·토끼·펭귄).
 * 100×110 칸에 그린다: 가운데 아래가 기준점. 앞치마에 붕어빵 무늬.
 */

private fun Color.dk(f: Float = 0.72f) = Color(red * f, green * f, blue * f, alpha)
private fun Color.lt(f: Float = 0.3f) = lerp(this, Color.White, f)

private data class KLook(val skin: Color, val sweater: Color, val hair: Color?)

private fun klook(k: Keeper) = when (k) {
    Keeper.BOY -> KLook(Color(0xFFFFD9BE), Color(0xFF4C7BD9), Color(0xFF4A2E22))
    Keeper.GIRL -> KLook(Color(0xFFFFDCC4), Color(0xFFFF7FA6), Color(0xFF5A3424))
    Keeper.CAT -> KLook(Color(0xFFF7B867), Color(0xFF6D8BD8), null)
    Keeper.BEAR -> KLook(Color(0xFFB07A48), Color(0xFFE8604A), null)
    Keeper.RABBIT -> KLook(Color(0xFFFAF6F7), Color(0xFF9B6CF0), null)
    Keeper.PENGUIN -> KLook(Color(0xFF2F3650), Color(0xFF2FBF8F), null)
}

/** 가게 주인 그리기: bottomCenter 기준, 높이 h */
fun DrawScope.drawKeeper(k: Keeper, bottomCenter: Offset, h: Float, face: Face = Face.HAPPY, hat: String = "", alpha: Float = 1f) {
    val s = h / 110f
    withTransform({ translate(bottomCenter.x - 50f * s, bottomCenter.y - 110f * s); scale(s, s, Offset.Zero) }) {
        val L = klook(k)
        // 긴 머리는 목·어깨 뒤로 내려온다 (몸보다 먼저)
        if (k == Keeper.GIRL) girlBackHair(L.hair!!)
        body(k, L)
        // 머리 뒤쪽 (귀)
        when (k) {
            Keeper.RABBIT -> rabbitEars(L.skin)
            Keeper.CAT -> catEars(L.skin)
            Keeper.BEAR -> bearEars(L.skin)
            else -> {}
        }
        head(k, L)
        when (k) {
            Keeper.BOY -> boyHair(L.hair!!)
            Keeper.GIRL -> girlFrontHair(L.hair!!)
            else -> {}
        }
        faceFeatures(k, L, face)
        keeperHat(k, hat)
        extras(face)
    }
}

/** 몸: 손님들과 같은 둥근 어깨 · 짧은 팔 · 가슴받이 앞치마 · 신발 (머리 아래 100×110 칸) */
private fun DrawScope.body(k: Keeper, L: KLook) {
    val sw = L.sweater
    val human = k == Keeper.BOY || k == Keeper.GIRL
    // 신발
    for (x in listOf(40f, 60f)) {
        drawOval(Color(0xFF5A4636), Offset(x - 9.5f, 102.5f), Size(19f, 7.5f))
        drawOval(Color(0x40FFFFFF), Offset(x - 6f, 103.5f), Size(9f, 2.2f))
    }
    // 목 (깃 위로 조금만 보인다)
    val nw = if (human) 13f else 18f
    drawRoundRect(L.skin, Offset(50f - nw / 2, 60f), Size(nw, 14f), CornerRadius(6f))
    drawRoundRect(Brush.verticalGradient(listOf(L.skin.dk(if (k == Keeper.PENGUIN) 0.5f else 0.72f), L.skin.copy(alpha = 0f)), 66f, 72f), Offset(50f - nw / 2, 62f), Size(nw, 12f), CornerRadius(6f))
    // 스웨터: 목에서 둥글게 내려오는 어깨, 둥근 깃
    val torso = Path().apply {
        moveTo(38.5f, 67.5f)
        cubicTo(27.5f, 68.5f, 20.5f, 75.5f, 19.5f, 86f)
        lineTo(18.5f, 100f); quadraticTo(18.5f, 104.5f, 23f, 104.5f)
        lineTo(77f, 104.5f); quadraticTo(81.5f, 104.5f, 81.5f, 100f)
        lineTo(80.5f, 86f)
        cubicTo(79.5f, 75.5f, 72.5f, 68.5f, 61.5f, 67.5f)
        quadraticTo(50f, 74.5f, 38.5f, 67.5f); close()
    }
    drawPath(torso, Brush.verticalGradient(listOf(sw.lt(0.16f), sw, sw.dk(0.86f)), 68f, 105f))
    drawPath(torso, sw.dk(0.68f), style = Stroke(1.4f))
    val collar = Path().apply { moveTo(38f, 67.8f); quadraticTo(50f, 75.5f, 62f, 67.8f) }
    drawPath(collar, sw.lt(0.24f), style = Stroke(3.2f, cap = StrokeCap.Round))
    drawPath(collar, sw.dk(0.7f), style = Stroke(0.8f, cap = StrokeCap.Round))
    // 앞치마: 목에 거는 가슴받이 + 허리끈 + 치마
    val apron = Path().apply {
        moveTo(38.5f, 76.5f); lineTo(61.5f, 76.5f); lineTo(63.5f, 90f)
        lineTo(68.5f, 104.5f); lineTo(31.5f, 104.5f); lineTo(36.5f, 90f); close()
    }
    drawPath(apron, Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFF0E2C8)), 76f, 105f))
    drawPath(apron, Color(0x40A0601E), style = Stroke(1.2f))
    drawLine(Color(0xFFEADBC0), Offset(39.5f, 77f), Offset(42f, 69.5f), 2.4f, StrokeCap.Round)
    drawLine(Color(0xFFEADBC0), Offset(60.5f, 77f), Offset(58f, 69.5f), 2.4f, StrokeCap.Round)
    drawLine(Color(0xFFE6D2B0), Offset(36f, 90.5f), Offset(64f, 90.5f), 2.2f)
    drawFish(Offset(41f, 78.5f), 18f, 1f)
    drawRoundRect(Color(0x26A0601E), Offset(40f, 94f), Size(20f, 7f), CornerRadius(2.5f), style = Stroke(1.1f))
    // 팔: 어깨에서 옆구리로 살짝 굽어 내려온다 (손님과 같은 모양)
    val handCol = if (k == Keeper.PENGUIN) Color(0xFF2F3650) else L.skin
    for (sx in listOf(-1f, 1f)) {
        val sh = Offset(50f + sx * 21.5f, 75.5f)
        val hand = Offset(50f + sx * 23f, 96.5f)
        val d = hand - sh; val len = d.getDistance()
        val n = Offset(-d.y / len, d.x / len).let { if (it.x * sx < 0) -it else it }
        val ctrl = (sh + hand) / 2f + n * (len * 0.17f)
        val wrist = hand - d / len * 3.4f
        val arm = Path().apply { moveTo(sh.x, sh.y); quadraticTo(ctrl.x, ctrl.y, wrist.x, wrist.y) }
        drawPath(arm, sw.dk(0.66f), style = Stroke(13.2f, cap = StrokeCap.Round))
        drawPath(arm, sw.dk(0.95f), style = Stroke(10.8f, cap = StrokeCap.Round))
        drawPath(arm, Color(0x22FFFFFF), style = Stroke(3.2f, cap = StrokeCap.Round))
        drawCircle(sw.lt(0.28f), 5.9f, wrist)
        drawCircle(sw.dk(0.66f), 5.9f, wrist, style = Stroke(1.1f))
        drawCircle(Brush.radialGradient(listOf(handCol.lt(0.3f), handCol), hand - Offset(1.5f, 1.5f), 6.5f), 5.3f, hand)
        drawCircle(handCol.dk(0.68f), 5.3f, hand, style = Stroke(1.1f))
    }
}

private fun DrawScope.head(k: Keeper, L: KLook) {
    val c = Offset(50f, 42f)
    val base = L.skin
    // 귀 (사람)
    if (k == Keeper.BOY || k == Keeper.GIRL) for (sx in listOf(-1f, 1f)) {
        drawOval(base, Offset(50f + sx * 27f - 4.5f, 40f), Size(9f, 12f))
        drawOval(base.dk(0.86f), Offset(50f + sx * 27f - 2f, 43f), Size(4f, 6f))
    }
    val rx = if (k == Keeper.PENGUIN) 28f else 27.5f
    val ry = 26.5f
    drawOval(Brush.radialGradient(listOf(base.lt(0.35f), base, base.dk(0.9f)), Offset(40f, 30f), 40f), Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2))
    drawOval(base.dk(if (k == Keeper.PENGUIN) 0.6f else 0.72f), Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2), style = Stroke(1.6f))
    // 동물 얼굴 바탕
    when (k) {
        Keeper.PENGUIN -> drawPath(Path().apply {
            moveTo(50f, 34f); cubicTo(38f, 20f, 23f, 34f, 27f, 50f); cubicTo(31f, 66f, 69f, 66f, 73f, 50f); cubicTo(77f, 34f, 62f, 20f, 50f, 34f)
        }, Brush.verticalGradient(listOf(Color.White, Color(0xFFE9ECF4)), 28f, 64f))
        Keeper.BEAR -> drawOval(Color(0xFFE6C49B), Offset(38f, 47f), Size(24f, 17f))
        Keeper.CAT -> {
            drawOval(Color(0xFFFFF1DE), Offset(37f, 48f), Size(26f, 15f))
            for (x in listOf(44f, 50f, 56f)) drawLine(Color(0x66C77A2A), Offset(x, 17f), Offset(x + (x - 50f) * 0.2f, 25f), 2.4f, StrokeCap.Round)
        }
        Keeper.RABBIT -> drawOval(Color(0xFFFFEFF3), Offset(38f, 48f), Size(24f, 14f))
        else -> {}
    }
}

private fun DrawScope.boyHair(hair: Color) {
    hairShadow()
    val p = Path().apply {
        moveTo(22f, 45f); quadraticTo(17f, 13f, 50f, 12f); quadraticTo(83f, 13f, 78f, 45f)
        lineTo(74.5f, 36f); lineTo(69f, 29f); lineTo(63f, 35f); lineTo(56f, 26f); lineTo(49f, 34f); lineTo(41f, 27f); lineTo(35f, 35f); lineTo(29f, 30f); lineTo(25.5f, 39f); close()
    }
    drawPath(p, Brush.verticalGradient(listOf(hair.lt(0.18f), hair, hair.dk(0.85f)), 12f, 45f))
    drawPath(p, hair.dk(0.65f), style = Stroke(1.5f, join = StrokeJoin.Round))
    drawPath(Path().apply { moveTo(30f, 19f); quadraticTo(46f, 11f, 64f, 16f) }, hair.lt(0.45f).copy(alpha = 0.7f), style = Stroke(3f, cap = StrokeCap.Round))
    // 삐죽 머리카락
    drawPath(Path().apply { moveTo(48f, 13f); quadraticTo(50f, 5f, 57f, 6f); quadraticTo(53f, 9f, 54f, 13f) }, hair)
}

/** 앞머리가 이마에 드리우는 옅은 그림자 */
private fun DrawScope.hairShadow() {
    drawPath(Path().apply { moveTo(26f, 40f); quadraticTo(36f, 33f, 50f, 36f); quadraticTo(64f, 33f, 75f, 40f); lineTo(75f, 34f); lineTo(26f, 34f); close() }, Color(0x22000000))
}

private fun DrawScope.girlBackHair(hair: Color) {
    val back = Path().apply {
        moveTo(21f, 40f); quadraticTo(18f, 66f, 26f, 74f); lineTo(74f, 74f); quadraticTo(82f, 66f, 79f, 40f); close()
    }
    drawPath(back, Brush.verticalGradient(listOf(hair, hair.dk(0.8f)), 40f, 74f))
    // 양갈래
    for (sx in listOf(-1f, 1f)) {
        val c = Offset(50f + sx * 36f, 60f)
        drawOval(Brush.verticalGradient(listOf(hair.lt(0.1f), hair.dk(0.8f)), c.y - 14f, c.y + 14f), Offset(c.x - 8f, c.y - 13f), Size(16f, 27f))
        drawCircle(Color(0xFFFF5A7A), 3.6f, Offset(50f + sx * 30f, 49f))
        drawCircle(Color(0x88FFFFFF), 1.2f, Offset(50f + sx * 30f - 1f, 48f))
    }
}

private fun DrawScope.girlFrontHair(hair: Color) {
    hairShadow()
    val p = Path().apply {
        moveTo(22f, 47f); quadraticTo(17f, 12f, 50f, 11f); quadraticTo(83f, 12f, 79f, 47f)
        lineTo(76f, 37f); quadraticTo(68f, 25f, 54f, 30f); quadraticTo(45f, 22f, 31f, 32f); lineTo(25f, 42f); close()
    }
    drawPath(p, Brush.verticalGradient(listOf(hair.lt(0.2f), hair, hair.dk(0.86f)), 11f, 47f))
    drawPath(p, hair.dk(0.65f), style = Stroke(1.5f, join = StrokeJoin.Round))
    drawPath(Path().apply { moveTo(30f, 19f); quadraticTo(46f, 10f, 64f, 15f) }, hair.lt(0.45f).copy(alpha = 0.7f), style = Stroke(3f, cap = StrokeCap.Round))
}

private fun DrawScope.catEars(fur: Color) {
    for (sx in listOf(-1f, 1f)) {
        val p = Path().apply { moveTo(50f + sx * 24f, 30f); lineTo(50f + sx * 27f, 6f); lineTo(50f + sx * 9f, 19f); close() }
        drawPath(p, fur); drawPath(p, fur.dk(0.72f), style = Stroke(1.5f, join = StrokeJoin.Round))
        drawPath(Path().apply { moveTo(50f + sx * 22f, 27f); lineTo(50f + sx * 24.5f, 12f); lineTo(50f + sx * 13f, 20f); close() }, Color(0xFFFFB3BF))
    }
}

private fun DrawScope.bearEars(fur: Color) {
    for (sx in listOf(-1f, 1f)) {
        val c = Offset(50f + sx * 21f, 19f)
        drawCircle(fur, 9.5f, c); drawCircle(fur.dk(0.72f), 9.5f, c, style = Stroke(1.5f))
        drawCircle(Color(0xFFE6C49B), 5f, c)
    }
}

private fun DrawScope.rabbitEars(fur: Color) {
    for (sx in listOf(-1f, 1f)) {
        withTransform({ rotate(sx * 9f, Offset(50f + sx * 12f, 22f)) }) {
            drawOval(fur, Offset(50f + sx * 12f - 8f, -20f), Size(16f, 46f))
            drawOval(fur.dk(0.8f), Offset(50f + sx * 12f - 8f, -20f), Size(16f, 46f), style = Stroke(1.4f))
            drawOval(Brush.verticalGradient(listOf(Color(0xFFFFC2D1), Color(0xFFFF9FB6)), -14f, 20f), Offset(50f + sx * 12f - 4.5f, -14f), Size(9f, 34f))
        }
    }
}

private fun DrawScope.faceFeatures(k: Keeper, L: KLook, face: Face) {
    val ink = Color(0xFF2B1A10)
    val human = k == Keeper.BOY || k == Keeper.GIRL
    val ey = 44f
    val eyeColor = if (k == Keeper.PENGUIN) Color(0xFF1C2030) else Color(0xFF3A2418)
    // 눈썹 (사람)
    if (human) {
        val bc = L.hair!!.dk(0.9f)
        val raise = when (face) { Face.WOW -> -3f; Face.THINK -> -1.5f; else -> 0f }
        drawPath(Path().apply { moveTo(34f, 35f + raise); quadraticTo(39f, 32f + raise, 44f, 34.5f + raise) }, bc, style = Stroke(2f, cap = StrokeCap.Round))
        drawPath(Path().apply { moveTo(56f, 34.5f + (if (face == Face.THINK) -2.5f else raise)); quadraticTo(61f, 32f + raise, 66f, 35f + raise) }, bc, style = Stroke(2f, cap = StrokeCap.Round))
    }
    when (face) {
        Face.CHEER -> for (x in listOf(39f, 61f)) drawPath(Path().apply { moveTo(x - 5.5f, ey + 2f); quadraticTo(x, ey - 5f, x + 5.5f, ey + 2f) }, eyeColor, style = Stroke(2.8f, cap = StrokeCap.Round))
        Face.SLEEPY -> for (x in listOf(39f, 61f)) drawPath(Path().apply { moveTo(x - 5f, ey); quadraticTo(x, ey + 3.5f, x + 5f, ey) }, eyeColor, style = Stroke(2.4f, cap = StrokeCap.Round))
        else -> for (x in listOf(39f, 61f)) {
            val big = if (face == Face.WOW) 1.15f else 1f
            val look = if (face == Face.THINK) Offset(1.2f, -1.5f) else Offset.Zero
            val rx = 5.8f * big; val ry = 7.2f * big
            if (face == Face.WOW) drawOval(Color.White, Offset(x - rx - 1f, ey - ry - 1f), Size(rx * 2 + 2f, ry * 2 + 2f))
            drawOval(Brush.verticalGradient(listOf(eyeColor, eyeColor.lt(0.25f)), ey - ry, ey + ry), Offset(x - rx + look.x, ey - ry + look.y), Size(rx * 2, ry * 2))
            // 눈 아래 반사빛 + 큰 빛 + 작은 빛 (반짝이는 눈)
            drawArc(eyeColor.lt(0.55f).copy(alpha = 0.7f), 20f, 140f, false, Offset(x - rx * 0.7f + look.x, ey + ry * 0.05f + look.y), Size(rx * 1.4f, ry * 0.8f), style = Stroke(1.4f, cap = StrokeCap.Round))
            drawCircle(Color.White, 2.7f * big, Offset(x - 1.8f + look.x, ey - 3f + look.y))
            drawCircle(Color.White.copy(alpha = 0.9f), 1.2f * big, Offset(x + 2.2f + look.x, ey + 2.6f + look.y))
            if (k == Keeper.GIRL) {
                val sx = if (x < 50f) -1f else 1f
                drawLine(eyeColor, Offset(x + sx * 4.5f, ey - 4.5f), Offset(x + sx * 7.5f, ey - 6.5f), 1.6f, StrokeCap.Round)
            }
        }
    }
    // 볼
    drawOval(Color(0x80FF8A9A), Offset(26f, 51f), Size(11f, 6.5f))
    drawOval(Color(0x80FF8A9A), Offset(63f, 51f), Size(11f, 6.5f))
    // 코·부리
    when (k) {
        Keeper.PENGUIN -> {
            drawPath(Path().apply { moveTo(44f, 50f); quadraticTo(50f, 46f, 56f, 50f); lineTo(50f, 56f); close() }, Brush.verticalGradient(listOf(Color(0xFFFFC14A), Color(0xFFFF8A2A)), 46f, 56f))
        }
        Keeper.CAT, Keeper.RABBIT -> drawPath(Path().apply { moveTo(47.5f, 50f); lineTo(52.5f, 50f); lineTo(50f, 53f); close() }, Color(0xFFFF7E95))
        Keeper.BEAR -> drawOval(Color(0xFF3A2418), Offset(46f, 49f), Size(8f, 5.5f))
        else -> drawPath(Path().apply { moveTo(49f, 50f); quadraticTo(51f, 52f, 49f, 53f) }, L.skin.dk(0.7f), style = Stroke(1.4f, cap = StrokeCap.Round))
    }
    // 입
    val my = if (k == Keeper.PENGUIN) 59f else 57f
    when (face) {
        Face.HAPPY -> {
            drawPath(Path().apply { moveTo(44.5f, my); quadraticTo(50f, my + 6f, 55.5f, my); quadraticTo(50f, my + 2f, 44.5f, my); close() }, Color(0xFF8A3030))
            drawPath(Path().apply { moveTo(44.5f, my); quadraticTo(50f, my + 6f, 55.5f, my) }, ink, style = Stroke(1.4f, cap = StrokeCap.Round))
        }
        Face.CHEER -> {
            val m = Path().apply { moveTo(43f, my - 1f); quadraticTo(50f, my + 11f, 57f, my - 1f); close() }
            drawPath(m, Color(0xFF8A2A2A))
            drawOval(Color(0xFFFF8A8A), Offset(46.5f, my + 3f), Size(7f, 4f))
            drawPath(m, ink, style = Stroke(1.3f, join = StrokeJoin.Round))
        }
        Face.WOW -> { drawOval(Color(0xFF8A2A2A), Offset(46.5f, my - 1f), Size(7f, 8f)); drawOval(ink, Offset(46.5f, my - 1f), Size(7f, 8f), style = Stroke(1.2f)) }
        Face.THINK -> drawPath(Path().apply { moveTo(45f, my + 1f); quadraticTo(48f, my - 1f, 51f, my + 1f); quadraticTo(54f, my + 3f, 56f, my) }, ink, style = Stroke(1.8f, cap = StrokeCap.Round))
        Face.SLEEPY -> drawOval(Color(0xFF8A3030), Offset(48f, my), Size(4f, 4f))
        Face.NONE -> {}
    }
    // 고양이 수염
    if (k == Keeper.CAT) for (sx in listOf(-1f, 1f)) {
        drawLine(Color(0x88573311), Offset(50f + sx * 11f, 52f), Offset(50f + sx * 25f, 49f), 1.1f)
        drawLine(Color(0x88573311), Offset(50f + sx * 11f, 55f), Offset(50f + sx * 25f, 56f), 1.1f)
    }
}

private fun DrawScope.extras(face: Face) {
    when (face) {
        Face.CHEER -> for ((x, y, r) in listOf(Triple(14f, 18f, 4.5f), Triple(86f, 24f, 3.5f), Triple(80f, 8f, 2.5f))) sparkle(Offset(x, y), r)
        Face.SLEEPY -> {
            drawPath(Path().apply { moveTo(74f, 10f); lineTo(82f, 10f); lineTo(74f, 18f); lineTo(82f, 18f) }, Color(0xFF6B8BD8), style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(Path().apply { moveTo(84f, 2f); lineTo(89f, 2f); lineTo(84f, 7f); lineTo(89f, 7f) }, Color(0xFF6B8BD8), style = Stroke(1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Face.THINK -> {
            drawCircle(Color(0xFFFFFFFF), 6.5f, Offset(85f, 14f))
            drawCircle(Color(0x33000000), 6.5f, Offset(85f, 14f), style = Stroke(1f))
            drawPath(Path().apply { moveTo(82.5f, 12f); quadraticTo(82.5f, 9f, 85f, 9f); quadraticTo(88f, 9f, 87.5f, 12f); quadraticTo(87f, 14f, 85f, 15f) }, Color(0xFF3D7BD9), style = Stroke(1.6f, cap = StrokeCap.Round))
            drawCircle(Color(0xFF3D7BD9), 0.9f, Offset(85f, 18f))
        }
        else -> {}
    }
}

private fun DrawScope.sparkle(c: Offset, r: Float) {
    val p = Path().apply {
        moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r); quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r)
    }
    drawPath(p, Color(0xFFFFD34D))
}

/** 모자 (가게 꾸미기): 머리 꼭대기에 */
private fun DrawScope.keeperHat(k: Keeper, hat: String) {
    val top = if (k == Keeper.RABBIT) 14f else 14f
    when (hat) {
        "hat:ribbon" -> {
            val c = Color(0xFFE84A5F); val cx = 69f; val cy = top + 4f
            drawPath(Path().apply { moveTo(cx, cy); lineTo(cx - 13f, cy - 9f); lineTo(cx - 12f, cy + 9f); close() }, c)
            drawPath(Path().apply { moveTo(cx, cy); lineTo(cx + 13f, cy - 9f); lineTo(cx + 12f, cy + 9f); close() }, c)
            drawCircle(Color(0xFFC2304A), 5f, Offset(cx, cy))
            drawCircle(Color.White.copy(alpha = 0.5f), 1.6f, Offset(cx - 1.6f, cy - 1.6f))
        }
        "hat:beanie" -> {
            val c = Color(0xFF4A7BD9)
            val p = Path().apply { moveTo(22f, 33f); cubicTo(20f, 4f, 80f, 4f, 78f, 33f); close() }
            drawPath(p, Brush.verticalGradient(listOf(c.lt(0.2f), c), 6f, 33f))
            for (x in listOf(34f, 44f, 56f, 66f)) drawLine(Color(0x22000000), Offset(x, 12f), Offset(x, 30f), 1.5f)
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE3E7F0)), 27f, 37f), Offset(19f, 27f), Size(62f, 10f), CornerRadius(5f))
            drawCircle(Color(0xFFF4F4F8), 7f, Offset(50f, 3f)); drawCircle(Color(0x22000000), 7f, Offset(50f, 3f), style = Stroke(1f))
        }
        "hat:chef" -> {
            val w = Color.White
            drawRoundRect(w, Offset(28f, 6f), Size(44f, 20f), CornerRadius(3f))
            drawCircle(w, 12f, Offset(33f, 2f)); drawCircle(w, 15f, Offset(50f, -4f)); drawCircle(w, 12f, Offset(67f, 2f))
            drawCircle(Color(0x14000000), 15f, Offset(50f, -4f), style = Stroke(1f))
            drawRoundRect(Color(0xFFEDEFF4), Offset(27f, 20f), Size(46f, 9f), CornerRadius(3f))
        }
        "hat:flower" -> {
            val c = Offset(69f, 21f)
            for (k in 0 until 2) drawOval(Color(0xFF5FB86B), Offset(c.x - 9f + k * 9f, c.y + 3f), Size(9f, 5f))
            for (k in 0 until 5) {
                val a = k * 2f * PI.toFloat() / 5f - PI.toFloat() / 2
                drawCircle(Color(0xFFFFD34D), 4.4f, c + angle(a * 180f / PI.toFloat()) * 4.6f)
                drawCircle(Color(0xFFF2B724), 4.4f, c + angle(a * 180f / PI.toFloat()) * 4.6f, style = Stroke(0.8f))
            }
            drawCircle(Color(0xFFFF8A3D), 3.2f, c)
            drawCircle(Color(0x88FFFFFF), 1.1f, c - Offset(1f, 1f))
        }
        "hat:starpin" -> {
            val c = Offset(69f, 21f)
            drawPath(io.github.poohcjs.bungeoppang.ui.starPath(c, 8f), Brush.radialGradient(listOf(Color(0xFFFFF3A8), Color(0xFFF5B92E)), c - Offset(2f, 2f), 10f))
            drawPath(io.github.poohcjs.bungeoppang.ui.starPath(c, 8f), Color(0xFFD08626), style = Stroke(1f, join = StrokeJoin.Round))
            sparkle(Offset(78f, 13f), 2.6f)
        }
        "hat:earmuff" -> {
            drawArc(Color(0xFFE8574B), 180f, 180f, false, Offset(22f, 12f), Size(56f, 60f), style = Stroke(4f, cap = StrokeCap.Round))
            for (x in listOf(22f, 78f)) {
                val c = Offset(x, 44f)
                drawCircle(Color(0xFFF7E3E3), 10f, c)
                for (k in 0 until 8) drawCircle(Color.White, 3.6f, c + angle(k * 45f) * 7f)
                drawCircle(Color(0xFFFFD6DE), 6f, c)
                drawCircle(Color(0x22000000), 10.5f, c, style = Stroke(0.8f))
            }
        }
        "hat:glasses", "hat:heartglass" -> {
            val heartStyle = hat == "hat:heartglass"
            val frame = if (heartStyle) Color(0xFFE84A8A) else Color(0xFF3A2A22)
            for (x in listOf(39f, 61f)) {
                if (heartStyle) {
                    val c = Offset(x, 45f)
                    heart(c, 8.5f, Color(0x99FF7FB4))
                    drawPath(Path().apply {
                        moveTo(c.x, c.y + 8.5f * 0.9f)
                        cubicTo(c.x - 8.5f * 1.6f, c.y - 8.5f * 0.2f, c.x - 8.5f * 0.6f, c.y - 8.5f * 1.3f, c.x, c.y - 8.5f * 0.4f)
                        cubicTo(c.x + 8.5f * 0.6f, c.y - 8.5f * 1.3f, c.x + 8.5f * 1.6f, c.y - 8.5f * 0.2f, c.x, c.y + 8.5f * 0.9f); close()
                    }, frame, style = Stroke(1.8f, join = StrokeJoin.Round))
                } else {
                    drawCircle(Color(0x22BFE6FF), 8.6f, Offset(x, 44f))
                    drawCircle(frame, 8.6f, Offset(x, 44f), style = Stroke(1.8f))
                    drawArc(Color(0x99FFFFFF), 200f, 60f, false, Offset(x - 6f, 38f), Size(12f, 12f), style = Stroke(1.4f, cap = StrokeCap.Round))
                }
            }
            drawLine(frame, Offset(47.5f, 43f), Offset(52.5f, 43f), 1.8f, StrokeCap.Round)
            drawLine(frame, Offset(30.4f, 42f), Offset(23.5f, 40f), 1.6f, StrokeCap.Round)
            drawLine(frame, Offset(69.6f, 42f), Offset(76.5f, 40f), 1.6f, StrokeCap.Round)
        }
        "hat:bowtie" -> {
            val c = Offset(50f, 74f); val col = Color(0xFFE84A5F)
            drawPath(Path().apply { moveTo(c.x, c.y); lineTo(c.x - 10f, c.y - 5.5f); quadraticTo(c.x - 12f, c.y, c.x - 10f, c.y + 5.5f); close() }, col)
            drawPath(Path().apply { moveTo(c.x, c.y); lineTo(c.x + 10f, c.y - 5.5f); quadraticTo(c.x + 12f, c.y, c.x + 10f, c.y + 5.5f); close() }, col)
            for (sx in listOf(-1f, 1f)) drawCircle(Color(0x66FFFFFF), 1.2f, c + Offset(sx * 6f, -1.5f))
            drawRoundRect(Color(0xFFB8304A), Offset(c.x - 3f, c.y - 3.5f), Size(6f, 7f), CornerRadius(2f))
        }
        "hat:scarf" -> {
            val col = Color(0xFFD9483B)
            val band = Path().apply {
                moveTo(33f, 64f); quadraticTo(50f, 76f, 67f, 64f); quadraticTo(70f, 68f, 68f, 72.5f)
                quadraticTo(50f, 84f, 32f, 72.5f); quadraticTo(30f, 68f, 33f, 64f); close()
            }
            drawPath(band, Brush.verticalGradient(listOf(col.lt(0.15f), col, col.dk(0.85f)), 64f, 80f))
            for (x in listOf(40f, 50f, 60f)) drawLine(Color(0x55FFF1E0), Offset(x, 68f + (if (x == 50f) 6f else 3f)), Offset(x, 76f + (if (x == 50f) 4f else 0f)), 1.4f)
            drawPath(Path().apply { moveTo(34f, 68.5f); quadraticTo(50f, 80.5f, 66f, 68.5f) }, Color(0x55FFF1E0), style = Stroke(1.4f))
            val tail = Path().apply { moveTo(37f, 74f); lineTo(45f, 76f); lineTo(43.5f, 91f); lineTo(35.5f, 89.5f); close() }
            drawPath(tail, Brush.verticalGradient(listOf(col, col.dk(0.82f)), 74f, 92f))
            drawLine(Color(0x55FFF1E0), Offset(36.5f, 82f), Offset(44f, 83.4f), 1.4f)
            for (k in 0 until 4) drawLine(col.dk(0.75f), Offset(36f + k * 2.3f, 90f + k * 0.3f), Offset(35.6f + k * 2.3f, 93f + k * 0.3f), 1.1f, StrokeCap.Round)
            drawPath(band, col.dk(0.66f), style = Stroke(1f))
        }
        "hat:beret" -> {
            withTransform({ rotate(-12f, Offset(50f, 18f)) }) {
                val c = Color(0xFFC0392B)
                drawOval(Brush.radialGradient(listOf(c.lt(0.2f), c, c.dk(0.85f)), Offset(42f, 10f), 30f), Offset(20f, 4f), Size(58f, 26f))
                drawOval(c.dk(0.7f), Offset(20f, 4f), Size(58f, 26f), style = Stroke(1.2f))
                drawRoundRect(c.dk(0.8f), Offset(47f, -1f), Size(4f, 7f), CornerRadius(2f))
                drawArc(Color(0x33FFFFFF), 200f, 80f, false, Offset(26f, 8f), Size(40f, 16f), style = Stroke(2f, cap = StrokeCap.Round))
            }
        }
        "hat:santa" -> {
            val red = Color(0xFFE53935)
            drawPath(Path().apply { moveTo(23f, 28f); cubicTo(26f, 2f, 54f, -6f, 82f, 2f); quadraticTo(84f, 12f, 76f, 16f); quadraticTo(74f, 22f, 77f, 28f); close() },
                Brush.verticalGradient(listOf(red.lt(0.15f), red.dk(0.85f)), -4f, 28f))
            drawPath(Path().apply { moveTo(23f, 28f); cubicTo(26f, 2f, 54f, -6f, 82f, 2f) }, red.dk(0.7f), style = Stroke(1f))
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE3E7F0)), 23f, 34f), Offset(20f, 24f), Size(60f, 10f), CornerRadius(5f))
            for (k in 0 until 6) drawCircle(Color.White, 2.6f, Offset(23f + k * 10.8f, 25f + (k % 2) * 1.5f))
            drawCircle(Color.White, 6f, Offset(84f, 4f))
            drawCircle(Color(0x22000000), 6f, Offset(84f, 4f), style = Stroke(0.8f))
        }
        "hat:antler" -> {
            val brown = Color(0xFF8A5A30)
            drawArc(brown.dk(0.9f), 200f, 140f, false, Offset(24f, 14f), Size(52f, 40f), style = Stroke(2.6f, cap = StrokeCap.Round))
            for (sx in listOf(-1f, 1f)) {
                val b = Offset(50f + sx * 15f, 18f)
                val tip = Offset(50f + sx * 24f, -6f)
                drawLine(brown, b, tip, 4f, StrokeCap.Round)
                drawLine(brown, Offset(50f + sx * 19f, 7f), Offset(50f + sx * 29f, 3f), 3.4f, StrokeCap.Round)
                drawLine(brown, Offset(50f + sx * 22f, 0f), Offset(50f + sx * 17f, -6f), 3f, StrokeCap.Round)
            }
            // 반짝이는 빨간 코
            drawCircle(Color(0x55FF4D4D), 6.5f, Offset(50f, 51f))
            drawCircle(Color(0xFFE8343A), 4.2f, Offset(50f, 51f))
            drawCircle(Color(0xAAFFFFFF), 1.3f, Offset(48.6f, 49.6f))
        }
        "hat:tiara" -> {
            val silver = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFC9D2E6)), 4f, 22f)
            val p = Path().apply {
                moveTo(30f, 22f); quadraticTo(50f, 15f, 70f, 22f); lineTo(66f, 14f); lineTo(58f, 16f); lineTo(50f, 4f); lineTo(42f, 16f); lineTo(34f, 14f); close()
            }
            drawPath(p, silver)
            drawPath(p, Color(0xFF9AA6C2), style = Stroke(1f, join = StrokeJoin.Round))
            drawCircle(Color(0xFFFF6FA6), 2.8f, Offset(50f, 12f)); drawCircle(Color(0xAAFFFFFF), 0.9f, Offset(49.2f, 11.2f))
            drawCircle(Color(0xFF6BC4FF), 1.9f, Offset(41f, 18f)); drawCircle(Color(0xFF6BC4FF), 1.9f, Offset(59f, 18f))
            sparkle(Offset(56f, 4f), 2.6f)
        }
        "hat:crown" -> {
            val g = Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFF0A92B)), -6f, 18f)
            val p = Path().apply { moveTo(36f, 18f); lineTo(33f, 0f); lineTo(42f, 8f); lineTo(50f, -6f); lineTo(58f, 8f); lineTo(67f, 0f); lineTo(64f, 18f); close() }
            drawPath(p, g); drawPath(p, Color(0xFFC98A1E), style = Stroke(1.2f, join = StrokeJoin.Round))
            drawCircle(Color(0xFFE8455F), 3f, Offset(50f, 11f)); drawCircle(Color(0xFF3D9BFF), 2.4f, Offset(41f, 13f)); drawCircle(Color(0xFF2FBF8F), 2.4f, Offset(59f, 13f))
        }
    }
}

/** 머리 위로 솟는 정도 (칸에 다 들어가게) */
fun accessoryTop(k: Keeper, hat: String): Float = maxOf(
    when (hat) { "hat:chef" -> 20f; "hat:antler" -> 9f; "hat:crown" -> 7f; "hat:santa" -> 5f; "hat:beanie" -> 5f; else -> 0f },
    if (k == Keeper.RABBIT) 22f else 4f,
)

/** 가게 주인 그림 (칸에 맞춰) */
@Composable
fun KeeperArt(k: Keeper, modifier: Modifier, face: Face = Face.HAPPY, hat: String = "") {
    Canvas(modifier) {
        val h = minOf(size.height, size.width * 1.1f) * 110f / (110f + accessoryTop(k, hat))
        drawKeeper(k, Offset(size.width / 2, size.height), h, face, hat)
    }
}

@Suppress("unused")
private fun angle(a: Float) = Offset(cos(a * PI.toFloat() / 180f), sin(a * PI.toFloat() / 180f))
