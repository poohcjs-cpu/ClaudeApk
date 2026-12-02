package io.github.poohcjs.bungeoppang.game

/**
 * 마음 날씨: 장사를 시작할 때와 마칠 때 스스로 고르는 기분 (정서 알아차림·조절).
 * negative면 '숨 고르기'를 권한다.
 */
enum class SelfFeeling(val label: String, val past: String, val negative: Boolean, val reply: String) {
    GOOD("좋아요", "좋았는데", false, "마음이 맑군요! 오늘도 즐겁게 장사해요."),
    EXCITED("신나요", "신났는데", false, "와, 신나는 날이에요! 그 기분으로 시작해요."),
    OKAY("그저 그래요", "그저 그랬는데", false, "그런 날도 있어요. 하나씩 천천히 해 봐요."),
    TIRED("피곤해요", "피곤했는데", true, "피곤하군요. 숨을 고르고 천천히 시작해요."),
    SAD("속상해요", "속상했는데", true, "속상한 일이 있었군요. 말해 줘서 고마워요. 숨 고르기를 하고 시작할까요?"),
    WORRIED("걱정돼요", "걱정됐는데", true, "걱정이 있군요. 잘 해낼 수 있어요. 숨 고르기를 같이 해 볼까요?"),
    ANGRY("화나요", "화났는데", true, "화가 났군요. 숨을 크게 쉬면 마음이 가라앉아요. 같이 해 볼까요?"),
}

/** 하루 끝 마음과 시작 마음을 견주어 하는 말 */
fun moodChangeLine(start: SelfFeeling?, end: SelfFeeling): String = when {
    start == null -> if (end.negative) "그런 마음이 들 수 있어요. 오늘도 끝까지 해낸 나를 칭찬해요." else "좋은 마음으로 하루를 마쳤어요!"
    start.negative && !end.negative -> "처음엔 ${start.past}, 지금은 ${end.label}! 장사를 하며 마음이 좋아졌어요."
    !start.negative && end.negative -> "힘든 마음이 들었군요. 그래도 끝까지 해낸 건 정말 대단해요."
    start == end -> "처음과 같은 마음이에요. 내 마음을 잘 알고 있어요."
    else -> "마음이 조금 바뀌었어요. 내 마음을 살펴본 것이 멋져요."
}

/** 칭찬 스티커를 따져 볼 기록 */
data class StickerStats(
    val plays: Int, val star3: Int, val days: Int, val streak: Int, val skillsTried: Int, val maxLevel: Int,
    val bought: Int, val metKinds: Int, val calms: Int, val moods: Int, val comeback: Boolean, val earned: Int,
    val weeklyDone: Int = 0, val monthBadges: Int = 0, val minLevel: Int = 1,
)

