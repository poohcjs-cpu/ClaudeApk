package io.github.poohcjs.bungeoppang.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import io.github.poohcjs.bungeoppang.game.BunCard
import io.github.poohcjs.bungeoppang.game.BunShape
import io.github.poohcjs.bungeoppang.game.Building
import io.github.poohcjs.bungeoppang.game.Dir
import io.github.poohcjs.bungeoppang.game.PLATE_COLORS
import io.github.poohcjs.bungeoppang.game.Place
import io.github.poohcjs.bungeoppang.game.Road
import io.github.poohcjs.bungeoppang.game.ShelfItem
import io.github.poohcjs.bungeoppang.game.THING_COLORS
import io.github.poohcjs.bungeoppang.game.Thing
import io.github.poohcjs.bungeoppang.game.Town
import io.github.poohcjs.bungeoppang.ui.starPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * 새 가게 일의 그림: 선반 물건(가게 살피기), 빵 접시(진열하기), 마을 지도와 배달 스쿠터(배달 가기).
 * 다른 그림처럼 '진한 테두리 + 둥근 빛 + 아래 그림자'로 통일한다.
 */

private fun Color.dk(k: Float = 0.35f) = lerp(this, Color(0xFF3A1E0C), k)
private fun Color.lt(k: Float = 0.45f) = lerp(this, Color.White, k)

/** 사각형 r 안을 100×100으로 보고 그리기 */
private inline fun DrawScope.inBox(r: Rect, crossinline block: DrawScope.() -> Unit) {
    val s = minOf(r.width, r.height) / 100f
    withTransform({ translate(r.left + (r.width - 100f * s) / 2, r.top + (r.height - 100f * s) / 2); scale(s, s, Offset.Zero) }) { block() }
}

private fun path(vararg p: Pair<Float, Float>) = Path().apply { moveTo(p[0].first, p[0].second); p.drop(1).forEach { lineTo(it.first, it.second) }; close() }

// ═══ 선반 물건 ═══════════════════════════════════════════
/** 100×100 칸 안, 바닥(y 92)에 선 물건. small이면 바닥 가운데를 중심으로 작게, flip이면 좌우를 뒤집는다 */
fun DrawScope.drawThing(it: ShelfItem, r: Rect) = inBox(r) {
    val col = Color(THING_COLORS[it.color])
    withTransform({
        if (it.small) scale(0.66f, 0.66f, Offset(50f, 92f))
        if (it.flip) scale(-1f, 1f, Offset(50f, 50f))
    }) {
        drawOval(Color(0x2A000000), Offset(20f, 87f), Size(60f, 9f))
        thingBody(it.thing, col)
    }
}

