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
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.poohcjs.bungeoppang.game.Animal

enum class Mood { NORMAL, HAPPY, LOVE, WAIT, SAD }

private data class Look(val head: Color, val inner: Color, val scarf: Color, val coat: Color)

private fun look(a: Animal) = when (a) {
    Animal.CAT -> Look(Color(0xFFF7B867), Color(0xFFFFD9B0), Color(0xFFE8455F), Color(0xFF6D8BD8))
    Animal.DOG -> Look(Color(0xFFEFD2AC), Color(0xFFFFF1DE), Color(0xFF3D9BFF), Color(0xFFE88B4A))
    Animal.RABBIT -> Look(Color(0xFFF8F3F5), Color(0xFFFFD3DC), Color(0xFF9B6CF0), Color(0xFFFFA9C0))
    Animal.BEAR -> Look(Color(0xFFAE7646), Color(0xFFE5C39A), Color(0xFF2FBF8F), Color(0xFFD0573F))
    Animal.PENGUIN -> Look(Color(0xFF2F3650), Color(0xFFF8F8FC), Color(0xFFFFB627), Color(0xFF4C5A80))
    Animal.FOX -> Look(Color(0xFFF2883B), Color(0xFFFFF3E6), Color(0xFF2B7BD6), Color(0xFF7D5BD0))
    Animal.PANDA -> Look(Color(0xFFF9F9FB), Color(0xFFFFFFFF), Color(0xFFE8455F), Color(0xFF3FA66B))
    Animal.PIG -> Look(Color(0xFFFFB8C6), Color(0xFFFF97AC), Color(0xFF3D9BFF), Color(0xFFF2B045))
    Animal.CHICK -> Look(Color(0xFFFFDB4D), Color(0xFFFFF2B0), Color(0xFFE8455F), Color(0xFF52B7E8))
    Animal.HAMSTER -> Look(Color(0xFFF1BE86), Color(0xFFFFF4E6), Color(0xFF9B6CF0), Color(0xFF2FBF8F))
}

/**
 * 손님 한 명 (머리 + 목도리 + 외투). 크기 h(전체 높이)에 맞춰 그린다. 가운데 아래가 기준점.
 */
fun DrawScope.drawAnimal(a: Animal, bottomCenter: Offset, h: Float, mood: Mood = Mood.NORMAL) {
    val s = h / 100f
    withTransform({ translate(bottomCenter.x - 50f * s, bottomCenter.y - 100f * s); scale(s, s, Offset.Zero) }) {
        val L = look(a)
        val outline = Color(0x40000000)
        // 몸 (외투)
        drawRoundRect(L.coat, Offset(22f, 66f), Size(56f, 40f), CornerRadius(22f, 22f))
        drawRoundRect(Color(L.coat.red * 0.7f, L.coat.green * 0.7f, L.coat.blue * 0.7f), Offset(22f, 66f), Size(56f, 40f), CornerRadius(22f, 22f), style = Stroke(1.4f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0x22FFFFFF), Color(0x22000000)), 66f, 106f), Offset(22f, 66f), Size(56f, 40f), CornerRadius(22f, 22f))
        drawLine(Color(0x33000000), Offset(50f, 72f), Offset(50f, 100f), 1.6f)
        drawCircle(Color(0x55FFFFFF), 2.2f, Offset(50f, 80f)); drawCircle(Color(0x55FFFFFF), 2.2f, Offset(50f, 90f))
        // 귀 (머리 뒤)
        ears(a, L, behind = true)
        // 머리
        val head = Offset(50f, 42f)
        val hl = androidx.compose.ui.graphics.lerp(L.head, Color.White, 0.35f)
        val hd = Color(L.head.red * 0.82f, L.head.green * 0.82f, L.head.blue * 0.82f)
        drawCircle(Brush.radialGradient(listOf(hl, L.head, hd), center = Offset(40f, 30f), radius = 42f), 30f, head)
        drawCircle(Brush.verticalGradient(listOf(Color.Transparent, Color(0x18000000)), 50f, 72f), 30f, head)
        drawCircle(Color(L.head.red * 0.66f, L.head.green * 0.66f, L.head.blue * 0.66f), 30f, head, style = Stroke(1.6f))
        ears(a, L, behind = false)
        face(a, L, mood)
        // 목도리
        drawRoundRect(L.scarf, Offset(26f, 64f), Size(48f, 11f), CornerRadius(6f))
        drawRoundRect(L.scarf, Offset(56f, 68f), Size(10f, 22f), CornerRadius(4f))
        for (x in listOf(32f, 42f, 52f, 62f)) drawLine(Color(0x33FFFFFF), Offset(x, 65f), Offset(x, 74f), 2.2f)
        if (mood == Mood.LOVE) heart(Offset(80f, 10f), 9f)
        if (mood == Mood.SAD) drawPath(Path().apply { moveTo(78f, 20f); quadraticTo(84f, 30f, 78f, 33f); quadraticTo(72f, 30f, 78f, 20f) }, Color(0xFF8FD0FF))
    }
}