/** 칭찬 스티커 (도전 과제): 해낸 일을 눈에 보이게 모은다 */
enum class Sticker(val title: String, val how: String, val argb: Long, val icon: String, val test: (StickerStats) -> Boolean) {
    FIRST_PLAY("첫 장사", "놀이를 처음 해 봐요", 0xFFFF8A3D, "fish", { it.plays >= 1 }),
    FIRST_STAR("별 세 개", "별 3개를 받아요", 0xFFF5B92E, "star", { it.star3 >= 1 }),
    STAR10("반짝반짝", "별 3개를 10번 받아요", 0xFFFFA928, "stars", { it.star3 >= 10 }),
    DAY1("첫 하루", "오늘의 장사를 끝까지 해요", 0xFFEB5043, "stamp", { it.days >= 1 }),
    DAY5("부지런한 사장님", "오늘의 장사를 5번 해요", 0xFFE0563A, "stamp", { it.days >= 5 }),
    DAY20("붕어빵 달인", "오늘의 장사를 20번 해요", 0xFFB8352B, "medal", { it.days >= 20 }),
    STREAK3("사흘 연속", "3일 잇달아 장사해요", 0xFF26A877, "flame", { it.streak >= 3 }),
    STREAK7("일주일 개근", "7일 잇달아 장사해요", 0xFF1F8E68, "calendar", { it.streak >= 7 }),
    ALL_GAMES("모든 일 해 보기", "가게 일을 모두 한 번씩 해 봐요", 0xFF4F7CE8, "grid", { it.skillsTried >= Skill.entries.size }),
    LEVEL3("쑥쑥", "한 놀이에서 3단계가 돼요", 0xFF5FB86B, "sprout", { it.maxLevel >= 3 }),
    LEVEL6("잎새 단계", "한 놀이에서 6단계(잎새)가 돼요", 0xFF2E9E62, "tree", { it.maxLevel >= 6 }),
    /** 이름은 예전 기록과 맞추려고 그대로 (지금은 11단계 꽃) */
    LEVEL12("꽃 단계", "한 놀이에서 11단계(꽃)가 돼요", 0xFFFF6FA6, "flower", { it.maxLevel >= 11 }),
    LEVEL16("열매 단계", "한 놀이에서 16단계(열매)가 돼요", 0xFFE9663C, "fruit", { it.maxLevel >= 16 }),
    LEVEL21("별 단계", "한 놀이에서 21단계(별)가 돼요", 0xFFF2B045, "bigstar", { it.maxLevel >= 21 }),
    LEVEL30("최고 단계", "한 놀이에서 30단계(왕관 끝)가 돼요", 0xFF9B6CF0, "crown", { it.maxLevel >= 30 }),
    COMEBACK("다시 도전", "별 1개였던 놀이에서 다음에 별 3개를 받아요", 0xFFFF6FA6, "up", { it.comeback }),
    SHOP1("첫 꾸미기", "가게 꾸미기 물건을 하나 사요", 0xFFB66BF0, "awning", { it.bought >= 1 }),
    SHOP10("멋쟁이 가게", "가게 꾸미기 물건을 10개 모아요", 0xFF7146C9, "sparkle", { it.bought >= 10 }),
    FRIENDS5("단골손님", "손님 5종을 만나요", 0xFF3D9BFF, "paw", { it.metKinds >= 5 }),
    FRIENDS10("손님 도감 완성", "손님 10종을 모두 만나요", 0xFF2671C9, "book", { it.metKinds >= Animal.entries.size }),
    SAVER("알뜰 저금", "돈을 모두 5,000원 벌어요", 0xFFD08626, "coin", { it.earned >= 5000 }),
    CALM("마음 챙기기", "숨 고르기를 끝까지 해요", 0xFF14B8A6, "breath", { it.calms >= 1 }),
    HONEST("내 마음 알기", "마음 날씨를 5번 골라요", 0xFF6A72E8, "heart", { it.moods >= 5 }),
    WEEK1("이번 주 도전", "이번 주 도전을 처음 해내요", 0xFF4F7CE8, "stamp", { it.weeklyDone >= 1 }),
    WEEK10("도전왕", "이번 주 도전을 10번 해내요", 0xFF2F5FD0, "stars", { it.weeklyDone >= 10 }),
    MONTH1("이달의 배지", "한 달에 10일 가게 문을 열어요", 0xFFD08626, "calendar", { it.monthBadges >= 1 }),
    MONTH6("반년 개근", "달 배지를 6개 모아요", 0xFFB86A1E, "calendar", { it.monthBadges >= 6 }),
    MONTH12("1년 달인", "달 배지를 12개 모아요", 0xFF9B6CF0, "crown", { it.monthBadges >= 12 }),
    DAY50("붕어빵 장인", "오늘의 장사를 50번 해요", 0xFF8E2A22, "medal", { it.days >= 50 }),
    DAY100("100일 장사", "오늘의 장사를 100번 해요", 0xFF5C1A14, "bigstar", { it.days >= 100 }),
    ALL_LEAF("골고루 쑥쑥", "모든 가게 일이 6단계(잎새)가 돼요", 0xFF2E9E62, "tree", { it.minLevel >= 6 }),
}

