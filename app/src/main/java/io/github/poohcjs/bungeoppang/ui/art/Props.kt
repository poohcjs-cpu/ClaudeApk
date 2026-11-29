package io.github.poohcjs.bungeoppang.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.game.Feeling
import io.github.poohcjs.bungeoppang.game.Prop
import io.github.poohcjs.bungeoppang.ui.Jua
import kotlin.math.cos
import kotlin.math.sin

/** 손님 그림과 같은 칸(100×100, 가운데 아래 기준)에서 물건이 놓이는 자리 */
fun propAnchor(p: Prop): Offset = when (p) {
    Prop.TROPHY -> Offset(17f, 56f)
    Prop.GIFT -> Offset(50f, 84f)
    Prop.MASK -> Offset(50f, 53f)
    Prop.UMBRELLA -> Offset(86f, 10f)
    Prop.ICECREAM -> Offset(13f, 66f)
    Prop.BANDAGE -> Offset(64f, 28f)
    Prop.CLOCK -> Offset(12f, 4f)
    Prop.PAPER -> Offset(89f, 57f)
    Prop.BALLOON -> Offset(13f, 0f)
    Prop.NONE -> Offset(50f, 42f)
}

/** 물건을 든 손의 자리 (팔이 거기까지 뻗는다). 통화 중이면 오른손은 귀 옆 */
fun propHands(p: Prop, phone: Boolean): Hands {
    val h = when (p) {
        Prop.TROPHY -> Hands(left = Offset(17f, 72.5f))
        Prop.GIFT -> Hands(left = Offset(33f, 86f), right = Offset(67f, 86f))
        Prop.UMBRELLA -> Hands(right = Offset(82f, 77f))
        Prop.PAPER -> Hands(right = Offset(81f, 70f))
        Prop.BALLOON -> Hands(left = Offset(18f, 77f))
        Prop.ICECREAM -> Hands(left = Offset(19f, 74f))
        else -> Hands()
    }
    return if (phone) h.copy(right = Offset(80f, 56f)) else h
}

/**
 * 손님이 든 물건·쓴 것·통화 중인 휴대폰. drawAnimal(hands = propHands(..)) 다음에 같은 자리·크기로 그린다.
 * 물건을 쥔 앞발은 물건 위에 다시 그려 '쥔' 모습이 되게 한다.
 */
