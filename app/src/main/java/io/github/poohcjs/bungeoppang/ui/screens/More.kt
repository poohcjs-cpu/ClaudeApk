package io.github.poohcjs.bungeoppang.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.poohcjs.bungeoppang.ui.art.drawTierBadge
import io.github.poohcjs.bungeoppang.ui.art.KeeperArt
import io.github.poohcjs.bungeoppang.ui.art.awningPattern
import io.github.poohcjs.bungeoppang.ui.art.awningStripe
import io.github.poohcjs.bungeoppang.ui.art.drawKeeper
import io.github.poohcjs.bungeoppang.ui.art.drawSign
import io.github.poohcjs.bungeoppang.ui.art.drawSelfFace
import io.github.poohcjs.bungeoppang.ui.art.drawStallLights
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.data.Play
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.LevelTier
import io.github.poohcjs.bungeoppang.game.MAX_LEVEL
import io.github.poohcjs.bungeoppang.game.Shop
import io.github.poohcjs.bungeoppang.game.ShopItem
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Slot
import io.github.poohcjs.bungeoppang.game.eulReul
import io.github.poohcjs.bungeoppang.game.won
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.KitchenBackdrop
import io.github.poohcjs.bungeoppang.ui.LocalAudio
import androidx.compose.ui.platform.testTag
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Mascot
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.Pill
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.StallLayout
import io.github.poohcjs.bungeoppang.ui.art.StallScene
import io.github.poohcjs.bungeoppang.ui.art.awningColor
import io.github.poohcjs.bungeoppang.ui.art.drawAnimal
import io.github.poohcjs.bungeoppang.ui.art.drawConfetti
import io.github.poohcjs.bungeoppang.ui.art.heart
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.say
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlin.math.roundToInt

