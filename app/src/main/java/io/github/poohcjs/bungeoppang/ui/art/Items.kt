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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Ingredient
import io.github.poohcjs.bungeoppang.game.Tool
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.Jua
import kotlin.math.cos
import kotlin.math.sin

/** 100×100 칸 안에 그리기 */
private fun DrawScope.unit(block: DrawScope.() -> Unit) {
    val s = minOf(size.width, size.height) / 100f
    withTransform({ translate((size.width - 100f * s) / 2, (size.height - 100f * s) / 2); scale(s, s, Offset.Zero) }) { block() }
}

private val shadow = Color(0x26000000)

fun DrawScope.drawIngredient(i: Ingredient) = unit { ingredientBody(i) }

private fun DrawScope.ingredientBody(i: Ingredient) {
    drawOval(shadow, Offset(18f, 86f), Size(64f, 10f))
    when (i) {
        Ingredient.FLOUR -> {
            // 밀가루 포대
            val sack = Path().apply { moveTo(24f, 34f); quadraticTo(20f, 60f, 22f, 86f); quadraticTo(50f, 94f, 78f, 86f); quadraticTo(80f, 60f, 76f, 34f); close() }
            drawPath(sack, Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFE9DCC4)), 30f, 92f))
            drawPath(sack, Color(0x33000000), style = Stroke(1.6f))
            drawPath(Path().apply { moveTo(26f, 36f); lineTo(36f, 16f); lineTo(64f, 16f); lineTo(74f, 36f); close() }, Color(0xFFF4EBDA))
            drawRoundRect(Color(0xFFC98B4F), Offset(30f, 30f), Size(40f, 7f), CornerRadius(3f))
            // 밀 이삭
            drawLine(Color(0xFFD9A441), Offset(50f, 80f), Offset(50f, 52f), 2.4f, StrokeCap.Round)
            for (k in 0..3) {
                val y = 56f + k * 6f
                drawOval(Color(0xFFE8B44E), Offset(42f, y - 3f), Size(8f, 5f)); drawOval(Color(0xFFE8B44E), Offset(50f, y - 3f), Size(8f, 5f))
            }
            drawCircle(Color(0xAAFFFFFF), 4f, Offset(70f, 20f)); drawCircle(Color(0x88FFFFFF), 3f, Offset(78f, 26f))
        }
        Ingredient.SUGAR -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xCCDDF1FF), Color(0xCCB9DDF7)), 28f, 88f), Offset(24f, 30f), Size(52f, 58f), CornerRadius(12f))
            for ((x, y) in listOf(30f to 66f, 44f to 70f, 58f to 66f, 36f to 54f, 52f to 54f, 44f to 42f)) {
                drawRoundRect(Color.White, Offset(x, y), Size(12f, 12f), CornerRadius(2.5f))
                drawRoundRect(Color(0x22000000), Offset(x, y), Size(12f, 12f), CornerRadius(2.5f), style = Stroke(1f))
            }
            drawRoundRect(Color(0xFFE85A6B), Offset(22f, 20f), Size(56f, 13f), CornerRadius(5f))
            drawLine(Color(0x66FFFFFF), Offset(30f, 38f), Offset(30f, 80f), 3f, StrokeCap.Round)
        }
        Ingredient.SALT -> {
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE3E8F0)), 30f, 70f), Offset(30f, 34f), Size(40f, 54f), CornerRadius(14f))
            drawRoundRect(Color(0x33000000), Offset(30f, 34f), Size(40f, 54f), CornerRadius(14f), style = Stroke(1.4f))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD5DAE2), Color(0xFF9EA6B3)), 18f, 36f), Offset(32f, 18f), Size(36f, 20f), CornerRadius(8f))
            for ((x, y) in listOf(42f to 24f, 50f to 22f, 58f to 24f, 46f to 30f, 54f to 30f)) drawCircle(Color(0xFF6C7380), 1.6f, Offset(x, y))
            drawRoundRect(Color(0xFF3D9BFF), Offset(36f, 54f), Size(28f, 16f), CornerRadius(4f))
            drawCircle(Color.White, 3f, Offset(50f, 62f))
        }
        Ingredient.MILK -> {
            drawPath(Path().apply { moveTo(30f, 36f); lineTo(50f, 20f); lineTo(70f, 36f); close() }, Color(0xFFDDE9F7))
            drawRoundRect(Color(0xFFFFFFFF), Offset(30f, 36f), Size(40f, 52f), CornerRadius(3f))
            drawRect(Color(0xFF4AA3F0), Offset(30f, 50f), Size(40f, 18f))
            drawPath(Path().apply { moveTo(50f, 53f); quadraticTo(57f, 62f, 50f, 65f); quadraticTo(43f, 62f, 50f, 53f) }, Color.White)
            drawRoundRect(Color(0x22000000), Offset(30f, 36f), Size(40f, 52f), CornerRadius(3f), style = Stroke(1.4f))
            drawRect(Color(0xFFC8D7EA), Offset(46f, 14f), Size(8f, 8f))
        }
        Ingredient.EGG -> {
            drawOval(Brush.radialGradient(listOf(Color.White, Color(0xFFF3E3CC)), Offset(40f, 46f), 30f), Offset(22f, 30f), Size(34f, 44f))
            drawOval(Brush.radialGradient(listOf(Color(0xFFFFF8EC), Color(0xFFEBCFA8)), Offset(56f, 52f), 30f), Offset(42f, 38f), Size(36f, 48f))
            drawOval(Color(0x22000000), Offset(42f, 38f), Size(36f, 48f), style = Stroke(1.2f))
            drawOval(Color(0x88FFFFFF), Offset(49f, 46f), Size(8f, 12f))
        }
        Ingredient.BUTTER -> {
            drawOval(Color(0xFFE6ECF4), Offset(14f, 68f), Size(72f, 20f))
            drawPath(Path().apply { moveTo(24f, 70f); lineTo(32f, 46f); lineTo(80f, 46f); lineTo(72f, 70f); close() }, Color(0xFFFFE07A))
            drawPath(Path().apply { moveTo(24f, 70f); lineTo(72f, 70f); lineTo(72f, 78f); lineTo(24f, 78f); close() }, Color(0xFFF2C64E))
            drawPath(Path().apply { moveTo(72f, 70f); lineTo(80f, 46f); lineTo(80f, 54f); lineTo(72f, 78f); close() }, Color(0xFFE5B43C))
            drawLine(Color(0x88FFFFFF), Offset(36f, 50f), Offset(56f, 50f), 2.5f, StrokeCap.Round)
        }
        Ingredient.HONEY -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFC94A), Color(0xFFE39A1D)), 34f, 88f), Offset(24f, 36f), Size(52f, 52f), CornerRadius(20f))
            drawRoundRect(Color(0xFFC98B4F), Offset(28f, 28f), Size(44f, 12f), CornerRadius(5f))
            drawPath(Path().apply { moveTo(34f, 40f); quadraticTo(36f, 52f, 40f, 46f); quadraticTo(44f, 56f, 48f, 44f); lineTo(48f, 40f); close() }, Color(0xFFFFB627))
            drawRoundRect(Color(0xFFFFF1C2), Offset(36f, 58f), Size(28f, 16f), CornerRadius(4f))
            drawLine(Color(0xFF94592C), Offset(70f, 18f), Offset(56f, 46f), 4f, StrokeCap.Round)
            drawLine(Color(0x88FFFFFF), Offset(30f, 50f), Offset(30f, 76f), 3f, StrokeCap.Round)
        }
        Ingredient.BEAN -> bowl(Color(0xFF7A2E2A), beans = true)
        Ingredient.WATER -> {
            drawPath(Path().apply { moveTo(28f, 24f); lineTo(72f, 24f); lineTo(66f, 88f); lineTo(34f, 88f); close() }, Color(0xAAE4F2FF))
            drawPath(Path().apply { moveTo(30f, 42f); lineTo(70f, 42f); lineTo(66f, 88f); lineTo(34f, 88f); close() },
                Brush.verticalGradient(listOf(Color(0xFF9AD4FF), Color(0xFF4FA8F0)), 42f, 88f))
            drawPath(Path().apply { moveTo(30f, 42f); quadraticTo(40f, 38f, 50f, 42f); quadraticTo(60f, 46f, 70f, 42f) }, Color(0xCCFFFFFF), style = Stroke(2f))
            drawLine(Color(0xAAFFFFFF), Offset(36f, 48f), Offset(38f, 82f), 3f, StrokeCap.Round)
            drawPath(Path().apply { moveTo(28f, 24f); lineTo(72f, 24f); lineTo(66f, 88f); lineTo(34f, 88f); close() }, Color(0x553A6A9A), style = Stroke(1.6f))
        }
        Ingredient.OIL -> {
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFFFE58A), Color(0xFFF2C230), Color(0xFFFFE58A)), 32f, 68f), Offset(32f, 34f), Size(36f, 54f), CornerRadius(10f))
            drawPath(Path().apply { moveTo(40f, 34f); lineTo(44f, 20f); lineTo(56f, 20f); lineTo(60f, 34f); close() }, Color(0xFFF2C230))
            drawRoundRect(Color(0xFF3FA66B), Offset(42f, 10f), Size(16f, 12f), CornerRadius(3f))
            drawRoundRect(Color(0xFFFFFFFF), Offset(36f, 52f), Size(28f, 20f), CornerRadius(4f))
            drawPath(Path().apply { moveTo(50f, 55f); quadraticTo(57f, 63f, 50f, 68f); quadraticTo(43f, 63f, 50f, 55f) }, Color(0xFFF2B020))
            drawLine(Color(0x88FFFFFF), Offset(38f, 40f), Offset(38f, 82f), 3f, StrokeCap.Round)
        }
        Ingredient.POWDER -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFF8A80), Color(0xFFE85A50)), 28f, 88f), Offset(28f, 28f), Size(44f, 60f), CornerRadius(6f))
            drawRoundRect(Color(0xFFFFF6E8), Offset(32f, 44f), Size(36f, 26f), CornerRadius(4f))
            for ((x, y) in listOf(40f to 52f, 50f to 58f, 60f to 52f, 45f to 63f, 56f to 64f)) drawCircle(Color(0xFFE8D9C0), 3f, Offset(x, y))
            drawRoundRect(Color(0xFFC8433A), Offset(28f, 22f), Size(44f, 10f), CornerRadius(3f))
            drawCircle(Color(0xCCFFFFFF), 5f, Offset(64f, 14f)); drawCircle(Color(0x99FFFFFF), 3.5f, Offset(72f, 20f))
        }
        Ingredient.CINNAMON -> {
            for ((k, y) in listOf(48f, 60f, 72f).withIndex()) {
                withTransform({ rotate(-18f + k * 6f, Offset(50f, y)) }) {
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFB86B3A), Color(0xFF7E4220)), y - 6f, y + 6f), Offset(18f, y - 6f), Size(64f, 12f), CornerRadius(6f))
                    drawOval(Color(0xFF5E2E14), Offset(76f, y - 6f), Size(8f, 12f))
                    drawArc(Color(0xFFD99A66), 200f, 220f, false, Offset(77f, y - 4f), Size(6f, 8f), style = Stroke(1.4f))
                    drawLine(Color(0x55FFFFFF), Offset(24f, y - 3f), Offset(72f, y - 3f), 1.6f, StrokeCap.Round)
                }
            }
        }
    }
}