private fun DrawScope.thingBody(t: Thing, col: Color) {
    val line = col.dk(0.5f)
    when (t) {
        Thing.JAR -> {
            val body = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(26f, 36f, 74f, 91f, CornerRadius(12f))) }
            drawPath(body, Color(0x55CFEFFF))
            // 알사탕
            listOf(36f to 80f, 50f to 82f, 64f to 79f, 43f to 69f, 57f to 68f, 50f to 57f).forEachIndexed { k, (x, y) ->
                val c = if (k % 2 == 0) col else col.lt(0.5f)
                drawCircle(c.dk(0.3f), 7.4f, Offset(x, y)); drawCircle(c, 6.4f, Offset(x, y)); drawCircle(Color(0x99FFFFFF), 2f, Offset(x - 2f, y - 2.5f))
            }
            drawPath(body, Color(0xFF7FA9C4), style = Stroke(3f))
            drawLine(Color(0xAAFFFFFF), Offset(33f, 46f), Offset(33f, 80f), 4f, StrokeCap.Round)
            drawRoundRect(line, Offset(29f, 25f), Size(42f, 14f), CornerRadius(5f))
            drawRoundRect(Brush.verticalGradient(listOf(col.lt(0.3f), col), 26f, 38f), Offset(30.5f, 26.5f), Size(39f, 11f), CornerRadius(4f))
            drawLine(Color(0x66FFFFFF), Offset(35f, 30f), Offset(64f, 30f), 2f, StrokeCap.Round)
        }
        Thing.CUP -> {
            drawCircle(line, 13f, Offset(69f, 64f), style = Stroke(9f))
            drawCircle(col, 13f, Offset(69f, 64f), style = Stroke(6f))
            drawRoundRect(line, Offset(22f, 42f), Size(48f, 49f), CornerRadius(10f))
            drawRoundRect(Brush.horizontalGradient(listOf(col.lt(0.35f), col, col.dk(0.15f)), 24f, 68f), Offset(24.5f, 44.5f), Size(43f, 44f), CornerRadius(8f))
            drawOval(col.dk(0.25f), Offset(26f, 42f), Size(40f, 7f))
            drawOval(Color(0xFF7A4A2A), Offset(28f, 43f), Size(36f, 5f))
            heart(Offset(44f, 66f), 7f, Color.White.copy(alpha = 0.85f))
            // 김
            drawPath(Path().apply { moveTo(38f, 36f); cubicTo(33f, 30f, 43f, 26f, 38f, 18f) }, Color(0x88B9A99A), style = Stroke(2.6f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(50f, 36f); cubicTo(45f, 30f, 55f, 26f, 50f, 18f) }, Color(0x88B9A99A), style = Stroke(2.6f, cap = StrokeCap.Round))
        }
        Thing.KETTLE -> {
            // 손잡이 (위 고리) + 주둥이 (오른쪽)
            drawArc(line, 200f, 140f, false, Offset(30f, 28f), Size(40f, 34f), style = Stroke(7f, cap = StrokeCap.Round))
            drawArc(col.dk(0.2f), 200f, 140f, false, Offset(30f, 28f), Size(40f, 34f), style = Stroke(4f, cap = StrokeCap.Round))
            val spout = Path().apply { moveTo(66f, 70f); quadraticTo(80f, 66f, 86f, 50f); lineTo(91f, 52f); quadraticTo(86f, 74f, 70f, 82f); close() }
            drawPath(spout, line, style = Stroke(5f, join = StrokeJoin.Round)); drawPath(spout, col.dk(0.1f))
            drawOval(line, Offset(19f, 44f), Size(60f, 48f))
            drawOval(Brush.radialGradient(listOf(col.lt(0.45f), col, col.dk(0.2f)), Offset(40f, 58f), 40f), Offset(21.5f, 46.5f), Size(55f, 43f))
            drawOval(line, Offset(38f, 39f), Size(22f, 9f)); drawOval(col.lt(0.2f), Offset(39.5f, 40f), Size(19f, 6.5f))
            drawCircle(line, 4.5f, Offset(49f, 38f)); drawCircle(col.lt(0.4f), 3f, Offset(49f, 38f))
            drawOval(Color(0x77FFFFFF), Offset(30f, 54f), Size(10f, 16f))
        }
        Thing.PLANT -> {
            // 한쪽으로 기운 잎 (방향이 보인다)
            fun leaf(a: Float, len: Float, w: Float) = rotate(a, Offset(50f, 64f)) {
                val p = Path().apply { moveTo(50f, 64f); quadraticTo(50f - w, 64f - len * 0.55f, 50f, 64f - len); quadraticTo(50f + w, 64f - len * 0.55f, 50f, 64f); close() }
                drawPath(p, Color(0xFF2F7A3E), style = Stroke(3f)); drawPath(p, Brush.verticalGradient(listOf(Color(0xFF7BCB6A), Color(0xFF3E9B4C)), 64f - len, 64f))
                drawLine(Color(0x553E7A30), Offset(50f, 62f), Offset(50f, 64f - len * 0.8f), 1.6f)
            }
            leaf(-38f, 34f, 9f); leaf(-8f, 44f, 10f); leaf(22f, 30f, 8f); leaf(48f, 22f, 7f)
            drawCircle(Color(0xFFFFD34D), 5f, Offset(40f, 22f)); drawCircle(Color(0xFFFF8A3D), 2.4f, Offset(40f, 22f))
            val pot = path(28f to 60f, 72f to 60f, 66f to 92f, 34f to 92f)
            drawPath(pot, line, style = Stroke(5f, join = StrokeJoin.Round))
            drawPath(pot, Brush.horizontalGradient(listOf(col.lt(0.3f), col, col.dk(0.15f)), 30f, 70f))
            drawRoundRect(line, Offset(25f, 56f), Size(50f, 11f), CornerRadius(4f)); drawRoundRect(col.lt(0.15f), Offset(26.5f, 57.5f), Size(47f, 8f), CornerRadius(3f))
        }
        Thing.BOOKS -> {
            val cs = listOf(col.lt(0.35f), col, col.dk(0.2f))
            listOf(Triple(22f, 26f, 44f), Triple(41f, 20f, 36f), Triple(58f, 22f, 40f)).forEachIndexed { k, (x, w, top) ->
                drawRoundRect(cs[k].dk(0.45f), Offset(x, top), Size(w, 92f - top), CornerRadius(3f))
                drawRoundRect(cs[k], Offset(x + 2f, top + 2f), Size(w - 4f, 88f - top), CornerRadius(2f))
                drawRect(Color(0xCCFFFFFF), Offset(x + 4f, top + 10f), Size(w - 8f, 4f))
                drawRect(Color(0x88FFFFFF), Offset(x + 4f, 80f), Size(w - 8f, 3f))
            }
        }
        Thing.BOTTLE -> {
            val b = Path().apply {
                moveTo(43f, 20f); lineTo(57f, 20f); lineTo(57f, 34f); quadraticTo(70f, 42f, 70f, 54f); lineTo(70f, 86f)
                quadraticTo(70f, 92f, 64f, 92f); lineTo(36f, 92f); quadraticTo(30f, 92f, 30f, 86f); lineTo(30f, 54f); quadraticTo(30f, 42f, 43f, 34f); close()
            }
            drawPath(b, line, style = Stroke(5f, join = StrokeJoin.Round))
            drawPath(b, Brush.horizontalGradient(listOf(col.lt(0.4f), col, col.dk(0.2f)), 30f, 70f))
            drawRoundRect(Color.White, Offset(33f, 58f), Size(34f, 20f), CornerRadius(3f))
            drawRect(col.lt(0.2f), Offset(33f, 64f), Size(34f, 6f))
            drawPath(starPath(Offset(50f, 67f), 5f), Color.White)
            drawRoundRect(Color(0xFF8A5A30), Offset(42f, 14f), Size(16f, 9f), CornerRadius(2f))
            drawLine(Color(0x88FFFFFF), Offset(36f, 50f), Offset(36f, 84f), 3f, StrokeCap.Round)
        }
        Thing.GIFT -> {
            drawRoundRect(line, Offset(22f, 46f), Size(56f, 46f), CornerRadius(5f))
            drawRoundRect(Brush.verticalGradient(listOf(col.lt(0.3f), col), 46f, 92f), Offset(24.5f, 48.5f), Size(51f, 41f), CornerRadius(4f))
            drawRoundRect(line, Offset(18f, 40f), Size(64f, 14f), CornerRadius(4f))
            drawRoundRect(col.lt(0.2f), Offset(20f, 42f), Size(60f, 10f), CornerRadius(3f))
            val rib = Color(0xFFFFE08A)
            drawRect(rib, Offset(45f, 42f), Size(10f, 48f)); drawRect(rib.dk(0.15f), Offset(45f, 42f), Size(2f, 48f))
            drawOval(rib.dk(0.3f), Offset(29f, 26f), Size(22f, 16f)); drawOval(rib, Offset(31f, 28f), Size(18f, 12f))
            drawOval(rib.dk(0.3f), Offset(49f, 26f), Size(22f, 16f)); drawOval(rib, Offset(51f, 28f), Size(18f, 12f))
            drawCircle(rib.dk(0.3f), 6f, Offset(50f, 38f)); drawCircle(rib, 4.5f, Offset(50f, 38f))
        }
        Thing.FISH -> drawFish(Offset(10f, 50f), 80f)
        Thing.APPLE -> {
            val a = Path().apply {
                moveTo(50f, 42f); cubicTo(64f, 32f, 84f, 40f, 82f, 62f); cubicTo(80f, 84f, 62f, 94f, 50f, 88f)
                cubicTo(38f, 94f, 20f, 84f, 18f, 62f); cubicTo(16f, 40f, 36f, 32f, 50f, 42f); close()
            }
            drawPath(a, line, style = Stroke(5f))
            drawPath(a, Brush.radialGradient(listOf(col.lt(0.45f), col, col.dk(0.2f)), Offset(38f, 54f), 44f))
            drawLine(Color(0xFF6B4226), Offset(50f, 44f), Offset(54f, 28f), 4f, StrokeCap.Round)
            // 잎은 오른쪽 (방향이 보인다)
            val leaf = Path().apply { moveTo(54f, 32f); quadraticTo(66f, 18f, 78f, 24f); quadraticTo(68f, 38f, 54f, 32f); close() }
            drawPath(leaf, Color(0xFF2F7A3E), style = Stroke(2.5f)); drawPath(leaf, Color(0xFF6BC25A))
            drawOval(Color(0x88FFFFFF), Offset(28f, 50f), Size(9f, 15f))
        }
        Thing.CLOCK -> {
            drawLine(line, Offset(34f, 84f), Offset(28f, 93f), 5f, StrokeCap.Round); drawLine(line, Offset(66f, 84f), Offset(72f, 93f), 5f, StrokeCap.Round)
            drawCircle(line, 11f, Offset(31f, 36f)); drawCircle(col.lt(0.2f), 8.5f, Offset(31f, 36f))
            drawCircle(line, 11f, Offset(69f, 36f)); drawCircle(col.lt(0.2f), 8.5f, Offset(69f, 36f))
            drawCircle(line, 30f, Offset(50f, 62f)); drawCircle(col, 27.5f, Offset(50f, 62f))
            drawCircle(Color(0xFFFFFDF6), 21f, Offset(50f, 62f))
            for (k in 0 until 12) { val ang = k * PI.toFloat() / 6; drawCircle(Color(0xFF8A6A50), if (k % 3 == 0) 1.8f else 1f, Offset(50f + cos(ang) * 17f, 62f + sin(ang) * 17f)) }
            drawLine(Color(0xFF3A2A20), Offset(50f, 62f), Offset(50f, 48f), 3f, StrokeCap.Round)
            drawLine(Color(0xFFE5533D), Offset(50f, 62f), Offset(60f, 66f), 3f, StrokeCap.Round)
            drawCircle(Color(0xFF3A2A20), 2.5f, Offset(50f, 62f))
        }
    }
}