// ═══ 가게 꾸미기 ═══════════════════════════════════════════
@Composable
fun ShopScreen(onBack: () -> Unit) {
    val store = LocalStore.current!!
    val play = sfx()
    val talk = say()
    var slot by remember { mutableStateOf(Slot.AWNING) }
    var selected by remember { mutableStateOf<ShopItem?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<ShopItem?>(null) }
    val party = remember { Animatable(0f) }
    var partyKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(partyKey) { if (partyKey > 0 && !Motion.still) { party.snapTo(0f); party.animateTo(1f, tween(2400, easing = LinearEasing)) } }
    version.let { }
    // 미리 입혀 보기: 고른 것을 그 자리에 대어 본다
    fun look(s: Slot) = selected?.takeIf { it.slot == s }?.id ?: store.equipped(s)
    val coins = store.coins

    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("가게 꾸미기", onBack, coins)
            // 미리 보기: 액세서리는 가게 주인을 크게, 나머지는 가게 전체
            val keeper = store.keeper ?: io.github.poohcjs.bungeoppang.game.Keeper.GIRL
            Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(250.dp).clip(RoundedCornerShape(28.dp))) {
                if (slot == Slot.HAT) {
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFFFF4D6), Color(0xFFFFD9A8), Color(0xFFE9A866)))), contentAlignment = Alignment.BottomCenter) {
                        Canvas(Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2, size.height * 0.45f)
                            drawCircle(Brush.radialGradient(listOf(Color(0x88FFFFFF), Color.Transparent), c, size.height * 0.6f), size.height * 0.6f, c)
                            for (k in 0 until 10) {
                                val a = k * 36f * PI.toFloat() / 180f
                                drawCircle(Color(0x55FFFFFF), 3.dp.toPx(), c + Offset(cos(a) * size.width * 0.38f, sin(a) * size.height * 0.36f))
                            }
                        }
                        KeeperArt(keeper, Modifier.size(200.dp, 236.dp), Face.CHEER, look(Slot.HAT))
                    }
                } else {
                    StallScene(Modifier.fillMaxSize(), 3.2f, look(Slot.AWNING), look(Slot.LIGHTS), look(Slot.FRIEND),
                        keeper = keeper, keeperFace = Face.CHEER, hat = look(Slot.HAT), sign = look(Slot.SIGN))
                }
                selected?.let { Pill("미리 보기", Color(0xCC000000), Modifier.align(Alignment.TopEnd).padding(10.dp), fontSize = 14.sp) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Slot.entries.forEach { s ->
                    val on = s == slot
                    Text(s.label, style = jua(18.sp, if (on) Color.White else C.Ink),
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Purple else Color.White).border(2.dp, if (on) C.Purple else C.Line, RoundedCornerShape(50))
                            .clickable { slot = s; selected = null; play(Sfx.TAP) }.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Shop.items.filter { it.slot == slot }.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { item ->
                            val owned = item.id in store.owned
                            val using = item.slot != Slot.FILLING && store.equipped(item.slot) == item.id
                            val sel = selected?.id == item.id
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color.White)
                                    .border(if (sel) 4.dp else 2.dp, if (sel) C.Purple else if (using) C.Mint else C.Line, RoundedCornerShape(24.dp))
                                    .clickable { selected = item; play(Sfx.TAP) }.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ItemIcon(item, keeper, Modifier.size(120.dp, if (item.slot == Slot.HAT) 92.dp else 80.dp))
                                Text(item.label, style = jua(19.sp), textAlign = TextAlign.Center)
                                Text(
                                    when { using -> "쓰는 중"; owned && item.slot == Slot.FILLING -> "팔 수 있어요"; owned -> "가지고 있어요"; else -> won(item.price) },
                                    style = jua(17.sp, if (using || owned) C.MintDeep else C.GoldDeep),
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            // 고른 것: 사기·쓰기
            selected?.let { item ->
                val owned = item.id in store.owned
                Column(Modifier.fillMaxWidth().background(Color(0xF2FFFBF3)).padding(16.dp)) {
                    Text("${item.label} · ${item.desc}", style = jua(18.sp, C.InkSoft))
                    Spacer(Modifier.height(6.dp))
                    when {
                        owned && item.slot == Slot.FILLING -> Text("이제 손님에게 팔 수 있어요!", style = jua(21.sp, C.MintDeep))
                        owned && store.equipped(item.slot) == item.id -> Text("지금 쓰고 있어요", style = jua(21.sp, C.MintDeep))
                        owned -> ChunkyButton("이걸로 바꾸기", C.Mint, Modifier.fillMaxWidth()) { store.equip(item); version++; play(Sfx.POP) }
                        coins >= item.price -> ChunkyButton("${won(item.price)}에 사기", C.Purple, Modifier.fillMaxWidth()) { confirm = item }
                        else -> Text("${won(item.price - coins)} 더 모아야 해요. 장사를 더 해 봐요!", style = jua(21.sp, C.RedDeep))
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) { drawConfetti(party.value, partyKey) }
    }
    confirm?.let { item ->
        // 사기 전에 셈해 보기: 내고 남는 돈
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("${eulReul(item.label)} 살까요?", style = jua(24.sp)) },
            text = { Text("지금 ${won(coins)} − ${won(item.price)} = ${won(coins - item.price)}\n사고 나면 ${won(coins - item.price)}이 남아요.", style = jua(21.sp)) },
            confirmButton = {
                TextButton({
                    if (store.buy(item)) { play(Sfx.COIN); play(Sfx.LEVEL_UP); partyKey++; talk("${eulReul(item.label)} 샀어요! 가게가 더 멋져졌어요!") }
                    confirm = null; version++
                }) { Text("살래요", style = jua(22.sp, C.PurpleDeep)) }
            },
            dismissButton = { TextButton({ confirm = null }) { Text("그만둘래요", style = jua(20.sp, C.InkSoft)) } },
            containerColor = C.Paper,
        )
    }
}

@Composable
private fun ItemIcon(item: ShopItem, keeper: io.github.poohcjs.bungeoppang.game.Keeper, modifier: Modifier) {
    val tm = rememberTextMeasurer()
    when (item.slot) {
        Slot.FILLING -> BreadArt(modifier, 1f, Filling.valueOf(item.id.removePrefix("filling:")))
        // 액세서리: 내 가게 주인이 착용한 얼굴 (머리 위·목까지 보이게)
        Slot.HAT -> Canvas(modifier.clipToBounds()) {
            // 머리 위 장식부터 목(나비넥타이·목도리)까지만 크게
            val top = maxOf(io.github.poohcjs.bungeoppang.ui.art.accessoryTop(keeper, item.id), 6f)
            val s = size.height / (top + 84f)
            drawKeeper(keeper, Offset(size.width / 2, (top + 110f) * s), 110f * s, Face.HAPPY, item.id)
        }
        else -> Canvas(modifier) {
            val w = size.width; val h = size.height
            when (item.slot) {
                Slot.AWNING -> {
                    val n = 6
                    val clip = androidx.compose.ui.graphics.Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, h * 0.12f, w, h * 0.6f)) }
                    clipPath(clip) {
                        for (k in 0 until n) drawRect(awningStripe(item.id, k), Offset(w * k / n, h * 0.12f), Size(w / n + 1f, h * 0.48f))
                        awningPattern(item.id, 0f, h * 0.12f, w, h * 0.48f)
                    }
                    for (k in 0 until n) drawArc(awningStripe(item.id, k), 0f, 180f, true, Offset(w * k / n, h * 0.45f), Size(w / n, h * 0.3f))
                    drawRect(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x14000000)), h * 0.12f, h * 0.6f), Offset(0f, h * 0.12f), Size(w, h * 0.48f))
                }
                Slot.SIGN -> drawSign(item.id, Offset(w * 0.04f, h * 0.24f), Size(w * 0.92f, h * 0.5f), 1.2f, tm)
                Slot.LIGHTS -> {
                    if (item.id == "lights:none") lightsOffIcon(w, h)
                    else if (item.id == "lights:lantern") drawStallLights(item.id, -w * 0.02f, w * 1.04f, h * 0.08f, w * 3.2f, h * 3f, 1.1f, 4)
                    else drawStallLights(item.id, w * 0.06f, w * 0.88f, h * 0.36f, w * 4.6f, h * 4f, 1.1f, 4)
                }
                Slot.FRIEND -> friendIcon(item.id, w, h)
                else -> {}
            }
        }
    }
}

