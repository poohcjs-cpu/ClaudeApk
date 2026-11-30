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

/** 손님 표정. ANGRY·WORRIED·HURRY·SICK은 '손님 마음' 놀이에서 마음을 읽는 단서 */
enum class Mood { NORMAL, HAPPY, LOVE, WAIT, SAD, ANGRY, WORRIED, HURRY, SICK }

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

/** 손 위치 (100칸 좌표, 왼쪽은 화면 왼쪽). null이면 팔을 자연스럽게 내린다 */
data class Hands(val left: Offset? = null, val right: Offset? = null)

private fun Color.dk(f: Float) = Color(red * f, green * f, blue * f, alpha)
private fun Color.lt(f: Float) = androidx.compose.ui.graphics.lerp(this, Color.White, f)

/** 손(앞발) 색: 판다는 까만 팔, 나머지는 털 색 */
fun pawColor(a: Animal): Color = when (a) {
    Animal.PANDA -> Color(0xFF2A2A30)
    else -> look(a).head
}

/**
 * 손님 한 명: 둥근 머리 · 목을 감싼 목도리 · 어깨가 둥근 외투 · 팔과 앞발 · 신발.
 * 크기 h(전체 높이)에 맞춰 그린다. 가운데 아래가 기준점.
 */
fun DrawScope.drawAnimal(a: Animal, bottomCenter: Offset, h: Float, mood: Mood = Mood.NORMAL, hands: Hands = Hands()) {
    val s = h / 100f
    withTransform({ translate(bottomCenter.x - 50f * s, bottomCenter.y - 100f * s); scale(s, s, Offset.Zero) }) {
        val L = look(a)
        // 짧은 다리 + 신발
        for (x in listOf(42f, 58f)) {
            drawRoundRect(L.coat.dk(0.6f), Offset(x - 4f, 90f), Size(8f, 6f), CornerRadius(3f))
            drawRoundRect(Color(0xFF5A4636), Offset(x - 7f, 94f), Size(14f, 6f), CornerRadius(3f))
            drawRoundRect(Color(0x40FFFFFF), Offset(x - 4.5f, 94.8f), Size(6f, 1.6f), CornerRadius(1f))
        }
        // 외투 몸통 + 내린 팔 (한 덩어리). 물건을 높이 든 팔은 머리 다음에 따로 그린다
        val torso = Path().apply {
            moveTo(38.5f, 66f)
            quadraticTo(28.5f, 69.5f, 28f, 81f)
            lineTo(28.5f, 90f); quadraticTo(28.5f, 94f, 32.5f, 94f)
            lineTo(67.5f, 94f); quadraticTo(71.5f, 94f, 71.5f, 90f)
            lineTo(72f, 81f)
            quadraticTo(71.5f, 69.5f, 61.5f, 66f); close()
        }
        val arms = armPoses(hands)
        val low = arms.filter { !it.raised }
        drawUnion(listOf(torso) + low.flatMap { armShapes(it.s, it.c, it.w, 11f, 9f) },
            Brush.verticalGradient(listOf(L.coat.lt(0.18f), L.coat, L.coat.dk(0.86f)), 66f, 95f), L.coat.dk(0.62f), 0.75f)
        // 여밈·단추·주머니
        drawLine(Color(0x30000000), Offset(50f, 77f), Offset(50f, 93.5f), 1.3f)
        for (y in listOf(81f, 88f)) { drawCircle(L.coat.dk(0.7f), 1.9f, Offset(53.6f, y)); drawCircle(Color(0x66FFFFFF), 0.8f, Offset(53.2f, y - 0.5f)) }
        for (sx in listOf(-1f, 1f)) drawLine(Color(0x26000000), Offset(50f + sx * 9f, 87f), Offset(50f + sx * 16f, 87f), 1.3f, StrokeCap.Round)
        low.forEach { arm -> armDetails(arm, L, pawColor(a)) }
        // 목도리: 목을 감싼 띠 (턱 아래로 보인다) + 매듭 + 늘어진 끝
        scarf(L.scarf)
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
        if (mood == Mood.ANGRY) drawCircle(Brush.verticalGradient(listOf(Color(0x55FF3B2F), Color.Transparent), 12f, 46f), 30f, head)
        if (mood == Mood.SICK) drawCircle(Brush.verticalGradient(listOf(Color(0x33A8D08D), Color.Transparent), 12f, 50f), 30f, head)
        face(a, L, mood)
        // 높이 든 팔 (휴대폰을 귀에 대는 등): 얼굴 앞으로 온다
        arms.filter { it.raised }.forEach { arm ->
            drawUnion(armShapes(arm.s, arm.c, arm.w, 11f, 9f), Brush.verticalGradient(listOf(L.coat.lt(0.18f), L.coat, L.coat.dk(0.86f)), 50f, 80f), L.coat.dk(0.62f), 0.75f)
            armDetails(arm, L, pawColor(a))
        }
        if (mood == Mood.LOVE) heart(Offset(80f, 10f), 9f)
        moodExtras(mood)
    }
}