/**
 * 가게 선반: 나무 틀 + 층마다 선반 판, 칸마다 물건.
 * marks: 찾은 칸(초록 동그라미) · hintRow: 도움을 받을 때 밝혀 줄 층 · covered: 기억 그림을 가렸을 때
 */
fun DrawScope.drawShelf(cols: Int, rows: Int, items: List<ShelfItem?>, marks: Set<Int> = emptySet(), hintRow: Int? = null, wrong: Int? = null, covered: Boolean = false) {
    val w = size.width; val h = size.height
    val frame = w * 0.035f
    // 벽 + 틀
    drawRoundRect(Color(0x33000000), Offset(0f, h * 0.02f), Size(w, h), CornerRadius(w * 0.05f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFC98B4F), Color(0xFF94592C))), Offset.Zero, Size(w, h * 0.98f), CornerRadius(w * 0.05f))
    val inner = Rect(frame, frame, w - frame, h * 0.98f - frame)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFF3DE), Color(0xFFF6DDB8)), inner.top, inner.bottom), inner.topLeft, inner.size, CornerRadius(w * 0.025f))
    // 벽지 줄무늬
    clipRect(inner.left, inner.top, inner.right, inner.bottom) {
        var x = inner.left
        while (x < inner.right) { drawRect(Color(0x10C98B4F), Offset(x, inner.top), Size(w * 0.03f, inner.height)); x += w * 0.06f }
    }
    val cw = inner.width / cols; val rh = inner.height / rows
    for (r in 0 until rows) {
        val top = inner.top + rh * r
        if (hintRow == r) drawRoundRect(Color(0x55FFE066), Offset(inner.left + 2f, top + 2f), Size(inner.width - 4f, rh - 4f), CornerRadius(12f))
        // 선반 판
        val py = top + rh * 0.9f
        drawRect(Color(0x22000000), Offset(inner.left, py + rh * 0.08f), Size(inner.width, rh * 0.04f))
        drawRect(Brush.verticalGradient(listOf(Color(0xFFD9A066), Color(0xFFB0743E)), py, py + rh * 0.1f), Offset(inner.left, py), Size(inner.width, rh * 0.1f))
        drawLine(Color(0x55FFFFFF), Offset(inner.left, py + 1.5f), Offset(inner.right, py + 1.5f), 2f)
    }
    if (covered) {
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFEB5043), Color(0xFFC23A2E)), inner.top, inner.bottom), inner.topLeft, inner.size, CornerRadius(w * 0.025f))
        clipRect(inner.left, inner.top, inner.right, inner.bottom) {
            var x = inner.left
            while (x < inner.right) { drawRect(Color(0xFFFFF6E8), Offset(x, inner.top), Size(w * 0.06f, inner.height)); x += w * 0.12f }
        }
        drawCircle(Color(0xEEFFFFFF), minOf(w, h) * 0.13f, inner.center)
        drawCircle(Color(0xFF6E4A2E), minOf(w, h) * 0.13f, inner.center, style = Stroke(4f))
        drawPath(Path().apply {
            val c = inner.center; val s = minOf(w, h) * 0.06f
            moveTo(c.x - s * 1.2f, c.y); quadraticTo(c.x, c.y - s * 1.2f, c.x + s * 1.2f, c.y); quadraticTo(c.x, c.y + s * 1.2f, c.x - s * 1.2f, c.y); close()
        }, Color(0xFF6E4A2E), style = Stroke(4f))
        drawCircle(Color(0xFF6E4A2E), minOf(w, h) * 0.025f, inner.center)
        return
    }
    items.forEachIndexed { i, it ->
        val cx = i % cols; val ry = i / cols
        val cell = Rect(inner.left + cw * cx, inner.top + rh * ry, inner.left + cw * (cx + 1), inner.top + rh * ry + rh * 0.92f)
        val box = Rect(Offset(cell.center.x - minOf(cw, rh) * 0.47f, cell.bottom - minOf(cw, rh) * 0.94f), Size(minOf(cw, rh) * 0.94f, minOf(cw, rh) * 0.94f))
        if (it != null) drawThing(it, box)
        if (i in marks) {
            drawCircle(Color(0xFF26A877), minOf(cw, rh) * 0.46f, cell.center, style = Stroke(5f))
            drawCircle(Color(0x2226A877), minOf(cw, rh) * 0.46f, cell.center)
        }
        if (i == wrong) {
            val s = minOf(cw, rh) * 0.22f; val c = cell.center
            drawLine(Color(0xFFE5533D), c - Offset(s, s), c + Offset(s, s), 6f, StrokeCap.Round); drawLine(Color(0xFFE5533D), c + Offset(-s, s), c + Offset(s, -s), 6f, StrokeCap.Round)
        }
    }
}