/** 놀이 방법: 그림 카드 세 장 (처음 할 때 저절로, 언제든 ? 단추로) */
fun howTo(s: Skill): List<String> = when (s) {
    Skill.RECIPE -> listOf("비밀 레시피의 재료와 양을 잘 봐요.", "다 외웠으면 레시피를 덮어요.", "기억한 만큼 재료를 눌러 그릇에 넣어요.")
    Skill.BAKE -> listOf("굽는 순서 카드를 보고 기억해요.", "도구를 순서대로 눌러요.", "빵이 노릇노릇해지면 뒤집고 꺼내요.")
    Skill.TIMER -> listOf("몇 초에 꺼내야 하는지 봐요.", "뚜껑을 덮고, 속으로 '붕어빵 하나, 둘…' 세어요.", "다 익었다 싶으면 화면을 톡! 눌러요.")
    Skill.MIND -> listOf("손님의 표정, 하는 말, 통화, 물건을 봐요.", "손님 마음이 어떨지 골라요.", "그 마음에 어울리는 인사말을 골라요.")
    Skill.PATTERN -> listOf("줄 선 손님을 왼쪽부터 차례로 봐요.", "되풀이되는 묶음이나 늘어나는 규칙을 찾아요.", "물음표 자리에 올 것을 골라요.")
    Skill.ORDER -> listOf("손님의 주문 말풍선을 잘 봐요.", "다 기억했으면 '기억했어요!'를 눌러요.", "쟁반에서 맛과 개수를 골라 봉투에 담아요.")
    Skill.PACK -> listOf("어떤 붕어빵을 담는지 규칙을 봐요.", "규칙에 맞는 붕어빵만 재빨리 눌러요.", "규칙이 바뀌면 새 규칙을 따라요.")
    Skill.CHANGE -> listOf("붕어빵 값과 손님이 낸 돈을 봐요.", "모두 얼마인지 먼저 셈해요.", "낸 돈에서 값을 빼고, 거스름돈을 돈통에서 골라 줘요.")
    Skill.CLOCK -> listOf("짧은 빨간 바늘은 '시', 긴 파란 바늘은 '분'이에요.", "시계를 읽거나, 단추로 바늘을 돌려 맞춰요.", "몇 시간 뒤는 짧은 바늘을 한 칸씩 세어요.")
    Skill.FORECAST -> listOf("오늘의 날씨와 일을 봐요.", "장사 일지에서 비슷한 날을 찾아요.", "손님 수를 예상하고, 그만큼 붕어빵을 구워요.")
    Skill.SPOT -> listOf("위 그림(아침)과 아래 그림(지금)을 봐요.", "한 줄씩, 왼쪽부터 차례로 견주어 봐요.", "달라진 곳을 아래 그림에서 톡! 눌러요.")
    Skill.REGULAR -> listOf("손님이 이름과 좋아하는 맛을 말해요.", "얼굴과 함께 소리 내어 따라 하며 기억해요.", "다시 온 손님의 이름과 맛을 골라요.")
    Skill.MENU -> listOf("손님이 묻는 말을 잘 읽어요.", "차림표에서 그 맛의 줄을 손가락으로 따라가요.", "값·시간을 찾아 알맞은 답을 골라요.")
    Skill.DISPLAY -> listOf("쟁반 위 빵 접시를 봐요: 모양, 접시 색, 개수.", "규칙에 맞는 진열칸을 눌러요.", "규칙이 바뀌면 새 규칙을 따라요.")
    Skill.DELIVERY -> listOf("배달할 곳과 지도를 봐요.", "단추로 스쿠터를 움직여 길을 따라가요.", "공사 중인 길은 피해서 가요.")
}

/** 집이나 학교에서 이어서 해 보기 (선생님·보호자용) */
fun homePractice(s: Skill): String = when (s) {
    Skill.RECIPE -> "요리할 때 재료 2~3가지와 양을 말로 듣고 기억해서 꺼내 보기"
    Skill.BAKE -> "라면 끓이기·손 씻기처럼 순서가 있는 일을 그림 카드로 순서대로 놓아 보기"
    Skill.TIMER -> "양치 30초, 손 씻기 20초처럼 속으로 세고 시계로 확인해 보기"
    Skill.MIND -> "그림책·드라마 장면에서 인물의 표정을 보고 마음을 말해 보고, 알맞은 말 함께 찾기"
    Skill.PATTERN -> "구슬 꿰기·색종이 띠 만들기로 '빨-노-빨-노' 같은 규칙 만들고 이어 가기"
    Skill.ORDER -> "심부름 말을 한 번 듣고 기억해서 하기 (처음엔 두 가지, 차츰 세 가지)"
    Skill.PACK -> "빨래 개기·장난감 정리 때 '양말만', '빨간 것만'처럼 규칙에 맞는 것만 고르기"
    Skill.CHANGE -> "편의점·마트에서 직접 계산하고 거스름돈이 맞는지 영수증과 견주어 보기"
    Skill.CLOCK -> "집의 바늘 시계로 하루 일과(일어나기·밥·잠) 시각 읽기, '30분 뒤엔 몇 시?' 묻기"
    Skill.FORECAST -> "날씨·요일에 따라 놀이터나 가게에 사람이 많을지 예상하고, 다녀와서 맞았는지 말해 보기"
    Skill.SPOT -> "숨은그림찾기·다른 그림 찾기 책, 방을 둘러보고 눈 감은 사이 바뀐 물건 하나 찾기 놀이"
    Skill.REGULAR -> "새로 만난 사람의 이름을 그 자리에서 한 번 불러 보고, 저녁에 '오늘 만난 사람' 이름 떠올리기"
    Skill.MENU -> "식당 차림표·버스 시간표·안내문을 함께 읽고 '얼마예요? 몇 시에 닫아요?' 찾아보기"
    Skill.DISPLAY -> "빨래·장난감을 '색깔별로' 나눈 뒤 '종류별로' 다시 나누기 (같은 물건, 다른 규칙)"
    Skill.DELIVERY -> "집에서 학교·마트 가는 길을 말로 설명해 보기 ('나가서 오른쪽, 두 번째 골목에서 왼쪽')"
}
