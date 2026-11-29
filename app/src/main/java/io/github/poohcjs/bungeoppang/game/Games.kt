package io.github.poohcjs.bungeoppang.game

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/** 놀이마다 별 매기기: 틀린 수·힌트로 */
private fun starsFor(errors: Int, hintUsed: Boolean): Int = when {
    errors == 0 && !hintUsed -> 3
    errors <= 1 -> 2
    else -> 1
}

/** 단계 표에서 고르기 (1단계부터, 넘치면 마지막) */
private fun <T> List<T>.at(level: Int): T = this[(level - 1).coerceIn(0, lastIndex)]

// ═══ 1. 비밀 레시피: 재료와 양 기억하기 (작업 기억) ═══════════════════════
data class RecipeTask(
    val items: List<Pair<Ingredient, Int>>,
    /** 선반에 놓인 재료 (레시피에 없는 것도 섞여 있다) */
    val shelf: List<Ingredient>,
    /** 레시피를 보여 주는 시간(초). null이면 '다 외웠어요'를 누를 때까지 */
    val viewSeconds: Int?,
)

data class RecipeCheck(val rows: List<Triple<Ingredient, Int, Int>>, val errors: Int) {
    val perfect get() = errors == 0
}

object Recipe {
    /** (재료 수, 가장 많은 양, 섞이는 다른 재료 수, 보여 주는 시간) — 1단계는 처음 그대로, 조금씩 어려워진다 */
    private val table = listOf(
        Spec(2, 2, 0, null), Spec(2, 3, 0, null), Spec(2, 3, 1, null), Spec(3, 3, 1, null),
        Spec(3, 4, 1, null), Spec(3, 4, 2, null), Spec(4, 4, 2, null), Spec(4, 5, 2, 15),
        Spec(4, 5, 3, 12), Spec(5, 5, 3, 12), Spec(5, 6, 3, 10), Spec(6, 6, 4, 10),
    )

    fun make(level: Int, rnd: Random): RecipeTask {
        val (n, maxAmt, distract, secs) = table.at(level)
        // 밀가루는 반죽의 기본이라 늘 들어간다
        val others = Ingredient.entries.filter { it != Ingredient.FLOUR }.shuffled(rnd)
        val chosen = listOf(Ingredient.FLOUR) + others.take(n - 1)
        var amounts = chosen.map { 1 + rnd.nextInt(maxAmt) }
        // 모두 같은 수면 너무 쉬우니 하나는 다르게 (2개 이상일 때)
        if (amounts.size > 1 && amounts.distinct().size == 1) amounts = amounts.mapIndexed { i, a -> if (i == 0) (a % maxAmt) + 1 else a }
        val shelf = (chosen + others.drop(n - 1).take(distract)).shuffled(rnd)
        return RecipeTask(chosen.zip(amounts), shelf, secs)
    }

    fun check(task: RecipeTask, given: Map<Ingredient, Int>): RecipeCheck {
        val want = task.items.toMap()
        val all = (task.items.map { it.first } + given.keys.filter { (given[it] ?: 0) > 0 && it !in want }).distinct()
        val rows = all.map { Triple(it, want[it] ?: 0, given[it] ?: 0) }
        return RecipeCheck(rows, rows.count { it.second != it.third })
    }

    fun stars(c: RecipeCheck, peeked: Boolean) = starsFor(c.errors, peeked)

    /** 외우는 꿀팁 (전략 가르치기): 판마다 하나씩 */
    val tips = listOf(
        "소리 내어 따라 말해 봐요. \"밀가루 둘, 설탕 하나!\"",
        "손가락으로 수를 세면서 외워 봐요.",
        "재료 그림을 머릿속에 사진처럼 찍어 봐요. 찰칵!",
        "노래처럼 리듬을 붙여 외워 봐요.",
        "두 개씩 묶어서 기억해 봐요.",
        "많은 것부터 외워 봐요. 가장 많은 건 뭐였죠?",
    )
}

private data class Spec(val a: Int, val b: Int, val c: Int, val d: Int?)

// ═══ 2. 붕어빵 굽기: 순서 기억 + 알맞은 때 기다리기 (순서·계획·참기) ═════════════
enum class Tool(val label: String) {
    BRUSH("기름솔"), PITCHER("반죽 주전자"), SCOOP("속 숟가락"), LID("틀 뚜껑"), FLIP("뒤집기"), TONGS("집게"), BAG("종이봉투"),
    SALT("소금통"), SUGAR("설탕통"), WATER("물컵"), OTHER_SCOOP("다른 속"),
}