/** 선반의 어느 칸을 눌렀는지 */
fun shelfCellAt(p: Offset, w: Float, h: Float, cols: Int, rows: Int): Int? {
    val frame = w * 0.035f
    val inner = Rect(frame, frame, w - frame, h * 0.98f - frame)
    if (!inner.contains(p)) return null
    val c = ((p.x - inner.left) / (inner.width / cols)).toInt().coerceIn(0, cols - 1)
    val r = ((p.y - inner.top) / (inner.height / rows)).toInt().coerceIn(0, rows - 1)
    return r * cols + c
}

// ═══ 빵 접시 (진열하기) ═══════════════════════════════════
private val BUN = Color(0xFFE9A54A)

/** 빵 한 개: 붕어빵·국화빵·호두과자·하트빵. c 가운데, s 지름쯤 */
fun DrawScope.drawBun(shape: BunShape, c: Offset, s: Float) {
    val line = BUN.dk(0.55f)
    val fill = Brush.radialGradient(listOf(BUN.lt(0.45f), BUN, BUN.dk(0.25f)), c - Offset(s * 0.15f, s * 0.18f), s * 0.7f)
    when (shape) {
        BunShape.FISH -> drawFish(Offset(c.x - s * 0.6f, c.y - s * 0.36f), s * 1.2f)
        BunShape.FLOWER -> {
            // 국화빵: 꽃잎 여덟 개 둘레 + 가운데 무늬
            for (k in 0 until 8) { val a = k * PI.toFloat() / 4; drawCircle(line, s * 0.16f, c + Offset(cos(a), sin(a)) * s * 0.34f) }
            drawCircle(line, s * 0.38f, c)
            for (k in 0 until 8) { val a = k * PI.toFloat() / 4; drawCircle(BUN, s * 0.135f, c + Offset(cos(a), sin(a)) * s * 0.34f) }
            drawCircle(fill, s * 0.355f, c)
            for (k in 0 until 8) { val a = k * PI.toFloat() / 4 + 0.39f; drawLine(BUN.dk(0.3f), c + Offset(cos(a), sin(a)) * s * 0.1f, c + Offset(cos(a), sin(a)) * s * 0.3f, s * 0.03f, StrokeCap.Round) }
            drawCircle(BUN.dk(0.35f), s * 0.08f, c)
            drawCircle(Color(0x66FFFFFF), s * 0.07f, c - Offset(s * 0.15f, s * 0.16f))
        }
        BunShape.WALNUT -> {
            drawCircle(line, s * 0.4f, c)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFD9925A), Color(0xFFB0662E), Color(0xFF7E4520)), c - Offset(s * 0.12f, s * 0.15f), s * 0.55f), s * 0.37f, c)
            // 호두 주름
            drawLine(Color(0xFF6B3A1A), c - Offset(0f, s * 0.33f), c + Offset(0f, s * 0.33f), s * 0.04f, StrokeCap.Round)
            for (dy in listOf(-0.18f, 0f, 0.18f)) {
                drawArc(Color(0xAA6B3A1A), 120f, 120f, false, c + Offset(-s * 0.3f, s * (dy - 0.08f)), Size(s * 0.22f, s * 0.16f), style = Stroke(s * 0.03f, cap = StrokeCap.Round))
                drawArc(Color(0xAA6B3A1A), -60f, 120f, false, c + Offset(s * 0.08f, s * (dy - 0.08f)), Size(s * 0.22f, s * 0.16f), style = Stroke(s * 0.03f, cap = StrokeCap.Round))
            }
            drawCircle(Color(0x55FFFFFF), s * 0.08f, c - Offset(s * 0.17f, s * 0.18f))
        }
        BunShape.HEART -> {
            val p = Path().apply {
                moveTo(c.x, c.y + s * 0.38f)
                cubicTo(c.x - s * 0.62f, c.y - s * 0.02f, c.x - s * 0.32f, c.y - s * 0.52f, c.x, c.y - s * 0.2f)
                cubicTo(c.x + s * 0.32f, c.y - s * 0.52f, c.x + s * 0.62f, c.y - s * 0.02f, c.x, c.y + s * 0.38f); close()
            }
            drawPath(p, line, style = Stroke(s * 0.07f, join = StrokeJoin.Round))
            drawPath(p, fill)
            drawCircle(Color(0x66FFFFFF), s * 0.07f, c + Offset(-s * 0.2f, -s * 0.18f))
        }
    }
}