/** 가게 친구 아이콘 */
private fun DrawScope.friendIcon(id: String, w: Float, h: Float) {
    val mid = Offset(w / 2, h)
    when (id) {
        "friend:snowman" -> {
            drawCircle(Color(0xFFF4F6FF), h * 0.28f, Offset(w / 2, h * 0.7f)); drawCircle(Color(0xFFFAFBFF), h * 0.2f, Offset(w / 2, h * 0.32f))
            drawCircle(Color(0x22000000), h * 0.28f, Offset(w / 2, h * 0.7f), style = Stroke(1.dp.toPx()))
            drawCircle(Color(0xFF2B2B2B), h * 0.025f, Offset(w / 2 - h * 0.06f, h * 0.3f)); drawCircle(Color(0xFF2B2B2B), h * 0.025f, Offset(w / 2 + h * 0.06f, h * 0.3f))
            drawCircle(Color(0xFFFF8A3D), h * 0.03f, Offset(w / 2, h * 0.36f))
            drawRoundRect(Color(0xFFE8455F), Offset(w / 2 - h * 0.18f, h * 0.47f), Size(h * 0.36f, h * 0.07f), CornerRadius(h * 0.03f))
        }
        "friend:cat" -> drawAnimal(Animal.CAT, mid, h, Mood.HAPPY)
        "friend:puppy" -> drawAnimal(Animal.DOG, mid, h, Mood.HAPPY)
        "friend:penguins" -> {
            drawAnimal(Animal.PENGUIN, Offset(w * 0.4f, h), h * 0.95f, Mood.HAPPY)
            drawAnimal(Animal.PENGUIN, Offset(w * 0.66f, h), h * 0.7f, Mood.NORMAL)
        }
        "friend:tree" -> {
            drawRect(Color(0xFF7A4A2A), Offset(w / 2 - h * 0.05f, h * 0.82f), Size(h * 0.1f, h * 0.18f))
            for (k in 0 until 3) {
                val tw = h * (0.8f - k * 0.2f); val y = h * (0.86f - k * 0.25f)
                drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w / 2 - tw / 2, y); lineTo(w / 2 + tw / 2, y); lineTo(w / 2, y - h * 0.36f); close() }, Color(0xFF2E9E62))
            }
            val cols = listOf(Color(0xFFFF6B6B), Color(0xFFFFC94A), Color(0xFF6BB8FF))
            for (k in 0 until 5) drawCircle(cols[k % 3], h * 0.035f, Offset(w / 2 + (k % 3 - 1) * h * 0.12f, h * (0.75f - (k / 3) * 0.22f)))
            drawPath(io.github.poohcjs.bungeoppang.ui.starPath(Offset(w / 2, h * 0.12f), h * 0.1f), Color(0xFFFFD34D))
        }
        "friend:lamp" -> {
            drawRect(Color(0xFF2E3446), Offset(w / 2 - h * 0.03f, h * 0.3f), Size(h * 0.06f, h * 0.68f))
            drawCircle(Brush.radialGradient(listOf(Color(0xAAFFE29A), Color.Transparent), Offset(w / 2, h * 0.25f), h * 0.45f), h * 0.45f, Offset(w / 2, h * 0.25f))
            drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w / 2 - h * 0.14f, h * 0.14f); lineTo(w / 2 + h * 0.14f, h * 0.14f); lineTo(w / 2 + h * 0.1f, h * 0.36f); lineTo(w / 2 - h * 0.1f, h * 0.36f); close() }, Color(0xFFFFE9A8))
            drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w / 2 - h * 0.18f, h * 0.14f); lineTo(w / 2, h * 0.02f); lineTo(w / 2 + h * 0.18f, h * 0.14f); close() }, Color(0xFF2E3446))
        }
        "friend:balloons" -> {
            val cols = listOf(Color(0xFFFF6B8B), Color(0xFFFFC94A), Color(0xFF6BB8FF), Color(0xFF7ED68A))
            cols.forEachIndexed { k, col ->
                val c = Offset(w / 2 + (k - 1.5f) * h * 0.26f, h * (0.26f + (k % 2) * 0.12f))
                drawLine(Color(0xAA8A7A6A), Offset(c.x, c.y + h * 0.16f), Offset(w / 2, h * 0.98f), 1.dp.toPx())
                drawOval(Brush.radialGradient(listOf(lerp(col, Color.White, 0.45f), col), c - Offset(h * 0.05f, h * 0.06f), h * 0.2f), Offset(c.x - h * 0.13f, c.y - h * 0.17f), Size(h * 0.26f, h * 0.33f))
            }
        }
        "friend:flowers" -> {
            val pw = h * 0.45f; val base = Offset(w / 2, h * 0.98f)
            drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(base.x - pw / 2, base.y - pw * 0.9f); lineTo(base.x + pw / 2, base.y - pw * 0.9f); lineTo(base.x + pw * 0.38f, base.y); lineTo(base.x - pw * 0.38f, base.y); close() }, Color(0xFFC8683A))
            for (k in 0 until 5) { val a = -PI.toFloat() / 2 + (k - 2) * 0.45f; drawLine(Color(0xFF2E9E62), Offset(base.x, base.y - pw * 0.9f), Offset(base.x + cos(a) * pw * 0.8f, base.y - pw * 0.9f + sin(a) * pw * 0.8f), pw * 0.12f, StrokeCap.Round) }
            val fc = Offset(base.x, base.y - pw * 1.65f)
            for (k in 0 until 6) { val a = k * PI.toFloat() / 3 + 0.3f; drawOval(Color(0xFFE53935), Offset(fc.x + cos(a) * pw * 0.3f - pw * 0.2f, fc.y + sin(a) * pw * 0.3f - pw * 0.13f), Size(pw * 0.4f, pw * 0.26f)) }
            drawCircle(Color(0xFFFFD34D), pw * 0.12f, fc)
        }
        else -> emptySpotIcon(w, h)
    }
}