enum class Step(val tool: Tool) {
    OIL(Tool.BRUSH), BATTER(Tool.PITCHER), FILL(Tool.SCOOP), COVER(Tool.PITCHER), CLOSE(Tool.LID), FLIP(Tool.FLIP), TAKE(Tool.TONGS), BAG(Tool.BAG);

    fun label(f: Filling) = when (this) {
        OIL -> "틀에 기름 바르기"
        BATTER -> "반죽 붓기"
        FILL -> "${f.label} 넣기"
        COVER -> "반죽으로 덮기"
        CLOSE -> "틀 닫기"
        FLIP -> "뒤집기"
        TAKE -> "꺼내기"
        BAG -> "봉투에 담기"
    }
}

enum class Doneness(val label: String) { UNDER("덜 익었어요"), GOOD("노릇노릇 딱 좋아요"), OVER("너무 익었어요") }

data class BakeTask(
    val steps: List<Step>,
    /** 아래에 늘어놓을 도구 (섞어 둔다) */
    val tools: List<Tool>,
    val filling: Filling,
    /** 헷갈리게 놓는 다른 속 (높은 단계) */
    val decoy: Filling?,
    /** 1초에 익는 정도 (1.0 = 딱 좋음) */
    val cookPerSec: Float,
    /** 딱 좋은 범위 */
    val window: ClosedFloatingPointRange<Float>,
    /** 순서 카드를 보여 주는 시간(초). null이면 '다 외웠어요'를 누를 때까지 */
    val showSeconds: Int?,
) {
    /** 이 단계 뒤부터 굽기 시작 (속을 넣거나, 덮거나, 틀을 닫은 뒤) */
    val cookStartsAfter: Step get() = listOf(Step.CLOSE, Step.COVER, Step.FILL).first { it in steps }

    fun judge(d: Float): Doneness = when {
        d < window.start -> Doneness.UNDER
        d > window.endInclusive -> Doneness.OVER
        else -> Doneness.GOOD
    }
}

object Bake {
    private val S4 = listOf(Step.BATTER, Step.FILL, Step.FLIP, Step.TAKE)
    private val S5 = listOf(Step.OIL, Step.BATTER, Step.FILL, Step.FLIP, Step.TAKE)
    private val S6 = listOf(Step.OIL, Step.BATTER, Step.FILL, Step.COVER, Step.FLIP, Step.TAKE)
    private val S7 = listOf(Step.OIL, Step.BATTER, Step.FILL, Step.COVER, Step.CLOSE, Step.FLIP, Step.TAKE)
    private val S8 = S7 + Step.BAG

    private data class B(val steps: List<Step>, val extra: List<Tool>, val speed: Float, val lo: Float, val hi: Float, val show: Int?)

    private val table = listOf(
        B(S4, emptyList(), 0.20f, 0.72f, 1.32f, null),
        B(S5, emptyList(), 0.20f, 0.72f, 1.32f, null),
        B(S5, listOf(Tool.SALT), 0.21f, 0.74f, 1.30f, null),
        B(S6, listOf(Tool.SALT), 0.22f, 0.74f, 1.30f, null),
        B(S6, listOf(Tool.SALT, Tool.OTHER_SCOOP), 0.24f, 0.77f, 1.27f, null),
        B(S6, listOf(Tool.SALT, Tool.OTHER_SCOOP), 0.26f, 0.79f, 1.25f, null),
        B(S7, listOf(Tool.SALT, Tool.SUGAR, Tool.OTHER_SCOOP), 0.27f, 0.80f, 1.24f, null),
        B(S7, listOf(Tool.SALT, Tool.SUGAR, Tool.OTHER_SCOOP), 0.29f, 0.82f, 1.22f, 12),
        B(S8, listOf(Tool.SALT, Tool.SUGAR, Tool.OTHER_SCOOP), 0.30f, 0.83f, 1.21f, 12),
        B(S8, listOf(Tool.SALT, Tool.SUGAR, Tool.WATER, Tool.OTHER_SCOOP), 0.32f, 0.85f, 1.19f, 10),
        B(S8, listOf(Tool.SALT, Tool.SUGAR, Tool.WATER, Tool.OTHER_SCOOP), 0.34f, 0.86f, 1.17f, 9),
        B(S8, listOf(Tool.SALT, Tool.SUGAR, Tool.WATER, Tool.OTHER_SCOOP), 0.37f, 0.88f, 1.15f, 8),
    )

