package io.github.poohcjs.bungeoppang.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.Jua

/** 붕어빵 모양: 200×120 칸 안, 왼쪽을 본다 (앱 아이콘과 같은 모양) */
object Fish {
    const val W = 200f
    const val H = 120f

    val path: Path by lazy {
        Path().apply {
            moveTo(14f, 64f)
            cubicTo(16f, 34f, 56f, 14f, 100f, 15f)
            cubicTo(128f, 16f, 148f, 28f, 160f, 44f)
            lineTo(190f, 22f)
            quadraticTo(200f, 22f, 198f, 34f)
            quadraticTo(184f, 62f, 198f, 90f)
            quadraticTo(200f, 102f, 190f, 102f)
            lineTo(160f, 82f)
            cubicTo(148f, 98f, 128f, 110f, 100f, 110f)
            cubicTo(56f, 111f, 16f, 94f, 14f, 64f)
            close()
        }
    }
}

/** 구운 자국 점 (몸통 안쪽, 늘 같은 자리) */
private val grain: List<Triple<Float, Float, Float>> = kotlin.random.Random(5).let { r ->
    List(40) { Triple(30f + r.nextFloat() * 130f, 30f + r.nextFloat() * 64f, 1f + r.nextFloat() * 1.8f) }
        .filter { (x, y, _) -> val dx = (x - 92f) / 72f; val dy = (y - 62f) / 40f; dx * dx + dy * dy < 1f }
}

private val RAW = Color(0xFFF7E7BF)
private val GOLDEN = Color(0xFFEFA845)
private val BROWN = Color(0xFFB0612A)
private val BURNT = Color(0xFF3A2416)

/** 익은 정도에 따른 빵 색: 0 날반죽 → 1 노릇노릇 → 1.5 갈색 → 2 탐 */
fun breadColor(d: Float): Color = when {
    d <= 1f -> lerp(RAW, GOLDEN, d.coerceIn(0f, 1f))
    d <= 1.5f -> lerp(GOLDEN, BROWN, (d - 1f) / 0.5f)
    else -> lerp(BROWN, BURNT, ((d - 1.5f) / 0.5f).coerceAtMost(1f))
}

enum class Face { NONE, HAPPY, WOW, THINK, CHEER, SLEEPY }

/**
 * 붕어빵 한 마리. topLeft·width는 화면 좌표, 높이는 width × 0.6.
 * face가 있으면 붕붕이(마스코트) 얼굴을 그린다.
 */
fun DrawScope.drawFish(
    topLeft: Offset,
    width: Float,
    doneness: Float = 1f,
    face: Face = Face.NONE,
    flip: Boolean = false,
    alpha: Float = 1f,
) {
    val s = width / Fish.W
    withTransform({
        translate(topLeft.x, topLeft.y)
        if (flip) { translate(width, 0f); scale(-1f, 1f, Offset.Zero) }
        scale(s, s, Offset.Zero)
    }) {
        val base = breadColor(doneness)
        val light = lerp(base, Color(0xFFFFF3D6), 0.45f)
        val dark = lerp(base, Color(0xFF5A2C0C), 0.35f)
        val line = lerp(base, Color(0xFF4A2408), 0.55f)
        val crust = lerp(base, Color(0xFFFFE6A8), 0.25f)
        // 그림자
        withTransform({ translate(0f, 5f) }) { drawPath(Fish.path, Color(0x30000000), alpha = alpha) }
        // 바삭한 날개 (틀 밖으로 살짝 넘친 얇은 반죽)
        withTransform({ scale(1.045f, 1.075f, Offset(100f, 62f)) }) {
            drawPath(Fish.path, crust.copy(alpha = 0.9f * alpha))
            drawPath(Fish.path, lerp(crust, line, 0.5f).copy(alpha = 0.5f * alpha), style = Stroke(2f, join = StrokeJoin.Round))
        }
        // 몸통: 가운데 밝고, 가장자리로 노릇하게 더 구워진 색
        drawPath(Fish.path, Brush.radialGradient(listOf(light, base, dark), center = Offset(82f, 46f), radius = 135f), alpha = alpha)
        drawPath(Fish.path, Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, dark.copy(alpha = 0.45f)), center = Offset(96f, 58f), radius = 105f), alpha = alpha)
        // 구운 자국 (점점이)
        grain.forEach { (x, y, r) -> drawCircle(dark.copy(alpha = 0.16f * alpha), r, Offset(x, y)) }
        // 위쪽 빛
        drawPath(Fish.path, Brush.verticalGradient(listOf(Color(0x48FFFFFF), Color.Transparent), startY = 14f, endY = 62f), alpha = alpha)
        drawPath(Fish.path, line, style = Stroke(4.2f, join = StrokeJoin.Round), alpha = alpha)
        // 도드라진 무늬: 아래에 그림자, 위에 빛을 겹쳐 틀 무늬가 볼록하게
        fun emboss(p: Path, w: Float) {
            withTransform({ translate(0f, 1.6f) }) { drawPath(p, line.copy(alpha = 0.6f * alpha), style = Stroke(w, cap = StrokeCap.Round)) }
            withTransform({ translate(0f, -1.4f) }) { drawPath(p, light.copy(alpha = 0.55f * alpha), style = Stroke(w * 0.7f, cap = StrokeCap.Round)) }
        }
        emboss(Path().apply { moveTo(72f, 32f); quadraticTo(88f, 63f, 72f, 94f) }, 3.2f)
        for ((row, y) in listOf(42f, 61f, 80f).withIndex()) {
            var x = 96f + (if (row % 2 == 1) 9f else 0f)
            while (x < 152f - row * 2) {
                emboss(Path().apply { moveTo(x - 7f, y); quadraticTo(x, y + 9f, x + 7f, y) }, 2.6f)
                x += 17f
            }
        }
        emboss(Path().apply { moveTo(104f, 22f); quadraticTo(118f, 10f, 132f, 24f) }, 2.6f)
        emboss(Path().apply { moveTo(170f, 52f); lineTo(186f, 40f); moveTo(170f, 64f); lineTo(188f, 64f); moveTo(170f, 76f); lineTo(186f, 88f) }, 2.4f)
        // 반들반들 윤기
        drawPath(Path().apply { moveTo(48f, 30f); quadraticTo(90f, 14f, 140f, 30f) }, Color.White.copy(alpha = 0.14f * alpha), style = Stroke(10f, cap = StrokeCap.Round))
        drawPath(Path().apply { moveTo(58f, 27f); quadraticTo(92f, 16f, 126f, 25f) }, Color.White.copy(alpha = 0.32f * alpha), style = Stroke(3.5f, cap = StrokeCap.Round))
        // 얼굴
        when (face) {
            Face.NONE -> {
                drawCircle(light.copy(alpha = 0.6f * alpha), 8.5f, Offset(44f, 49f))
                drawCircle(line, 6.5f, Offset(44f, 50f), alpha = alpha)
                drawCircle(Color.White.copy(alpha = 0.8f * alpha), 2.2f, Offset(42f, 47.5f))
            }
            else -> drawMascotFace(face, alpha)
        }
    }
}

