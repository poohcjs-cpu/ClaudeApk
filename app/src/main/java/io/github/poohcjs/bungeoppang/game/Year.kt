package io.github.poohcjs.bungeoppang.game

import io.github.poohcjs.bungeoppang.data.Play
import java.util.Calendar

/*
 * 1년 동안 꾸준히: 달마다 바뀌는 가게 이야기와 달 배지, 주마다 바뀌는 '이번 주 도전'.
 * 학생이 '오늘도 와 볼까?' 하는 마음이 들게, 그리고 선생님이 달력으로 꾸준함을 볼 수 있게.
 */

/** 이달의 가게: 달마다 다른 그림·말 (달 배지) */
enum class MonthTheme(val title: String, val line: String, val argb: Long) {
    JAN("새해 복주머니", "새해 첫 장사! 올해도 차근차근 해 봐요.", 0xFFE8455F),
    FEB("눈사람", "눈이 펑펑! 따뜻한 붕어빵이 인기예요.", 0xFF6FA8DC),
    MAR("새싹", "새 학기 시작! 새로운 마음으로 장사해요.", 0xFF5FB86B),
    APR("벚꽃", "벚꽃이 활짝! 꽃구경 손님이 많아요.", 0xFFFF8FB0),
    MAY("카네이션", "어린이날·어버이날! 고마운 마음을 전해요.", 0xFFE5533D),
    JUN("수박", "더운 여름 시작! 물 마시며 쉬엄쉬엄 해요.", 0xFF2FA86A),
    JUL("아이스크림", "방학에도 조금씩! 꾸준히 하면 쑥쑥 자라요.", 0xFF3D9BFF),
    AUG("해바라기", "해바라기처럼 무럭무럭 자라요.", 0xFFF2B630),
    SEP("보름달", "추석 보름달처럼 마음도 넉넉하게!", 0xFFB0743E),
    OCT("단풍잎", "알록달록 단풍! 가을 손님이 와요.", 0xFFE9663C),
    NOV("붕어빵 철", "찬바람이 불면 붕어빵 철! 가장 바쁜 달이에요.", 0xFFD08626),
    DEC("크리스마스 트리", "반짝반짝 크리스마스! 한 해 동안 정말 잘했어요.", 0xFF2E9E62);

    val month get() = ordinal + 1

    companion object {
        /** 달 배지: 이달에 가게 문을 연 날이 이만큼이면 */
        const val GOAL = 10
        fun of(month: Int) = entries[(month - 1).coerceIn(0, 11)]
        fun now(): MonthTheme = of(Calendar.getInstance().get(Calendar.MONTH) + 1)
    }
}

/** 이번 주 도전의 종류 */
enum class WeeklyKind { DAYS, STAR3, KINDS, PREP, GREET, SELL, PLAN, NO_HINT3, LEVEL_UP, MOODS, PLAYS }

data class Weekly(val kind: WeeklyKind, val title: String, val target: Int, val reward: Int = 300)

/** 이번 주(월요일~일요일)에 한 일 */
data class WeekLog(val plays: List<Play>, val days: Int, val moods: Int, val levelUps: Int)

object Weeks {
    /** 주마다 차례로 돌아가는 도전 (11주에 한 바퀴) */
    val pool = listOf(
        Weekly(WeeklyKind.DAYS, "'오늘의 장사' 3번 하기", 3),
        Weekly(WeeklyKind.STAR3, "별 3개 5번 받기", 5),
        Weekly(WeeklyKind.KINDS, "서로 다른 가게 일 6가지 해 보기", 6),
        Weekly(WeeklyKind.PREP, "'가게 준비' 일 4번 하기", 4),
        Weekly(WeeklyKind.NO_HINT3, "도움 없이 별 3개 3번 받기", 3),
        Weekly(WeeklyKind.GREET, "'손님 맞이' 일 4번 하기", 4),
        Weekly(WeeklyKind.LEVEL_UP, "아무 일이나 한 단계 올리기", 1),
        Weekly(WeeklyKind.SELL, "'팔기' 일 4번 하기", 4),
        Weekly(WeeklyKind.MOODS, "마음 날씨 3번 고르기", 3),
        Weekly(WeeklyKind.PLAN, "'장사 계획' 일 3번 하기", 3),
        Weekly(WeeklyKind.PLAYS, "가게 일 10번 하기", 10),
    )

    /** 이번 주 월요일 0시 (밀리초) */
    fun weekStart(now: Long = System.currentTimeMillis()): Long = Calendar.getInstance().run {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        val dow = get(Calendar.DAY_OF_WEEK)            // 일 1 … 토 7
        add(Calendar.DAY_OF_MONTH, -((dow + 5) % 7))   // 월요일로
        timeInMillis
    }

    /** 1970년부터 몇째 주 (도전 차례·받았는지 표시에 쓴다) */
    fun weekIndex(now: Long = System.currentTimeMillis()): Long = (weekStart(now) + 4L * 86_400_000) / (7L * 86_400_000)

    fun forWeek(index: Long): Weekly = pool[Math.floorMod(index, pool.size.toLong()).toInt()]

    fun progress(w: Weekly, log: WeekLog): Int = when (w.kind) {
        WeeklyKind.DAYS -> log.days
        WeeklyKind.STAR3 -> log.plays.count { it.stars == 3 }
        WeeklyKind.KINDS -> log.plays.map { it.skill }.distinct().size
        WeeklyKind.PREP -> log.plays.count { it.skill.stage == Stage.PREP }
        WeeklyKind.GREET -> log.plays.count { it.skill.stage == Stage.GREET }
        WeeklyKind.SELL -> log.plays.count { it.skill.stage == Stage.SELL }
        WeeklyKind.PLAN -> log.plays.count { it.skill.stage == Stage.PLAN }
        WeeklyKind.NO_HINT3 -> log.plays.count { it.stars == 3 && it.hints == 0 }
        WeeklyKind.LEVEL_UP -> log.levelUps
        WeeklyKind.MOODS -> log.moods
        WeeklyKind.PLAYS -> log.plays.size
    }.coerceAtMost(w.target)
}