    fun make(level: Int, rnd: Random, fillings: List<Filling>, slow: Boolean = false): BakeTask {
        val b = table.at(level)
        val filling = fillings.random(rnd)
        val decoy = if (Tool.OTHER_SCOOP in b.extra) fillings.filter { it != filling }.randomOrNull(rnd) else null
        val extra = b.extra.filter { it != Tool.OTHER_SCOOP || decoy != null }
        val tools = (b.steps.map { it.tool }.distinct() + extra).shuffled(rnd)
        val speed = b.speed * (if (slow) 0.75f else 1f)
        return BakeTask(b.steps, tools, filling, decoy, speed, b.lo..b.hi, b.show?.let { if (slow) it + 6 else it })
    }

    fun stars(orderErrors: Int, good: Int): Int {
        var s = 3
        if (orderErrors >= 1) s--
        if (orderErrors >= 3) s--
        if (good < 2) s--
        if (good == 0) s--
        return s.coerceIn(1, 3)
    }
}

// ═══ 3. 손님 주문: 듣고 기억하기 (청각·작업 기억, 수 세기) ═════════════════
data class OrderTask(
    val animal: Animal,
    val items: List<Pair<Filling, Int>>,
    /** 말풍선이 사라지는 시간(초). null이면 계속 보인다 */
    val hideAfter: Int?,
    /** 쟁반에 놓인 맛 */
    val tray: List<Filling>,
    /** 주문과 상관없는 한마디 (높은 단계: 흘려듣기) */
    val chat: String?,
) {
    /** 목소리로 읽는 말: "팥 붕어빵 두 개랑 슈크림 붕어빵 한 개 주세요!" */
    fun speech(): String {
        val parts = items.map { (f, n) -> "${f.label} 붕어빵 ${countWord(n)} 개" }
        val body = when (parts.size) {
            1 -> parts[0]
            else -> parts.dropLast(1).joinToString(", ") + "랑 " + parts.last()
        }
        return listOfNotNull(chat, "$body 주세요!").joinToString(" ")
    }

    /** 화면 글: "팥 2개, 슈크림 1개" */
    fun short(): String = items.joinToString(", ") { (f, n) -> "${f.label} ${n}개" }
}

object Order {
    private val chats = listOf("오늘 정말 춥네요!", "냄새가 정말 좋아요!", "학교 끝나고 왔어요.", "눈이 펑펑 와요!", "친구랑 나눠 먹을 거예요.", "어제도 왔었어요!")

    /** (맛 종류, 한 맛의 가장 많은 수, 말풍선 사라지는 초, 쟁반에 섞이는 다른 맛, 딴소리) */
    private data class O(val kinds: Int, val maxN: Int, val hide: Int?, val decoys: Int, val chat: Boolean)

    private val table = listOf(
        O(1, 2, null, 0, false), O(1, 2, 6, 1, false), O(1, 3, 5, 1, false), O(2, 2, 6, 1, false),
        O(2, 3, 6, 1, false), O(2, 3, 5, 2, false), O(3, 2, 7, 1, false), O(3, 3, 7, 1, true),
        O(3, 3, 6, 2, true), O(3, 4, 6, 2, true), O(4, 3, 7, 1, true), O(4, 4, 6, 2, true),
    )

    fun make(level: Int, rnd: Random, fillings: List<Filling>, slow: Boolean = false, exclude: Animal? = null): OrderTask {
        val o = table.at(level)
        val chosen = fillings.shuffled(rnd).take(o.kinds.coerceAtMost(fillings.size))
        val items = chosen.map { it to 1 + rnd.nextInt(o.maxN) }
        val tray = (chosen + fillings.filter { it !in chosen }.shuffled(rnd).take(o.decoys)).sortedBy { it.ordinal }
        return OrderTask(
            Animal.entries.filter { it != exclude }.random(rnd), items, o.hide?.let { if (slow) it + 3 else it }, tray,
            if (o.chat) chats.random(rnd) else null,
        )
    }

    fun errors(task: OrderTask, given: Map<Filling, Int>): Int {
        val want = task.items.toMap()
        return (want.keys + given.keys).sumOf { abs((want[it] ?: 0) - (given[it] ?: 0)) }
    }

    fun stars(errors: Int, replays: Int, freeReplays: Int) = starsFor(errors, replays > freeReplays)
}

// ═══ 4. 거스름돈: 값 셈하기 + 거스름돈 (수·돈 개념) ══════════════════════
/** 산 것 한 줄: 맛 · 1개 값 · 개수 */
data class ChangeLine(val filling: Filling, val unit: Int, val qty: Int) {
    val sum get() = unit * qty
}