/** 전구 없음: 불이 꺼진 유리 전구 줄 + 밤하늘 배지 속 초승달 (전구를 끈 차분한 가게) */
private fun DrawScope.lightsOffIcon(w: Float, h: Float) {
    val wire = androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.04f, h * 0.2f); quadraticTo(w * 0.5f, h * 0.42f, w * 0.96f, h * 0.2f) }
    drawPath(wire, Color(0xFF6E5A4A), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    for (k in 0 until 5) {
        val t = (k + 0.5f) / 5f
        val x = w * (0.04f + 0.92f * t)
        val y = h * (0.2f + 0.22f * 4 * t * (1 - t)) + h * 0.02f
        // 소켓 + 꺼진 유리 전구 (은은한 반사빛)
        drawRoundRect(Color(0xFF7A6A5C), Offset(x - w * 0.018f, y - h * 0.02f), Size(w * 0.036f, h * 0.07f), CornerRadius(w * 0.008f))
        val bc = Offset(x, y + h * 0.12f)
        drawOval(Brush.verticalGradient(listOf(Color(0xFFF4F1EC), Color(0xFFCFC8BE)), bc.y - h * 0.08f, bc.y + h * 0.08f), Offset(bc.x - w * 0.034f, bc.y - h * 0.08f), Size(w * 0.068f, h * 0.17f))
        drawOval(Color(0x33000000), Offset(bc.x - w * 0.034f, bc.y - h * 0.08f), Size(w * 0.068f, h * 0.17f), style = Stroke(0.8.dp.toPx()))
        drawArc(Color(0xCCFFFFFF), 200f, 70f, false, Offset(bc.x - w * 0.022f, bc.y - h * 0.06f), Size(w * 0.03f, h * 0.08f), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
    }
    // 밤 배지: 초승달 + 작은 별 (불 끔)
    val c = Offset(w * 0.86f, h * 0.76f); val r = h * 0.18f
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3B4A8C), Color(0xFF232C5C)), c - Offset(r * 0.3f, r * 0.3f), r * 1.4f), r, c)
    drawCircle(Color(0xFFFFE9A8), r * 0.52f, c + Offset(-r * 0.08f, 0f))
    drawCircle(Color(0xFF2E3A72), r * 0.46f, c + Offset(r * 0.16f, -r * 0.12f))
    drawPath(io.github.poohcjs.bungeoppang.ui.starPath(c + Offset(r * 0.5f, r * 0.42f), r * 0.17f), Color(0xFFFFE9A8))
    drawCircle(Color(0x55FFFFFF), r, c, style = Stroke(1.dp.toPx()))
}

/** 친구 없음: 눈 덮인 빈 나무 받침대 + 점선 자리 (여기에 친구가 올 수 있어요) */
private fun DrawScope.emptySpotIcon(w: Float, h: Float) {
    val c = Offset(w / 2, h * 0.42f); val r = h * 0.3f
    drawCircle(Color(0xFFFFF6E6), r, c)
    drawCircle(Color(0xFFD9C4A6), r, c, style = Stroke(2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 7f))))
    drawLine(Color(0xFFCDB898), c - Offset(r * 0.32f, 0f), c + Offset(r * 0.32f, 0f), 2.4.dp.toPx(), StrokeCap.Round)
    drawLine(Color(0xFFCDB898), c - Offset(0f, r * 0.32f), c + Offset(0f, r * 0.32f), 2.4.dp.toPx(), StrokeCap.Round)
    // 나무 받침대
    val top = h * 0.8f
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD9A066), Color(0xFFA8693A)), top, h * 0.98f), Offset(w / 2 - h * 0.42f, top), Size(h * 0.84f, h * 0.17f), CornerRadius(h * 0.05f))
    drawRoundRect(Color(0xFFF7F9FF), Offset(w / 2 - h * 0.44f, top - h * 0.04f), Size(h * 0.88f, h * 0.07f), CornerRadius(h * 0.035f))
}