/** 속 그릇 (팥·슈크림 등) */
private fun DrawScope.bowl(fill: Color, beans: Boolean) {
    drawPath(Path().apply { moveTo(16f, 52f); quadraticTo(50f, 34f, 84f, 52f); close() }, fill)
    if (beans) {
        for (k in 0 until 14) {
            val a = k * 0.9f
            val x = 50f + cos(a) * (8f + (k % 4) * 6f)
            val y = 46f + sin(a) * 3f - (k % 3) * 2f
            drawOval(Color(0xFF5A1E1C), Offset(x - 4f, y - 3f), Size(8f, 6f))
            drawCircle(Color(0x55FFFFFF), 1.2f, Offset(x - 1.5f, y - 1.5f))
        }
    } else {
        drawOval(Color(0x44FFFFFF), Offset(34f, 42f), Size(20f, 6f))
    }
    drawPath(Path().apply { moveTo(14f, 50f); quadraticTo(16f, 86f, 50f, 88f); quadraticTo(84f, 86f, 86f, 50f); close() },
        Brush.verticalGradient(listOf(Color(0xFF5DA9E9), Color(0xFF3A7FC2)), 50f, 88f))
    drawLine(Color(0xAAFFFFFF), Offset(20f, 54f), Offset(80f, 54f), 2.4f, StrokeCap.Round)
    drawPath(Path().apply { moveTo(26f, 64f); quadraticTo(50f, 72f, 74f, 64f) }, Color(0x44FFFFFF), style = Stroke(2f))
}