data class ChangeTask(
    val lines: List<ChangeLine>,
    /** 손님이 낸 돈 (지폐·동전) */
    val paid: List<Int>,
    /** 내줄 수 있는 돈 */
    val coins: List<Int>,
    /** 먼저 '모두 얼마?'를 묻는다 (두 걸음으로 나눠 풀기) */
    val askTotal: Boolean,
    /** 내준 돈의 합계를 보여 준다 */
    val showRunning: Boolean,
    /** 셈 힌트를 처음부터 펼쳐 둔다 */
    val hintOpen: Boolean,
) {
    val total get() = lines.sumOf { it.sum }
    val paidSum get() = paid.sum()
    val change get() = paidSum - total
    val qty get() = lines.sumOf { it.qty }
}

object Change {
    private data class C(val units: List<Int>, val qty: IntRange, val lines: Int, val coins: List<Int>, val combo: Boolean, val ask: Boolean, val running: Boolean, val hint: Boolean)

    private val table = listOf(
        C(listOf(500), 1..1, 1, listOf(500, 100), false, false, true, true),
        C(listOf(300, 600, 700, 800), 1..1, 1, listOf(500, 100), false, false, true, true),
        C(listOf(300, 500), 2..2, 1, listOf(500, 100), false, true, true, true),
        C(listOf(300, 500), 2..3, 1, listOf(500, 100), false, true, true, true),
        C(listOf(300, 400, 500, 600), 2..3, 1, listOf(500, 100), false, true, true, false),
        C(listOf(300, 400, 500, 600), 2..4, 1, listOf(500, 100), false, true, true, false),
        C(listOf(350, 450, 550), 1..2, 1, listOf(500, 100, 50), false, true, false, false),
        C(listOf(350, 450, 550), 2..3, 1, listOf(500, 100, 50), false, true, false, false),
        C(listOf(250, 350, 450, 650, 750), 2..3, 1, listOf(500, 100, 50, 10), true, true, false, false),
        C(listOf(300, 400, 500, 600), 1..2, 2, listOf(500, 100), false, true, true, false),
        C(listOf(350, 450, 550, 650), 1..3, 2, listOf(500, 100, 50), true, true, false, false),
        C(listOf(250, 350, 450, 650, 750, 850), 2..3, 2, listOf(500, 100, 50, 10), true, true, false, false),
    )

    fun make(level: Int, rnd: Random, fillings: List<Filling> = Filling.entries.take(4)): ChangeTask {
        val c = table.at(level)
        val fs = fillings.shuffled(rnd).take(c.lines)
        val units = c.units.shuffled(rnd)
        val lines = fs.mapIndexed { i, f -> ChangeLine(f, units[i % units.size], c.qty.first + rnd.nextInt(c.qty.last - c.qty.first + 1)) }
        val total = lines.sumOf { it.sum }
        val paid = if (c.combo) comboOver(total, rnd) else paidFor(total)
        val change = paid.sum() - total
        // 거스름돈이 천 원을 넘으면 천 원짜리도 내줄 수 있게
        val money = (if (change >= 1000) listOf(1000) else emptyList()) + c.coins
        return ChangeTask(lines, paid, money, askTotal = c.ask, showRunning = c.running, hintOpen = c.hint)
    }

    /** 값보다 많이 내기: 천 원 한 장 → 두 장 → 오천 원 → 만 원 */
    private fun paidFor(total: Int): List<Int> = when {
        total < 1000 -> listOf(1000)
        total < 2000 -> listOf(1000, 1000)
        total < 5000 -> listOf(5000)
        else -> listOf(10000)
    }

    /** 지폐와 동전을 섞어 낸다: 값을 넘게, 거스름돈이 생기게 */
    private fun comboOver(total: Int, rnd: Random): List<Int> {
        val out = ArrayList<Int>()
        var sum = 0
        while (sum <= total) {
            val v = if (total - sum >= 1000 || rnd.nextBoolean()) 1000 else 500
            out += v; sum += v
        }
        return out.sortedDescending()
    }

    /** '모두 얼마?' 보기 셋 (헷갈리기 쉬운 답 섞기) */
    fun totalChoices(t: ChangeTask, rnd: Random): List<Int> {
        val u = t.lines.first().unit
        val wrong = (listOf(t.total + u, t.total - u, t.total + 100, t.total - 100, t.total + 500) +
            (if (t.lines.size > 1) t.lines.map { t.total - it.sum } else emptyList()))
            .filter { it > 0 && it != t.total }.distinct().shuffled(rnd).take(2)
        return (wrong + t.total).shuffled(rnd)
    }

