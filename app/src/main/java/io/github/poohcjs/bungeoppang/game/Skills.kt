package io.github.poohcjs.bungeoppang.game

/** 놀이 = 기르는 인지 능력 */
enum class Skill(val title: String, val area: String, val desc: String, val argb: Long) {
    RECIPE("비밀 레시피", "기억력", "재료와 양을 보고 기억해요", 0xFFFF8A3D),
    BAKE("붕어빵 굽기", "순서·계획", "굽는 순서를 기억하고, 알맞을 때 뒤집어요", 0xFFE94B3C),
    ORDER("손님 주문", "듣고 기억하기", "손님이 말한 주문을 기억해서 담아요", 0xFF3D9BFF),
    CHANGE("거스름돈", "셈하기", "값을 셈하고 거스름돈을 내줘요", 0xFF2FBF8F),
    PACK("포장하기", "주의 집중", "알맞은 붕어빵만 재빨리 골라 담아요", 0xFFB66BF0),
    FORECAST("손님 예측", "예측·생각하기", "장사 일지의 단서로 손님 수를 예상해요", 0xFFF2B045),
    TIMER("마음속 시계", "시간 감각·참기", "뚜껑을 덮고, 속으로 세어 알맞을 때 꺼내요", 0xFF14B8A6),
    PATTERN("다음 손님", "규칙 찾기", "줄 선 손님의 규칙을 찾아 다음을 맞혀요", 0xFFFF6FA6),
    MIND("손님 마음", "마음 읽기·말하기", "표정·말·통화를 보고 마음에 맞는 말을 골라요", 0xFF6A72E8),
}

const val MAX_LEVEL = 12

enum class LevelChange { UP, DOWN, SAME }

/**
 * 알맞은 어려움 (계단식): 별 3개를 두 번 잇달아 받으면 한 단계 위로, 별 1개를 두 번 잇달아 받으면 한 단계 아래로.
 * 너무 쉽지도 어렵지도 않게, 늘 '조금만 애쓰면 되는' 수준에 머물게 한다.
 */
data class LevelState(val level: Int = 1, val ups: Int = 0, val downs: Int = 0) {
    fun after(stars: Int): Pair<LevelState, LevelChange> = when {
        stars >= 3 -> if (ups + 1 >= 2 && level < MAX_LEVEL) LevelState(level + 1) to LevelChange.UP else copy(ups = ups + 1, downs = 0) to LevelChange.SAME
        stars <= 1 -> if (downs + 1 >= 2 && level > 1) LevelState(level - 1) to LevelChange.DOWN else copy(ups = 0, downs = downs + 1) to LevelChange.SAME
        else -> copy(ups = 0, downs = 0) to LevelChange.SAME
    }
}

/** 한 판의 결과 */
data class Outcome(
    val stars: Int,
    /** 맞힌 비율 0~1 (기록 화면) */
    val accuracy: Float,
    /** 잘한 점·아쉬운 점 (결과 화면에 한 줄) */
    val note: String,
    /** 놀이 전에 고른 자신감: -1 묻지 않음, 0 잘 모르겠어요, 1 조금, 2 자신 있어요 */
    val confidence: Int = -1,
    val hints: Int = 0,
    val seconds: Int = 0,
    /** 이 판에서 만난 손님 */
    val met: List<Animal> = emptyList(),
    /** 별 말고 따로 번 돈 (가격 놀이의 이익 등) */
    val bonusCoins: Int = 0,
)

/** 오늘의 장사: 날마다 놀이 네 개를 돌아가며 */
object DayPlan {
    private val plans = listOf(
        listOf(Skill.RECIPE, Skill.BAKE, Skill.ORDER, Skill.CHANGE),
        listOf(Skill.TIMER, Skill.PACK, Skill.MIND, Skill.FORECAST),
        listOf(Skill.RECIPE, Skill.PATTERN, Skill.ORDER, Skill.MIND),
        listOf(Skill.BAKE, Skill.TIMER, Skill.CHANGE, Skill.FORECAST),
        listOf(Skill.PATTERN, Skill.MIND, Skill.PACK, Skill.ORDER),
    )

    fun forDay(day: Int): List<Skill> = plans[Math.floorMod(day, plans.size)]

    /** 이야기처럼 이어지게: 놀이 사이에 붕붕이가 하는 말 */
    fun intro(skill: Skill): String = when (skill) {
        Skill.RECIPE -> "먼저 반죽을 만들어요! 비밀 레시피를 잘 기억해요."
        Skill.BAKE -> "반죽이 준비됐어요. 이제 붕어빵을 구워 볼까요?"
        Skill.ORDER -> "딸랑! 손님이 왔어요. 주문을 잘 듣고 기억해요."
        Skill.CHANGE -> "손님이 돈을 냈어요. 거스름돈을 내줘요."
        Skill.PACK -> "붕어빵이 쏟아져요! 알맞은 것만 골라 담아요."
        Skill.FORECAST -> "오늘은 손님이 몇 명 올까요? 장사 일지를 보고 예상해요."
        Skill.TIMER -> "이번엔 뚜껑을 덮고 구워요. 속으로 세어 알맞을 때 꺼내요!"
        Skill.PATTERN -> "손님들이 줄을 섰어요. 다음엔 누가 올까요?"
        Skill.MIND -> "손님이 왔어요. 표정과 말을 잘 살피고, 마음에 맞게 말해요."
    }
}
