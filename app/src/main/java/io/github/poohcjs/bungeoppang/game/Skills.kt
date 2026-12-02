package io.github.poohcjs.bungeoppang.game

/** 붕어빵 가게의 하루: 문 열기 전 준비 → 손님 맞이 → 팔기 → 장사 계획 */
enum class Stage(val label: String, val desc: String, val argb: Long) {
    PREP("가게 준비", "문을 열기 전에 반죽을 만들고 붕어빵을 구워요", 0xFFE9663C),
    GREET("손님 맞이", "손님을 반갑게 맞고 주문을 받아요", 0xFF4F7CE8),
    SELL("팔기", "붕어빵을 봉투에 담고 계산해요", 0xFF26A877),
    PLAN("장사 계획", "장사 일지를 보고 다음 장사를 준비해요", 0xFFD99A1E),
}

/**
 * 가게 일 (놀이). 학생에게는 붕어빵 가게의 일로 보이고,
 * 기르는 힘(area)은 선생님·보호자용 학습 기록에서만 보인다. 순서 = 가게 일의 순서.
 */
enum class Skill(val title: String, val stage: Stage, val desc: String, val area: String, val argb: Long) {
    SPOT("가게 살피기", Stage.PREP, "아침 가게와 지금 가게에서 달라진 곳을 찾아요", "시각 주의·자세히 견주기·시각 기억", 0xFF1E9BD7),
    RECIPE("반죽 만들기", Stage.PREP, "비밀 레시피를 보고 재료를 알맞게 넣어요", "기억력 (작업 기억)", 0xFFFF8A3D),
    BAKE("붕어빵 굽기", Stage.PREP, "순서대로 굽다가 노릇할 때 뒤집어요", "순서 기억·계획·기다리기", 0xFFE94B3C),
    TIMER("뚜껑 굽기", Stage.PREP, "뚜껑을 덮고 속으로 세다가 딱 맞게 꺼내요", "시간 감각·참기·자기 점검", 0xFF14B8A6),
    MIND("손님 인사", Stage.GREET, "손님 표정과 말을 보고 알맞게 인사해요", "마음 읽기·상황에 맞는 말", 0xFF6A72E8),
    REGULAR("단골손님", Stage.GREET, "단골손님의 이름과 좋아하는 맛을 기억해요", "얼굴·이름 기억 (연합 기억)", 0xFFD9578C),
    PATTERN("줄 선 손님", Stage.GREET, "줄 선 손님을 보고 다음 손님을 맞혀요", "규칙 찾기·예측", 0xFFFF6FA6),
    ORDER("주문 받기", Stage.GREET, "손님의 주문을 잘 기억해서 담아요", "보고 기억하기 (작업 기억)", 0xFF3D9BFF),
    MENU("차림표 읽기", Stage.GREET, "손님이 물으면 차림표를 읽고 알려 줘요", "읽고 정보 찾기 (생활 문해)", 0xFF3E8A5C),
    DISPLAY("진열하기", Stage.SELL, "규칙에 맞게 빵 접시를 진열장에 놓아요", "분류·규칙 찾기·생각 바꾸기", 0xFFB8862B),
    PACK("포장하기", Stage.SELL, "알맞은 붕어빵만 재빨리 봉투에 담아요", "주의 집중·참기·규칙 바꾸기", 0xFFB66BF0),
    CHANGE("계산하기", Stage.SELL, "값을 셈하고 거스름돈을 내줘요", "셈하기·돈 계산", 0xFF2FBF8F),
    DELIVERY("배달 가기", Stage.SELL, "마을 지도를 보고 길을 찾아 배달해요", "공간·방향(왼쪽·오른쪽)·길 계획", 0xFF6E9A26),
    CLOCK("가게 시계", Stage.PLAN, "시계를 읽고, 문 여는 시간을 맞춰요", "시계 보기·시간 셈", 0xFF9C6B3F),
    FORECAST("장사 일지", Stage.PLAN, "일지를 보고 손님 수를 예상해 미리 구워요", "추론·예측·되돌아보기", 0xFFF2B045),
}

const val MAX_LEVEL = 30

/**
 * 30단계를 다섯 단계씩 여섯 마디로: 새싹 → 잎새 → 꽃 → 열매 → 별 → 왕관.
 * 1년 동안 천천히 자라는 길이 눈에 보이게 (다음 마디까지 몇 칸 남았는지).
 */