// ═══ 손님 도감 ═════════════════════════════════════════════
@Composable
fun FriendsScreen(onBack: () -> Unit) {
    val store = LocalStore.current!!
    val metCount = Animal.entries.count { store.met(it) > 0 }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("손님 도감", onBack)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("만난 손님 $metCount / ${Animal.entries.size}  ·  자주 만나면 하트가 늘어요", style = jua(18.sp, C.InkSoft))
                Spacer(Modifier.height(8.dp))
                Animal.entries.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { a ->
                            val n = store.met(a)
                            Column(
                                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(if (n > 0) Color.White else Color(0xFFF1E9DD))
                                    .border(2.dp, if (n > 0) C.Line else Color(0xFFE2D5C3), RoundedCornerShape(24.dp)).padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AnimalArt(a, Modifier.size(100.dp, 108.dp).graphicsLayer { alpha = if (n > 0) 1f else 0.12f }, if (n > 0) Mood.HAPPY else Mood.NORMAL)
                                    if (n == 0) Text("?", style = jua(48.sp, C.InkSoft))
                                }
                                Text(if (n > 0) "${a.nick} (${a.label})" else "아직 못 만났어요", style = jua(19.sp))
                                if (n > 0) {
                                    Canvas(Modifier.size(90.dp, 24.dp)) {
                                        val hearts = when { n >= 10 -> 3; n >= 5 -> 2; else -> 1 }
                                        for (k in 0 until 3) heart(Offset(size.width * (k + 0.5f) / 3f, size.height * 0.5f), size.height * 0.42f, if (k < hearts) Color(0xFFFF5A7A) else Color(0x22000000))
                                    }
                                    Text("좋아하는 맛: ${a.likes.label}", style = jua(15.sp, C.InkSoft))
                                    Text("${n}번 만났어요", style = jua(15.sp, C.InkSoft))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

// ═══ 학습 기록 (선생님·보호자) ═══════════════════════════════
private fun areaHelp(s: Skill) = when (s) {
    Skill.RECIPE -> "본 것을 잠깐 붙잡아 두는 작업 기억 (항목 수·양)"
    Skill.BAKE -> "순서 기억, 계획대로 하기, 알맞은 때까지 기다리기(충동 조절)"
    Skill.ORDER -> "들은 말 기억하기, 관련 없는 말 흘려듣기, 수 세기"
    Skill.CHANGE -> "돈 세기, 덧셈·뺄셈, 문제를 두 걸음으로 나눠 풀기"
    Skill.PACK -> "선택적 주의, 누르지 않고 참기, 규칙이 바뀌면 바꾸기"
    Skill.FORECAST -> "기록(일지)에서 규칙 찾기, 단서를 더하고 빼서 예측하기, 결과와 견주어 되돌아보기"
    Skill.TIMER -> "속으로 시간 세기(시간 감각), 서두르지 않고 기다리기, 꺼내기 전에 '내 느낌' 짐작하고 맞춰 보기"
    Skill.PATTERN -> "되풀이·늘어남 규칙 찾기(귀납 추론), 다음에 올 것 예측하기, 두 가지를 나눠 보기"
    Skill.CLOCK -> "바늘 시계 읽기(정각→반→15분→5분), 시계 맞추기, 몇 시간 뒤·몇 시간 동안 셈하기"
    Skill.MIND -> "표정·하는 말·물건·통화에서 마음 단서 찾기(사회 인지), 겉과 속이 다른 마음 알아채기, 상황에 맞는 말 고르기"
    Skill.SPOT -> "두 그림을 차례로 견주기(시각 주의·세부 처리), 높은 단계는 본 모습을 기억해 바뀐 곳 찾기(시각 작업 기억)"
    Skill.REGULAR -> "얼굴과 이름·좋아하는 것 짝지어 기억하기(연합 기억), 처음 본 얼굴 알아보기(재인), 기억이 섞이지 않게 하기"
    Skill.MENU -> "차림표·안내문에서 필요한 정보 찾기(생활 문해), 값 견주기·더하기·거스름돈·할인·시간 셈"
    Skill.DISPLAY -> "모양·색·개수로 나누기(범주화), 규칙이 바뀌면 생각 바꾸기(인지 유연성), 피드백으로 숨은 규칙 찾기"
    Skill.DELIVERY -> "지도 읽기·길 찾기(공간 인지), 가장 짧은 길과 미리 길 짜기(계획), 내 쪽에서 왼쪽·오른쪽(방향 바꾸어 생각하기)"
}

@Composable
fun ReportScreen(onBack: () -> Unit) {
    val store = LocalStore.current!!
    var version by remember { mutableIntStateOf(0) }
    var askReset by remember { mutableStateOf(false) }
    val plays = remember(version) { store.plays }
    val minutes = plays.sumOf { it.seconds } / 60
    val conf = plays.filter { it.confidence >= 0 }
    val calibrated = conf.count { (it.confidence == 2 && it.stars == 3) || (it.confidence == 0 && it.stars <= 2) || (it.confidence == 1 && it.stars == 2) }
    val refl = remember(version) { store.reflections }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("학습 기록", onBack)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("선생님·보호자용 · 기록은 이 기기에만 저장돼요", style = jua(16.sp, C.InkSoft))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("장사한 날", "${store.daysDone}일", Modifier.weight(1f))
                    StatBox("놀이", "${plays.size}판", Modifier.weight(1f))
                    StatBox("놀이 시간", "${minutes}분", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Panel(Modifier.fillMaxWidth(), color = Color(0xFFEFF6FF)) {
                    Text("스스로 점검하기 (메타인지)", style = jua(20.sp, C.SkyDeep))
                    Text(
                        if (conf.isEmpty()) "반죽 만들기에서 '얼마나 잘 기억했나요?'에 답하면 여기에 나와요."
                        else "자신감과 실제 결과가 맞은 비율: ${calibrated * 100 / conf.size}% (${conf.size}번 중 ${calibrated}번)",
                        style = jua(18.sp),
                    )
                    val funTop = refl.mapNotNull { it.first }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
                    val hardTop = refl.mapNotNull { it.second }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
                    if (funTop != null) Text("가장 재미있다고 한 놀이: ${funTop.title}", style = jua(17.sp, C.InkSoft))
                    if (hardTop != null) Text("가장 어렵다고 한 놀이: ${hardTop.title}", style = jua(17.sp, C.InkSoft))
                }
                Spacer(Modifier.height(10.dp))
                MoodReport(store)
                Spacer(Modifier.height(10.dp))
                Skill.entries.forEach { s ->
                    SkillReport(s, store.level(s).level, plays.filter { it.skill == s })
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    "단계는 별 3개를 두 번 잇달아 받으면 오르고, 별 1개를 두 번 잇달아 받으면 내려가요. 늘 '조금만 애쓰면 되는' 수준에서 연습하도록 맞춰요.",
                    style = jua(15.sp, C.InkSoft),
                )
                Spacer(Modifier.height(12.dp))
                ChunkyButton("기록 모두 지우기", Color(0xFFB9AFA3), Modifier.fillMaxWidth(), fontSize = 19.sp) { askReset = true }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (askReset) AlertDialog(
        onDismissRequest = { askReset = false },
        title = { Text("기록을 모두 지울까요?", style = jua(24.sp)) },
        text = { Text("단계·별·돈·가게 꾸미기·도감이 모두 처음으로 돌아가요. 설정은 그대로예요.", style = jua(19.sp)) },
        confirmButton = { TextButton({ store.resetProgress(); askReset = false; version++ }) { Text("지우기", style = jua(21.sp, C.RedDeep)) } },
        dismissButton = { TextButton({ askReset = false }) { Text("그만두기", style = jua(20.sp, C.InkSoft)) } },
        containerColor = C.Paper,
    )
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).border(2.dp, C.Line, RoundedCornerShape(20.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = jua(26.sp, C.RedDeep))
        Text(label, style = jua(15.sp, C.InkSoft))
    }
}

@Composable
private fun SkillReport(s: Skill, level: Int, plays: List<Play>) {
    val c = C.of(s.argb)
    Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkillIcon(s, Modifier.size(48.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, style = jua(22.sp))
                Text(s.stage.label, style = jua(14.sp, C.InkSoft))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${level}단계", style = jua(28.sp, c.let { C.run { it.darker(0.85f) } }))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(18.dp)) { drawTierBadge(LevelTier.of(level)) }
                    Text(" ${LevelTier.of(level).label} · 최고 $MAX_LEVEL", style = jua(13.sp, C.InkSoft))
                }
            }
        }
        Text("기르는 힘: ${s.area}", style = jua(16.sp, c.let { C.run { it.darker(0.8f) } }), modifier = Modifier.padding(top = 4.dp))
        Text(areaHelp(s), style = jua(15.sp, C.InkSoft))
        Row(Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF1FAF5)).padding(8.dp)) {
            Text("집에서 해 보기  ", style = jua(14.sp, C.MintDeep))
            Text(io.github.poohcjs.bungeoppang.game.homePractice(s), style = jua(14.sp, C.Ink), modifier = Modifier.weight(1f))
        }
        if (plays.isEmpty()) {
            Text("아직 놀이 기록이 없어요", style = jua(17.sp, C.InkSoft), modifier = Modifier.padding(top = 6.dp))
            return@Panel
        }
        val recent = plays.takeLast(10)
        val acc = (recent.map { it.accuracy }.average() * 100).roundToInt()
        val avgStars = recent.map { it.stars }.average()
        Spacer(Modifier.height(6.dp))
        Text("${plays.size}판 · 최근 정확도 ${acc}% · 평균 별 ${"%.1f".format(avgStars)}개 · 처음 ${plays.first().level}단계 → 지금 ${level}단계", style = jua(16.sp))
        // 단계 변화 꺾은선
        Canvas(Modifier.fillMaxWidth().height(70.dp).padding(top = 8.dp)) {
            val pts = plays.takeLast(30)
            val w = size.width; val h = size.height
            for (k in LevelTier.PER..MAX_LEVEL step LevelTier.PER) drawLine(Color(LevelTier.of(k).argb).copy(alpha = 0.25f), Offset(0f, h - h * k / MAX_LEVEL), Offset(w, h - h * k / MAX_LEVEL), 1.5f)
            if (pts.size == 1) drawCircle(c, 5.dp.toPx(), Offset(w / 2, h - h * pts[0].level / MAX_LEVEL))
            for (i in 1 until pts.size) {
                val x0 = w * (i - 1) / (pts.size - 1); val x1 = w * i / (pts.size - 1)
                drawLine(c, Offset(x0, h - h * pts[i - 1].level / MAX_LEVEL), Offset(x1, h - h * pts[i].level / MAX_LEVEL), 3.dp.toPx(), StrokeCap.Round)
            }
            pts.forEachIndexed { i, p ->
                val x = if (pts.size == 1) w / 2 else w * i / (pts.size - 1)
                drawCircle(if (p.stars == 3) C.Mint else if (p.stars == 2) C.Gold else C.Red, 4.dp.toPx(), Offset(x, h - h * p.level / MAX_LEVEL))
            }
        }
        Text("점 색: 초록 별3 · 노랑 별2 · 빨강 별1 (선 높이 = 단계)", style = jua(13.sp, C.InkSoft))
    }
}