/** 목에 두른 목도리 */
private fun DrawScope.scarf(c: Color) {
    val band = Path().apply {
        moveTo(29.5f, 66f); quadraticTo(50f, 79f, 70.5f, 66f)
        quadraticTo(73.5f, 70f, 71.5f, 74.5f)
        quadraticTo(50f, 87f, 28.5f, 74.5f)
        quadraticTo(26.5f, 70f, 29.5f, 66f); close()
    }
    drawPath(band, Brush.verticalGradient(listOf(c.lt(0.18f), c, c.dk(0.82f)), 66f, 82f))
    drawPath(Path().apply { moveTo(30f, 70.5f); quadraticTo(50f, 83f, 70f, 70.5f) }, c.lt(0.35f), style = Stroke(1.6f, cap = StrokeCap.Round))
    drawPath(band, c.dk(0.66f), style = Stroke(1.2f))
    // 늘어진 끝 (앞쪽 오른편)
    val tail = Path().apply { moveTo(57.5f, 77f); lineTo(66.5f, 75.5f); lineTo(67f, 90.5f); lineTo(58.5f, 91.5f); close() }
    drawPath(tail, Brush.verticalGradient(listOf(c, c.dk(0.84f)), 76f, 92f))
    drawPath(tail, c.dk(0.66f), style = Stroke(1.1f))
    for (k in 0 until 4) drawLine(c.dk(0.75f), Offset(59f + k * 2.4f, 91.3f), Offset(59f + k * 2.4f, 94.3f), 1.1f, StrokeCap.Round)
    drawLine(c.lt(0.35f), Offset(58.8f, 84f), Offset(66.6f, 83.2f), 1.3f)
    // 매듭
    drawOval(c.dk(0.92f), Offset(56.5f, 72.5f), Size(11f, 8f))
    drawOval(c.dk(0.66f), Offset(56.5f, 72.5f), Size(11f, 8f), style = Stroke(1.1f))
}

/** 팔 하나의 자세: 어깨 s, 굽힘 c, 손목 w */
private class ArmPose(val s: Offset, val c: Offset, val w: Offset, val side: Float, val raised: Boolean)

/** 손 위치(없으면 내린 팔)로 두 팔의 자세를 정한다. 손 중심 = 손목에서 조금 더 */
private fun armPoses(hands: Hands): List<ArmPose> = listOf(-1f, 1f).map { side ->
    val s = Offset(50f + side * 16.5f, 72f)
    val hand = (if (side < 0) hands.left else hands.right) ?: Offset(50f + side * 29.5f, 89.5f)
    val d = hand - s
    val len = d.getDistance().coerceAtLeast(1f)
    val w = hand - d / len * 3.6f
    ArmPose(s, elbow(s, w, side, 0.12f), w, side, hand.y < 64f)
}