fun DrawScope.drawCustomerProps(prop: Prop, phone: Boolean, bottomCenter: Offset, h: Float, tm: TextMeasurer? = null, paw: Color = Color(0xFFFFE2C6)) {
    val s = h / 100f
    withTransform({ translate(bottomCenter.x - 50f * s, bottomCenter.y - 100f * s); scale(s, s, Offset.Zero) }) {
        val hands = propHands(prop, phone)
        when (prop) {
            Prop.TROPHY -> withTransform({ translate(-5f, -14f) }) {
                val gold = Brush.verticalGradient(listOf(Color(0xFFFFE89A), Color(0xFFF2B724), Color(0xFFC98A1E)), 52f, 86f)
                drawArc(Color(0xFFD9A41E), 90f, 180f, false, Offset(4f, 56f), Size(12f, 12f), style = Stroke(2.6f))
                drawArc(Color(0xFFD9A41E), -90f, 180f, false, Offset(28f, 56f), Size(12f, 12f), style = Stroke(2.6f))
                drawPath(Path().apply { moveTo(9f, 52f); lineTo(35f, 52f); quadraticTo(34f, 72f, 22f, 74f); quadraticTo(10f, 72f, 9f, 52f); close() }, gold)
                drawRect(Color(0xFFC98A1E), Offset(20f, 74f), Size(4f, 7f))
                drawRoundRect(Color(0xFF8E5A2B), Offset(13f, 81f), Size(18f, 6f), CornerRadius(2f))
                drawCircle(Color(0x99FFFFFF), 2.4f, Offset(15f, 57f))
                drawStarShape(Offset(22f, 62f), 4.4f, Color(0xFFFFF6C8))
            }
            Prop.GIFT -> {
                drawRoundRect(Color(0xFFFF6B8B), Offset(35f, 77f), Size(30f, 19f), CornerRadius(3f))
                drawRoundRect(Color(0xFFC94765), Offset(35f, 77f), Size(30f, 19f), CornerRadius(3f), style = Stroke(1f))
                drawRoundRect(Color(0xFFFF8FA8), Offset(33f, 73f), Size(34f, 7f), CornerRadius(2f))
                drawRect(Color(0xFFFFD34D), Offset(47.5f, 73f), Size(5f, 23f))
                drawOval(Color(0xFFFFD34D), Offset(39f, 66f), Size(11f, 8f), style = Stroke(2.8f))
                drawOval(Color(0xFFFFD34D), Offset(50f, 66f), Size(11f, 8f), style = Stroke(2.8f))
            }
            Prop.MASK -> {
                drawLine(Color(0xFFDDE6F0), Offset(36f, 47f), Offset(22f, 42f), 1.6f)
                drawLine(Color(0xFFDDE6F0), Offset(64f, 47f), Offset(78f, 42f), 1.6f)
                drawRoundRect(Color.White, Offset(35f, 44f), Size(30f, 18f), CornerRadius(7f))
                drawRoundRect(Color(0xFFB9C6D6), Offset(35f, 44f), Size(30f, 18f), CornerRadius(7f), style = Stroke(1.2f))
                for (y in listOf(50f, 55f)) drawLine(Color(0xFFD5DEE8), Offset(38f, y), Offset(62f, y), 1.1f)
            }
            Prop.UMBRELLA -> {
                drawLine(Color(0xFF5A4636), Offset(81f, 86f), Offset(88f, 8f), 2.4f, StrokeCap.Round)
                // 바람에 뒤집힌 우산
                drawPath(Path().apply { moveTo(70f, -8f); quadraticTo(88f, 12f, 106f, -4f); lineTo(100f, 6f); quadraticTo(88f, 16f, 76f, 4f); close() }, Color(0xFF6BB8FF))
                for (x in listOf(74f, 82f, 92f, 101f)) drawLine(Color(0xFF3D6E9E), Offset(88f, 9f), Offset(x, -2f + (x - 88f) * (x - 88f) / 60f), 1.2f)
                drawLine(Color(0xFF3D6E9E), Offset(102f, -3f), Offset(108f, -9f), 1.2f)
                for ((x, y) in listOf(66f to 14f, 98f to 22f, 74f to 28f, 104f to 34f)) drawLine(Color(0xAA6BB8FF), Offset(x, y), Offset(x - 2f, y + 6f), 1.6f, StrokeCap.Round)
            }
            Prop.ICECREAM -> {
                // 빈 콘을 든 손 + 툭 떨어지는 아이스크림
                withTransform({ rotate(-18f, Offset(19f, 74f)) }) {
                    drawPath(Path().apply { moveTo(12f, 58f); lineTo(26f, 58f); lineTo(19f, 76f); close() }, Color(0xFFE0A35C))
                    for (k in 0 until 3) drawLine(Color(0xFFB87A3A), Offset(14f + k * 4f, 60f), Offset(17f + k * 2.4f, 70f), 0.8f)
                    drawOval(Color(0xFFF0C080), Offset(11.5f, 56.5f), Size(15f, 4f))
                }
                drawCircle(Color(0xFFFFB3CC), 7f, Offset(6f, 82f))
                drawCircle(Color(0xFFFF9EBB), 7f, Offset(6f, 82f), style = Stroke(1f))
                drawCircle(Color(0x88FFFFFF), 2f, Offset(4f, 80f))
                for ((x, y) in listOf(1f to 72f, 10f to 71f, 5.5f to 68f)) drawLine(Color(0x99A0A8C0), Offset(x, y), Offset(x, y + 4f), 1.2f, StrokeCap.Round)
            }
            Prop.BANDAGE -> {
                withTransform({ rotate(-30f, Offset(64f, 28f)) }) {
                    drawRoundRect(Color(0xFFF7D0A8), Offset(55f, 25f), Size(18f, 7f), CornerRadius(3.5f))
                    drawRoundRect(Color(0xFFE9B88A), Offset(61f, 25.5f), Size(6f, 6f), CornerRadius(1.5f))
                    for (k in 0 until 2) drawCircle(Color(0x66B07A50), 0.7f, Offset(57.5f + k * 13f, 28.5f))
                }
            }
            Prop.CLOCK -> {
                // 생각 풍선 속 시계
                drawCircle(Color.White, 2.2f, Offset(30f, 20f)); drawCircle(Color.White, 3.2f, Offset(24f, 14f))
                drawCircle(Color.White, 14f, Offset(10f, 0f))
                drawCircle(Color(0x22000000), 14f, Offset(10f, 0f), style = Stroke(1f))
                drawCircle(Color(0xFFEB5043), 10f, Offset(10f, 0f))
                drawCircle(Color.White, 8f, Offset(10f, 0f))
                drawCircle(Color(0xFFEB5043), 3f, Offset(3f, -10f)); drawCircle(Color(0xFFEB5043), 3f, Offset(17f, -10f))
                drawLine(Color(0xFF2B1A10), Offset(10f, 0f), Offset(10f, -6f), 1.6f, StrokeCap.Round)
                drawLine(Color(0xFF2B1A10), Offset(10f, 0f), Offset(15f, 2f), 1.6f, StrokeCap.Round)
            }
            Prop.PAPER -> {
                withTransform({ rotate(8f, Offset(89f, 57f)) }) {
                    drawRoundRect(Color(0x33000000), Offset(79f, 44f), Size(22f, 30f), CornerRadius(2f))
                    drawRoundRect(Color.White, Offset(78f, 42f), Size(22f, 30f), CornerRadius(2f))
                    for (k in 0 until 4) drawLine(Color(0xFFCFD8E3), Offset(81f, 56f + k * 4f), Offset(97f, 56f + k * 4f), 1f)
                    drawCircle(Color(0xFFEB5043), 7f, Offset(89f, 49.5f), style = Stroke(1.6f))
                    if (tm != null) {
                        val m = tm.measure("100", TextStyle(fontFamily = Jua, fontSize = (6f * s / density).sp, color = Color(0xFFEB5043)))
                        // 글자는 화면 크기로 재고, 이 칸의 크기로 되돌려 놓는다
                        withTransform({ scale(1f / s, 1f / s, Offset(89f, 49.5f)) }) {
                            drawText(m, topLeft = Offset(89f - m.size.width / 2f, 49.5f - m.size.height / 2f))
                        }
                    }
                }
            }
            Prop.BALLOON -> {
                // 왼손에 든 풍선
                drawPath(Path().apply { moveTo(18f, 77f); quadraticTo(6f, 48f, 14f, 13f) }, Color(0xFF8A7A6A), style = Stroke(1f))
                drawOval(Brush.radialGradient(listOf(Color(0xFFFF9EB5), Color(0xFFFF4D7A)), Offset(9f, -6f), 18f), Offset(2f, -14f), Size(22f, 27f))
                drawPath(Path().apply { moveTo(13f, 12f); lineTo(11f, 16f); lineTo(17f, 16f); close() }, Color(0xFFFF4D7A))
                drawOval(Color(0x88FFFFFF), Offset(6f, -9f), Size(5f, 8f))
            }
            Prop.NONE -> {}
        }
        // 물건을 쥔 앞발 (물건 위에)
        if (prop != Prop.NONE) { hands.left?.let { drawPaw(paw, it) }; if (!phone) hands.right?.let { drawPaw(paw, it) } }
        if (phone) {
            // 귀에 댄 휴대폰
            withTransform({ rotate(14f, Offset(80f, 46f)) }) {
                drawRoundRect(Color(0xFF2E3550), Offset(76f, 32f), Size(10f, 22f), CornerRadius(3f))
                drawRoundRect(Color(0xFF7FB6F2), Offset(77.5f, 34.5f), Size(7f, 15f), CornerRadius(1.5f))
            }
            drawPaw(paw, Offset(80f, 56f))
            // 소리 물결
            for (k in 0 until 2) drawArc(Color(0x996BB8FF), -60f, 120f, false, Offset(84f + k * 5f, 34f - k * 3f), Size(10f + k * 6f, 16f + k * 6f), style = Stroke(1.6f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawStarShape(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (k in 0 until 10) {
        val a = -Math.PI.toFloat() / 2 + k * Math.PI.toFloat() / 5
        val rr = if (k % 2 == 0) r else r * 0.45f
        val pt = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
        if (k == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
    }
    p.close()
    drawPath(p, color)
}

/** 마음 얼굴 (보기 단추): 동그란 얼굴에 그 마음의 표정 */
fun DrawScope.drawFeelingFace(f: Feeling) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = w * 0.42f
    fun p(x: Float, y: Float) = c + Offset(x * r, y * r)
    val base = when (f) {
        Feeling.HAPPY -> Color(0xFFFFD34D); Feeling.SAD -> Color(0xFF9CC8F5); Feeling.ANGRY -> Color(0xFFFF8A6B)
        Feeling.WORRIED -> Color(0xFFC9B6F2); Feeling.HURRY -> Color(0xFFFFB25C); Feeling.SICK -> Color(0xFFB9DE95)
    }
    val ink = Color(0xFF3A2418)
    drawCircle(Color(0x22000000), r, c + Offset(0f, w * 0.03f))
    drawCircle(Brush.radialGradient(listOf(lerpWhite(base, 0.45f), base), p(-0.35f, -0.4f), r * 1.5f), r, c)
    val st = w * 0.045f
    // 눈
    when (f) {
        Feeling.HAPPY -> for (x in listOf(-0.38f, 0.38f)) drawArc(ink, 200f, 140f, false, p(x - 0.17f, -0.3f), Size(r * 0.34f, r * 0.3f), style = Stroke(st, cap = StrokeCap.Round))
        Feeling.SICK -> for (x in listOf(-0.38f, 0.38f)) drawLine(ink, p(x - 0.15f, -0.12f), p(x + 0.15f, -0.12f), st, StrokeCap.Round)
        else -> for (x in listOf(-0.36f, 0.36f)) {
            drawOval(ink, p(x - 0.1f, -0.28f), Size(r * 0.2f, r * 0.27f))
            drawCircle(Color.White, r * 0.045f, p(x - 0.03f, -0.21f))
        }
    }
    // 눈썹
    when (f) {
        Feeling.ANGRY -> { drawLine(ink, p(-0.6f, -0.52f), p(-0.18f, -0.36f), st, StrokeCap.Round); drawLine(ink, p(0.6f, -0.52f), p(0.18f, -0.36f), st, StrokeCap.Round) }
        Feeling.SAD, Feeling.WORRIED, Feeling.SICK -> { drawLine(ink, p(-0.58f, -0.4f), p(-0.2f, -0.54f), st, StrokeCap.Round); drawLine(ink, p(0.58f, -0.4f), p(0.2f, -0.54f), st, StrokeCap.Round) }
        Feeling.HURRY -> for (x in listOf(-0.36f, 0.36f)) drawArc(ink, 200f, 140f, false, p(x - 0.17f, -0.66f), Size(r * 0.34f, r * 0.2f), style = Stroke(st * 0.9f, cap = StrokeCap.Round))
        else -> {}
    }
    // 볼
    if (f == Feeling.HAPPY || f == Feeling.SICK || f == Feeling.ANGRY) for (x in listOf(-0.6f, 0.6f)) drawOval(Color(0x77FF5A6E), p(x - 0.14f, 0.02f), Size(r * 0.28f, r * 0.16f))
    // 입
    when (f) {
        Feeling.HAPPY -> { drawArc(Color(0xFF7A2A2A), 0f, 180f, true, p(-0.34f, 0.08f), Size(r * 0.68f, r * 0.5f)); drawOval(Color(0xFFFF8A8A), p(-0.14f, 0.32f), Size(r * 0.28f, r * 0.14f)) }
        Feeling.SAD -> drawArc(ink, 200f, 140f, false, p(-0.3f, 0.34f), Size(r * 0.6f, r * 0.36f), style = Stroke(st, cap = StrokeCap.Round))
        Feeling.ANGRY -> { drawArc(Color(0xFF7A2A2A), 180f, 180f, true, p(-0.3f, 0.3f), Size(r * 0.6f, r * 0.34f)); drawLine(Color.White, p(-0.24f, 0.42f), p(0.24f, 0.42f), st * 0.6f) }
        Feeling.WORRIED, Feeling.SICK -> drawPath(Path().apply {
            moveTo(p(-0.32f, 0.38f).x, p(-0.32f, 0.38f).y)
            quadraticTo(p(-0.2f, 0.26f).x, p(-0.2f, 0.26f).y, p(-0.08f, 0.38f).x, p(-0.08f, 0.38f).y)
            quadraticTo(p(0.04f, 0.5f).x, p(0.04f, 0.5f).y, p(0.14f, 0.38f).x, p(0.14f, 0.38f).y)
            quadraticTo(p(0.24f, 0.28f).x, p(0.24f, 0.28f).y, p(0.32f, 0.38f).x, p(0.32f, 0.38f).y)
        }, ink, style = Stroke(st, cap = StrokeCap.Round))
        Feeling.HURRY -> drawOval(Color(0xFF7A2A2A), p(-0.13f, 0.24f), Size(r * 0.26f, r * 0.32f))
    }
    // 표시: 눈물·땀·빠직·열
    fun drop(x: Float, y: Float, k: Float, col: Color = Color(0xFF5FB2F5)) {
        val q = p(x, y); val rr = r * k
        drawPath(Path().apply { moveTo(q.x, q.y - rr * 1.8f); quadraticTo(q.x + rr * 1.1f, q.y - rr * 0.2f, q.x, q.y + rr); quadraticTo(q.x - rr * 1.1f, q.y - rr * 0.2f, q.x, q.y - rr * 1.8f) }, col)
    }
    when (f) {
        Feeling.SAD -> drop(0.42f, 0.08f, 0.1f)
        Feeling.WORRIED -> drop(0.8f, -0.5f, 0.11f, Color(0xFF8FD0FF))
        Feeling.HURRY -> { drop(0.86f, -0.62f, 0.11f, Color(0xFF8FD0FF)); drop(-0.86f, -0.5f, 0.09f, Color(0xFF8FD0FF)) }
        Feeling.ANGRY -> {
            val q = p(0.72f, -0.74f)
            for (k in 0 until 4) withTransform({ rotate(k * 90f + 45f, q) }) {
                drawPath(Path().apply { moveTo(q.x - r * 0.1f, q.y - r * 0.22f); quadraticTo(q.x, q.y - r * 0.1f, q.x + r * 0.1f, q.y - r * 0.22f) }, Color(0xFFE8343A), style = Stroke(st * 0.8f, cap = StrokeCap.Round))
            }
        }
        Feeling.SICK -> {
            // 입에 문 체온계
            drawLine(Color.White, p(0.12f, 0.4f), p(0.62f, 0.62f), st * 1.6f, StrokeCap.Round)
            drawLine(Color(0xFFEB5043), p(0.44f, 0.54f), p(0.62f, 0.62f), st * 0.9f, StrokeCap.Round)
        }
        Feeling.HAPPY -> {}
    }
}

private fun lerpWhite(c: Color, f: Float) = Color(c.red + (1 - c.red) * f, c.green + (1 - c.green) * f, c.blue + (1 - c.blue) * f, c.alpha)
