package io.github.poohcjs.bungeoppang.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.sqrt

/*
 * 캐릭터 몸 그리기 도구.
 * 몸통과 팔을 '한 덩어리'로 그린다: 모든 조각의 테두리를 먼저 그리고 그 위를 색으로 채우면,
 * 조각끼리 겹친 이음매의 선은 덮이고 바깥 실루엣의 테두리만 남는다 (어깨에서 소매가 자연스럽게 이어진다).
 */

/** 어깨(s)에서 손목(w)까지 살짝 굽은 팔: 굵기가 어깨 ws → 손목 ww로 가늘어진다 */
fun armShapes(s: Offset, ctrl: Offset, w: Offset, ws: Float, ww: Float): List<Path> {
    val n = 16
    val left = ArrayList<Offset>(); val right = ArrayList<Offset>()
    for (i in 0..n) {
        val t = i / n.toFloat()
        val p = s * ((1 - t) * (1 - t)) + ctrl * (2 * (1 - t) * t) + w * (t * t)
        val d = (ctrl - s) * (2 * (1 - t)) + (w - ctrl) * (2 * t)
        val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(0.001f)
        val nrm = Offset(-d.y / len, d.x / len)
        val half = (ws + (ww - ws) * t) / 2
        left += p + nrm * half; right += p - nrm * half
    }
    val tube = Path().apply {
        moveTo(left[0].x, left[0].y)
        left.drop(1).forEach { lineTo(it.x, it.y) }
        right.reversed().forEach { lineTo(it.x, it.y) }
        close()
    }
    return listOf(tube, circle(s, ws / 2), circle(w, ww / 2))
}

fun circle(c: Offset, r: Float) = Path().apply { addOval(Rect(c, r)) }

/** 팔 굽힘 점: 어깨와 손목 사이에서 바깥쪽(side: 왼팔 -1, 오른팔 1)으로 조금 */
fun elbow(s: Offset, w: Offset, side: Float, k: Float = 0.14f): Offset {
    val d = w - s
    val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(0.001f)
    var n = Offset(-d.y / len, d.x / len)
    if (n.x * side < 0) n = -n
    return (s + w) / 2f + n * (len * k)
}

/** 여러 조각을 한 덩어리로: 테두리 먼저, 그 위에 색 */
fun DrawScope.drawUnion(shapes: List<Path>, fill: Brush, outline: Color, ow: Float) {
    shapes.forEach { drawPath(it, outline, style = Stroke(ow * 2f)) }
    shapes.forEach { drawPath(it, fill) }
}

/**
 * 소매 끝(소맷부리)과 손. dir: 손목 쪽으로 향하는 방향.
 * 손은 둥근 손(사람) 또는 앞발(동물): 살짝 그림자와 빛.
 */
fun DrawScope.drawCuffAndHand(wrist: Offset, dir: Offset, ww: Float, cuff: Color, cuffLine: Color, hand: Color, handLine: Color, handR: Float) {
    val len = sqrt(dir.x * dir.x + dir.y * dir.y).coerceAtLeast(0.001f)
    val u = dir / len
    val hc = wrist + u * (handR * 0.75f)
    // 손 (소맷부리 아래로 살짝)
    drawCircle(handLine, handR + 0.9f, hc)
    drawCircle(Brush.radialGradient(listOf(lerp(hand, Color.White, 0.3f), hand), hc - Offset(handR * 0.35f, handR * 0.4f), handR * 1.4f), handR, hc)
    // 소맷부리: 팔 방향에 수직인 도톰한 띠
    val nrm = Offset(-u.y, u.x)
    val a = wrist + nrm * (ww * 0.47f) - u * 0.8f
    val b = wrist - nrm * (ww * 0.47f) - u * 0.8f
    drawLine(cuffLine, a, b, ww * 0.36f + 1.5f, StrokeCap.Round)
    drawLine(cuff, a, b, ww * 0.36f, StrokeCap.Round)
}

/** 팔 안쪽 주름 (몸통 쪽 가장자리를 따라 옅게): 팔이 몸 앞에 있는 느낌 */
fun DrawScope.drawArmCrease(s: Offset, ctrl: Offset, w: Offset, ws: Float, ww: Float, side: Float, color: Color) {
    val pts = (4..15).map { i ->
        val t = i / 16f
        val p = s * ((1 - t) * (1 - t)) + ctrl * (2 * (1 - t) * t) + w * (t * t)
        val d = (ctrl - s) * (2 * (1 - t)) + (w - ctrl) * (2 * t)
        val len = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(0.001f)
        var nrm = Offset(-d.y / len, d.x / len)
        if (nrm.x * side > 0) nrm = -nrm   // 몸통 쪽
        p + nrm * ((ws + (ww - ws) * t) / 2 - 0.7f)
    }
    val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
    drawPath(path, color, style = Stroke(1.3f, cap = StrokeCap.Round))
}