// ═══ 설정 ════════════════════════════════════════════════
@Composable
fun SettingsScreen(onPick: () -> Unit = {}, onBack: () -> Unit) {
    val store = LocalStore.current!!
    val audio = LocalAudio.current
    var s by remember { mutableStateOf(store.settings) }
    fun update(n: io.github.poohcjs.bungeoppang.data.Settings) {
        s = n; store.settings = n
        audio?.let { it.sfxOn = n.sfx; it.musicOn = n.music; it.voiceOn = n.voice; it.applyVoice(n.voiceEngine, n.voiceName, n.voiceRate, n.voicePitch) }
    }
    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("설정", onBack)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                // 함께하는 친구
                Panel(Modifier.fillMaxWidth(), padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mascot(Modifier.size(76.dp, 84.dp), Face.HAPPY, bounce = false)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("함께하는 친구", style = jua(16.sp, C.InkSoft))
                            Text((store.keeper ?: io.github.poohcjs.bungeoppang.game.Keeper.GIRL).let { "${it.nick} (${it.label})" }, style = jua(24.sp))
                        }
                        ChunkyButton("바꾸기", C.Purple, Modifier.width(100.dp), height = 52.dp, fontSize = 19.sp, onClick = onPick)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Panel(Modifier.fillMaxWidth(), padding = 8.dp) {
                    SettingRow("효과음", "누를 때·맞았을 때 소리", s.sfx) { update(s.copy(sfx = it)) }
                    SettingRow("배경 음악", "포근한 겨울 노래", s.music) { update(s.copy(music = it)) }
                    SettingRow("목소리로 읽어 주기", "가게 주인과 손님 말을 소리로 들려줘요 (휴대폰의 글 읽어 주기 기능)", s.voice) { update(s.copy(voice = it)) }
                    SettingRow("천천히 모드", "기억할 시간·누를 시간을 넉넉하게 줘요", s.slow) { update(s.copy(slow = it)) }
                }
                if (s.voice) {
                    Spacer(Modifier.height(12.dp))
                    VoiceSettings(s) { update(it) }
                }
                Spacer(Modifier.height(12.dp))
                Panel(Modifier.fillMaxWidth()) {
                    Text("쉬는 시간 알림", style = jua(22.sp))
                    Text("오래 하면 잠깐 쉬자고 알려 줘요", style = jua(16.sp, C.InkSoft))
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "끄기", 10 to "10분", 20 to "20분", 30 to "30분").forEach { (m, label) ->
                            val on = s.breakMinutes == m
                            Text(label, style = jua(19.sp, if (on) Color.White else C.Ink), textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) C.Sky else Color.White)
                                    .border(2.dp, if (on) C.Sky else C.Line, RoundedCornerShape(16.dp)).clickable { update(s.copy(breakMinutes = m)) }.padding(vertical = 10.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E7)) {
                    Text("이 앱은", style = jua(20.sp))
                    Text("· 인터넷을 쓰지 않아요. 놀이 기록은 이 기기에만 저장돼요.", style = jua(16.sp, C.InkSoft))
                    Text("· 효과음과 음악은 앱 안에서 직접 만든 소리예요.", style = jua(16.sp, C.InkSoft))
                    Text("· 글꼴: 주아체 (우아한형제들, SIL Open Font License 1.1)", style = jua(16.sp, C.InkSoft))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, desc: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val play = sfx()
    Row(Modifier.fillMaxWidth().clickable { play(Sfx.TAP); onChange(!on) }.padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = jua(22.sp))
            Text(desc, style = jua(15.sp, C.InkSoft))
        }
        Switch(on, { play(Sfx.TAP); onChange(it) }, colors = SwitchDefaults.colors(checkedTrackColor = C.Mint))
    }
}