    /** 가장 적은 동전 수 (칭찬할 때) */
    fun fewestCoins(amount: Int, coins: List<Int>): Int {
        var left = amount; var n = 0
        for (c in coins.sortedDescending()) { n += left / c; left %= c }
        return if (left == 0) n else Int.MAX_VALUE
    }
}

// ═══ 5. 손님 예측: 단서와 경험으로 예상하기 (추론·예측·되돌아보기) ═════════════
/** 단서 묶음 */
enum class ClueGroup(val label: String) { WEATHER("날씨"), DAY("요일"), EVENT("행사"), SALE("할인"), SEASON("계절") }

/** 단서 하나와 손님 수에 주는 영향 (아이에게는 숨기고, 일지를 보고 알아내게 한다) */
enum class Clue(val group: ClueGroup, val label: String, val effect: Int, val why: String) {
    COLD(ClueGroup.WEATHER, "추운 날", 4, "추운 날엔 따뜻한 붕어빵이 더 먹고 싶어요"),
    MILD(ClueGroup.WEATHER, "포근한 날", 0, "포근한 날은 보통이에요"),
    RAIN(ClueGroup.WEATHER, "비 오는 날", -3, "비가 오면 밖에 나오는 사람이 적어요"),
    SNOW(ClueGroup.WEATHER, "눈 오는 날", 2, "눈 오는 날엔 붕어빵 생각이 나요"),
    WEEKDAY(ClueGroup.DAY, "평일", 0, "평일은 보통이에요"),
    WEEKEND(ClueGroup.DAY, "주말", 3, "주말엔 나들이 나온 사람이 많아요"),
    NO_EVENT(ClueGroup.EVENT, "행사 없음", 0, "특별한 일이 없는 날이에요"),
    FESTIVAL(ClueGroup.EVENT, "학교 축제", 5, "축제 날엔 사람이 아주 많아요"),
    VACATION(ClueGroup.EVENT, "방학", -2, "방학엔 학교 앞에 학생이 적어요"),
    REGULAR(ClueGroup.SALE, "보통 값", 0, "평소 값이에요"),
    ONE_PLUS(ClueGroup.SALE, "1+1 행사", 4, "하나 사면 하나 더! 손님이 늘어요"),
    WINTER(ClueGroup.SEASON, "겨울", 3, "붕어빵은 겨울 간식이에요"),
    SPRING(ClueGroup.SEASON, "봄·가을", 0, "봄·가을은 보통이에요"),
    SUMMER(ClueGroup.SEASON, "여름", -4, "더운 여름엔 붕어빵을 덜 찾아요"),
    ;

    companion object {
        fun of(g: ClueGroup) = entries.filter { it.group == g }
    }
}

/** 하루: 단서들 + 온 손님 수. mine = 내가 직접 장사한 날 (경험) */
data class DayRecord(val clues: List<Clue>, val customers: Int, val mine: Boolean = false) {
    fun get(g: ClueGroup) = clues.firstOrNull { it.group == g }
}

data class ForecastTask(
    val groups: List<ClueGroup>,
    val base: Int,
    /** 지난 장사 일지 */
    val log: List<DayRecord>,
    /** 오늘·내일 (두 날을 차례로 예상한다) */
    val days: List<List<Clue>>,
    /** 실제 손님 수 (흔들림 포함) */
    val actual: List<Int>,
    /** 이만큼 차이 나면 '잘 맞혔어요' */
    val tolerance: Int,
    /** 1단계: 보기 셋 중 고르기 */
    val choices: List<Int>?,
    /** 되돌아보기: 손님을 늘리는 단서 고르기 (보기, 정답) */
    val reflect: Pair<List<Clue>, Clue>,
)

object Forecast {
    const val MAX_CUSTOMERS = 20

    /** (단서 묶음, 일지 날 수, 흔들림, 허용 오차, 오늘이 일지와 같은 날인지) */
    private data class F(val groups: List<ClueGroup>, val logDays: Int, val noise: Boolean, val tol: Int, val sameAsLog: Boolean)

    private val W = ClueGroup.WEATHER; private val D = ClueGroup.DAY; private val E = ClueGroup.EVENT; private val S = ClueGroup.SALE; private val SE = ClueGroup.SEASON

    private val table = listOf(
        F(listOf(W), 2, false, 0, true),
        F(listOf(W), 3, false, 1, true),
        F(listOf(W, D), 3, false, 1, true),
        F(listOf(W, D), 4, false, 1, false),
        F(listOf(W, D), 5, false, 1, false),
        F(listOf(W, D, E), 5, false, 1, false),
        F(listOf(SE, W, D), 5, false, 1, false),
        F(listOf(W, D, E), 5, true, 2, false),
        F(listOf(W, D, E, S), 6, true, 2, false),
        F(listOf(SE, W, D, E), 6, true, 2, false),
        F(listOf(SE, W, D, E, S), 7, true, 2, false),
        F(listOf(SE, W, D, E, S), 6, true, 2, false),
    )