private fun DrawScope.ears(a: Animal, L: Look, behind: Boolean) {
    when (a) {
        Animal.CAT, Animal.FOX -> if (behind) {
            for (sx in listOf(-1f, 1f)) {
                val p = Path().apply { moveTo(50f + sx * 26f, 30f); lineTo(50f + sx * 28f, 4f); lineTo(50f + sx * 8f, 18f); close() }
                drawPath(p, L.head)
                val q = Path().apply { moveTo(50f + sx * 23f, 27f); lineTo(50f + sx * 25f, 10f); lineTo(50f + sx * 12f, 19f); close() }
                drawPath(q, if (a == Animal.FOX) Color(0xFF3B2A22) else Color(0xFFFFA8B4))
            }
        }
        Animal.RABBIT -> if (behind) {
            for (sx in listOf(-1f, 1f)) {
                withTransform({ rotate(sx * 10f, Offset(50f + sx * 12f, 20f)) }) {
                    drawOval(L.head, Offset(50f + sx * 12f - 8f, -22f), Size(16f, 46f))
                    drawOval(L.inner, Offset(50f + sx * 12f - 4.5f, -16f), Size(9f, 34f))
                }
            }
        }
        Animal.BEAR, Animal.PANDA, Animal.HAMSTER -> if (behind) {
            val c = if (a == Animal.PANDA) Color(0xFF2A2A30) else L.head
            for (sx in listOf(-1f, 1f)) {
                drawCircle(c, if (a == Animal.HAMSTER) 8f else 10f, Offset(50f + sx * 22f, 16f))
                if (a != Animal.PANDA) drawCircle(L.inner, 5f, Offset(50f + sx * 22f, 16f))
            }
        }
        Animal.DOG -> if (!behind) {
            for (sx in listOf(-1f, 1f)) {
                withTransform({ rotate(sx * -14f, Offset(50f + sx * 26f, 22f)) }) {
                    drawOval(Color(0xFFA9703C), Offset(50f + sx * 26f - 8f, 16f), Size(16f, 32f))
                }
            }
        }
        Animal.PIG -> if (behind) {
            for (sx in listOf(-1f, 1f)) {
                drawPath(Path().apply { moveTo(50f + sx * 14f, 16f); lineTo(50f + sx * 26f, 4f); lineTo(50f + sx * 28f, 22f); close() }, L.head)
            }
        }
        Animal.CHICK -> if (!behind) {
            drawPath(Path().apply { moveTo(46f, 13f); quadraticTo(44f, 2f, 50f, 4f); quadraticTo(54f, 0f, 55f, 12f) }, Color(0xFFF2B724), style = Stroke(3f, cap = StrokeCap.Round))
        }
        Animal.PENGUIN -> {}
    }
}