/** 빵 접시 카드: 색 접시 위에 빵 1~4개 */
fun DrawScope.drawPlateCard(card: BunCard, r: Rect) {
    val col = Color(PLATE_COLORS[card.color])
    val c = Offset(r.center.x, r.center.y + r.height * 0.06f)
    val pw = r.width * 0.92f; val ph = r.height * 0.6f
    drawOval(Color(0x30000000), Offset(c.x - pw / 2, c.y - ph / 2 + r.height * 0.05f), Size(pw, ph))
    drawOval(col.dk(0.35f), Offset(c.x - pw / 2, c.y - ph / 2), Size(pw, ph))
    drawOval(Brush.radialGradient(listOf(col.lt(0.35f), col), c - Offset(pw * 0.15f, ph * 0.2f), pw * 0.6f), Offset(c.x - pw / 2 + 3f, c.y - ph / 2 + 3f), Size(pw - 6f, ph - 6f))
    drawOval(Color.White.copy(alpha = 0.92f), Offset(c.x - pw * 0.36f, c.y - ph * 0.33f), Size(pw * 0.72f, ph * 0.66f))
    drawOval(col.copy(alpha = 0.25f), Offset(c.x - pw * 0.36f, c.y - ph * 0.33f), Size(pw * 0.72f, ph * 0.66f), style = Stroke(2f))
    val s = minOf(r.width * 0.34f, r.height * 0.36f) * (if (card.count >= 3) 0.86f else 1f)
    val shape = BunShape.entries[card.shape]
    val pts = when (card.count) {
        1 -> listOf(Offset(0f, 0f))
        2 -> listOf(Offset(-0.5f, 0f), Offset(0.5f, 0f))
        3 -> listOf(Offset(-0.62f, 0.12f), Offset(0.62f, 0.12f), Offset(0f, -0.3f))
        else -> listOf(Offset(-0.55f, -0.24f), Offset(0.55f, -0.24f), Offset(-0.55f, 0.26f), Offset(0.55f, 0.26f))
    }
    pts.forEach { p -> drawBun(shape, c + Offset(p.x * s, p.y * s * 0.9f - r.height * 0.04f), s) }
}

// ═══ 마을 지도 (배달 가기) ═══════════════════════════════════
/** 지도 안 여백과 칸 크기 */
class MapGeom(val w: Float, val h: Float, val cols: Int, val rows: Int) {
    val pad = minOf(w / cols, h / rows) * 0.5f
    val cw = (w - pad * 2) / (cols - 1).coerceAtLeast(1)
    val rh = (h - pad * 2) / (rows - 1).coerceAtLeast(1)
    fun at(x: Float, y: Float) = Offset(pad + cw * x, pad + rh * y)
}

/**
 * 마을: 풀밭, 길, 공사 중인 길, 건물. targets: 아직 배달하지 않은 곳(핀) · done: 배달한 곳(하트)
 * pinFor: 핀을 보여 줄 곳 (말로만 듣고 가는 단계는 비운다)
 */