enum class LevelTier(val label: String, val argb: Long) {
    SPROUT("새싹", 0xFF5FB86B), LEAF("잎새", 0xFF2E9E62), FLOWER("꽃", 0xFFFF6FA6),
    FRUIT("열매", 0xFFE9663C), STAR("별", 0xFFF2B045), CROWN("왕관", 0xFF9B6CF0);

    val first get() = ordinal * PER + 1

    companion object {
        const val PER = 5
        fun of(level: Int): LevelTier = entries[((level - 1) / PER).coerceIn(0, entries.lastIndex)]
        /** 마디 안에서 몇째 칸 (1~5) */
        fun step(level: Int): Int = (level - 1).coerceAtLeast(0) % PER + 1
    }
}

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

/** 오늘의 장사: 날마다 가게 일 네 가지를 가게 일의 순서대로 (준비 → 손님 맞이 → 팔기 → 계획) */
object DayPlan {
    /** 열흘(두 주) 동안 15가지 일을 고루: 날마다 준비 → 손님 맞이 → 팔기 → 계획 차례 */
    private val plans = listOf(
        listOf(Skill.RECIPE, Skill.BAKE, Skill.ORDER, Skill.CHANGE),
        listOf(Skill.SPOT, Skill.MIND, Skill.DISPLAY, Skill.FORECAST),
        listOf(Skill.TIMER, Skill.REGULAR, Skill.PACK, Skill.CLOCK),
        listOf(Skill.RECIPE, Skill.MENU, Skill.DELIVERY, Skill.FORECAST),
        listOf(Skill.BAKE, Skill.PATTERN, Skill.CHANGE, Skill.CLOCK),
        listOf(Skill.SPOT, Skill.ORDER, Skill.PACK, Skill.DELIVERY),
        listOf(Skill.TIMER, Skill.MIND, Skill.MENU, Skill.DISPLAY),
        listOf(Skill.RECIPE, Skill.REGULAR, Skill.CHANGE, Skill.FORECAST),
        listOf(Skill.BAKE, Skill.PATTERN, Skill.DELIVERY, Skill.CLOCK),
        listOf(Skill.TIMER, Skill.MENU, Skill.DISPLAY, Skill.CLOCK),
    )

    val days get() = plans.size

    fun forDay(day: Int): List<Skill> = plans[Math.floorMod(day, plans.size)]

    /** 이야기처럼 이어지게: 일 사이에 가게 주인이 하는 말 */
    fun intro(skill: Skill): String = when (skill) {
        Skill.RECIPE -> "가게 문을 열기 전에 반죽부터 만들어요! 비밀 레시피를 잘 기억해요."
        Skill.BAKE -> "반죽이 준비됐어요. 이제 붕어빵을 구워 볼까요?"
        Skill.TIMER -> "이번엔 뚜껑을 덮고 구워요. 속으로 세다가 딱 맞게 꺼내요!"
        Skill.MIND -> "딸랑! 손님이 왔어요. 표정과 말을 잘 보고 알맞게 인사해요."
        Skill.PATTERN -> "손님들이 줄을 섰어요. 다음엔 누가 올까요?"
        Skill.ORDER -> "손님이 주문해요. 말풍선을 잘 보고 기억해서 담아요."
        Skill.PACK -> "붕어빵이 쏟아져요! 알맞은 것만 봉투에 담아요."
        Skill.CHANGE -> "손님이 돈을 냈어요. 계산하고 거스름돈을 내줘요."
        Skill.CLOCK -> "가게 시계를 봐요. 시계를 읽고 문 여는 시간을 맞춰요."
        Skill.FORECAST -> "장사 일지를 펴 봐요. 손님이 몇 명 올지 예상하고 그만큼 구워 둬요."
        Skill.SPOT -> "문 열기 전에 가게를 둘러봐요. 아침과 달라진 곳이 있나요?"
        Skill.REGULAR -> "단골손님들이 와요! 이름과 좋아하는 맛을 잘 기억해요."
        Skill.MENU -> "손님이 차림표를 보며 물어봐요. 잘 읽고 알려 줘요."
        Skill.DISPLAY -> "갓 구운 빵을 진열장에 놓아요. 규칙에 맞게 놓아요!"
        Skill.DELIVERY -> "배달 주문이 왔어요! 지도를 보고 길을 찾아가요."
    }
}