private fun DrawScope.face(a: Animal, L: Look, mood: Mood) {
    val ink = Color(0xFF2B1A10)
    // 얼굴 바탕 (일부 동물)
    when (a) {
        Animal.PENGUIN -> drawPath(Path().apply {
            moveTo(50f, 30f); cubicTo(38f, 18f, 24f, 34f, 30f, 50f); cubicTo(34f, 64f, 66f, 64f, 70f, 50f); cubicTo(76f, 34f, 62f, 18f, 50f, 30f)
        }, L.inner)
        Animal.FOX -> { drawOval(L.inner, Offset(26f, 42f), Size(22f, 20f)); drawOval(L.inner, Offset(52f, 42f), Size(22f, 20f)) }
        Animal.BEAR, Animal.DOG -> drawOval(L.inner, Offset(37f, 44f), Size(26f, 19f))
        Animal.HAMSTER -> { drawOval(L.inner, Offset(24f, 42f), Size(22f, 18f)); drawOval(L.inner, Offset(54f, 42f), Size(22f, 18f)) }
        Animal.PANDA -> { drawOval(Color(0xFF2A2A30), Offset(30f, 32f), Size(15f, 18f)); drawOval(Color(0xFF2A2A30), Offset(55f, 32f), Size(15f, 18f)) }
        Animal.CAT -> {
            drawLine(Color(0x55B86A1E), Offset(50f, 13f), Offset(50f, 22f), 2.5f, StrokeCap.Round)
            drawLine(Color(0x55B86A1E), Offset(42f, 14f), Offset(44f, 22f), 2.5f, StrokeCap.Round)
            drawLine(Color(0x55B86A1E), Offset(58f, 14f), Offset(56f, 22f), 2.5f, StrokeCap.Round)
        }
        else -> {}
    }
    // 눈
    val eyeC = if (a == Animal.PANDA) Color.White else ink
    val ly = 40f
    when (mood) {
        Mood.HAPPY, Mood.LOVE -> for (x in listOf(38f, 62f)) drawPath(Path().apply { moveTo(x - 5f, ly + 2f); quadraticTo(x, ly - 5f, x + 5f, ly + 2f) }, eyeC, style = Stroke(2.8f, cap = StrokeCap.Round))
        else -> for (x in listOf(38f, 62f)) {
            // 반짝이는 큰 눈 (가게 주인과 같은 모양)
            val iris = if (a == Animal.PANDA) Color(0xFF1C1C22) else Color(0xFF3A2418)
            if (a == Animal.PANDA) drawOval(Color.White, Offset(x - 5.6f, ly - 6.6f), Size(11.2f, 13.2f))
            drawOval(Brush.verticalGradient(listOf(iris, androidx.compose.ui.graphics.lerp(iris, Color.White, 0.25f)), ly - 5.5f, ly + 5.5f), Offset(x - 4.4f, ly - 5.4f), Size(8.8f, 10.8f))
            drawCircle(Color.White, 2.1f, Offset(x - 1.4f, ly - 2.3f))
            drawCircle(Color.White.copy(alpha = 0.85f), 1f, Offset(x + 1.7f, ly + 2.1f))
        }
    }
    // 볼
    drawOval(Color(0x66FF6F8A), Offset(25f, 47f), Size(11f, 7f))
    drawOval(Color(0x66FF6F8A), Offset(64f, 47f), Size(11f, 7f))
    // 코·부리·입
    when (a) {
        Animal.PENGUIN, Animal.CHICK -> {
            drawPath(Path().apply { moveTo(44f, 47f); lineTo(56f, 47f); lineTo(50f, 55f); close() }, Color(0xFFFF9F2E))
        }
        Animal.PIG -> {
            drawOval(Color(0xFFFF8FA5), Offset(42f, 44f), Size(16f, 11f))
            drawCircle(Color(0xFFB9506A), 1.8f, Offset(47f, 49.5f)); drawCircle(Color(0xFFB9506A), 1.8f, Offset(53f, 49.5f))
        }
        else -> drawOval(ink, Offset(46.5f, 45.5f), Size(7f, 5f))
    }
    val my = if (a == Animal.PIG) 58f else 54f
    when (mood) {
        Mood.HAPPY, Mood.LOVE -> {
            val m = Path().apply { moveTo(43f, my); quadraticTo(50f, my + 10f, 57f, my); close() }
            drawPath(m, Color(0xFF7A2A2A)); drawOval(Color(0xFFFF8A8A), Offset(46.5f, my + 3f), Size(7f, 4f))
        }
        Mood.SAD -> drawPath(Path().apply { moveTo(45f, my + 4f); quadraticTo(50f, my - 1f, 55f, my + 4f) }, ink, style = Stroke(2.2f, cap = StrokeCap.Round))
        Mood.WAIT -> drawLine(ink, Offset(46f, my + 1f), Offset(54f, my + 1f), 2.2f, StrokeCap.Round)
        Mood.NORMAL -> {
            if (a != Animal.PENGUIN && a != Animal.CHICK) {
                drawPath(Path().apply { moveTo(44f, my - 1f); quadraticTo(47f, my + 3f, 50f, my - 1f); quadraticTo(53f, my + 3f, 56f, my - 1f) }, ink, style = Stroke(2f, cap = StrokeCap.Round))
            }
        }
    }
    // 고양이 수염
    if (a == Animal.CAT) for (sx in listOf(-1f, 1f)) {
        drawLine(Color(0x88573311), Offset(50f + sx * 12f, 48f), Offset(50f + sx * 26f, 45f), 1.2f)
        drawLine(Color(0x88573311), Offset(50f + sx * 12f, 51f), Offset(50f + sx * 26f, 52f), 1.2f)
    }
}

fun DrawScope.heart(c: Offset, r: Float, color: Color = Color(0xFFFF5A7A)) {
    val p = Path().apply {
        moveTo(c.x, c.y + r * 0.9f)
        cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.6f, c.y - r * 1.3f, c.x, c.y - r * 0.4f)
        cubicTo(c.x + r * 0.6f, c.y - r * 1.3f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
        close()
    }
    drawPath(p, color)
}

@Composable
fun AnimalArt(a: Animal, modifier: Modifier, mood: Mood = Mood.NORMAL) {
    Canvas(modifier) {
        val h = minOf(size.height, size.width * 1.1f) * 0.98f
        drawAnimal(a, Offset(size.width / 2, size.height), h, mood)
    }
}
