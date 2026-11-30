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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Feeling
import io.github.poohcjs.bungeoppang.game.SelfFeeling
import io.github.poohcjs.bungeoppang.game.LevelTier
import io.github.poohcjs.bungeoppang.game.Sticker
import io.github.poohcjs.bungeoppang.ui.starPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 마음 날씨 얼굴: 기분 얼굴 + 작은 날씨 (맑음·무지개·구름·안개·비·흐림·천둥) */
fun DrawScope.drawSelfFace(f: SelfFeeling) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    // 날씨 (얼굴 뒤 오른쪽 위)
    val wc = c + Offset(w * 0.3f, -w * 0.3f)
    when (f) {
        SelfFeeling.GOOD -> {
            for (k in 0 until 8) { val a = k * PI.toFloat() / 4; drawLine(Color(0xFFFFC234), wc + Offset(cos(a), sin(a)) * w * 0.13f, wc + Offset(cos(a), sin(a)) * w * 0.19f, w * 0.03f, StrokeCap.Round) }
            drawCircle(Color(0xFFFFC234), w * 0.1f, wc)
        }
        SelfFeeling.EXCITED -> {
            val cols = listOf(Color(0xFFFF6B6B), Color(0xFFFFC94A), Color(0xFF5FD38D), Color(0xFF4FB3FF))
            cols.forEachIndexed { i, col -> drawArc(col, 180f, 180f, false, Offset(wc.x - w * (0.2f - i * 0.03f), wc.y - w * (0.12f - i * 0.03f)), Size(w * (0.4f - i * 0.06f), w * (0.3f - i * 0.06f)), style = Stroke(w * 0.03f)) }
        }
        SelfFeeling.OKAY, SelfFeeling.WORRIED, SelfFeeling.SAD, SelfFeeling.ANGRY -> {
            val cloud = when (f) { SelfFeeling.OKAY -> Color(0xFFEFF3F9); SelfFeeling.ANGRY -> Color(0xFF7A8295); else -> Color(0xFFB8C2D3) }
            for ((dx, dy, r) in listOf(Triple(-0.08f, 0.02f, 0.08f), Triple(0.02f, -0.03f, 0.1f), Triple(0.11f, 0.02f, 0.07f))) drawCircle(cloud, w * r, wc + Offset(w * dx, w * dy))
            drawRoundRect(cloud, wc + Offset(-w * 0.16f, 0f), Size(w * 0.34f, w * 0.08f), CornerRadius(w * 0.04f))
            if (f == SelfFeeling.SAD) for (k in 0 until 3) drawLine(Color(0xFF5FB2F5), wc + Offset(w * (-0.08f + k * 0.08f), w * 0.11f), wc + Offset(w * (-0.1f + k * 0.08f), w * 0.18f), w * 0.025f, StrokeCap.Round)
            if (f == SelfFeeling.ANGRY) drawPath(Path().apply { moveTo(wc.x + w * 0.02f, wc.y + w * 0.08f); lineTo(wc.x - w * 0.03f, wc.y + w * 0.15f); lineTo(wc.x + w * 0.01f, wc.y + w * 0.15f); lineTo(wc.x - w * 0.03f, wc.y + w * 0.22f) }, Color(0xFFFFC234), style = Stroke(w * 0.025f, cap = StrokeCap.Round))
        }
        SelfFeeling.TIRED -> for (k in 0 until 3) drawLine(Color(0xAAB8C2D3), wc + Offset(-w * 0.15f, w * (-0.06f + k * 0.06f)), wc + Offset(w * 0.15f, w * (-0.06f + k * 0.06f)), w * 0.035f, StrokeCap.Round)
    }
    // 얼굴 (조금 작게, 왼쪽 아래)
    withTransform({ translate(-w * 0.06f, w * 0.06f); scale(0.86f, 0.86f, c) }) {
        when (f) {
            SelfFeeling.GOOD -> drawFeelingFace(Feeling.HAPPY)
            SelfFeeling.SAD -> drawFeelingFace(Feeling.SAD)
            SelfFeeling.WORRIED -> drawFeelingFace(Feeling.WORRIED)
            SelfFeeling.ANGRY -> drawFeelingFace(Feeling.ANGRY)
            else -> plainFace(f)
        }
    }
}

