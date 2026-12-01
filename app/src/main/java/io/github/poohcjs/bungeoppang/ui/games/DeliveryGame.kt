package io.github.poohcjs.bungeoppang.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.Delivery
import io.github.poohcjs.bungeoppang.game.DeliveryTask
import io.github.poohcjs.bungeoppang.game.Dir
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Place
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.iGa
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.GameFrame
import io.github.poohcjs.bungeoppang.ui.MascotSays
import io.github.poohcjs.bungeoppang.ui.Motion
import io.github.poohcjs.bungeoppang.ui.Toast
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.MapGeom
import io.github.poohcjs.bungeoppang.ui.art.drawScooter
import io.github.poohcjs.bungeoppang.ui.art.drawTown
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** 단추 하나: 절대 방향(위·아래·왼쪽·오른쪽) 또는 내 쪽에서(앞으로·왼쪽으로 돌기·오른쪽으로 돌기) */
private sealed interface Cmd {
    data class Go(val d: Dir) : Cmd
    data object Fwd : Cmd
    data object TurnL : Cmd
    data object TurnR : Cmd
}

/** 배달 가기: 마을 지도에서 스쿠터를 움직여 차례대로 배달한다 */
@Composable
fun DeliveryGame(level: Int, onDone: (Outcome) -> Unit, onQuit: () -> Unit) {
    val tasks = remember { Delivery.make(level, io.github.poohcjs.bungeoppang.ui.Auto.random()) }
    var round by remember { mutableIntStateOf(0) }
    val task = tasks[round]
    val town = task.town
    var at by remember(round) { mutableIntStateOf(town.shop()) }
    var facing by remember(round) { mutableStateOf(task.facing) }
    var next by remember(round) { mutableIntStateOf(0) }            // 다음 배달할 곳 번호
    var steps by remember(round) { mutableIntStateOf(0) }
    val plan = remember(round) { mutableStateListOf<Cmd>() }
    var running by remember(round) { mutableStateOf(false) }
    var hintPath by remember(round) { mutableStateOf<List<Int>>(emptyList()) }
    var message by remember(round) { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    var bumps by remember { mutableIntStateOf(0) }
    var roundBumps by remember(round) { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(0) }
    val starsPer = remember { mutableStateListOf<Int>() }
    val px = remember(round) { Animatable(town.xy(town.shop()).first.toFloat()) }
    val py = remember(round) { Animatable(town.xy(town.shop()).second.toFloat()) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val start = remember { System.currentTimeMillis() }
    val play = sfx()
    val color = C.of(Skill.DELIVERY.argb)
    val done = next >= task.targets.size
    val time = if (Motion.still) 0f else rememberInfiniteTransition(label = "t").animateFloat(0f, 6.283f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart), label = "t").value

    LaunchedEffect(toast) { if (toast != null) { delay(1000); toast = null } }
    LaunchedEffect(hintPath) { if (hintPath.isNotEmpty()) { delay(2500); hintPath = emptyList() } }

    fun targetText(): String = when {
        task.targets.size == 1 -> "${ro(task.targets[0].label)} 배달해요!"
        else -> task.targets.mapIndexed { i, p -> "${listOf("먼저", "그다음", "마지막으로")[minOf(i, 2)]} ${p.label}" }.joinToString(", ") + "에 배달해요!"
    }

    suspend fun moveTo(n: Int) {
        val (x, y) = town.xy(n)
        scope.launch { px.animateTo(x.toFloat(), tween(if (Motion.still) 0 else 220)) }
        py.animateTo(y.toFloat(), tween(if (Motion.still) 0 else 220))
        px.snapTo(x.toFloat())
    }

    suspend fun bump(text: String) {
        play(Sfx.OOPS); bumps++; roundBumps++; message = text
        shake.snapTo(0f); repeat(2) { shake.animateTo(1f, tween(50)); shake.animateTo(-1f, tween(50)) }; shake.animateTo(0f, tween(50))
    }

    /** 한 칸: 성공하면 true. 막히면 부딪힘 */
    suspend fun apply(c: Cmd): Boolean {
        when (c) {
            Cmd.TurnL -> { facing = facing.left(); play(Sfx.TAP); return true }
            Cmd.TurnR -> { facing = facing.right(); play(Sfx.TAP); return true }
            else -> {}
        }
        val d = if (c is Cmd.Go) c.d else facing
        if (c is Cmd.Go) facing = d
        val m = town.step(at, d)
        if (m == null) {
            val (x, y) = town.xy(at)
            bump(if (town.inside(x + d.dx, y + d.dy)) "공사 중이라 지나갈 수 없어요! 다른 길로 가요." else "그쪽은 마을 밖이에요!")
            return false
        }
        at = m; steps++; message = null
        moveTo(m)
        val want = task.targets.getOrNull(next)
        if (want != null && town.at(want) == m) {
            play(Sfx.COIN); next++
            toast = if (next >= task.targets.size) "배달 완료!" else "${want.label} 배달!"
        }
        return true
    }

    fun press(c: Cmd) {
        if (running || done) return
        if (task.plan) { plan += c; play(Sfx.TAP); return }
        scope.launch { running = true; apply(c); running = false }
    }

    fun runPlan() {
        if (running || plan.isEmpty()) return
        scope.launch {
            running = true
            val from = at; val face0 = facing; val next0 = next; val steps0 = steps
            var ok = true
            for (c in plan.toList()) {
                if (next >= task.targets.size) break            // 다 배달했으면 남은 계획은 하지 않는다
                if (!apply(c)) { ok = false; break }
                delay(if (Motion.still) 0 else 120)
            }
            if (ok && next < task.targets.size) {
                ok = false
                bump("여기는 ${iGa(task.targets[next].label)} 아니에요. 계획을 고쳐 봐요!")
            }
            if (!ok) {
                // 처음 자리로 돌아가 계획을 고친다
                delay(if (Motion.still) 0 else 600)
                at = from; facing = face0; next = next0; steps = steps0
                moveTo(from)
            }
            running = false
        }
    }

    fun hint() {
        val want = task.targets.getOrNull(next) ?: return
        hintPath = listOf(at) + town.path(at, town.at(want)); hints++; play(Sfx.POP)
    }

    GameFrame(Skill.DELIVERY.title, level, color, onQuit) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(tasks.size) { i ->
                        Box(Modifier.padding(horizontal = 5.dp).size(if (i == round) 16.dp else 12.dp).clip(CircleShape)
                            .background(if (i < round) color else if (i == round) color.copy(alpha = 0.6f) else Color(0x22000000)))
                    }
                }
                Spacer(Modifier.height(4.dp))
                MascotSays(
                    when {
                        done -> "배달 끝! 가장 짧은 길은 ${task.best}칸, 나는 ${steps}칸 갔어요."
                        message != null -> message!!
                        task.plan && task.relative -> "${targetText()} 스쿠터가 보는 쪽에서 '앞으로·돌기'로 길을 짜고 출발해요."
                        task.plan -> "${targetText()} 가는 길을 화살표로 먼저 짜고 '출발!'을 눌러요."
                        task.relative -> "${targetText()} 분홍 화살표가 스쿠터가 보는 쪽이에요."
                        task.shortest -> "${targetText()} 가장 짧은 길로 가요."
                        else -> targetText()
                    },
                    face = if (done) Face.CHEER else if (message != null) Face.THINK else Face.HAPPY, mascotSize = 70.dp, fontSize = 18.sp,
                )
                Spacer(Modifier.height(6.dp))
                // 배달할 곳 표
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    task.targets.forEachIndexed { i, p ->
                        val got = i < next
                        Row(
                            Modifier.clip(RoundedCornerShape(14.dp)).background(if (got) Color(0xFFE6FBF0) else Color.White)
                                .border(2.dp, if (i == next) color else C.Line, RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(p.roof)).border(1.dp, Color(0x33000000), CircleShape))
                            Text(" ${i + 1}. ${p.label}${if (got) " ✓" else ""}", style = jua(16.sp, if (got) C.MintDeep else C.Ink))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                // 지도
                val pins = if (task.pin) task.targets.drop(next).take(1).toSet() else emptySet()
                Canvas(Modifier.fillMaxWidth().aspectRatio(town.cols / (town.rows * 0.92f)).clip(RoundedCornerShape(18.dp))) {
                    drawTown(town, pins, task.targets.take(next).toSet(), time)
                    val g = MapGeom(size.width, size.height, town.cols, town.rows)
                    if (hintPath.size > 1) drawFootsteps(hintPath.map { val (x, y) = town.xy(it); g.at(x.toFloat(), y.toFloat()) })
                    val s = minOf(g.cw, g.rh) * 0.5f
                    drawScooter(g.at(px.value, py.value) + Offset(shake.value * s * 0.12f, 0f), s, facing)
                }
                Spacer(Modifier.height(8.dp))
                if (done) {
                    val last = round == tasks.lastIndex
                    ChunkyButton(if (last) "결과 보기" else "다음 배달", color, Modifier.fillMaxWidth().testTag("deliv:next")) {
                        starsPer += Delivery.stars(task, roundBumps, steps)
                        if (last) {
                            val stars = (starsPer.average() + 0.01).let { kotlin.math.round(it).toInt() }.coerceIn(1, 3)
                            onDone(Outcome(stars, (starsPer.count { it == 3 }.toFloat() / starsPer.size),
                                "배달 ${tasks.size}번을 마쳤어요." + if (bumps > 0) " 막힌 길에 ${bumps}번 부딪혔어요." else " 한 번도 부딪히지 않았어요!",
                                hints = hints, seconds = ((System.currentTimeMillis() - start) / 1000).toInt()))
                        } else round++
                    }
                } else {
                    if (task.plan) PlanStrip(plan, task.relative) { if (!running && plan.isNotEmpty()) plan.removeAt(plan.lastIndex) }
                    Spacer(Modifier.height(6.dp))
                    if (task.relative) RelativePad(color) { press(it) } else ArrowPad(color) { press(it) }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChunkyButton("도움: 길 보기", C.Sky, Modifier.weight(1f).testTag("deliv:hint"), fontSize = 19.sp, height = 54.dp) { hint() }
                        if (task.plan) ChunkyButton("출발!", C.Mint, Modifier.weight(1f).testTag("plan:go"), fontSize = 22.sp, height = 54.dp, enabled = plan.isNotEmpty() && !running) { runPlan() }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            Toast(toast, C.Mint)
        }
    }
}