fun DrawScope.drawTown(t: Town, pinFor: Set<Place>, done: Set<Place>, time: Float, highlight: Place? = null) {
    val g = MapGeom(size.width, size.height, t.cols, t.rows)
    // 풀밭 + 무늬
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFBFE6A0), Color(0xFF9CD47F))), Offset.Zero, size, CornerRadius(size.minDimension * 0.05f))
    for (k in 0 until 60) {
        val x = ((k * 73) % 100) / 100f * size.width; val y = ((k * 37 + 11) % 100) / 100f * size.height
        drawLine(Color(0x3357A03E), Offset(x, y), Offset(x + 3f, y - 6f), 2f, StrokeCap.Round); drawLine(Color(0x3357A03E), Offset(x + 4f, y), Offset(x + 8f, y - 5f), 2f, StrokeCap.Round)
    }
    val roadW = minOf(g.cw, g.rh) * 0.26f
    // 길 (가장자리 → 아스팔트 → 가운데 점선)
    fun roads(block: (Offset, Offset, Road) -> Unit) {
        for (y in 0 until t.rows) for (x in 0 until t.cols) {
            val n = t.node(x, y)
            if (x + 1 < t.cols) block(g.at(x.toFloat(), y.toFloat()), g.at(x + 1f, y.toFloat()), Road.of(n, n + 1))
            if (y + 1 < t.rows) block(g.at(x.toFloat(), y.toFloat()), g.at(x.toFloat(), y + 1f), Road.of(n, n + t.cols))
        }
    }
    roads { a, b, _ -> drawLine(Color(0xFFE9E2D0), a, b, roadW * 1.35f, StrokeCap.Round) }
    roads { a, b, _ -> drawLine(Color(0xFF8E96A3), a, b, roadW, StrokeCap.Round) }
    roads { a, b, r ->
        if (r !in t.blocked) drawLine(Color(0xCCFFFFFF), a, b, roadW * 0.1f, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(roadW * 0.4f, roadW * 0.4f)))
    }
    // 공사 중: 줄무늬 가림막 + 고깔
    roads { a, b, r ->
        if (r in t.blocked) {
            val m = (a + b) / 2f
            val horiz = kotlin.math.abs(a.y - b.y) < 1f
            val bw = roadW * 1.5f; val bh = roadW * 0.5f
            rotate(if (horiz) 90f else 0f, m) {
                drawRoundRect(Color(0xFF6B4A2E), Offset(m.x - bw / 2 - 2f, m.y - bh / 2 - 2f), Size(bw + 4f, bh + 4f), CornerRadius(3f))
                clipRect(m.x - bw / 2, m.y - bh / 2, m.x + bw / 2, m.y + bh / 2) {
                    var x = m.x - bw / 2 - bh
                    var k = 0
                    while (x < m.x + bw / 2) {
                        drawPath(path(x to m.y + bh / 2, x + bh * 0.6f to m.y + bh / 2, x + bh * 1.2f to m.y - bh / 2, x + bh * 0.6f to m.y - bh / 2), if (k % 2 == 0) Color(0xFFFF8A1E) else Color.White)
                        x += bh * 0.6f; k++
                    }
                }
            }
            val cone = path(m.x - roadW * 0.22f to m.y + roadW * 0.75f, m.x + roadW * 0.22f to m.y + roadW * 0.75f, m.x to m.y - roadW * 0.05f)
            drawPath(cone, Color(0xFFFF7A1A)); drawLine(Color.White, Offset(m.x - roadW * 0.12f, m.y + roadW * 0.42f), Offset(m.x + roadW * 0.12f, m.y + roadW * 0.42f), roadW * 0.08f)
        }
    }
    // 길모퉁이
    for (y in 0 until t.rows) for (x in 0 until t.cols) drawCircle(Color(0xFF8E96A3), roadW * 0.5f, g.at(x.toFloat(), y.toFloat()))
    // 건물 (위쪽부터 그려야 겹침이 자연스럽다)
    t.buildings.sortedBy { t.xy(it.node).second * 10 + it.sy }.forEach { b ->
        val (x, y) = t.xy(b.node)
        val c = g.at(x + b.sx * 0.5f, y + b.sy * 0.5f)
        val s = minOf(g.cw, g.rh) * 0.62f
        if (b.place == highlight) drawCircle(Color(0x66FFE066), s * 0.75f, c)
        // 문 앞 길모퉁이와 잇는 작은 길
        drawLine(Color(0xFFE9D6B0), c + Offset(0f, s * 0.3f), g.at(x.toFloat(), y.toFloat()), roadW * 0.28f, StrokeCap.Round)
        drawBuilding(b.place, c, s, time)
        if (b.place in done) heart(c + Offset(s * 0.36f, -s * 0.42f), s * 0.14f)
        if (b.place in pinFor && b.place !in done) drawPin(c + Offset(0f, -s * 0.5f - (sin(time * 4f) * s * 0.06f)), s * 0.28f, Color(b.place.roof))
    }
}

/** 지도 위 핀 (물방울 모양) */
private fun DrawScope.drawPin(tip: Offset, r: Float, col: Color) {
    val c = tip - Offset(0f, r * 1.6f)
    val p = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x - r * 0.6f, tip.y - r * 0.8f, c.x - r, c.y + r * 0.4f, c.x - r, c.y)
        arcTo(Rect(c, r), 180f, 180f, false)
        cubicTo(c.x + r, c.y + r * 0.4f, tip.x + r * 0.6f, tip.y - r * 0.8f, tip.x, tip.y); close()
    }
    drawPath(p, Color(0x33000000), alpha = 1f)
    drawPath(p, Color(0xFFE5533D)); drawPath(p, Color(0xFF9E2A1E), style = Stroke(r * 0.12f))
    drawCircle(Color.White, r * 0.48f, c); drawCircle(col, r * 0.3f, c)
}