/** 신나요·그저 그래요·피곤해요 얼굴 */
private fun DrawScope.plainFace(f: SelfFeeling) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = w * 0.42f
    fun p(x: Float, y: Float) = c + Offset(x * r, y * r)
    val base = when (f) { SelfFeeling.EXCITED -> Color(0xFFFFB84D); SelfFeeling.TIRED -> Color(0xFFC9D6E8); else -> Color(0xFFF3DDB5) }
    val ink = Color(0xFF3A2418)
    val st = w * 0.045f
    drawCircle(Color(0x22000000), r, c + Offset(0f, w * 0.03f))
    drawCircle(Brush.radialGradient(listOf(lerp(base, Color.White, 0.45f), base), p(-0.35f, -0.4f), r * 1.5f), r, c)
    when (f) {
        SelfFeeling.EXCITED -> {
            for (x in listOf(-0.36f, 0.36f)) drawPath(starPath(p(x, -0.2f), r * 0.17f), ink)
            drawArc(Color(0xFF7A2A2A), 0f, 180f, true, p(-0.4f, 0.05f), Size(r * 0.8f, r * 0.6f))
            drawOval(Color(0xFFFF8A8A), p(-0.16f, 0.36f), Size(r * 0.32f, r * 0.16f))
            for (x in listOf(-0.62f, 0.62f)) drawOval(Color(0x77FF5A6E), p(x - 0.14f, 0.05f), Size(r * 0.28f, r * 0.16f))
        }
        SelfFeeling.TIRED -> {
            for (x in listOf(-0.36f, 0.36f)) drawArc(ink, 0f, 180f, false, p(x - 0.15f, -0.25f), Size(r * 0.3f, r * 0.2f), style = Stroke(st, cap = StrokeCap.Round))
            drawOval(ink, p(-0.1f, 0.28f), Size(r * 0.2f, r * 0.14f))
            drawLine(Color(0xFF6B7B95), p(0.55f, -0.75f), p(0.75f, -0.75f), st * 0.8f, StrokeCap.Round)
            drawLine(Color(0xFF6B7B95), p(0.75f, -0.75f), p(0.55f, -0.55f), st * 0.8f, StrokeCap.Round)
            drawLine(Color(0xFF6B7B95), p(0.55f, -0.55f), p(0.75f, -0.55f), st * 0.8f, StrokeCap.Round)
        }
        else -> {
            for (x in listOf(-0.36f, 0.36f)) drawCircle(ink, r * 0.09f, p(x, -0.18f))
            drawLine(ink, p(-0.25f, 0.35f), p(0.25f, 0.35f), st, StrokeCap.Round)
        }
    }
}