    /** 1단계 날씨: 추운 날 / 포근한 날 */
    private fun values(g: ClueGroup, level: Int): List<Clue> = when {
        g == ClueGroup.WEATHER && level <= 1 -> listOf(Clue.COLD, Clue.MILD)
        g == ClueGroup.WEATHER && level <= 3 -> listOf(Clue.COLD, Clue.MILD, Clue.RAIN)
        else -> Clue.of(g)
    }

    /** 계절에 맞지 않는 날씨는 나오지 않게 (여름에 눈 같은) */
    private fun fits(clues: List<Clue>): Boolean {
        val season = clues.firstOrNull { it.group == ClueGroup.SEASON } ?: return true
        val w = clues.firstOrNull { it.group == ClueGroup.WEATHER } ?: return true
        return when (season) {
            Clue.SUMMER -> w == Clue.MILD || w == Clue.RAIN
            Clue.SPRING -> w != Clue.SNOW
            else -> true
        }
    }

    fun expected(base: Int, clues: List<Clue>) = base + clues.sumOf { it.effect }

    fun make(level: Int, rnd: Random): ForecastTask {
        val f = table.at(level)
        val base = 6
        fun ok(c: List<Clue>) = fits(c) && expected(base, c) in 2..MAX_CUSTOMERS
        fun randomDay(): List<Clue> {
            repeat(200) {
                val d = f.groups.map { values(it, level).random(rnd) }
                if (ok(d)) return d
            }
            return f.groups.map { values(it, level).first() }
        }
        fun noisy(n: Int) = if (f.noise) (n + rnd.nextInt(-1, 2)).coerceIn(1, MAX_CUSTOMERS) else n

        // 일지: 기준 날 하나 + 그 날에서 단서 하나씩만 바꾼 날들 (무엇이 손님을 바꾸는지 견줄 수 있게).
        // 단서 묶음마다 '하나만 바꾼 날'이 적어도 하나씩 꼭 들어간다.
        // 기준 날은 '보통 날' (포근한 평일, 행사 없음, 보통 값, 봄·가을): 여기서 하나씩 바꾸면 무엇이 손님을 바꾸는지 보인다
        val ref = f.groups.map { g -> values(g, level).minBy { abs(it.effect) } }
        val log = ArrayList<List<Clue>>()
        log += ref
        val singles = HashMap<ClueGroup, MutableList<Clue>>()
        fun addSingle(g: ClueGroup, v: Clue): Boolean {
            val d = ref.map { if (it.group == g) v else it }
            if (!ok(d) || d in log) return false
            log += d; singles.getOrPut(g) { mutableListOf() } += v
            return true
        }
        for (g in f.groups.shuffled(rnd)) {
            values(g, level).filter { it != ref.first { c -> c.group == g } }.shuffled(rnd).firstOrNull { addSingle(g, it) }
        }
        // 남은 자리: 다른 '하나만 바꾼 날' → 그래도 남으면 아무 날
        val more = f.groups.flatMap { g -> values(g, level).filter { it != ref.first { c -> c.group == g } && it !in (singles[g] ?: emptyList<Clue>()) }.map { g to it } }.shuffled(rnd)
        for ((g, v) in more) { if (log.size >= f.logDays) break; addSingle(g, v) }
        var guard = 0
        while (log.size < f.logDays && guard++ < 100) { val d = randomDay(); if (d !in log) log += d }

        // 오늘·내일: 낮은 단계는 일지에 있던 날, 높은 단계는 '하나만 바꾼 날' 두세 개를 합친 날 (차이를 더해서 맞힐 수 있게)
        fun pickDay(avoid: List<Clue>?): List<Clue> {
            if (f.sameAsLog) return log.filter { it != avoid }.random(rnd)
            val groups = singles.keys.toList()
            repeat(300) {
                val k = when { groups.size < 2 -> 1; level >= 10 && groups.size >= 3 && rnd.nextBoolean() -> 3; else -> 2 }
                var d = ref
                groups.shuffled(rnd).take(k).forEach { g -> val v = singles[g]!!.random(rnd); d = d.map { c -> if (c.group == g) v else c } }
                if (ok(d) && d !in log && d != avoid) return d
            }
            // 새로운 날을 만들 수 없으면 일지에 있던 날 (그래도 일지를 보면 맞힐 수 있다)
            return log.filter { it != avoid }.random(rnd)
        }
        val today = pickDay(null)
        val tomorrow = pickDay(today)
        val days = listOf(today, tomorrow)
        val actual = days.map { noisy(expected(base, it)) }

        val records = log.map { DayRecord(it, noisy(expected(base, it))) }.shuffled(rnd)
        val choices = if (level <= 1) {
            val a = actual[0]
            (listOf(a) + records.map { it.customers }.filter { it != a } + listOf(a + 4, a - 3).filter { it > 0 }).distinct().take(3).sorted()
        } else null

        // 되돌아보기: 이 놀이에 나온 단서 중 손님을 늘리는 것 하나 + 늘리지 않는 것들
        val inPlay = (log.flatten() + days.flatten()).distinct()
        val up = inPlay.filter { it.effect >= 2 }.randomOrNull(rnd) ?: Clue.COLD
        val notUp = inPlay.filter { it.effect <= 0 }.shuffled(rnd).take(2)
        val reflect = (notUp + up).shuffled(rnd) to up

        return ForecastTask(f.groups, base, records, days, actual, f.tol, choices, reflect)
    }