/** 건물 한 채 (정면 모습). c 가운데, s 크기 */
fun DrawScope.drawBuilding(p: Place, c: Offset, s: Float, time: Float = 0f) {
    val l = c.x - s / 2; val t = c.y - s / 2
    fun P(x: Float, y: Float) = Offset(l + x * s, t + y * s)
    drawOval(Color(0x33000000), P(0.08f, 0.88f), Size(s * 0.84f, s * 0.14f))
    when (p) {
        Place.PARK -> {
            // 나무 두 그루 + 벤치
            for ((x, k) in listOf(0.3f to 1f, 0.7f to 0.85f)) {
                drawRect(Color(0xFF8A5A30), P(x - 0.04f, 0.55f), Size(s * 0.08f, s * 0.36f))
                drawCircle(Color(0xFF3E8E3E), s * 0.22f * k, P(x, 0.42f)); drawCircle(Color(0xFF5FB86B), s * 0.19f * k, P(x - 0.02f, 0.4f))
                drawCircle(Color(0x55FFFFFF), s * 0.05f * k, P(x - 0.08f, 0.33f))
            }
            drawRoundRect(Color(0xFFB0743E), P(0.32f, 0.76f), Size(s * 0.36f, s * 0.06f), CornerRadius(3f))
            drawLine(Color(0xFF6B4A2E), P(0.36f, 0.82f), P(0.36f, 0.9f), s * 0.03f); drawLine(Color(0xFF6B4A2E), P(0.64f, 0.82f), P(0.64f, 0.9f), s * 0.03f)
            drawCircle(Color(0xFFFF6FA6), s * 0.03f, P(0.18f, 0.86f)); drawCircle(Color(0xFFFFD34D), s * 0.03f, P(0.84f, 0.86f))
        }
        Place.SHOP -> {
            drawRoundRect(Color(0xFF6B4A2E), P(0.1f, 0.38f), Size(s * 0.8f, s * 0.54f), CornerRadius(s * 0.05f))
            drawRoundRect(Color(0xFFFFF3DE), P(0.13f, 0.41f), Size(s * 0.74f, s * 0.48f), CornerRadius(s * 0.04f))
            drawRoundRect(Color(0xFFB0743E), P(0.13f, 0.66f), Size(s * 0.74f, s * 0.23f), CornerRadius(s * 0.03f))
            drawFish(P(0.32f, 0.5f), s * 0.36f)
            // 줄무늬 차양
            for (k in 0 until 5) {
                val cc = if (k % 2 == 0) Color(0xFFEB5043) else Color(0xFFFFF6E8)
                drawRect(cc, P(0.06f + k * 0.176f, 0.22f), Size(s * 0.176f + 1f, s * 0.16f))
                drawArc(cc, 0f, 180f, true, P(0.06f + k * 0.176f, 0.3f), Size(s * 0.176f, s * 0.14f))
            }
            drawRect(Color(0x33000000), P(0.06f, 0.22f), Size(s * 0.88f, s * 0.02f))
            // 김
            drawPath(Path().apply { moveTo(P(0.5f, 0.2f).x, P(0.5f, 0.2f).y); cubicTo(P(0.44f, 0.12f).x, P(0.44f, 0.12f).y, P(0.56f, 0.08f).x, P(0.56f, 0.08f).y, P(0.5f, 0.0f).x, P(0.5f, 0.0f).y) },
                Color(0xAAFFFFFF), style = Stroke(s * 0.03f, cap = StrokeCap.Round))
        }
        else -> {
            val roof = Color(p.roof)
            val (bodyCol, w) = when (p) {
                Place.SCHOOL -> Color(0xFFFFE6C2) to 0.84f
                Place.LIBRARY -> Color(0xFFE8EEF6) to 0.8f
                Place.HOSPITAL -> Color(0xFFFFFFFF) to 0.78f
                else -> Color(0xFFFFF6E6) to 0.66f
            }
            val bl = 0.5f - w / 2
            drawRoundRect(bodyCol.dk(0.45f), P(bl - 0.02f, 0.4f), Size(s * (w + 0.04f), s * 0.52f), CornerRadius(s * 0.04f))
            drawRoundRect(bodyCol, P(bl, 0.42f), Size(s * w, s * 0.48f), CornerRadius(s * 0.03f))
            // 지붕
            val rf = Path().apply { moveTo(P(bl - 0.08f, 0.46f).x, P(bl - 0.08f, 0.46f).y); lineTo(P(0.5f, 0.1f).x, P(0.5f, 0.1f).y); lineTo(P(1f - bl + 0.08f, 0.46f).x, P(1f - bl + 0.08f, 0.46f).y); close() }
            if (p == Place.HOSPITAL || p == Place.LIBRARY) {
                drawRoundRect(roof.dk(0.4f), P(bl - 0.05f, 0.3f), Size(s * (w + 0.1f), s * 0.16f), CornerRadius(s * 0.04f))
                drawRoundRect(roof, P(bl - 0.03f, 0.32f), Size(s * (w + 0.06f), s * 0.12f), CornerRadius(s * 0.03f))
            } else {
                drawPath(rf, roof.dk(0.4f), style = Stroke(s * 0.05f, join = StrokeJoin.Round)); drawPath(rf, Brush.verticalGradient(listOf(roof.lt(0.25f), roof), P(0f, 0.1f).y, P(0f, 0.46f).y))
                drawLine(Color(0x44FFFFFF), P(0.5f, 0.16f), P(bl + 0.02f, 0.42f), s * 0.03f, StrokeCap.Round)
            }
            // 문 + 창문
            drawRoundRect(Color(0xFF8A5A30), P(0.42f, 0.64f), Size(s * 0.16f, s * 0.26f), CornerRadius(s * 0.05f, s * 0.05f))
            drawCircle(Color(0xFFFFD34D), s * 0.014f, P(0.55f, 0.78f))
            for (wx in listOf(bl + 0.06f, 1f - bl - 0.2f)) {
                drawRoundRect(Color(0xFF6B4A2E), P(wx, 0.52f), Size(s * 0.14f, s * 0.14f), CornerRadius(s * 0.02f))
                drawRoundRect(Color(0xFFBFE4FF), P(wx + 0.015f, 0.535f), Size(s * 0.11f, s * 0.11f), CornerRadius(s * 0.015f))
                drawLine(Color(0xFF6B4A2E), P(wx + 0.07f, 0.53f), P(wx + 0.07f, 0.65f), s * 0.015f)
            }
            when (p) {
                Place.SCHOOL -> {
                    drawCircle(Color.White, s * 0.07f, P(0.5f, 0.32f)); drawCircle(Color(0xFF6B4A2E), s * 0.07f, P(0.5f, 0.32f), style = Stroke(s * 0.015f))
                    drawLine(Color(0xFF3A2A20), P(0.5f, 0.32f), P(0.5f, 0.28f), s * 0.012f); drawLine(Color(0xFF3A2A20), P(0.5f, 0.32f), P(0.53f, 0.33f), s * 0.012f)
                    drawLine(Color(0xFF6B4A2E), P(0.5f, 0.1f), P(0.5f, -0.06f), s * 0.015f)
                    drawPath(path(P(0.5f, -0.06f).x to P(0.5f, -0.06f).y, P(0.64f, -0.02f).x to P(0.64f, -0.02f).y, P(0.5f, 0.02f).x to P(0.5f, 0.02f).y), Color(0xFFEB5043))
                }
                Place.HOSPITAL -> {
                    drawRoundRect(Color(0xFFE5533D), P(0.465f, 0.17f), Size(s * 0.07f, s * 0.19f), CornerRadius(s * 0.01f))
                    drawRoundRect(Color(0xFFE5533D), P(0.405f, 0.23f), Size(s * 0.19f, s * 0.07f), CornerRadius(s * 0.01f))
                }
                Place.LIBRARY -> {
                    // 책 간판
                    drawRoundRect(Color(0xFF3D7FE0), P(0.38f, 0.33f), Size(s * 0.12f, s * 0.09f), CornerRadius(s * 0.01f))
                    drawRoundRect(Color(0xFFEB5043), P(0.5f, 0.33f), Size(s * 0.12f, s * 0.09f), CornerRadius(s * 0.01f))
                    drawLine(Color(0xFF3A2A20), P(0.5f, 0.33f), P(0.5f, 0.42f), s * 0.012f)
                }
                else -> {
                    // 굴뚝 + 화분
                    drawRect(roof.dk(0.3f), P(0.66f, 0.16f), Size(s * 0.08f, s * 0.14f))
                    drawCircle(Color(0x66FFFFFF), s * 0.035f, P(0.7f + sin(time * 2f) * 0.01f, 0.1f))
                    drawCircle(Color(0xFFFF6FA6), s * 0.025f, P(bl + 0.08f, 0.86f))
                }
            }
        }
    }
}