/** 칭찬 스티커: 흰 테두리 동그란 스티커 + 그림. 못 받은 것은 회색 그림자 */
fun DrawScope.drawSticker(s: Sticker, locked: Boolean) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = w * 0.46f
    val col = if (locked) Color(0xFFD9D2C8) else Color(s.argb)
    drawCircle(Color(0x33000000), r, c + Offset(w * 0.015f, w * 0.03f))
    drawCircle(Color.White, r, c)
    drawCircle(Brush.radialGradient(listOf(lerp(col, Color.White, 0.35f), col), c - Offset(r * 0.3f, r * 0.35f), r * 1.3f), r * 0.86f, c)
    if (!locked) {
        // 톱니 무늬 테두리 + 반짝 빛
        for (k in 0 until 16) { val a = k * PI.toFloat() / 8; drawCircle(lerp(col, Color.White, 0.55f), r * 0.045f, c + Offset(cos(a), sin(a)) * r * 0.76f) }
        drawArc(Color(0x55FFFFFF), 200f, 70f, false, c - Offset(r * 0.66f, r * 0.66f), Size(r * 1.32f, r * 1.32f), style = Stroke(r * 0.08f, cap = StrokeCap.Round))
    }
    val ink = if (locked) Color(0xFFB9AFA3) else Color.White
    val R = r * 0.5f
    fun p(x: Float, y: Float) = c + Offset(x * R, y * R)
    when (s.icon) {
        "fish" -> if (locked) drawOval(ink, p(-0.9f, -0.5f), Size(R * 1.8f, R)) else drawFish(p(-0.95f, -0.58f), R * 1.9f, 1f)
        "star" -> drawPath(starPath(c, R), ink)
        "stars" -> { drawPath(starPath(p(0f, -0.2f), R * 0.7f), ink); drawPath(starPath(p(-0.75f, 0.45f), R * 0.45f), ink); drawPath(starPath(p(0.75f, 0.45f), R * 0.45f), ink) }
        "stamp" -> {
            drawCircle(ink, R * 0.95f, c, style = Stroke(R * 0.14f))
            drawPath(Path().apply { moveTo(p(-0.45f, 0f).x, p(-0.45f, 0f).y); lineTo(p(-0.1f, 0.35f).x, p(-0.1f, 0.35f).y); lineTo(p(0.5f, -0.35f).x, p(0.5f, -0.35f).y) }, ink, style = Stroke(R * 0.2f, cap = StrokeCap.Round))
        }
        "medal" -> {
            drawPath(Path().apply { moveTo(p(-0.5f, -1f).x, p(-0.5f, -1f).y); lineTo(p(-0.15f, -0.2f).x, p(-0.15f, -0.2f).y); lineTo(p(0.15f, -0.2f).x, p(0.15f, -0.2f).y); lineTo(p(0.5f, -1f).x, p(0.5f, -1f).y); close() }, ink.copy(alpha = 0.75f))
            drawCircle(ink, R * 0.55f, p(0f, 0.3f)); drawPath(starPath(p(0f, 0.3f), R * 0.3f), col)
        }
        "flame" -> {
            drawPath(Path().apply { moveTo(p(0f, -1f).x, p(0f, -1f).y); cubicTo(p(0.9f, -0.2f).x, p(0.9f, -0.2f).y, p(0.8f, 0.9f).x, p(0.8f, 0.9f).y, p(0f, 0.9f).x, p(0f, 0.9f).y); cubicTo(p(-0.8f, 0.9f).x, p(-0.8f, 0.9f).y, p(-0.9f, 0f).x, p(-0.9f, 0f).y, p(0f, -1f).x, p(0f, -1f).y); close() }, ink)
            if (!locked) drawCircle(Color(0xFFFFD34D), R * 0.35f, p(0f, 0.4f))
        }
        "calendar" -> {
            drawRoundRect(ink, p(-0.85f, -0.7f), Size(R * 1.7f, R * 1.6f), CornerRadius(R * 0.2f))
            drawRoundRect(col.copy(alpha = if (locked) 0.4f else 0.85f), p(-0.85f, -0.7f), Size(R * 1.7f, R * 0.45f), CornerRadius(R * 0.2f))
            for (k in 0 until 7) drawCircle(col, R * 0.1f, p(-0.6f + (k % 4) * 0.4f, 0.0f + (k / 4) * 0.45f))
        }
        "grid" -> for (k in 0 until 4) drawRoundRect(ink, p(-0.85f + (k % 2) * 0.9f, -0.85f + (k / 2) * 0.9f), Size(R * 0.8f, R * 0.8f), CornerRadius(R * 0.15f))
        "sprout" -> {
            drawLine(ink, p(0f, 0.9f), p(0f, -0.1f), R * 0.16f, StrokeCap.Round)
            drawOval(ink, p(-0.9f, -0.6f), Size(R * 0.9f, R * 0.55f)); drawOval(ink, p(0.0f, -0.85f), Size(R * 0.9f, R * 0.55f))
        }
        "tree" -> {
            drawRect(ink.copy(alpha = 0.8f), p(-0.12f, 0.3f), Size(R * 0.24f, R * 0.6f))
            drawCircle(ink, R * 0.55f, p(0f, -0.2f)); drawCircle(ink, R * 0.4f, p(-0.45f, 0.1f)); drawCircle(ink, R * 0.4f, p(0.45f, 0.1f))
        }
        "crown" -> drawPath(Path().apply {
            moveTo(p(-0.9f, 0.6f).x, p(-0.9f, 0.6f).y); lineTo(p(-0.9f, -0.5f).x, p(-0.9f, -0.5f).y); lineTo(p(-0.45f, 0f).x, p(-0.45f, 0f).y); lineTo(p(0f, -0.8f).x, p(0f, -0.8f).y)
            lineTo(p(0.45f, 0f).x, p(0.45f, 0f).y); lineTo(p(0.9f, -0.5f).x, p(0.9f, -0.5f).y); lineTo(p(0.9f, 0.6f).x, p(0.9f, 0.6f).y); close()
        }, ink)
        "up" -> {
            drawPath(Path().apply { moveTo(p(0f, -1f).x, p(0f, -1f).y); lineTo(p(0.8f, -0.1f).x, p(0.8f, -0.1f).y); lineTo(p(0.3f, -0.1f).x, p(0.3f, -0.1f).y); lineTo(p(0.3f, 0.9f).x, p(0.3f, 0.9f).y); lineTo(p(-0.3f, 0.9f).x, p(-0.3f, 0.9f).y); lineTo(p(-0.3f, -0.1f).x, p(-0.3f, -0.1f).y); lineTo(p(-0.8f, -0.1f).x, p(-0.8f, -0.1f).y); close() }, ink)
        }
        "awning" -> {
            for (k in 0 until 4) {
                val cc = if (k % 2 == 0) ink else ink.copy(alpha = 0.55f)
                drawRect(cc, p(-0.9f + k * 0.45f, -0.7f), Size(R * 0.45f + 1f, R * 0.7f))
                drawArc(cc, 0f, 180f, true, p(-0.9f + k * 0.45f, -0.2f), Size(R * 0.45f, R * 0.35f))
            }
            drawRect(ink.copy(alpha = 0.8f), p(-0.75f, 0.25f), Size(R * 1.5f, R * 0.6f))
        }
        "sparkle" -> {
            fun spark(cc: Offset, rr: Float) = drawPath(Path().apply { moveTo(cc.x, cc.y - rr); quadraticTo(cc.x, cc.y, cc.x + rr, cc.y); quadraticTo(cc.x, cc.y, cc.x, cc.y + rr); quadraticTo(cc.x, cc.y, cc.x - rr, cc.y); quadraticTo(cc.x, cc.y, cc.x, cc.y - rr); close() }, ink)
            spark(p(-0.15f, 0.1f), R * 0.85f); spark(p(0.65f, -0.6f), R * 0.38f); spark(p(0.6f, 0.65f), R * 0.25f)
        }
        "paw" -> {
            drawOval(ink, p(-0.5f, -0.05f), Size(R, R * 0.8f))
            for ((x, y) in listOf(-0.65f to -0.45f, -0.22f to -0.8f, 0.22f to -0.8f, 0.65f to -0.45f)) drawCircle(ink, R * 0.2f, p(x, y))
        }
        "book" -> {
            drawRoundRect(ink, p(-0.9f, -0.7f), Size(R * 0.86f, R * 1.4f), CornerRadius(R * 0.1f))
            drawRoundRect(ink, p(0.04f, -0.7f), Size(R * 0.86f, R * 1.4f), CornerRadius(R * 0.1f))
            if (!locked) drawAnimal(Animal.CAT, p(-0.45f, 0.55f), R * 0.9f, Mood.HAPPY)
        }
        "coin" -> {
            drawCircle(ink, R * 0.9f, c)
            drawCircle(col, R * 0.7f, c, style = Stroke(R * 0.1f))
            drawRoundRect(col, p(-0.12f, -0.45f), Size(R * 0.24f, R * 0.9f), CornerRadius(R * 0.08f))
        }
        "breath" -> {
            for (k in 0 until 3) drawArc(ink, 200f, 220f, false, p(-0.85f + k * 0.15f, -0.65f + k * 0.45f), Size(R * (1.5f - k * 0.3f), R * 0.5f), style = Stroke(R * 0.16f, cap = StrokeCap.Round))
        }
        "heart" -> heart(p(0f, 0.05f), R * 0.75f, ink)
        "flower" -> flowerIcon(c, R, ink, if (locked) ink else Color(0xFFFFD34D))
        "fruit" -> fruitIcon(c, R, ink, if (locked) ink else lerp(col, Color.Black, 0.15f))
        "bigstar" -> {
            drawPath(starPath(p(0f, 0.05f), R * 0.95f), ink)
            if (!locked) drawPath(starPath(p(0f, 0.05f), R * 0.5f), lerp(col, Color.White, 0.25f))
        }
    }
}