fun DrawScope.drawFillingBowl(f: Filling) = unit {
    drawOval(shadow, Offset(18f, 86f), Size(64f, 10f))
    bowl(C.of(f.argb), beans = f == Filling.RED_BEAN)
}

fun DrawScope.drawTool(t: Tool, filling: Filling?, decoy: Filling?) = unit {
    when (t) {
        Tool.BRUSH -> {
            withTransform({ rotate(-35f, Offset(50f, 50f)) }) {
                drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFD9A066), Color(0xFFA86B36)), 44f, 56f), Offset(45f, 10f), Size(10f, 50f), CornerRadius(5f))
                drawRect(Color(0xFFB7BEC9), Offset(42f, 56f), Size(16f, 8f))
                drawPath(Path().apply { moveTo(41f, 64f); lineTo(59f, 64f); lineTo(62f, 90f); lineTo(38f, 90f); close() }, Color(0xFFF6DFA0))
                for (x in listOf(43f, 48f, 52f, 57f)) drawLine(Color(0x55B58A2E), Offset(x, 66f), Offset(x + (x - 50f) * 0.15f, 88f), 1.2f)
                drawCircle(Color(0xCCFFE680), 4f, Offset(56f, 86f))
            }
        }
        Tool.PITCHER -> {
            drawPath(Path().apply { moveTo(26f, 30f); lineTo(70f, 30f); lineTo(66f, 86f); lineTo(30f, 86f); close() }, Color(0xCCEFF6FF))
            drawPath(Path().apply { moveTo(28f, 50f); lineTo(68f, 50f); lineTo(66f, 86f); lineTo(30f, 86f); close() }, Color(0xFFF7E3B4))
            drawPath(Path().apply { moveTo(26f, 30f); lineTo(16f, 26f); lineTo(28f, 40f) }, Color(0xCCEFF6FF))
            drawPath(Path().apply { moveTo(70f, 38f); quadraticTo(88f, 40f, 84f, 58f); quadraticTo(80f, 70f, 68f, 70f) }, Color(0xFF9AA6B8), style = Stroke(5f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(26f, 30f); lineTo(70f, 30f); lineTo(66f, 86f); lineTo(30f, 86f); close() }, Color(0x55607088), style = Stroke(1.6f))
            for (y in listOf(60f, 70f)) drawLine(Color(0x66607088), Offset(32f, y), Offset(42f, y), 1.6f)
        }
        Tool.SCOOP, Tool.OTHER_SCOOP -> {
            val f = if (t == Tool.SCOOP) filling else decoy
            withTransform({ rotate(-30f, Offset(50f, 50f)) }) {
                drawRoundRect(Color(0xFFB9C2CF), Offset(46f, 8f), Size(8f, 46f), CornerRadius(4f))
                drawOval(Brush.verticalGradient(listOf(Color(0xFFE4E9F0), Color(0xFFAEB7C4)), 52f, 92f), Offset(30f, 50f), Size(40f, 40f))
                drawOval(C.of((f ?: Filling.RED_BEAN).argb), Offset(34f, 52f), Size(32f, 26f))
                drawOval(Color(0x44FFFFFF), Offset(40f, 55f), Size(12f, 6f))
            }
        }
        Tool.FLIP -> {
            drawArc(Color(0xFFEB5043), 200f, 140f, false, Offset(16f, 16f), Size(68f, 68f), style = Stroke(9f, cap = StrokeCap.Round))
            drawArc(Color(0xFF3D9BFF), 20f, 140f, false, Offset(16f, 16f), Size(68f, 68f), style = Stroke(9f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(78f, 20f); lineTo(88f, 40f); lineTo(68f, 36f); close() }, Color(0xFFEB5043))
            drawPath(Path().apply { moveTo(22f, 80f); lineTo(12f, 60f); lineTo(32f, 64f); close() }, Color(0xFF3D9BFF))
            drawFish(Offset(30f, 38f), 40f, 1f)
        }
        Tool.TONGS -> {
            drawPath(Path().apply { moveTo(24f, 16f); quadraticTo(30f, 50f, 46f, 86f) }, Color(0xFF9EA8B6), style = Stroke(7f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(76f, 16f); quadraticTo(70f, 50f, 54f, 86f) }, Color(0xFFB9C2CF), style = Stroke(7f, cap = StrokeCap.Round))
            drawCircle(Color(0xFF7C8796), 6f, Offset(50f, 88f))
            drawRoundRect(Color(0xFFEB5043), Offset(18f, 8f), Size(14f, 16f), CornerRadius(4f))
            drawRoundRect(Color(0xFFEB5043), Offset(68f, 8f), Size(14f, 16f), CornerRadius(4f))
        }
        Tool.LID -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF5C5C66), Color(0xFF2E2E34)), 40f, 84f), Offset(10f, 40f), Size(80f, 44f), CornerRadius(14f))
            drawRoundRect(Color(0x55FFFFFF), Offset(14f, 44f), Size(72f, 36f), CornerRadius(12f), style = Stroke(2f))
            drawRoundRect(Color(0xFF2A2A30), Offset(40f, 22f), Size(20f, 22f), CornerRadius(6f))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFC88A52), Color(0xFF8E5730)), 16f, 30f), Offset(32f, 14f), Size(36f, 14f), CornerRadius(7f))
            drawFish(Offset(28f, 52f), 44f, 1f, alpha = 0.35f)
        }
        Tool.BAG -> {
            drawPath(Path().apply { moveTo(26f, 34f); lineTo(74f, 34f); lineTo(80f, 90f); lineTo(20f, 90f); close() },
                Brush.verticalGradient(listOf(Color(0xFFE2B880), Color(0xFFC08B52)), 34f, 90f))
            drawPath(Path().apply { moveTo(26f, 34f); lineTo(32f, 22f); lineTo(68f, 22f); lineTo(74f, 34f); close() }, Color(0xFFB57D45))
            drawFish(Offset(28f, 4f), 44f, 1f)
            drawRect(Color(0xFFEB5043), Offset(22f, 56f), Size(56f, 10f))
            drawLine(Color(0x33000000), Offset(50f, 36f), Offset(50f, 88f), 1.2f)
        }
        Tool.SALT -> ingredientBody(Ingredient.SALT)
        Tool.SUGAR -> ingredientBody(Ingredient.SUGAR)
        Tool.WATER -> {
            drawPath(Path().apply { moveTo(28f, 24f); lineTo(72f, 24f); lineTo(66f, 88f); lineTo(34f, 88f); close() }, Color(0xAAE4F2FF))
            drawPath(Path().apply { moveTo(30f, 44f); lineTo(70f, 44f); lineTo(66f, 88f); lineTo(34f, 88f); close() }, Color(0xFF8CCBFF))
            drawLine(Color(0xAAFFFFFF), Offset(36f, 50f), Offset(38f, 80f), 3f, StrokeCap.Round)
        }
    }
}