/** 짠 길: 화살표 조각들 */
@Composable
private fun PlanStrip(plan: List<Cmd>, relative: Boolean, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).border(2.dp, C.Line, RoundedCornerShape(14.dp))
                .horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (plan.isEmpty()) Text(if (relative) "앞으로·돌기 단추로 길을 짜요" else "화살표로 길을 짜요", style = jua(16.sp, C.InkSoft))
            plan.forEach { c -> Canvas(Modifier.size(34.dp)) { drawCmd(c, Color(0xFF7A9E2E)) } }
        }
        Spacer(Modifier.width(6.dp))
        ChunkyButton("지우기", C.Red, Modifier.width(92.dp).testTag("plan:del"), fontSize = 18.sp, height = 48.dp) { onDelete() }
    }
}

@Composable
private fun ArrowPad(color: Color, onCmd: (Cmd) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PadButton(Cmd.Go(Dir.UP), "위", color, "dir:UP", onCmd)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PadButton(Cmd.Go(Dir.LEFT), "왼쪽", color, "dir:LEFT", onCmd)
            PadButton(Cmd.Go(Dir.DOWN), "아래", color, "dir:DOWN", onCmd)
            PadButton(Cmd.Go(Dir.RIGHT), "오른쪽", color, "dir:RIGHT", onCmd)
        }
    }
}