/** 다섯 잎 꽃 (꽃 단계) */
private fun DrawScope.flowerIcon(c: Offset, R: Float, petal: Color, heart: Color) {
    for (k in 0 until 5) {
        val a = (k * 72f - 90f) * PI.toFloat() / 180f
        drawCircle(petal, R * 0.42f, c + Offset(cos(a), sin(a)) * R * 0.5f)
    }
    drawCircle(heart, R * 0.34f, c)
}

/** 동그란 열매 두 알과 잎 (열매 단계) */
private fun DrawScope.fruitIcon(c: Offset, R: Float, fruit: Color, stem: Color) {
    fun p(x: Float, y: Float) = c + Offset(x * R, y * R)
    drawPath(Path().apply { moveTo(p(-0.42f, 0.2f).x, p(-0.42f, 0.2f).y); quadraticTo(p(-0.1f, -0.5f).x, p(-0.1f, -0.5f).y, p(0.15f, -0.85f).x, p(0.15f, -0.85f).y)
        quadraticTo(p(0.25f, -0.4f).x, p(0.25f, -0.4f).y, p(0.45f, 0.25f).x, p(0.45f, 0.25f).y) }, stem, style = Stroke(R * 0.1f, cap = StrokeCap.Round))
    drawOval(stem, p(0.15f, -0.95f), Size(R * 0.7f, R * 0.34f))
    drawCircle(fruit, R * 0.45f, p(-0.45f, 0.42f)); drawCircle(fruit, R * 0.45f, p(0.48f, 0.45f))
    drawCircle(Color(0x88FFFFFF), R * 0.12f, p(-0.6f, 0.28f)); drawCircle(Color(0x88FFFFFF), R * 0.12f, p(0.33f, 0.31f))
}