/** 마음 날씨 기록: 최근 기분 얼굴, 장사 뒤에 마음이 나아진 날 */
@Composable
private fun MoodReport(store: io.github.poohcjs.bungeoppang.data.GameStore) {
    val logs = remember { store.moods }
    Panel(Modifier.fillMaxWidth(), color = Color(0xFFFFF6E6), padding = 14.dp) {
        Text("마음 날씨 (정서 알아차림)", style = jua(20.sp, C.GoldDeep))
        if (logs.isEmpty()) {
            Text("오늘의 장사를 시작하고 마칠 때 고른 기분이 여기에 나와요.", style = jua(16.sp, C.InkSoft))
            return@Panel
        }
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            logs.takeLast(10).forEach { l ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(30.dp)) { drawSelfFace(l.feeling) }
                    Text(if (l.end) "끝" else "시작", style = jua(10.sp, C.InkSoft))
                }
            }
        }
        // 시작할 때 힘든 마음 → 마칠 때 괜찮은 마음
        val starts = logs.filter { !it.end }
        var better = 0
        logs.zipWithNext().forEach { (a, b) -> if (!a.end && b.end && a.feeling.negative && !b.feeling.negative) better++ }
        val hardStarts = starts.count { it.feeling.negative }
        Text("시작할 때 힘든 마음: ${starts.size}번 중 ${hardStarts}번 · 장사를 마치며 마음이 나아진 날: ${better}번", style = jua(15.sp, C.Ink))
        Text("숨 고르기를 끝까지 한 횟수: ${store.calms}번", style = jua(15.sp, C.Ink))
    }
}