@Composable
private fun RelativePad(color: Color, onCmd: (Cmd) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        PadButton(Cmd.TurnL, "왼쪽으로 돌기", color, "rel:L", onCmd, wide = true)
        PadButton(Cmd.Fwd, "앞으로", color, "rel:F", onCmd, wide = true)
        PadButton(Cmd.TurnR, "오른쪽으로 돌기", color, "rel:R", onCmd, wide = true)
    }
}

@Composable
private fun PadButton(c: Cmd, label: String, color: Color, tag: String, onCmd: (Cmd) -> Unit, wide: Boolean = false) {
    Column(
        Modifier.width(if (wide) 108.dp else 94.dp).clip(RoundedCornerShape(18.dp)).background(color).testTag(tag)
            .clickable { onCmd(c) }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(34.dp)) { drawCmd(c, Color.White) }
        Text(label, style = jua(if (label.length > 4) 14.sp else 17.sp, Color.White))
    }
}

/** 단추 그림: 굵은 화살표 / 도는 화살표 */
private fun DrawScope.drawCmd(c: Cmd, col: Color) {
    val w = size.minDimension; val cc = Offset(size.width / 2, size.height / 2)
    fun arrow(deg: Float) = rotate(deg, cc) {
        val p = Path().apply {
            moveTo(cc.x, cc.y - w * 0.42f); lineTo(cc.x + w * 0.34f, cc.y - w * 0.02f); lineTo(cc.x + w * 0.13f, cc.y - w * 0.02f)
            lineTo(cc.x + w * 0.13f, cc.y + w * 0.4f); lineTo(cc.x - w * 0.13f, cc.y + w * 0.4f); lineTo(cc.x - w * 0.13f, cc.y - w * 0.02f)
            lineTo(cc.x - w * 0.34f, cc.y - w * 0.02f); close()
        }
        drawPath(p, col)
    }
    when (c) {
        is Cmd.Go -> arrow(when (c.d) { Dir.UP -> 0f; Dir.RIGHT -> 90f; Dir.DOWN -> 180f; Dir.LEFT -> 270f })
        Cmd.Fwd -> arrow(0f)
        Cmd.TurnL, Cmd.TurnR -> {
            // 아래에서 올라와 옆으로 꺾이는 화살표 (오른쪽은 좌우를 뒤집는다)
            val k = if (c == Cmd.TurnL) 1f else -1f
            val stem = Path().apply {
                moveTo(cc.x + k * w * 0.16f, cc.y + w * 0.42f); lineTo(cc.x + k * w * 0.16f, cc.y)
                quadraticTo(cc.x + k * w * 0.16f, cc.y - w * 0.24f, cc.x - k * w * 0.12f, cc.y - w * 0.24f)
            }
            drawPath(stem, col, style = Stroke(w * 0.15f, cap = StrokeCap.Round))
            val head = Path().apply {
                moveTo(cc.x - k * w * 0.44f, cc.y - w * 0.24f); lineTo(cc.x - k * w * 0.1f, cc.y - w * 0.46f); lineTo(cc.x - k * w * 0.1f, cc.y - w * 0.02f); close()
            }
            drawPath(head, col)
        }
    }
}

/** 도움: 가장 짧은 길에 발자국 */
private fun DrawScope.drawFootsteps(pts: List<Offset>) {
    for (i in 0 until pts.size - 1) {
        val a = pts[i]; val b = pts[i + 1]
        for (k in 1..3) {
            val p = a + (b - a) * (k / 4f)
            drawCircle(Color(0xCCFFFFFF), size.minDimension * 0.022f, p)
            drawCircle(Color(0xFFFF8A1E), size.minDimension * 0.014f, p)
        }
    }
}

/** '학교로', '집으로' (ㄹ 받침과 받침 없는 말은 '로') */
private fun ro(w: String): String {
    val c = w.last()
    if (c !in '가'..'힣') return w + "로"
    val j = (c - '가') % 28
    return w + if (j == 0 || j == 8) "로" else "으로"
}