/**
 * 단계 마디 배지: 둥근 메달 + 마디 그림 (새싹·잎새·꽃·열매·별·왕관).
 * 단계 막대 옆, 기록 화면, 단계가 오를 때 쓴다.
 */
fun DrawScope.drawTierBadge(t: LevelTier) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = w * 0.48f
    val col = Color(t.argb)
    drawCircle(Color(0x30000000), r, c + Offset(0f, w * 0.04f))
    drawCircle(Color.White, r, c)
    drawCircle(Brush.radialGradient(listOf(lerp(col, Color.White, 0.4f), col), c - Offset(r * 0.3f, r * 0.35f), r * 1.3f), r * 0.82f, c)
    val R = r * 0.5f
    fun p(x: Float, y: Float) = c + Offset(x * R, y * R)
    val ink = Color.White
    when (t) {
        LevelTier.SPROUT -> {
            drawLine(ink, p(0f, 0.95f), p(0f, -0.05f), R * 0.2f, StrokeCap.Round)
            drawOval(ink, p(-0.95f, -0.6f), Size(R * 0.95f, R * 0.6f)); drawOval(ink, p(0.0f, -0.85f), Size(R * 0.95f, R * 0.6f))
        }
        LevelTier.LEAF -> {
            val leaf = Path().apply { moveTo(p(-0.75f, 0.75f).x, p(-0.75f, 0.75f).y); cubicTo(p(-0.9f, -0.4f).x, p(-0.9f, -0.4f).y, p(0.2f, -0.95f).x, p(0.2f, -0.95f).y, p(0.85f, -0.85f).x, p(0.85f, -0.85f).y)
                cubicTo(p(0.95f, -0.1f).x, p(0.95f, -0.1f).y, p(0.4f, 0.85f).x, p(0.4f, 0.85f).y, p(-0.75f, 0.75f).x, p(-0.75f, 0.75f).y); close() }
            drawPath(leaf, ink)
            drawLine(col, p(-0.6f, 0.6f), p(0.55f, -0.55f), R * 0.1f, StrokeCap.Round)
        }
        LevelTier.FLOWER -> flowerIcon(c, R, ink, Color(0xFFFFD34D))
        LevelTier.FRUIT -> fruitIcon(c, R, ink, Color(0xFF2E9E62))
        LevelTier.STAR -> drawPath(starPath(p(0f, 0.06f), R * 0.98f), ink)
        LevelTier.CROWN -> {
            drawPath(Path().apply {
                moveTo(p(-0.9f, 0.6f).x, p(-0.9f, 0.6f).y); lineTo(p(-0.9f, -0.5f).x, p(-0.9f, -0.5f).y); lineTo(p(-0.45f, 0f).x, p(-0.45f, 0f).y); lineTo(p(0f, -0.8f).x, p(0f, -0.8f).y)
                lineTo(p(0.45f, 0f).x, p(0.45f, 0f).y); lineTo(p(0.9f, -0.5f).x, p(0.9f, -0.5f).y); lineTo(p(0.9f, 0.6f).x, p(0.9f, 0.6f).y); close()
            }, ink)
            drawCircle(Color(0xFFFFD34D), R * 0.14f, p(0f, 0.25f))
        }
    }
}

/**
 * 달 배지: 달마다 다른 그림 (복주머니·눈사람·새싹·벚꽃·카네이션·수박·아이스크림·해바라기·보름달·단풍잎·붕어빵·트리).
 * 받지 못한 달은 회색 그림자.
 */
