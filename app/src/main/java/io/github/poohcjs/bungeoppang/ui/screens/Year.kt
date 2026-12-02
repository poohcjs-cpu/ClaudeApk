package io.github.poohcjs.bungeoppang.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.audio.Sfx
import io.github.poohcjs.bungeoppang.game.MonthTheme
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.ChunkyButton
import io.github.poohcjs.bungeoppang.ui.KitchenBackdrop
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Panel
import io.github.poohcjs.bungeoppang.ui.art.drawFish
import io.github.poohcjs.bungeoppang.ui.art.drawMonthBadge
import io.github.poohcjs.bungeoppang.ui.jua
import io.github.poohcjs.bungeoppang.ui.sfx
import java.util.Calendar

/** 집 화면 위쪽의 '장사 달력' 알약: 이달의 배지 + 이번 주 도전 해낸 만큼 (누르면 달력) */
@Composable
fun WeeklyPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val store = LocalStore.current!!
    val (w, p, claimed) = remember { store.weekly() }
    val month = MonthTheme.now()
    val done = p >= w.target
    val play = sfx()
    Row(
        modifier.shadow(4.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(if (done && !claimed) C.Red else Color(0xF2FFFBF3))
            .clickable { play(Sfx.TAP); onClick() }.padding(start = 3.dp, end = 9.dp, top = 3.dp, bottom = 3.dp).testTag("home:calendar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(28.dp)) { drawMonthBadge(month, false) }
        Spacer(Modifier.width(3.dp))
        Text(
            when { claimed -> "도전 ✓"; done -> "상 받기!"; else -> "도전 $p/${w.target}" },
            style = jua(14.sp, if (done && !claimed) Color.White else C.Ink), maxLines = 1,
        )
    }
}

/** 장사 달력: 이달의 가게 이야기, 문 연 날 도장, 이번 주 도전, 달 배지 모음 */
@Composable
fun CalendarScreen(onBack: () -> Unit) {
    val store = LocalStore.current!!
    var refresh by remember { mutableIntStateOf(0) }
    val open = remember(refresh) { store.openDays() }
    val badges = remember(refresh) { store.monthBadges }
    val weekly = remember(refresh) { store.weekly() }
    val play = sfx()
    val cal = remember { Calendar.getInstance() }
    val year = cal.get(Calendar.YEAR); val month = cal.get(Calendar.MONTH) + 1; val today = cal.get(Calendar.DAY_OF_MONTH)
    val theme = MonthTheme.of(month)
    val key = "%04d-%02d".format(year, month)
    val thisMonth = open.count { it.startsWith(key) }
    val earnedNow = key in badges

    Box(Modifier.fillMaxSize()) {
        KitchenBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            TopBar("장사 달력", onBack, store.coins)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                // 이달의 가게
                Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(84.dp)) { drawMonthBadge(theme, false) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${month}월 · ${theme.title}", style = jua(24.sp, Color(theme.argb).let { C.run { it.darker(0.8f) } }))
                            Text(theme.line, style = jua(16.sp, C.InkSoft))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (earnedNow) "이달의 배지를 받았어요! 이달에 가게 문 연 날 ${thisMonth}일"
                        else "이달에 가게 문 연 날 ${thisMonth}일 / ${MonthTheme.GOAL}일 (${MonthTheme.GOAL}일이 되면 '${theme.title}' 배지!)",
                        style = jua(17.sp),
                    )
                    Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x1A000000))) {
                        Box(Modifier.fillMaxWidth((thisMonth / MonthTheme.GOAL.toFloat()).coerceAtMost(1f)).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(theme.argb)))
                    }
                    Spacer(Modifier.height(10.dp))
                    MonthGrid(year, month, today, open, Color(theme.argb))
                }
                Spacer(Modifier.height(12.dp))
                // 이번 주 도전
                val (w, p, claimed) = weekly
                Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
                    Text("이번 주 도전", style = jua(15.sp, C.InkSoft))
                    Text(w.title, style = jua(23.sp))
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(w.target) { i ->
                            Box(Modifier.padding(end = 4.dp).size(if (w.target > 6) 18.dp else 24.dp).clip(CircleShape).background(if (i < p) C.Mint else Color(0x1A000000)),
                                contentAlignment = Alignment.Center) { if (i < p) Text("✓", style = jua(13.sp, Color.White)) }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("$p / ${w.target}", style = jua(20.sp, C.GoldDeep))
                    }
                    Spacer(Modifier.height(8.dp))
                    when {
                        claimed -> Text("상을 받았어요! 다음 주 월요일에 새 도전이 와요.", style = jua(17.sp, C.MintDeep))
                        p >= w.target -> ChunkyButton("상 받기! ${w.reward}원", C.Red, Modifier.fillMaxWidth().testTag("weekly:claim"), sound = Sfx.COIN) {
                            if (store.claimWeekly() > 0) refresh++
                        }
                        else -> Text("다 해내면 ${w.reward}원을 받아요. 도전은 월요일마다 바뀌어요.", style = jua(16.sp, C.InkSoft))
                    }
                }
                Spacer(Modifier.height(12.dp))
                // 달 배지 모음
                Panel(Modifier.fillMaxWidth(), padding = 14.dp) {
                    val months = badges.mapNotNull { it.drop(5).toIntOrNull() }.toSet()
                    Text("달 배지 모음 ${months.size} / 12", style = jua(22.sp))
                    Text("한 달에 ${MonthTheme.GOAL}일 가게 문을 열면 그달의 배지를 받아요.", style = jua(15.sp, C.InkSoft))
                    Spacer(Modifier.height(8.dp))
                    MonthTheme.entries.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { m ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) { drawMonthBadge(m, m.month !in months) }
                                    Text("${m.month}월", style = jua(15.sp, if (m.month in months) C.Ink else C.InkSoft))
                                    Text(m.title, style = jua(12.sp, C.InkSoft), maxLines = 1, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** 이달 달력: 월~일, 문 연 날은 붕어빵 도장, 오늘은 동그라미 */
@Composable
private fun MonthGrid(year: Int, month: Int, today: Int, open: Set<String>, color: Color) {
    val c = Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }
    val first = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7     // 월요일 0
    val days = c.getActualMaximum(Calendar.DAY_OF_MONTH)
    Row(Modifier.fillMaxWidth()) {
        listOf("월", "화", "수", "목", "금", "토", "일").forEachIndexed { i, d ->
            Text(d, style = jua(15.sp, if (i >= 5) C.RedDeep else C.InkSoft), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
    }
    val cells = List(first) { 0 } + (1..days).toList()
    cells.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            week.forEach { d ->
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                    if (d > 0) {
                        val stamped = "%04d-%02d-%02d".format(year, month, d) in open
                        Canvas(Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2
                            if (stamped) {
                                drawCircle(color.copy(alpha = 0.18f), r)
                                drawCircle(color, r * 0.92f, style = Stroke(r * 0.1f))
                                drawFish(Offset(size.width / 2 - r * 0.62f, size.height / 2 - r * 0.2f), r * 1.24f, 1f)
                            }
                            if (d == today) drawCircle(Color(0xFFE8455F), r * 0.98f, style = Stroke(r * 0.14f))
                        }
                        Text("$d", style = jua(if (stamped) 11.sp else 15.sp, if (stamped) color.let { C.run { it.darker(0.7f) } } else C.Ink),
                            modifier = if (stamped) Modifier.align(Alignment.TopStart).padding(start = 3.dp) else Modifier)
                    }
                }
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