private const val VOICE_SAMPLE = "안녕하세요! 냠냠 붕어빵 가게예요. 오늘은 붕어빵 3개를 같이 구워 볼까요?"

/** 목소리 고르기: 기기에 있는 한국어 목소리를 들어 보고 고른다 + 빠르기·높낮이 */
@Composable
private fun VoiceSettings(s: io.github.poohcjs.bungeoppang.data.Settings, update: (io.github.poohcjs.bungeoppang.data.Settings) -> Unit) {
    val audio = LocalAudio.current
    val version = audio?.voiceVersion ?: 0
    val engines = remember(version) { audio?.engineChoices().orEmpty() }
    val voices = remember(version) { audio?.voiceChoices().orEmpty() }
    val engineNow = remember(version) { audio?.currentEngine().orEmpty() }
    val voiceNow = s.voiceName.ifEmpty { remember(version) { audio?.currentVoice().orEmpty() } }
    fun preview() = audio?.speak(VOICE_SAMPLE, force = true)

    Panel(Modifier.fillMaxWidth()) {
        Text("목소리", style = jua(22.sp))
        Text("여러 목소리를 들어 보고, 학생이 듣기 편한 목소리를 골라 주세요.", style = jua(16.sp, C.InkSoft))
        if (engines.size > 1) {
            Spacer(Modifier.height(8.dp))
            Text("목소리 프로그램", style = jua(17.sp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                engines.forEach { e ->
                    Choice(e.label, e.pkg == engineNow) { update(s.copy(voiceEngine = e.pkg, voiceName = "")) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (voices.isEmpty()) {
            Text("목소리를 불러오는 중이에요. 한국어 목소리가 없다면 아래 '한국어 목소리 내려받기'를 눌러 주세요.", style = jua(16.sp, C.InkSoft))
        } else voices.forEach { v ->
            val on = v.name == voiceNow
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp)).background(if (on) Color(0xFFFFF1E0) else Color.White)
                    .border(2.dp, if (on) C.Red else C.Line, RoundedCornerShape(16.dp))
                    .clickable { update(s.copy(voiceName = v.name)); audio?.speak(VOICE_SAMPLE, force = true) }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).border(3.dp, if (on) C.Red else C.Line, CircleShape).padding(5.dp).clip(CircleShape).background(if (on) C.Red else Color.Transparent))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(v.label, style = jua(19.sp))
                    Text(v.detail, style = jua(14.sp, C.InkSoft))
                }
                Text("들어 보기", style = jua(15.sp, C.SkyDeep))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("빠르기", style = jua(17.sp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("천천히", "보통", "조금 빠르게").forEachIndexed { i, l -> Choice(l, s.voiceRate == i, Modifier.weight(1f)) { update(s.copy(voiceRate = i)); preview() } }
        }
        Spacer(Modifier.height(8.dp))
        Text("높낮이", style = jua(17.sp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("차분하게", "보통", "밝게").forEachIndexed { i, l -> Choice(l, s.voicePitch == i, Modifier.weight(1f)) { update(s.copy(voicePitch = i)); preview() } }
        }
        Spacer(Modifier.height(10.dp))
        ChunkyButton("들어 보기", C.Sky, Modifier.fillMaxWidth().testTag("voice:preview"), height = 54.dp, fontSize = 21.sp) { preview() }
        Spacer(Modifier.height(10.dp))
        Text("더 자연스러운 목소리를 원하면: 휴대폰 설정의 '글 읽어 주기(TTS)'에서 'Google 음성 서비스'를 고르고, 한국어 목소리를 내려받으면 좋아요.",
            style = jua(15.sp, C.InkSoft))
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChunkyButton("휴대폰 목소리 설정", C.Purple, Modifier.weight(1f), height = 50.dp, fontSize = 16.sp) { audio?.openSystemTtsSettings() }
            ChunkyButton("한국어 목소리 내려받기", C.Mint, Modifier.weight(1f), height = 50.dp, fontSize = 16.sp) { audio?.installVoiceData() }
        }
    }
}

@Composable
private fun Choice(label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(label, style = jua(17.sp, if (on) Color.White else C.Ink), textAlign = TextAlign.Center, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(if (on) C.Sky else Color.White)
            .border(2.dp, if (on) C.Sky else C.Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp))
}