fun DrawScope.drawMonthBadge(m: io.github.poohcjs.bungeoppang.game.MonthTheme, locked: Boolean) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = w * 0.47f
    val col = if (locked) Color(0xFFD9D2C8) else Color(m.argb)
    drawCircle(Color(0x33000000), r, c + Offset(w * 0.015f, w * 0.03f))
    drawCircle(Color.White, r, c)
    drawCircle(Brush.radialGradient(listOf(lerp(col, Color.White, 0.55f), lerp(col, Color.White, 0.2f)), c - Offset(r * 0.3f, r * 0.35f), r * 1.3f), r * 0.86f, c)
    if (!locked) drawArc(Color(0x66FFFFFF), 200f, 70f, false, c - Offset(r * 0.66f, r * 0.66f), Size(r * 1.32f, r * 1.32f), style = Stroke(r * 0.08f, cap = StrokeCap.Round))
    val R = r * 0.55f
    fun p(x: Float, y: Float) = c + Offset(x * R, y * R)
    fun k(a: Color) = if (locked) Color(0xFFB9AFA3) else a
    val line = k(Color(0x553A1E0C))
    when (m) {
        io.github.poohcjs.bungeoppang.game.MonthTheme.JAN -> {   // 복주머니
            val bag = Path().apply {
                moveTo(p(-0.35f, -0.35f).x, p(-0.35f, -0.35f).y); cubicTo(p(-1f, 0f).x, p(-1f, 0f).y, p(-0.9f, 0.95f).x, p(-0.9f, 0.95f).y, p(0f, 0.95f).x, p(0f, 0.95f).y)
                cubicTo(p(0.9f, 0.95f).x, p(0.9f, 0.95f).y, p(1f, 0f).x, p(1f, 0f).y, p(0.35f, -0.35f).x, p(0.35f, -0.35f).y); close()
            }
            drawPath(bag, k(Color(0xFFE8455F))); drawPath(bag, line, style = Stroke(R * 0.06f))
            drawPath(Path().apply { moveTo(p(-0.45f, -0.35f).x, p(-0.45f, -0.35f).y); lineTo(p(-0.6f, -0.85f).x, p(-0.6f, -0.85f).y); lineTo(p(0.6f, -0.85f).x, p(0.6f, -0.85f).y); lineTo(p(0.45f, -0.35f).x, p(0.45f, -0.35f).y); close() }, k(Color(0xFFFFD34D)))
            drawLine(k(Color(0xFF3D7FE0)), p(-0.48f, -0.32f), p(0.48f, -0.32f), R * 0.14f, StrokeCap.Round)
            drawCircle(k(Color(0xFFFFD34D)), R * 0.26f, p(0f, 0.35f)); drawCircle(k(Color(0xFFE8455F)), R * 0.12f, p(0f, 0.35f))
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.FEB -> {   // 눈사람
            drawCircle(k(Color.White), R * 0.55f, p(0f, 0.4f)); drawCircle(line, R * 0.55f, p(0f, 0.4f), style = Stroke(R * 0.05f))
            drawCircle(k(Color.White), R * 0.4f, p(0f, -0.4f)); drawCircle(line, R * 0.4f, p(0f, -0.4f), style = Stroke(R * 0.05f))
            drawCircle(k(Color(0xFF3A2A20)), R * 0.05f, p(-0.14f, -0.46f)); drawCircle(k(Color(0xFF3A2A20)), R * 0.05f, p(0.14f, -0.46f))
            drawPath(Path().apply { moveTo(p(0f, -0.36f).x, p(0f, -0.36f).y); lineTo(p(0.32f, -0.3f).x, p(0.32f, -0.3f).y); lineTo(p(0f, -0.28f).x, p(0f, -0.28f).y); close() }, k(Color(0xFFFF8A1E)))
            drawRoundRect(k(Color(0xFFE5533D)), p(-0.42f, -0.12f), Size(R * 0.84f, R * 0.16f), CornerRadius(R * 0.08f))
            drawRect(k(Color(0xFF3A3A44)), p(-0.3f, -1f), Size(R * 0.6f, R * 0.3f)); drawRect(k(Color(0xFF3A3A44)), p(-0.44f, -0.74f), Size(R * 0.88f, R * 0.08f))
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.MAR -> {   // 새싹
            drawOval(k(Color(0xFF8A5A30)), p(-0.8f, 0.55f), Size(R * 1.6f, R * 0.45f))
            drawLine(k(Color(0xFF3E9B4C)), p(0f, 0.65f), p(0f, -0.1f), R * 0.14f, StrokeCap.Round)
            drawOval(k(Color(0xFF6BC25A)), p(-0.95f, -0.62f), Size(R * 0.95f, R * 0.6f)); drawOval(k(Color(0xFF5FB86B)), p(0.0f, -0.9f), Size(R * 0.95f, R * 0.6f))
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.APR -> {   // 벚꽃
            for (i in 0 until 5) {
                val a = (i * 72f - 90f) * PI.toFloat() / 180f
                drawCircle(k(Color(0xFFFFB3C8)), R * 0.4f, c + Offset(cos(a), sin(a)) * R * 0.48f)
                drawCircle(k(Color(0xFFFF8FB0)), R * 0.4f, c + Offset(cos(a), sin(a)) * R * 0.48f, style = Stroke(R * 0.04f))
            }
            drawCircle(k(Color(0xFFFFE066)), R * 0.24f, c)
            for (i in 0 until 5) { val a = (i * 72f - 54f) * PI.toFloat() / 180f; drawCircle(k(Color(0xFFE8455F)), R * 0.05f, c + Offset(cos(a), sin(a)) * R * 0.18f) }
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.MAY -> {   // 카네이션
            drawLine(k(Color(0xFF3E9B4C)), p(0f, 0.95f), p(0f, 0f), R * 0.12f, StrokeCap.Round)
            drawOval(k(Color(0xFF5FB86B)), p(0f, 0.3f), Size(R * 0.6f, R * 0.25f))
            for (i in 0 until 7) {
                val a = (i * 51f) * PI.toFloat() / 180f
                drawCircle(k(Color(0xFFE5533D)), R * 0.3f, p(cos(a) * 0.35f, -0.35f + sin(a) * 0.22f))
            }
            drawCircle(k(Color(0xFFFF6F61)), R * 0.3f, p(0f, -0.45f))
            drawLine(k(Color(0xFFFFE066)), p(-0.5f, 0.15f), p(0.5f, 0.15f), R * 0.12f, StrokeCap.Round)
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.JUN -> {   // 수박
            drawArc(k(Color(0xFF2FA86A)), 0f, 180f, true, p(-1f, -0.7f), Size(R * 2f, R * 1.9f))
            drawArc(k(Color(0xFFFFF6E6)), 0f, 180f, true, p(-0.88f, -0.58f), Size(R * 1.76f, R * 1.66f))
            drawArc(k(Color(0xFFFF5A5A)), 0f, 180f, true, p(-0.8f, -0.5f), Size(R * 1.6f, R * 1.5f))
            for ((x, y) in listOf(-0.4f to 0.0f, 0f to 0.25f, 0.4f to 0.0f, -0.15f to 0.5f, 0.2f to 0.55f)) drawOval(k(Color(0xFF3A2A20)), p(x - 0.05f, y), Size(R * 0.1f, R * 0.16f))
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.JUL -> {   // 아이스크림
            drawPath(Path().apply { moveTo(p(-0.45f, -0.05f).x, p(-0.45f, -0.05f).y); lineTo(p(0.45f, -0.05f).x, p(0.45f, -0.05f).y); lineTo(p(0f, 1f).x, p(0f, 1f).y); close() }, k(Color(0xFFE9A54A)))
            for (i in 0 until 3) drawLine(k(Color(0x66A0601E)), p(-0.32f + i * 0.2f, 0f), p(0.05f + i * 0.12f, 0.6f), R * 0.04f)
            drawCircle(k(Color(0xFFFFB3C8)), R * 0.42f, p(0f, -0.28f)); drawCircle(k(Color(0xFF8BD3F7)), R * 0.36f, p(-0.22f, -0.6f)); drawCircle(k(Color(0xFFFFF0B3)), R * 0.32f, p(0.25f, -0.62f))
            drawCircle(k(Color(0xFFE5533D)), R * 0.12f, p(0.05f, -0.95f))
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.AUG -> {   // 해바라기
            for (i in 0 until 12) {
                val a = i * 30f
                rotate(a, c) { drawOval(k(Color(0xFFFFC23D)), Offset(c.x - R * 0.16f, c.y - R * 0.98f), Size(R * 0.32f, R * 0.6f)) }
            }
            drawCircle(k(Color(0xFF8A5A30)), R * 0.45f, c)
            for (i in 0 until 8) { val a = i * PI.toFloat() / 4; drawCircle(k(Color(0xFF5A3A1E)), R * 0.06f, c + Offset(cos(a), sin(a)) * R * 0.25f) }
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.SEP -> {   // 보름달 + 송편
            drawCircle(k(Color(0xFFFFE27A)), R * 0.7f, p(0.15f, -0.3f))
            drawCircle(k(Color(0x22A0601E)), R * 0.12f, p(0.35f, -0.45f)); drawCircle(k(Color(0x22A0601E)), R * 0.08f, p(-0.05f, -0.15f))
            for ((x, col2) in listOf(-0.5f to Color(0xFFFFFFFF), 0.05f to Color(0xFFB4E08A), 0.55f to Color(0xFFFFB3C8))) {
                drawArc(k(col2), 180f, 180f, true, p(x - 0.35f, 0.35f), Size(R * 0.7f, R * 0.7f))
                drawArc(line, 180f, 180f, true, p(x - 0.35f, 0.35f), Size(R * 0.7f, R * 0.7f), style = Stroke(R * 0.04f))
            }
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.OCT -> {   // 단풍잎
            val leaf = Path()
            for (i in 0..10) {
                val a = (-90f + i * 36f) * PI.toFloat() / 180f
                val rr = if (i % 2 == 0) 0.95f else 0.42f
                val pt = c + Offset(cos(a), sin(a)) * R * rr - Offset(0f, R * 0.08f)
                if (i == 0) leaf.moveTo(pt.x, pt.y) else leaf.lineTo(pt.x, pt.y)
            }
            leaf.close()
            drawPath(leaf, k(Color(0xFFE9663C))); drawPath(leaf, line, style = Stroke(R * 0.05f))
            drawLine(k(Color(0xFF8A3A1A)), p(0f, 0.1f), p(0f, 0.95f), R * 0.08f, StrokeCap.Round)
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.NOV -> {   // 붕어빵
            if (locked) drawOval(k(Color.Gray), p(-0.95f, -0.55f), Size(R * 1.9f, R * 1.1f)) else drawFish(p(-1f, -0.6f), R * 2f, 1f)
        }
        io.github.poohcjs.bungeoppang.game.MonthTheme.DEC -> {   // 크리스마스 트리
            drawRect(k(Color(0xFF8A5A30)), p(-0.12f, 0.6f), Size(R * 0.24f, R * 0.35f))
            for ((y, wd) in listOf(0.65f to 0.85f, 0.2f to 0.68f, -0.25f to 0.5f)) {
                drawPath(Path().apply { moveTo(p(-wd, y).x, p(-wd, y).y); lineTo(p(wd, y).x, p(wd, y).y); lineTo(p(0f, y - 0.6f).x, p(0f, y - 0.6f).y); close() }, k(Color(0xFF2E9E62)))
            }
            drawPath(starPath(p(0f, -0.88f), R * 0.22f), k(Color(0xFFFFD34D)))
            for ((x, y, col2) in listOf(Triple(-0.3f, 0.45f, Color(0xFFE5533D)), Triple(0.35f, 0.35f, Color(0xFFFFD34D)), Triple(0.05f, 0.0f, Color(0xFF3D9BFF)), Triple(-0.15f, -0.3f, Color(0xFFFF6FA6))))
                drawCircle(k(col2), R * 0.08f, p(x, y))
        }
    }
}

/** 계절 날림: 겨울 눈, 봄 꽃잎, 여름 반딧불, 가을 낙엽 (집 화면 위로 살짝) */
fun DrawScope.drawSeasonFall(month: Int, t: Float) {
    val n = 18
    for (i in 0 until n) {
        val seed = (i * 7919) % 1000 / 1000f
        val x0 = ((i * 137) % 100) / 100f * size.width
        val speed = 0.04f + seed * 0.05f
        val y = ((t * speed + seed) % 1f) * size.height * 0.62f
        val sway = sin(t * 0.8f + i) * size.width * 0.02f
        val p = Offset(x0 + sway, y)
        val s = size.minDimension * (0.008f + seed * 0.008f)
        when (month) {
            12, 1, 2 -> { drawCircle(Color(0xCCFFFFFF), s * 1.3f, p); drawCircle(Color(0x55FFFFFF), s * 2.2f, p) }
            3, 4, 5 -> rotate(t * 40f + i * 30f, p) { drawOval(Color(0xCCFFB3C8), Offset(p.x - s * 1.6f, p.y - s), Size(s * 3.2f, s * 2f)) }
            6, 7, 8 -> { val a = 0.4f + 0.4f * sin(t * 2f + i); drawCircle(Color(0xFFFFF0A0).copy(alpha = a * 0.5f), s * 2.6f, p); drawCircle(Color(0xFFFFF7C8).copy(alpha = a), s, p) }
            else -> rotate(t * 60f + i * 40f, p) {
                drawOval(listOf(Color(0xDDE9663C), Color(0xDDF2B630), Color(0xDDB0743E))[i % 3], Offset(p.x - s * 1.8f, p.y - s), Size(s * 3.6f, s * 2f))
            }
        }
    }
}