private fun DrawScope.drawMascotFace(face: Face, alpha: Float) {
    val ink = Color(0xFF3A1F0C).copy(alpha = alpha)
    val eye = Offset(48f, 50f)
    when (face) {
        Face.CHEER, Face.SLEEPY -> {
            // 웃는 눈 ^
            drawPath(Path().apply { moveTo(eye.x - 10f, eye.y + 3f); quadraticTo(eye.x, eye.y - 9f, eye.x + 10f, eye.y + 3f) }, ink,
                style = Stroke(4.5f, cap = StrokeCap.Round))
        }
        else -> {
            drawCircle(ink, 11f, eye)
            drawCircle(Color.White.copy(alpha = alpha), 4.2f, eye + Offset(-3.5f, -4f))
            drawCircle(Color.White.copy(alpha = 0.8f * alpha), 2f, eye + Offset(4f, 4f))
            if (face == Face.THINK) drawArc(ink, 200f, 120f, false, Offset(eye.x - 13f, eye.y - 22f), Size(26f, 14f), style = Stroke(3f, cap = StrokeCap.Round))
        }
    }
    // 볼
    drawOval(Color(0xFFFF7E86).copy(alpha = 0.55f * alpha), Offset(34f, 66f), Size(20f, 11f))
    // 입
    when (face) {
        Face.WOW -> drawOval(ink, Offset(19f, 66f), Size(10f, 12f))
        Face.THINK -> drawLine(ink, Offset(20f, 72f), Offset(29f, 71f), 3.5f, StrokeCap.Round)
        Face.CHEER -> {
            val m = Path().apply { moveTo(17f, 66f); quadraticTo(24f, 82f, 33f, 68f); close() }
            drawPath(m, ink)
            drawOval(Color(0xFFFF8A8A).copy(alpha = alpha), Offset(21f, 72f), Size(8f, 5f))
        }
        Face.SLEEPY -> drawLine(ink, Offset(19f, 71f), Offset(28f, 71f), 3f, StrokeCap.Round)
        else -> drawPath(Path().apply { moveTo(18f, 67f); quadraticTo(24f, 76f, 31f, 68f) }, ink, style = Stroke(3.6f, cap = StrokeCap.Round))
    }
}