/** 배달 스쿠터 (앞에 바라보는 쪽 화살표). c 가운데, s 크기 */
fun DrawScope.drawScooter(c: Offset, s: Float, facing: Dir, keeperColor: Color = Color(0xFFFF8A3D)) {
    // 바라보는 쪽 화살표 (왼쪽·오른쪽을 헷갈리지 않게)
    val ang = when (facing) { Dir.UP -> -90f; Dir.RIGHT -> 0f; Dir.DOWN -> 90f; Dir.LEFT -> 180f }
    rotate(ang, c) {
        val a = Path().apply {
            moveTo(c.x + s * 0.55f, c.y - s * 0.16f); lineTo(c.x + s * 0.82f, c.y); lineTo(c.x + s * 0.55f, c.y + s * 0.16f); close()
        }
        drawLine(Color(0xCCFFFFFF), c + Offset(s * 0.4f, 0f), c + Offset(s * 0.62f, 0f), s * 0.11f, StrokeCap.Round)
        drawPath(a, Color(0xFFFFFFFF), style = Stroke(s * 0.1f, join = StrokeJoin.Round)); drawPath(a, Color(0xFFFF5A7A))
        drawLine(Color(0xFFFF5A7A), c + Offset(s * 0.42f, 0f), c + Offset(s * 0.6f, 0f), s * 0.07f, StrokeCap.Round)
    }
    val flip = facing == Dir.LEFT
    withTransform({ if (flip) scale(-1f, 1f, c) }) {
        val l = c.x - s / 2; val t = c.y - s / 2
        fun P(x: Float, y: Float) = Offset(l + x * s, t + y * s)
        drawCircle(Color(0xFFFFFFFF), s * 0.5f, c)
        drawCircle(Color(0x22000000), s * 0.5f, c, style = Stroke(s * 0.04f))
        // 바퀴
        for (x in listOf(0.27f, 0.74f)) { drawCircle(Color(0xFF3A3A44), s * 0.11f, P(x, 0.72f)); drawCircle(Color(0xFFBFC5CF), s * 0.05f, P(x, 0.72f)) }
        // 몸체
        val body = Path().apply {
            moveTo(P(0.18f, 0.66f).x, P(0.18f, 0.66f).y); lineTo(P(0.6f, 0.66f).x, P(0.6f, 0.66f).y); quadraticTo(P(0.72f, 0.5f).x, P(0.72f, 0.5f).y, P(0.78f, 0.34f).x, P(0.78f, 0.34f).y)
            lineTo(P(0.84f, 0.34f).x, P(0.84f, 0.34f).y); lineTo(P(0.86f, 0.62f).x, P(0.86f, 0.62f).y); lineTo(P(0.84f, 0.7f).x, P(0.84f, 0.7f).y); lineTo(P(0.16f, 0.72f).x, P(0.16f, 0.72f).y); close()
        }
        drawPath(body, keeperColor.dk(0.45f), style = Stroke(s * 0.05f, join = StrokeJoin.Round)); drawPath(body, keeperColor)
        drawLine(Color(0xFF3A3A44), P(0.8f, 0.34f), P(0.72f, 0.24f), s * 0.04f, StrokeCap.Round)
        drawLine(Color(0xFF3A3A44), P(0.68f, 0.22f), P(0.78f, 0.24f), s * 0.05f, StrokeCap.Round)
        drawCircle(Color(0xFFFFE066), s * 0.04f, P(0.87f, 0.42f))
        // 배달 상자
        drawRoundRect(Color(0xFF8A5A30), P(0.1f, 0.3f), Size(s * 0.36f, s * 0.32f), CornerRadius(s * 0.04f))
        drawRoundRect(Color(0xFFD9A066), P(0.12f, 0.32f), Size(s * 0.32f, s * 0.28f), CornerRadius(s * 0.03f))
        drawFish(P(0.15f, 0.38f), s * 0.26f)
        // 헬멧 쓴 머리
        drawCircle(Color(0xFFFFE2C6), s * 0.1f, P(0.58f, 0.28f))
        drawArc(Color(0xFFEB5043), 180f, 180f, true, P(0.47f, 0.15f), Size(s * 0.22f, s * 0.2f))
        drawCircle(Color(0xFF3A2A20), s * 0.014f, P(0.62f, 0.29f))
    }
}