/** 팔 주름 · 소맷부리 · 앞발 */
private fun DrawScope.armDetails(arm: ArmPose, L: Look, paw: Color) {
    drawArmCrease(arm.s, arm.c, arm.w, 11f, 9f, arm.side, L.coat.dk(0.72f).copy(alpha = 0.5f))
    drawCuffAndHand(arm.w, arm.w - arm.c, 9f, L.coat.lt(0.32f), L.coat.dk(0.62f), paw, paw.dk(0.66f), 4.8f)
}

/** 앞발 (손) */
fun DrawScope.drawPaw(paw: Color, c: Offset) {
    drawCircle(Brush.radialGradient(listOf(paw.lt(0.3f), paw), c - Offset(1.4f, 1.4f), 6f), 4.9f, c)
    drawCircle(paw.dk(0.66f), 4.9f, c, style = Stroke(1.1f))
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
        Mood.SICK -> for (x in listOf(38f, 62f)) {
            // 힘없이 반쯤 감긴 눈
            if (a == Animal.PANDA) drawOval(Color.White, Offset(x - 5.6f, ly - 3f), Size(11.2f, 8f))
            drawArc(eyeC, 0f, 180f, true, Offset(x - 4.6f, ly - 2.4f), Size(9.2f, 7.4f))
            drawLine(eyeC, Offset(x - 5.4f, ly + 1.2f), Offset(x + 5.4f, ly + 1.2f), 2.2f, StrokeCap.Round)
        }
        else -> for (x in listOf(38f, 62f)) {
            // 반짝이는 큰 눈 (가게 주인과 같은 모양)
            val iris = if (a == Animal.PANDA) Color(0xFF1C1C22) else Color(0xFF3A2418)
            if (a == Animal.PANDA) drawOval(Color.White, Offset(x - 5.6f, ly - 6.6f), Size(11.2f, 13.2f))
            drawOval(Brush.verticalGradient(listOf(iris, androidx.compose.ui.graphics.lerp(iris, Color.White, 0.25f)), ly - 5.5f, ly + 5.5f), Offset(x - 4.4f, ly - 5.4f), Size(8.8f, 10.8f))
            drawCircle(Color.White, 2.1f, Offset(x - 1.4f, ly - 2.3f))
            drawCircle(Color.White.copy(alpha = 0.85f), 1f, Offset(x + 1.7f, ly + 2.1f))
        }
    }
    // 눈썹 (마음이 잘 보이게)
    val brow = if (a == Animal.PANDA || a == Animal.PENGUIN) Color(0xFF14141A) else Color(0xFF4A2C17)
    val browC = if (a == Animal.PENGUIN) Color.White else brow
    when (mood) {
        Mood.ANGRY -> { drawLine(browC, Offset(31f, 29f), Offset(43f, 34f), 3f, StrokeCap.Round); drawLine(browC, Offset(69f, 29f), Offset(57f, 34f), 3f, StrokeCap.Round) }
        Mood.SAD, Mood.WORRIED, Mood.SICK -> { drawLine(browC, Offset(32f, 33f), Offset(43f, 29f), 2.6f, StrokeCap.Round); drawLine(browC, Offset(68f, 33f), Offset(57f, 29f), 2.6f, StrokeCap.Round) }
        Mood.HURRY -> for (x in listOf(38f, 62f)) drawArc(browC, 200f, 140f, false, Offset(x - 6f, 26f), Size(12f, 8f), style = Stroke(2.4f, cap = StrokeCap.Round))
        else -> {}
    }
    // 볼 (아프면 빨갛게 달아오른다)
    val cheek = if (mood == Mood.SICK || mood == Mood.ANGRY) Color(0xAAFF4F5E) else Color(0x66FF6F8A)
    val cw = if (mood == Mood.SICK) 14f else 11f
    drawOval(cheek, Offset(30.5f - cw / 2, 47f), Size(cw, 7f))
    drawOval(cheek, Offset(69.5f - cw / 2, 47f), Size(cw, 7f))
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
        Mood.ANGRY -> {
            drawPath(Path().apply { moveTo(43f, my + 5f); quadraticTo(50f, my - 3f, 57f, my + 5f); close() }, Color(0xFF7A2A2A))
            drawLine(Color.White, Offset(45.5f, my + 2.6f), Offset(54.5f, my + 2.6f), 1.6f)
        }
        Mood.WORRIED, Mood.SICK -> drawPath(Path().apply {
            moveTo(43f, my + 2f); quadraticTo(45f, my - 1f, 47f, my + 2f); quadraticTo(49f, my + 5f, 51f, my + 2f); quadraticTo(53f, my - 1f, 55f, my + 2f); quadraticTo(56f, my + 3.5f, 57f, my + 2f)
        }, ink, style = Stroke(2f, cap = StrokeCap.Round))
        Mood.HURRY -> { drawOval(Color(0xFF7A2A2A), Offset(46f, my - 1f), Size(8f, 9f)); drawOval(Color(0xFFFF8A8A), Offset(47.5f, my + 4f), Size(5f, 3f)) }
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