/** 붕붕이 모자 (가게 꾸미기). 붕어빵 그림과 같은 좌표계(200×120)를 쓴다 */
fun DrawScope.drawHat(topLeft: Offset, width: Float, hat: String, flip: Boolean = false) {
    if (hat.isEmpty() || hat == "hat:none") return
    val s = width / Fish.W
    withTransform({
        translate(topLeft.x, topLeft.y)
        if (flip) { translate(width, 0f); scale(-1f, 1f, Offset.Zero) }
        scale(s, s, Offset.Zero)
    }) {
        when (hat) {
            "hat:ribbon" -> {
                val c = Color(0xFFE84A5F)
                drawPath(Path().apply { moveTo(70f, 18f); lineTo(52f, 4f); lineTo(50f, 30f); close() }, c)
                drawPath(Path().apply { moveTo(70f, 18f); lineTo(88f, 2f); lineTo(92f, 28f); close() }, c)
                drawCircle(Color(0xFFC2304A), 8f, Offset(70f, 18f))
                drawCircle(Color.White.copy(alpha = 0.5f), 2.5f, Offset(67f, 15f))
            }
            "hat:beanie" -> {
                val c = Color(0xFF4A7BD9)
                drawPath(Path().apply { moveTo(40f, 30f); cubicTo(44f, -6f, 104f, -10f, 112f, 26f); close() }, c)
                drawRoundRect(Color(0xFFF4F4F8), Offset(36f, 22f), Size(80f, 14f), androidx.compose.ui.geometry.CornerRadius(7f))
                for (x in listOf(50f, 66f, 82f, 98f)) drawLine(Color(0x22000000), Offset(x, 24f), Offset(x, 34f), 2f)
                drawCircle(Color(0xFFF4F4F8), 11f, Offset(76f, -4f))
            }
            "hat:chef" -> {
                val w = Color(0xFFFFFFFF)
                drawRoundRect(w, Offset(48f, 4f), Size(56f, 28f), androidx.compose.ui.geometry.CornerRadius(4f))
                drawCircle(w, 18f, Offset(56f, -4f)); drawCircle(w, 22f, Offset(76f, -12f)); drawCircle(w, 18f, Offset(96f, -4f))
                drawRoundRect(Color(0x14000000), Offset(48f, 22f), Size(56f, 10f), androidx.compose.ui.geometry.CornerRadius(3f))
                drawLine(Color(0x22000000), Offset(64f, 6f), Offset(64f, 22f), 1.5f); drawLine(Color(0x22000000), Offset(88f, 6f), Offset(88f, 22f), 1.5f)
            }
            "hat:crown" -> {
                val g = Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFF0A92B)), startY = -12f, endY = 30f)
                drawPath(Path().apply {
                    moveTo(46f, 30f); lineTo(42f, 0f); lineTo(60f, 14f); lineTo(76f, -10f); lineTo(92f, 14f); lineTo(110f, 0f); lineTo(106f, 30f); close()
                }, g)
                drawCircle(Color(0xFFE8455F), 5f, Offset(76f, 16f)); drawCircle(Color(0xFF3D9BFF), 4f, Offset(58f, 22f)); drawCircle(Color(0xFF2FBF8F), 4f, Offset(94f, 22f))
                drawCircle(Color(0xFFFFF6C8), 3.5f, Offset(42f, 0f)); drawCircle(Color(0xFFFFF6C8), 3.5f, Offset(76f, -10f)); drawCircle(Color(0xFFFFF6C8), 3.5f, Offset(110f, 0f))
            }
        }
    }
}

/** 붕어빵 그림 (속 표시 동그라미 포함) */
@Composable
fun BreadArt(
    modifier: Modifier,
    doneness: Float = 1f,
    filling: Filling? = null,
    face: Face = Face.NONE,
    hat: String = "",
    flip: Boolean = false,
) {
    val tm = rememberTextMeasurer()
    Canvas(modifier) {
        // 칸 안에 비율 맞춰 가운데
        val w = minOf(size.width, size.height / 0.6f) * (if (hat.isNotEmpty() && hat != "hat:none") 0.92f else 1f)
        val h = w * 0.6f
        val left = (size.width - w) / 2
        val top = (size.height - h) / 2 + (if (hat.isNotEmpty() && hat != "hat:none") h * 0.08f else 0f)
        drawFish(Offset(left, top), w, doneness, face, flip)
        drawHat(Offset(left, top), w, hat, flip)
        if (filling != null) {
            val s = w / Fish.W
            val c = Offset(left + (if (flip) Fish.W - 120f else 120f) * s, top + 64f * s)
            val r = 19f * s
            drawCircle(Color(0x33000000), r + 2.5f * s, c + Offset(0f, 2f * s))
            drawCircle(Color.White, r + 2.5f * s, c)
            drawCircle(C.of(filling.argb), r, c)
            val style = TextStyle(fontFamily = Jua, fontSize = (r * 1.15f / density).sp, color = if (filling == Filling.CUSTARD || filling == Filling.CHEESE) C.Ink else Color.White)
            val m = tm.measure(filling.short, style)
            drawText(m, topLeft = c - Offset(m.size.width / 2f, m.size.height / 2f))
        }
    }
}