@Composable
fun IngredientArt(i: Ingredient, modifier: Modifier) = Canvas(modifier) { drawIngredient(i) }

@Composable
fun ToolArt(t: Tool, filling: Filling?, decoy: Filling?, modifier: Modifier) = Canvas(modifier) { drawTool(t, filling, decoy) }

@Composable
fun FillingBowlArt(f: Filling, modifier: Modifier) = Canvas(modifier) { drawFillingBowl(f) }

// ── 장난감 돈 (실제 돈과 다르게, 숫자가 크게 보이게) ──────────────────
private fun coinColors(v: Int): Pair<Color, Color> = when (v) {
    10 -> Color(0xFFE4A46C) to Color(0xFFB0703C)
    50 -> Color(0xFFF1F3F6) to Color(0xFFB4BBC6)
    100 -> Color(0xFFE6EAEF) to Color(0xFF9AA3B0)
    else -> Color(0xFFF7F0D8) to Color(0xFFC5B07A)
}

private fun billColor(v: Int): Color = when (v) { 1000 -> Color(0xFF8CC5F2); 5000 -> Color(0xFFF7B37A); else -> Color(0xFF93D39B) }

/** 돈 한 개: 동전은 동그랗게, 지폐는 네모로 */
@Composable
fun MoneyArt(value: Int, modifier: Modifier) {
    val tm = rememberTextMeasurer()
    Canvas(modifier) {
        if (value >= 1000) {
            val w = size.width; val h = minOf(size.height, w * 0.52f)
            val top = (size.height - h) / 2
            val c = billColor(value)
            drawRoundRect(Color(0x33000000), Offset(0f, top + 3f), Size(w, h), CornerRadius(h * 0.12f))
            drawRoundRect(c, Offset(0f, top), Size(w, h), CornerRadius(h * 0.12f))
            drawRoundRect(Color(0x55FFFFFF), Offset(w * 0.06f, top + h * 0.12f), Size(w * 0.88f, h * 0.76f), CornerRadius(h * 0.1f), style = Stroke(2f))
            drawCircle(Color(0x44FFFFFF), h * 0.3f, Offset(w * 0.8f, top + h / 2))
            val t = "%,d".format(value)
            val st = TextStyle(fontFamily = Jua, fontSize = (h * 0.42f / density).sp, color = Color(0xFF263A55))
            val m = tm.measure(t, st)
            drawText(m, topLeft = Offset(w * 0.42f - m.size.width / 2f, top + h / 2 - m.size.height / 2f))
            val st2 = TextStyle(fontFamily = Jua, fontSize = (h * 0.22f / density).sp, color = Color(0xFF263A55))
            val m2 = tm.measure("원", st2)
            drawText(m2, topLeft = Offset(w * 0.8f - m2.size.width / 2f, top + h / 2 - m2.size.height / 2f))
        } else {
            val k = when (value) { 10 -> 0.8f; 50 -> 0.86f; 100 -> 0.92f; else -> 1f }
            val r = minOf(size.width, size.height) / 2 * k
            val c = Offset(size.width / 2, size.height / 2)
            val (face, rim) = coinColors(value)
            drawCircle(Color(0x33000000), r, c + Offset(0f, r * 0.08f))
            drawCircle(rim, r, c)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), face), c - Offset(r * 0.35f, r * 0.4f), r * 1.4f), r * 0.86f, c)
            drawCircle(rim.copy(alpha = 0.5f), r * 0.72f, c, style = Stroke(r * 0.04f))
            val st = TextStyle(fontFamily = Jua, fontSize = (r * (if (value >= 100) 0.62f else 0.7f) / density).sp, color = Color(0xFF4A3A26))
            val m = tm.measure(value.toString(), st)
            drawText(m, topLeft = c - Offset(m.size.width / 2f, m.size.height / 2f + r * 0.06f))
        }
    }
}
