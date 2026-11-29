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

private fun DrawScope.body(k: Keeper, L: KLook) {
    val sw = L.sweater
    val neckCol = L.skin
    // 목: 턱 아래로 짧게, 아래는 스웨터 깃 속으로
    // 사람은 가는 목, 동물은 털이 많아 굵고 짧은 목
    val human = k == Keeper.BOY || k == Keeper.GIRL
    val nw = if (human) 13f else 19f
    drawRoundRect(Brush.horizontalGradient(listOf(neckCol.dk(0.9f), neckCol, neckCol.dk(0.9f)), 50f - nw / 2, 50f + nw / 2), Offset(50f - nw / 2, 58f), Size(nw, 20f), CornerRadius(6f))
    // 턱 그림자 (머리가 덮고 남은 아랫부분만 보인다)
    drawRoundRect(Brush.verticalGradient(listOf(neckCol.dk(if (k == Keeper.PENGUIN) 0.5f else 0.7f), neckCol.dk(0.9f).copy(alpha = 0f)), 66f, 74f), Offset(50f - nw / 2, 62f), Size(nw, 12f), CornerRadius(6f))
    // 스웨터: 목에서 비스듬히 내려오는 어깨, 둥근 깃 (U자)
    val torso = Path().apply {
        moveTo(39.5f, 71.5f)
        cubicTo(29f, 72.5f, 20f, 77f, 17.5f, 87f)
        lineTo(14f, 112f); lineTo(86f, 112f); lineTo(82.5f, 87f)
        cubicTo(80f, 77f, 71f, 72.5f, 60.5f, 71.5f)
        quadraticTo(50f, 78.5f, 39.5f, 71.5f); close()
    }
    drawPath(torso, Brush.verticalGradient(listOf(sw.lt(0.18f), sw, sw.dk(0.85f)), 72f, 112f))
    drawPath(torso, sw.dk(0.7f), style = Stroke(1.5f))
    // 둥근 깃 (골지)
    drawPath(Path().apply { moveTo(38.5f, 71.8f); quadraticTo(50f, 80.5f, 61.5f, 71.8f) }, sw.lt(0.22f), style = Stroke(3.6f, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(38.5f, 71.8f); quadraticTo(50f, 80.5f, 61.5f, 71.8f) }, sw.dk(0.7f), style = Stroke(0.9f, cap = StrokeCap.Round))
    // 어깨 솔기 (팔이 시작되는 곳)
    for (sx in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(50f + sx * 26f, 77f); quadraticTo(50f + sx * 29f, 84f, 50f + sx * 30.5f, 92f) }, Color(0x22000000), style = Stroke(1.2f))
    // 앞치마 (목에 거는 가슴받이 + 치마)
    val apron = Path().apply {
        moveTo(37.5f, 82f); lineTo(62.5f, 82f)
        quadraticTo(63.5f, 92f, 69f, 95f); lineTo(72.5f, 112f); lineTo(27.5f, 112f); lineTo(31f, 95f)
        quadraticTo(36.5f, 92f, 37.5f, 82f); close()
    }
    drawPath(apron, Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFF1E4CC)), 80f, 112f))
    drawPath(apron, Color(0x44A0601E), style = Stroke(1.3f))
    // 목끈: 가슴받이 위 모서리에서 목 뒤로
    drawLine(Color(0xFFEADBC0), Offset(38.5f, 82.5f), Offset(41.5f, 73.5f), 2.6f, StrokeCap.Round)
    drawLine(Color(0xFFEADBC0), Offset(61.5f, 82.5f), Offset(58.5f, 73.5f), 2.6f, StrokeCap.Round)
    // 허리끈
    drawLine(Color(0xFFE8D6B8), Offset(31f, 95.5f), Offset(69f, 95.5f), 2.2f)
    // 앞치마 붕어빵 무늬 · 주머니
    drawFish(Offset(40f, 84.5f), 20f, 1f)
    drawRoundRect(Color(0x26A0601E), Offset(39f, 100f), Size(22f, 8f), CornerRadius(3f), style = Stroke(1.2f))
    // 팔: 어깨에서 내려와 앞으로 굽혀 계산대에 손을 얹는다
    val handCol = if (k == Keeper.PENGUIN) Color(0xFF2F3650) else L.skin
    for (sx in listOf(-1f, 1f)) {
        val sh = Offset(50f + sx * 27f, 81f)
        val el = Offset(50f + sx * 32f, 99f)
        val wr = Offset(50f + sx * 22.5f, 105.5f)
        val arm = Path().apply { moveTo(sh.x, sh.y); quadraticTo(el.x, el.y, wr.x, wr.y) }
        drawPath(arm, sw.dk(0.7f), style = Stroke(13.4f, cap = StrokeCap.Round))
        drawPath(arm, Brush.verticalGradient(listOf(sw.lt(0.08f), sw.dk(0.9f)), 80f, 108f), style = Stroke(11f, cap = StrokeCap.Round))
        drawPath(Path().apply { moveTo(sh.x - sx * 1f, sh.y + 2f); quadraticTo(el.x - sx * 3f, el.y - 3f, wr.x + sx * 2f, wr.y - 4f) }, Color(0x26FFFFFF), style = Stroke(3f, cap = StrokeCap.Round))
        // 소맷부리
        drawOval(sw.lt(0.25f), Offset(wr.x - 6.5f, wr.y - 5.5f), Size(13f, 11f))
        drawOval(sw.dk(0.7f), Offset(wr.x - 6.5f, wr.y - 5.5f), Size(13f, 11f), style = Stroke(1.1f))
        // 손
        val hand = Offset(50f + sx * 18f, 107f)
        drawOval(handCol, Offset(hand.x - 6.5f, hand.y - 5f), Size(13f, 10f))
        drawOval(handCol.dk(0.72f), Offset(hand.x - 6.5f, hand.y - 5f), Size(13f, 10f), style = Stroke(1.1f))
        for (f in 0 until 2) drawLine(handCol.dk(0.8f), Offset(hand.x - sx * (1f - f * 3f), hand.y + 1.5f), Offset(hand.x - sx * (1f - f * 3f), hand.y + 4f), 0.9f, StrokeCap.Round)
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
    // 붕어빵 머리핀
    drawFish(Offset(61f, 18f), 15f, 0.95f)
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
        "hat:crown" -> {
            val g = Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFF0A92B)), -6f, 18f)
            val p = Path().apply { moveTo(36f, 18f); lineTo(33f, 0f); lineTo(42f, 8f); lineTo(50f, -6f); lineTo(58f, 8f); lineTo(67f, 0f); lineTo(64f, 18f); close() }
            drawPath(p, g); drawPath(p, Color(0xFFC98A1E), style = Stroke(1.2f, join = StrokeJoin.Round))
            drawCircle(Color(0xFFE8455F), 3f, Offset(50f, 11f)); drawCircle(Color(0xFF3D9BFF), 2.4f, Offset(41f, 13f)); drawCircle(Color(0xFF2FBF8F), 2.4f, Offset(59f, 13f))
        }
    }
}

/** 가게 주인 그림 (칸에 맞춰) */
@Composable
fun KeeperArt(k: Keeper, modifier: Modifier, face: Face = Face.HAPPY, hat: String = "") {
    Canvas(modifier) {
        val h = minOf(size.height, size.width * 1.1f) * (if (hat == "hat:chef" || hat == "hat:crown" || k == Keeper.RABBIT) 0.86f else 0.96f)
        drawKeeper(k, Offset(size.width / 2, size.height), h, face, hat)
    }
}

@Suppress("unused")
private fun angle(a: Float) = Offset(cos(a * PI.toFloat() / 180f), sin(a * PI.toFloat() / 180f))