    /** 하루 별: 허용 오차 안이면 3, 두 배 안이면 2 */
    fun dayStars(task: ForecastTask, predicted: Int, actual: Int): Int {
        val e = abs(predicted - actual)
        return when { e <= task.tolerance -> 3; e <= task.tolerance * 2 + 1 -> 2; else -> 1 }
    }

    fun stars(task: ForecastTask, predictions: List<Int>, reflectionRight: Boolean): Int {
        val s = predictions.indices.map { dayStars(task, predictions[it], task.actual[it]) }.average().roundToInt()
        return if (reflectionRight) s else minOf(s, 2)
    }
}

// ═══ 6. 포장하기: 알맞은 것만 재빨리 (선택적 주의·참기·규칙 바꾸기) ═══════════
enum class Bakedness(val label: String) { RAW("덜 익은"), GOLDEN("노릇노릇"), BURNT("탄") }

data class PackRule(val text: String, val speak: String, val test: (Bakedness, Filling) -> Boolean)

data class PackItem(val slot: Int, val bake: Bakedness, val filling: Filling, val at: Long, val life: Long, val target: Boolean)

data class PackTask(
    val durationMs: Long,
    val items: List<PackItem>,
    /** (시작 시각, 규칙): 높은 단계에서는 중간에 규칙이 바뀐다 */
    val rules: List<Pair<Long, PackRule>>,
    val fillings: List<Filling>,
) {
    fun ruleAt(t: Long): PackRule = rules.last { it.first <= t }.second
}

data class PackScore(val hits: Int, val misses: Int, val falseTaps: Int, val rejects: Int) {
    val total get() = hits + misses + falseTaps + rejects
    val accuracy get() = if (total == 0) 0f else (hits + rejects).toFloat() / total
    val stars get() = when { accuracy >= 0.9f -> 3; accuracy >= 0.75f -> 2; else -> 1 }
}

object Pack {
    const val SLOTS = 6

    fun golden() = PackRule("노릇노릇 잘 익은 것만!", "노릇노릇 잘 익은 붕어빵만 담아요", { b, _ -> b == Bakedness.GOLDEN })
    fun only(f: Filling) = PackRule("${f.label}만!", "${f.label} 붕어빵만 담아요", { _, x -> x == f })
    fun goldenAnd(f: Filling) = PackRule("잘 익은 ${f.label}만!", "잘 익은 ${f.label} 붕어빵만 담아요", { b, x -> b == Bakedness.GOLDEN && x == f })
    /** 거꾸로 규칙: 이것만 빼고 모두 담기 */
    fun allBut(b: Bakedness) = PackRule("${b.label} 것만 빼고 모두!", "${b.label} 붕어빵만 빼고 모두 담아요", { x, _ -> x != b })
    fun allButFilling(f: Filling) = PackRule("${f.label}만 빼고 모두!", "${f.label} 붕어빵만 빼고 모두 담아요", { _, x -> x != f })

    /** (시간, 나오는 간격, 머무는 시간, 담을 것 비율) */
    private data class P(val dur: Long, val spawn: Long, val life: Long, val ratio: Float)