private fun DrawScope.drop(c: Offset, r: Float, color: Color = Color(0xFF8FD0FF)) {
    drawPath(Path().apply { moveTo(c.x, c.y - r * 1.8f); quadraticTo(c.x + r * 1.1f, c.y - r * 0.2f, c.x, c.y + r); quadraticTo(c.x - r * 1.1f, c.y - r * 0.2f, c.x, c.y - r * 1.8f) }, color)
    drawCircle(Color(0x99FFFFFF), r * 0.3f, c + Offset(-r * 0.3f, -r * 0.1f))
}

/** 표정 둘레의 작은 그림: 눈물·땀·화남 표시·열 */
private fun DrawScope.moodExtras(mood: Mood) {
    when (mood) {
        Mood.SAD -> { drop(Offset(64f, 52f), 3.2f); drop(Offset(36f, 50f), 2.4f) }
        Mood.WORRIED -> drop(Offset(77f, 30f), 3.6f, Color(0xFFA9DBFF))
        Mood.HURRY -> {
            drop(Offset(80f, 24f), 3.4f, Color(0xFFA9DBFF)); drop(Offset(19f, 30f), 2.8f, Color(0xFFA9DBFF))
            for ((y, l) in listOf(70f to 12f, 80f to 16f, 90f to 10f)) drawLine(Color(0x88FFFFFF), Offset(4f, y), Offset(4f + l, y), 2.4f, StrokeCap.Round)
            for ((y, l) in listOf(70f to 12f, 80f to 16f, 90f to 10f)) drawLine(Color(0x55000000), Offset(4f, y + 1.2f), Offset(4f + l, y + 1.2f), 1f, StrokeCap.Round)
        }
        Mood.ANGRY -> {
            // 빠직 표시
            val c = Offset(78f, 16f); val red = Color(0xFFE8343A)
            for (k in 0 until 4) {
                val ang = k * 90f + 45f
                withTransform({ rotate(ang, c) }) {
                    drawPath(Path().apply { moveTo(c.x - 3f, c.y - 7f); quadraticTo(c.x, c.y - 3.5f, c.x + 3f, c.y - 7f) }, red, style = Stroke(2.4f, cap = StrokeCap.Round))
                }
            }
        }
        Mood.SICK -> {
            // 열 (머리 위 아지랑이)
            for (k in 0 until 3) {
                val x = 38f + k * 12f
                drawPath(Path().apply { moveTo(x, 6f); quadraticTo(x - 3f, 2f, x, -2f); quadraticTo(x + 3f, -6f, x, -10f) }, Color(0xCCFF6B4A), style = Stroke(2f, cap = StrokeCap.Round))
            }
            drop(Offset(76f, 32f), 3f, Color(0xFFA9DBFF))
        }
        else -> {}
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