    private val table = listOf(
        P(30_000, 1600, 2800, 0.7f), P(30_000, 1500, 2600, 0.65f), P(30_000, 1400, 2400, 0.6f), P(30_000, 1350, 2300, 0.55f),
        P(32_000, 1300, 2200, 0.55f), P(35_000, 1250, 2100, 0.5f), P(35_000, 1200, 2000, 0.5f), P(38_000, 1150, 1950, 0.5f),
        P(40_000, 1100, 1850, 0.45f), P(40_000, 1050, 1750, 0.45f), P(45_000, 1000, 1650, 0.45f), P(45_000, 950, 1550, 0.4f),
    )

    fun make(level: Int, rnd: Random, owned: List<Filling>, slow: Boolean = false): PackTask {
        val two = owned.take(2).ifEmpty { listOf(Filling.RED_BEAN, Filling.CUSTARD) }
        val three = owned.take(3).let { if (it.size < 3) two else it }
        val pick = two.random(rnd)
        val other = two.first { it != pick }
        val (dur, spawn, life, ratio) = table.at(level)
        val k = if (slow) 1.3f else 1f
        val total = (dur * k).toLong()
        fun at(frac: Float) = (total * frac).toLong()
        val rules: List<Pair<Long, PackRule>> = when (level) {
            1, 2, 3 -> listOf(0L to golden())
            4 -> listOf(0L to only(pick))
            5 -> listOf(0L to only(three.random(rnd)))
            6 -> listOf(0L to goldenAnd(pick))
            7 -> listOf(0L to golden(), at(0.5f) to only(pick))
            8 -> listOf(0L to only(pick), at(0.5f) to only(other))
            9 -> listOf(0L to goldenAnd(pick), at(0.5f) to only(other))
            10 -> listOf(0L to golden(), at(0.34f) to only(pick), at(0.67f) to only(other))
            11 -> listOf(0L to allBut(Bakedness.BURNT), at(0.34f) to only(pick), at(0.67f) to goldenAnd(other))
            else -> listOf(0L to goldenAnd(pick), at(0.25f) to allButFilling(pick), at(0.5f) to allBut(Bakedness.RAW), at(0.75f) to only(other))
        }
        val fillings = when (level) { 1, 2, 3, 4, 6 -> two; else -> three }
        val bakes = when (level) { 4, 5 -> listOf(Bakedness.GOLDEN); else -> Bakedness.entries }
        val items = ArrayList<PackItem>()
        var t = 900L
        val busy = LongArray(SLOTS)
        val spawnK = (spawn * k).toLong()
        val lifeK = (life * k).toLong()
        // 끝나기 전에 사라질 수 있는 것만 낸다 (마지막에 나와서 누를 틈도 없이 끝나지 않게)
        while (t + lifeK <= total) {
            val free = (0 until SLOTS).filter { busy[it] <= t }
            if (free.isNotEmpty()) {
                val slot = free.random(rnd)
                // 규칙이 바뀌는 때를 넘기면, 바뀐 뒤 규칙으로 판정한다 (누를 때의 규칙이 바뀌지 않게, 걸치는 것은 바뀐 뒤에 낸다)
                val nextSwitch = rules.map { it.first }.firstOrNull { it > t && it < t + lifeK }
                if (nextSwitch != null) { t = nextSwitch + 300; continue }
                val rule = rules.last { it.first <= t }.second
                val wantTarget = rnd.nextFloat() < ratio
                // 규칙에 맞는(또는 안 맞는) 붕어빵이 나올 때까지 골라 본다
                var bake: Bakedness; var f: Filling; var tries = 0
                do {
                    bake = bakes.random(rnd)
                    f = fillings.random(rnd)
                    tries++
                } while (rule.test(bake, f) != wantTarget && tries < 40)
                items += PackItem(slot, bake, f, t, lifeK, rule.test(bake, f))
                busy[slot] = t + lifeK + 250
            }
            t += spawnK + rnd.nextLong(-150, 150)
        }
        return PackTask(total, items, rules, fillings)
    }

    fun score(task: PackTask, tapped: Set<Int>): PackScore {
        var h = 0; var m = 0; var f = 0; var r = 0
        task.items.forEachIndexed { i, it ->
            val tap = i in tapped
            when {
                it.target && tap -> h++
                it.target -> m++
                tap -> f++
                else -> r++
            }
        }
        return PackScore(h, m, f, r)
    }
}

/** 정규분포 (Kotlin Random에는 없음) */
fun Random.nextGaussian(): Double {
    var u: Double; var v: Double; var s: Double
    do { u = nextDouble() * 2 - 1; v = nextDouble() * 2 - 1; s = u * u + v * v } while (s >= 1 || s == 0.0)
    return u * kotlin.math.sqrt(-2 * kotlin.math.ln(s) / s)
}
