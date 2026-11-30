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
    /**
     * (재료 수, 가장 많은 양, 섞이는 다른 재료 수, 보여 주는 시간) — 30단계.
     * 1단계는 처음 그대로, 한 번에 하나씩만 어려워지고, 마지막은 재료 7가지·양 8까지·8초 (또래 평균을 넘는 기억 폭).
     */
    private val table = listOf(
        Spec(2, 2, 0, null), Spec(2, 3, 0, null), Spec(2, 3, 1, null), Spec(3, 2, 1, null), Spec(3, 3, 1, null),
        Spec(3, 3, 2, null), Spec(3, 4, 2, null), Spec(3, 4, 2, 20), Spec(4, 3, 2, null), Spec(4, 4, 2, null),
        Spec(4, 4, 2, 20), Spec(4, 4, 3, 16), Spec(4, 5, 3, 15), Spec(4, 5, 3, 12), Spec(5, 4, 3, null),
        Spec(5, 5, 3, 16), Spec(5, 5, 3, 12), Spec(5, 6, 4, 12), Spec(5, 6, 4, 10), Spec(6, 5, 4, 14),
        Spec(6, 6, 4, 12), Spec(6, 6, 4, 10), Spec(6, 7, 5, 10), Spec(6, 7, 5, 8), Spec(7, 5, 4, 12),
        Spec(7, 6, 4, 10), Spec(7, 6, 5, 10), Spec(7, 7, 5, 9), Spec(7, 7, 5, 8), Spec(7, 8, 5, 8),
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

    /** 30단계: 순서가 길어지고(4→8), 헷갈리는 도구가 늘고, 빨리 익고, '딱 좋은' 때가 좁아지고, 순서 카드는 잠깐만 */
    private val table = List(30) { i ->
        val l = i + 1
        val t = i / 29f
        val steps = when { l <= 3 -> S4; l <= 7 -> S5; l <= 12 -> S6; l <= 18 -> S7; else -> S8 }
        val extra = when {
            l <= 4 -> emptyList()
            l <= 6 -> listOf(Tool.SALT)
            l <= 10 -> listOf(Tool.SALT, Tool.OTHER_SCOOP)
            l <= 16 -> listOf(Tool.SALT, Tool.SUGAR, Tool.OTHER_SCOOP)
            else -> listOf(Tool.SALT, Tool.SUGAR, Tool.WATER, Tool.OTHER_SCOOP)
        }
        val show = if (l <= 13) null else (14 - (l - 14) / 2).coerceAtLeast(6)
        B(steps, extra, 0.20f + 0.26f * t, 0.72f + 0.2f * t, 1.32f - 0.22f * t, show)
    }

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

    /** 30단계: 맛 1→4가지, 개수 2→7개, 말풍선 8→3초, 쟁반의 다른 맛, 딴소리 */
    private val table = listOf(
        O(1, 2, null, 0, false), O(1, 2, 8, 0, false), O(1, 2, 6, 1, false), O(1, 3, 6, 1, false), O(1, 3, 5, 1, false),
        O(2, 2, 7, 1, false), O(2, 2, 6, 1, false), O(2, 3, 6, 1, false), O(2, 3, 5, 2, false), O(2, 3, 5, 2, true),
        O(3, 2, 7, 1, false), O(3, 2, 6, 1, true), O(3, 3, 7, 1, true), O(3, 3, 6, 1, true), O(3, 3, 5, 2, true),
        O(3, 4, 6, 2, true), O(3, 4, 5, 2, true), O(4, 2, 7, 1, true), O(4, 3, 7, 1, true), O(4, 3, 6, 2, true),
        O(4, 4, 6, 2, true), O(4, 4, 5, 2, true), O(4, 4, 4, 2, true), O(4, 5, 5, 2, true), O(4, 5, 4, 2, true),
        O(4, 5, 4, 3, true), O(4, 6, 4, 3, true), O(4, 6, 3, 3, true), O(4, 6, 3, 4, true), O(4, 7, 3, 4, true),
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

    private val U5 = listOf(250, 350, 450, 650, 750, 850)
    private val U10 = listOf(270, 330, 480, 520, 690, 740)
    private val U10b = listOf(380, 470, 560, 830, 920, 990)
    private val ALL = listOf(500, 100, 50, 10)

    /** 30단계: 한 줄 → 세 줄, 천 원 → 만 원·2만 원, 동전 2종 → 4종, 도움(합계·힌트)은 차츰 없이 */
    private val table = listOf(
        C(listOf(500), 1..1, 1, listOf(500, 100), false, false, true, true),
        C(listOf(300, 500, 600), 1..1, 1, listOf(500, 100), false, false, true, true),
        C(listOf(300, 600, 700, 800), 1..1, 1, listOf(500, 100), false, false, true, true),
        C(listOf(300, 500), 2..2, 1, listOf(500, 100), false, true, true, true),
        C(listOf(300, 500), 2..3, 1, listOf(500, 100), false, true, true, true),
        C(listOf(300, 400, 500), 2..3, 1, listOf(500, 100), false, true, true, false),
        C(listOf(300, 400, 500, 600), 2..3, 1, listOf(500, 100), false, true, true, false),
        C(listOf(300, 400, 500, 600), 2..4, 1, listOf(500, 100), false, true, true, false),
        C(listOf(350, 450), 1..2, 1, listOf(500, 100, 50), false, true, true, false),
        C(listOf(350, 450, 550), 1..2, 1, listOf(500, 100, 50), false, true, false, false),
        C(listOf(350, 450, 550), 2..3, 1, listOf(500, 100, 50), false, true, false, false),
        C(listOf(300, 400, 500, 600), 1..2, 2, listOf(500, 100), false, true, true, false),
        C(listOf(300, 400, 500, 600), 1..2, 2, listOf(500, 100), false, true, false, false),
        C(listOf(250, 350, 450, 650, 750), 2..3, 1, ALL, true, true, false, false),
        C(listOf(350, 450, 550, 650), 1..3, 2, listOf(500, 100, 50), true, true, false, false),
        C(listOf(350, 450, 550, 650), 2..3, 2, listOf(500, 100, 50), true, true, false, false),
        C(U5, 2..3, 2, ALL, true, true, false, false),
        C(U5, 1..2, 3, ALL, true, true, true, false),
        C(U5, 1..2, 3, ALL, true, true, false, false),
        C(U5, 2..3, 3, ALL, true, true, false, false),
        C(U10, 1..2, 3, ALL, true, true, false, false),
        C(U10, 2..3, 3, ALL, true, true, false, false),
        C(U10, 2..3, 3, ALL, false, true, false, false),
        C(U10, 2..4, 3, ALL, false, true, false, false),
        C(U10b, 1..3, 3, ALL, false, true, false, false),
        C(U10b, 2..3, 3, ALL, false, true, false, false),
        C(U10b, 2..4, 3, ALL, false, true, false, false),
        C(U10b, 3..4, 3, ALL, false, true, false, false),
        C(U10b, 3..5, 3, ALL, false, true, false, false),
        C(U10b + U10, 3..5, 3, ALL, false, true, false, false),
    )

    fun make(level: Int, rnd: Random, fillings: List<Filling> = Filling.entries.take(4)): ChangeTask {
        val c = table.at(level)
        val fs = fillings.shuffled(rnd).take(c.lines)
        val units = c.units.shuffled(rnd)
        val lines = fs.mapIndexed { i, f -> ChangeLine(f, units[i % units.size], c.qty.first + rnd.nextInt(c.qty.last - c.qty.first + 1)) }
        val total = lines.sumOf { it.sum }
        val paid = if (c.combo && total < 5000) comboOver(total, rnd) else paidFor(total)
        val change = paid.sum() - total
        // 거스름돈이 크면 지폐도 내줄 수 있게
        val money = listOfNotNull(10000.takeIf { change >= 10000 }, 5000.takeIf { change >= 5000 }, 1000.takeIf { change >= 1000 }) + c.coins
        return ChangeTask(lines, paid, money, askTotal = c.ask, showRunning = c.running, hintOpen = c.hint)
    }

    /** 값보다 많이 내기: 천 원 한 장 → 두 장 → 오천 원 → 만 원 */
    private fun paidFor(total: Int): List<Int> = when {
        total < 1000 -> listOf(1000)
        total < 2000 -> listOf(1000, 1000)
        total < 5000 -> listOf(5000)
        total < 10000 -> listOf(10000)
        else -> listOf(10000, 10000)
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

    /**
     * (단서 묶음, 일지 날 수, 흔들림, 허용 오차, 오늘이 일지와 같은 날인지,
     *  날씨 가짓수(0 = 모두), 세 가지가 함께 바뀐 날(0 없음·1 가끔·2 자주), 숫자 보기를 주는지)
     */
    private data class F(
        val groups: List<ClueGroup>, val logDays: Int, val noise: Boolean, val tol: Int, val sameAsLog: Boolean,
        val weather: Int = 0, val combo3: Int = 0, val choices: Boolean = false,
    )

    private val W = ClueGroup.WEATHER; private val D = ClueGroup.DAY; private val E = ClueGroup.EVENT; private val S = ClueGroup.SALE; private val SE = ClueGroup.SEASON
    private val ALL5 = listOf(SE, W, D, E, S)

    /** 30단계: 날씨 하나 → 다섯 가지 단서, 일지와 같은 날 → 처음 보는 날, 손님 수가 조금씩 흔들리는 날 */
    private val table = listOf(
        F(listOf(W), 2, false, 0, true, weather = 2, choices = true),
        F(listOf(W), 2, false, 0, true, weather = 3),
        F(listOf(W), 3, false, 1, true, weather = 3),
        F(listOf(W), 3, false, 1, true),
        F(listOf(W, D), 3, false, 1, true, weather = 3),
        F(listOf(W, D), 3, false, 1, true),
        F(listOf(W, D), 4, false, 1, true),
        F(listOf(W, D), 4, false, 1, false, weather = 3),
        F(listOf(W, D), 4, false, 1, false),
        F(listOf(W, D), 5, false, 1, false),
        F(listOf(D, E), 4, false, 1, false),
        F(listOf(W, D, E), 5, false, 1, true),
        F(listOf(W, D, E), 5, false, 1, false),
        F(listOf(SE, D), 4, false, 1, false),
        F(listOf(SE, W, D), 5, false, 1, false),
        F(listOf(W, D, S), 5, false, 1, false),
        F(listOf(W, D, E), 5, true, 2, false),
        F(listOf(SE, W, D), 5, true, 2, false),
        F(listOf(W, D, E, S), 6, false, 1, false),
        F(listOf(W, D, E, S), 6, true, 2, false),
        F(listOf(SE, W, D, E), 6, true, 2, false, combo3 = 1),
        F(listOf(W, D, E, S), 6, true, 2, false, combo3 = 1),
        F(ALL5, 7, false, 1, false),
        F(ALL5, 7, true, 2, false),
        F(ALL5, 7, true, 2, false, combo3 = 1),
        F(ALL5, 6, true, 2, false, combo3 = 1),
        F(ALL5, 6, false, 1, false, combo3 = 2),
        F(ALL5, 6, true, 2, false, combo3 = 2),
        F(ALL5, 6, true, 1, false, combo3 = 1),
        F(ALL5, 6, true, 1, false, combo3 = 2),
    )

    /** 처음 단계의 날씨: 추운 날 / 포근한 날 (+ 비 오는 날) */
    private fun values(g: ClueGroup, f: F): List<Clue> = when {
        g == ClueGroup.WEATHER && f.weather == 2 -> listOf(Clue.COLD, Clue.MILD)
        g == ClueGroup.WEATHER && f.weather == 3 -> listOf(Clue.COLD, Clue.MILD, Clue.RAIN)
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
                val d = f.groups.map { values(it, f).random(rnd) }
                if (ok(d)) return d
            }
            return f.groups.map { values(it, f).first() }
        }
        fun noisy(n: Int) = if (f.noise) (n + rnd.nextInt(-1, 2)).coerceIn(1, MAX_CUSTOMERS) else n

        // 일지: 기준 날 하나 + 그 날에서 단서 하나씩만 바꾼 날들 (무엇이 손님을 바꾸는지 견줄 수 있게).
        // 단서 묶음마다 '하나만 바꾼 날'이 적어도 하나씩 꼭 들어간다.
        // 기준 날은 '보통 날' (포근한 평일, 행사 없음, 보통 값, 봄·가을): 여기서 하나씩 바꾸면 무엇이 손님을 바꾸는지 보인다
        val ref = f.groups.map { g -> values(g, f).minBy { abs(it.effect) } }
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
            values(g, f).filter { it != ref.first { c -> c.group == g } }.shuffled(rnd).firstOrNull { addSingle(g, it) }
        }
        // 남은 자리: 다른 '하나만 바꾼 날' → 그래도 남으면 아무 날
        val more = f.groups.flatMap { g -> values(g, f).filter { it != ref.first { c -> c.group == g } && it !in (singles[g] ?: emptyList<Clue>()) }.map { g to it } }.shuffled(rnd)
        for ((g, v) in more) { if (log.size >= f.logDays) break; addSingle(g, v) }
        var guard = 0
        while (log.size < f.logDays && guard++ < 100) { val d = randomDay(); if (d !in log) log += d }

        // 오늘·내일: 낮은 단계는 일지에 있던 날, 높은 단계는 '하나만 바꾼 날' 두세 개를 합친 날 (차이를 더해서 맞힐 수 있게)
        fun pickDay(avoid: List<Clue>?): List<Clue> {
            if (f.sameAsLog) return log.filter { it != avoid }.random(rnd)
            val groups = singles.keys.toList()
            repeat(300) {
                val k = when { groups.size < 2 -> 1; groups.size >= 3 && (f.combo3 == 2 && rnd.nextInt(3) != 0 || f.combo3 == 1 && rnd.nextBoolean()) -> 3; else -> 2 }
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
        val choices = if (f.choices) {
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

    /** 규칙 차례: 하나 → 바뀌는 규칙 (두 번, 세 번, 네 번, 다섯 번) */
    private enum class RuleSet { GOLD, ONLY2, ONLY3, GOLD_AND, NOT_BURNT, SW1, SW2, SW3, SW4, SW5, SW6, SW7, SW8 }

    /** (시간, 나오는 간격, 머무는 시간, 담을 것 비율, 규칙) */
    private data class P(val dur: Long, val spawn: Long, val life: Long, val ratio: Float, val rules: RuleSet)

    /** 30단계: 차츰 빨라지고(2.8초 → 1.3초), 규칙이 더 자주 바뀌고, '빼고 모두' 같은 거꾸로 규칙이 섞인다 */
    private val table = listOf(
        P(30_000, 1600, 2800, 0.7f, RuleSet.GOLD), P(30_000, 1550, 2700, 0.68f, RuleSet.GOLD),
        P(30_000, 1500, 2600, 0.65f, RuleSet.GOLD), P(30_000, 1450, 2500, 0.6f, RuleSet.GOLD),
        P(30_000, 1450, 2500, 0.6f, RuleSet.ONLY2), P(30_000, 1400, 2400, 0.55f, RuleSet.ONLY2),
        P(32_000, 1400, 2400, 0.55f, RuleSet.ONLY3), P(32_000, 1350, 2300, 0.55f, RuleSet.GOLD_AND),
        P(32_000, 1300, 2200, 0.5f, RuleSet.GOLD_AND), P(32_000, 1300, 2200, 0.5f, RuleSet.NOT_BURNT),
        P(35_000, 1250, 2150, 0.5f, RuleSet.SW1), P(35_000, 1250, 2100, 0.5f, RuleSet.SW1),
        P(35_000, 1200, 2050, 0.5f, RuleSet.SW2), P(36_000, 1200, 2000, 0.5f, RuleSet.SW2),
        P(38_000, 1150, 1950, 0.5f, RuleSet.SW3), P(38_000, 1100, 1900, 0.48f, RuleSet.SW3),
        P(40_000, 1100, 1850, 0.45f, RuleSet.SW4), P(40_000, 1050, 1800, 0.45f, RuleSet.SW4),
        P(40_000, 1050, 1750, 0.45f, RuleSet.SW5), P(42_000, 1000, 1700, 0.45f, RuleSet.SW5),
        P(45_000, 1000, 1650, 0.45f, RuleSet.SW6), P(45_000, 950, 1600, 0.42f, RuleSet.SW6),
        P(45_000, 950, 1550, 0.4f, RuleSet.SW6), P(48_000, 950, 1550, 0.42f, RuleSet.SW7),
        P(48_000, 900, 1500, 0.4f, RuleSet.SW7), P(50_000, 900, 1450, 0.4f, RuleSet.SW7),
        P(50_000, 880, 1450, 0.4f, RuleSet.SW8), P(52_000, 850, 1400, 0.4f, RuleSet.SW8),
        P(55_000, 820, 1350, 0.4f, RuleSet.SW8), P(55_000, 800, 1300, 0.38f, RuleSet.SW8),
    )

    fun make(level: Int, rnd: Random, owned: List<Filling>, slow: Boolean = false): PackTask {
        val two = owned.take(2).ifEmpty { listOf(Filling.RED_BEAN, Filling.CUSTARD) }
        val three = owned.take(3).let { if (it.size < 3) two else it }
        val pick = two.random(rnd)
        val other = two.first { it != pick }
        val (dur, spawn, life, ratio, set) = table.at(level)
        val k = if (slow) 1.3f else 1f
        val total = (dur * k).toLong()
        fun at(frac: Float) = (total * frac).toLong()
        val rules: List<Pair<Long, PackRule>> = when (set) {
            RuleSet.GOLD -> listOf(0L to golden())
            RuleSet.ONLY2 -> listOf(0L to only(pick))
            RuleSet.ONLY3 -> listOf(0L to only(three.random(rnd)))
            RuleSet.GOLD_AND -> listOf(0L to goldenAnd(pick))
            RuleSet.NOT_BURNT -> listOf(0L to allBut(Bakedness.BURNT))
            RuleSet.SW1 -> listOf(0L to golden(), at(0.5f) to only(pick))
            RuleSet.SW2 -> listOf(0L to only(pick), at(0.5f) to only(other))
            RuleSet.SW3 -> listOf(0L to goldenAnd(pick), at(0.5f) to only(other))
            RuleSet.SW4 -> listOf(0L to golden(), at(0.34f) to only(pick), at(0.67f) to only(other))
            RuleSet.SW5 -> listOf(0L to allBut(Bakedness.BURNT), at(0.34f) to only(pick), at(0.67f) to goldenAnd(other))
            RuleSet.SW6 -> listOf(0L to goldenAnd(pick), at(0.25f) to allButFilling(pick), at(0.5f) to allBut(Bakedness.RAW), at(0.75f) to only(other))
            RuleSet.SW7 -> listOf(0L to golden(), at(0.2f) to allButFilling(pick), at(0.4f) to only(other), at(0.6f) to allBut(Bakedness.RAW), at(0.8f) to goldenAnd(pick))
            RuleSet.SW8 -> listOf(0L to only(pick), at(0.17f) to allBut(Bakedness.BURNT), at(0.34f) to goldenAnd(other), at(0.5f) to allButFilling(other),
                at(0.67f) to only(other), at(0.84f) to allBut(Bakedness.RAW))
        }
        val fillings = when (set) { RuleSet.GOLD, RuleSet.ONLY2, RuleSet.GOLD_AND -> two; else -> three }
        val bakes = when (set) { RuleSet.ONLY2, RuleSet.ONLY3 -> listOf(Bakedness.GOLDEN); else -> Bakedness.entries }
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

// ═══ 7. 마음속 시계: 뚜껑을 덮고 속으로 세어 알맞을 때 꺼내기 (시간 감각·참기·자기 점검) ═══
/** SEE: 숫자와 똑딱 소리를 끝까지 · FADE: 처음 몇 초만 보이고 나머지는 속으로 · HIDDEN: 처음부터 속으로 */
enum class TimerMode { SEE, FADE, HIDDEN }

/** 한 번 굽기: 몇 초에 꺼내야 하는지, 몇 초까지 보여 주는지, 손님이 말을 거는 때(초) */
data class TimerRound(val seconds: Int, val mode: TimerMode, val visible: Int, val distractAt: Float?)

data class TimerTask(val rounds: List<TimerRound>, val slow: Boolean) {
    /** 뚜껑을 열기 전에 '내 느낌'을 묻는다 (보면서 세는 단계는 묻지 않는다) */
    fun askFeel(r: TimerRound) = r.mode != TimerMode.SEE
}

/** 꺼낸 뒤의 내 느낌 / 실제 결과 */
enum class Feel(val label: String, val short: String) {
    EARLY("일찍 꺼낸 것 같아요", "일찍"), RIGHT("딱 맞은 것 같아요", "딱 맞게"), LATE("늦게 꺼낸 것 같아요", "늦게"),
}

/** 세 번 굽고 본 나의 버릇 */
enum class Tendency { ACCURATE, EARLY, LATE, MIXED }

object Timer {
    const val ROUNDS = 3

    private data class T(val secs: List<Int>, val mode: TimerMode, val visible: Int, val distract: Boolean)

    private val S = TimerMode.SEE; private val F = TimerMode.FADE; private val H = TimerMode.HIDDEN

    /** 30단계: 보며 세기(5→10초) → 처음만 보기 → 끝까지 속으로 5→45초, 손님이 말 걸기 */
    private val table = listOf(
        T(listOf(5), S, 5, false), T(listOf(6), S, 6, false), T(listOf(8), S, 8, false), T(listOf(10), S, 10, false),
        T(listOf(5), F, 3, false), T(listOf(6), F, 3, false), T(listOf(8), F, 4, false), T(listOf(8), F, 3, false),
        T(listOf(10), F, 5, false), T(listOf(10), F, 3, false), T(listOf(12), F, 4, false), T(listOf(12), F, 2, false),
        T(listOf(5), H, 0, false), T(listOf(6), H, 0, false), T(listOf(8), H, 0, false), T(listOf(10), H, 0, false),
        T(listOf(5, 8, 10), H, 0, false), T(listOf(12), H, 0, false), T(listOf(8, 10, 12), H, 0, false), T(listOf(10, 12, 15), H, 0, true),
        T(listOf(15), H, 0, false), T(listOf(12, 15, 18), H, 0, true), T(listOf(15, 18, 20), H, 0, false), T(listOf(20), H, 0, true),
        T(listOf(15, 20, 25), H, 0, false), T(listOf(20, 25, 30), H, 0, true), T(listOf(25), H, 0, true), T(listOf(20, 25, 30), H, 0, true),
        T(listOf(25, 30, 35), H, 0, true), T(listOf(30, 40, 45), H, 0, true),
    )

    fun make(level: Int, rnd: Random, slow: Boolean = false): TimerTask {
        val t = table.at(level)
        // 같은 시간을 세 번 (앞에서 받은 느낌으로 고쳐 볼 수 있게), 높은 단계는 시간이 바뀐다
        val secs = if (t.secs.size == 1) List(ROUNDS) { t.secs[0] } else t.secs.shuffled(rnd)
        return TimerTask(secs.map { s ->
            TimerRound(s, t.mode, t.visible.coerceAtMost(s), if (t.distract) s * (0.3f + rnd.nextFloat() * 0.35f) else null)
        }, slow)
    }

    /** '딱 좋아요' 범위 (초): 짧은 시간은 0.6초, 길면 12% */
    fun good(target: Int, slow: Boolean = false) = maxOf(0.6f, target * 0.12f) * (if (slow) 1.3f else 1f)

    /** '조금 아쉬워요' 범위 (초) */
    fun ok(target: Int, slow: Boolean = false) = maxOf(1.2f, target * 0.25f) * (if (slow) 1.3f else 1f)

    /** 3: 딱 좋아요 · 2: 조금 일찍/늦게 · 1: 많이 일찍/늦게 */
    fun grade(target: Int, tap: Float, slow: Boolean = false): Int {
        val e = abs(tap - target)
        return when { e <= good(target, slow) -> 3; e <= ok(target, slow) -> 2; else -> 1 }
    }

    fun feel(target: Int, tap: Float, slow: Boolean = false): Feel = when {
        tap < target - good(target, slow) -> Feel.EARLY
        tap > target + good(target, slow) -> Feel.LATE
        else -> Feel.RIGHT
    }

    /** 뚜껑을 열면 보이는 빵 색: 일찍 꺼내면 허옇고, 늦으면 갈색·탄 색 (굽기 놀이와 같은 색) */
    fun doneness(target: Int, tap: Float, slow: Boolean = false): Float {
        val e = tap - target
        val g = good(target, slow); val o = ok(target, slow)
        val a = abs(e)
        val k = if (a <= g) a / g * 0.22f else 0.22f + (a - g) / (o - g) * 0.33f
        return if (e < 0) (1f - k).coerceAtLeast(0.15f) else (1f + k * 1.1f).coerceAtMost(2f)
    }

    fun label(target: Int, tap: Float, slow: Boolean = false): String {
        val gr = grade(target, tap, slow)
        val early = tap < target
        return when {
            gr == 3 -> "노릇노릇 딱 좋아요!"
            gr == 2 && early -> "조금 덜 익었어요."
            gr == 2 -> "조금 많이 익었어요."
            early -> "덜 익었어요."
            else -> "앗, 탔어요!"
        }
    }

    /** 세 판 중 별: 판마다 받은 점수의 평균 */
    fun stars(grades: List<Int>): Int = if (grades.isEmpty()) 1 else grades.average().roundToInt().coerceIn(1, 3)

    /** 빨리 세는 버릇 / 늦게 세는 버릇 (두 번 넘게 같은 쪽으로 벗어나면) */
    fun tendency(targets: List<Int>, taps: List<Float>, slow: Boolean = false): Tendency {
        val feels = targets.indices.map { feel(targets[it], taps[it], slow) }
        val early = feels.count { it == Feel.EARLY }; val late = feels.count { it == Feel.LATE }
        val half = (feels.size + 1) / 2
        return when {
            early == 0 && late == 0 -> Tendency.ACCURATE
            early >= half && late == 0 -> Tendency.EARLY
            late >= half && early == 0 -> Tendency.LATE
            early > 0 && late > 0 -> Tendency.MIXED
            else -> Tendency.ACCURATE
        }
    }

    fun tendencyText(t: Tendency): String = when (t) {
        Tendency.ACCURATE -> "속으로 세는 시계가 아주 정확해요!"
        Tendency.EARLY -> "조금 빨리 세는 편이에요. '붕어빵 하나, 붕어빵 둘…' 하고 천천히 세어 봐요."
        Tendency.LATE -> "조금 늦게 세는 편이에요. 숫자를 놓치지 않게 또박또박 세어 봐요."
        Tendency.MIXED -> "빠를 때도 늦을 때도 있어요. 늘 같은 빠르기로 '붕어빵 하나, 붕어빵 둘…' 세어 봐요."
    }
}

// ═══ 8. 다음 손님 맞히기: 줄의 규칙을 찾아 다음을 예측하기 (규칙 찾기·귀납 추론) ═══
/** 줄에 선 한 칸: 손님(동물) · 붕어빵 맛 · 산 개수 중 하나나 둘 */
data class PItem(val animal: Animal? = null, val filling: Filling? = null, val count: Int = 0)

/** REPEAT: 되풀이 · COUNT: 개수가 일정하게 늘거나 줄기 · GROW: 점점 늘어나는 되풀이 · TWO_*: 두 가지가 따로 바뀜 */
enum class PKind { REPEAT, COUNT, GROW, TWO_COUNT, TWO_CYCLE }

data class PatternTask(
    val kind: PKind,
    /** 정답까지 들어 있는 줄 (ask 자리는 '?'로 가려 보인다) */
    val seq: List<PItem>,
    val ask: Int,
    val options: List<PItem>,
    /** 도움말 묶음: 줄을 앞에서부터 이 길이씩 묶어 보여 준다 (없으면 빈 목록) */
    val chunks: List<Int>,
    /** COUNT: 한 칸마다 늘어나는 수 */
    val step: Int,
    val question: String,
    val rule: String,
) {
    val answer: PItem get() = seq[ask]
    val middle: Boolean get() = ask < seq.lastIndex
}

object Pattern {
    const val ROUNDS = 4
    const val MAX_COUNT = 15

    private val AB = listOf(0, 1); private val AABB = listOf(0, 0, 1, 1); private val ABC = listOf(0, 1, 2)
    private val AAB = listOf(0, 0, 1); private val ABB = listOf(0, 1, 1); private val ABCD = listOf(0, 1, 2, 3)
    private val AABBCC = listOf(0, 0, 1, 1, 2, 2)
    private val ABAC = listOf(0, 1, 0, 2); private val AABC = listOf(0, 0, 1, 2); private val ABCB = listOf(0, 1, 2, 1)

    private data class G(val kind: PKind, val unit: List<Int> = emptyList(), val step: Int = 0, val middle: Boolean = false)
    private fun r(u: List<Int>, mid: Boolean = false) = G(PKind.REPEAT, u, middle = mid)
    private fun c(step: Int, mid: Boolean = false) = G(PKind.COUNT, step = step, middle = mid)

    /** (이 단계의 새 규칙들, 익숙한 규칙들, 고를 수 있는 답 수, 손님 그림만) */
    private data class L(val main: List<G>, val warm: List<G>, val options: Int, val animalsOnly: Boolean = false)

    private val TC = G(PKind.TWO_COUNT); private val GR = G(PKind.GROW)
    private val CY = G(PKind.TWO_CYCLE); private val CYm = G(PKind.TWO_CYCLE, middle = true)
    private val HARD = listOf(CYm, c(3, true), c(-2, true), GR, r(ABCB, true), r(ABAC, true), TC, r(AABBCC, true))

    /** 30단계: 둘이 번갈아 → 셋·넷 묶음 → 수가 늘고 줄기 → 두 규칙이 함께 → 가운데 빈칸·모든 규칙 섞기 */
    private val table = listOf(
        L(listOf(r(AB)), listOf(r(AB)), 2, true),
        L(listOf(r(AB)), listOf(r(AB)), 3, true),
        L(listOf(r(AB), r(AABB)), listOf(r(AB)), 3, true),
        L(listOf(r(AABB)), listOf(r(AB)), 3),
        L(listOf(r(ABC)), listOf(r(AB), r(AABB)), 3),
        L(listOf(r(AAB), r(ABB)), listOf(r(ABC), r(AABB)), 3),
        L(listOf(c(1)), listOf(r(AAB), r(ABB), r(ABC)), 3),
        L(listOf(r(AB, true), r(AABB, true)), listOf(c(1)), 3),
        L(listOf(r(ABC, true), r(AAB, true)), listOf(c(1), r(AB, true)), 3),
        L(listOf(c(2)), listOf(c(1, true), r(ABB, true)), 3),
        L(listOf(c(2), c(1, true)), listOf(r(ABB, true), r(ABC, true)), 4),
        L(listOf(r(ABCD), r(AABBCC)), listOf(c(2), r(ABC, true)), 4),
        L(listOf(c(2, true), r(ABCD, true)), listOf(r(AABBCC), c(1, true)), 4),
        L(listOf(TC), listOf(r(ABCD, true), r(AABBCC), c(2, true)), 4),
        L(listOf(r(ABAC), r(AABC)), listOf(TC, r(ABCD)), 4),
        L(listOf(GR), listOf(TC, c(2, true), r(AABBCC, true)), 4),
        L(listOf(c(-1)), listOf(GR, r(ABAC, true)), 4),
        L(listOf(c(-1, true), c(-2)), listOf(GR, TC), 4),
        L(listOf(c(3)), listOf(c(-2), r(AABC, true)), 4),
        L(listOf(r(ABCB), r(ABAC, true)), listOf(c(3), c(-1, true), GR), 4),
        L(listOf(CY), listOf(c(-2, true), c(3, true), GR), 4),
        L(listOf(CY, CYm), listOf(c(-2, true), c(3, true), GR), 4),
        L(listOf(r(ABCB, true), r(AABC, true), r(AABBCC, true)), listOf(CY, TC), 4),
        L(listOf(c(3, true), c(-2, true), CYm), listOf(GR, r(ABCD, true)), 4),
        L(HARD.take(4), HARD.drop(4), 4),
        L(HARD.drop(4), HARD.take(4), 4),
        L(listOf(CYm, TC, GR), HARD, 4),
        L(listOf(CYm, c(3, true), r(ABCB, true)), HARD, 4),
        L(HARD, HARD, 4),
        L(listOf(CYm, c(-2, true), r(ABAC, true), TC), HARD, 4),
    )

    /** 한 판 = 네 문제: 익숙한 것으로 몸풀기 → 새 규칙 → 섞어서 → 새 규칙 */
    fun make(level: Int, rnd: Random, exclude: Animal? = null): List<PatternTask> {
        val l = table.at(level)
        val gens = listOf(l.warm.random(rnd), l.main.random(rnd), (l.main + l.warm).random(rnd), l.main.random(rnd))
        val out = ArrayList<PatternTask>()
        for (g in gens) {
            // 바로 앞 문제와 똑같은 줄은 피한다
            val animalsOnly = l.animalsOnly
            var t = one(g, l.options, rnd, exclude, animalsOnly)
            repeat(5) { if (out.lastOrNull()?.seq == t.seq) t = one(g, l.options, rnd, exclude, animalsOnly) }
            out += t
        }
        return out
    }

    private val fillings = listOf(Filling.RED_BEAN, Filling.CUSTARD, Filling.SWEET_POTATO, Filling.CHOCO, Filling.CHEESE, Filling.MATCHA)

    /** 생김새가 비슷한 동물 무리: 한 줄에는 서로 다른 무리에서 먼저 고른다 (그림이 헷갈려서 틀리지 않게) */
    private val looks = listOf(
        listOf(Animal.DOG, Animal.BEAR, Animal.HAMSTER), listOf(Animal.CAT, Animal.FOX),
        listOf(Animal.PANDA, Animal.PENGUIN), listOf(Animal.RABBIT, Animal.PIG, Animal.CHICK),
    )

    private fun animals(rnd: Random, exclude: Animal?): List<Animal> {
        val groups = looks.map { g -> g.filter { it != exclude }.shuffled(rnd) }.filter { it.isNotEmpty() }.shuffled(rnd)
        val first = groups.map { it.first() }
        return first + groups.flatMap { it.drop(1) }.shuffled(rnd)
    }

    private fun name(p: PItem): String = p.animal?.label ?: p.filling?.label ?: "${p.count}개"

    private fun one(g: G, nOpt: Int, rnd: Random, exclude: Animal?, animalsOnly: Boolean): PatternTask {
        // 되풀이 줄은 손님(동물)일 때가 많고, 가끔 붕어빵 맛 (처음 두 단계는 손님만)
        val syms: List<PItem> = if (animalsOnly || rnd.nextInt(3) != 0) animals(rnd, exclude).take(6).map { PItem(animal = it) }
            else fillings.shuffled(rnd).map { PItem(filling = it) }
        val byAnimal = syms[0].animal != null
        fun ask(n: Int, unit: Int) = if (g.middle) rnd.nextInt(unit.coerceAtMost(n - 2), n - 1) else n - 1
        fun opts(answer: PItem, pool: List<PItem>): List<PItem> = (listOf(answer) + pool.filter { it != answer }.distinct().take(nOpt - 1)).shuffled(rnd)
        return when (g.kind) {
            PKind.REPEAT -> {
                val u = g.unit
                // 묶음이 적어도 한 번 넘게 보이게, 정답이 늘 같은 자리에 오지 않게
                val n = if (u.size >= 4) rnd.nextInt(8, 11) else 2 * u.size + rnd.nextInt(u.size) + 1
                val seq = List(n) { syms[u[it % u.size]] }
                val a = ask(n, u.size)
                val used = u.distinct().map { syms[it] }
                val rule = when (u) {
                    AB -> "${name(used[0])}, ${iGa(name(used[1]))} 번갈아 ${if (byAnimal) "와요" else "나와요"}."
                    AABB -> "${name(used[0])} 둘, ${name(used[1])} 둘씩 번갈아 ${if (byAnimal) "와요" else "나와요"}."
                    else -> "'${u.joinToString(", ") { name(syms[it]) }}' 차례가 되풀이돼요."
                }
                PatternTask(g.kind, seq, a, opts(seq[a], used + syms.drop(used.size)), List((n + u.size - 1) / u.size) { u.size }, 0,
                    question(byAnimal, a < n - 1), rule)
            }
            PKind.COUNT -> {
                val d = g.step
                val s = when (d) { 1 -> rnd.nextInt(1, 4); 2 -> rnd.nextInt(1, 4); 3 -> rnd.nextInt(1, 3); -1 -> rnd.nextInt(5, 9); else -> rnd.nextInt(9, 13) }
                val n = 5
                val seq = List(n) { PItem(count = s + d * it) }
                val a = ask(n, 2)
                val ans = seq[a].count
                val pool = listOf(ans - 1, ans + 1, ans + d, ans - d, ans + 2, ans - 2, ans + 3, ans - 3).distinct().filter { it in 1..MAX_COUNT && it != ans }
                val rule = if (d > 0) "손님마다 붕어빵을 ${d}개씩 더 많이 사요." else "손님마다 붕어빵을 ${-d}개씩 더 적게 사요."
                PatternTask(g.kind, seq, a, opts(seq[a], pool.map { PItem(count = it) }), emptyList(), d,
                    if (a < n - 1) "빈칸 손님은 붕어빵을 몇 개 샀을까요?" else "다음 손님은 붕어빵을 몇 개 살까요?", rule)
            }
            PKind.GROW -> {
                // A B / A A B / A A A B / A A A A B
                val A = syms[0]; val B = syms[1]
                val full = (1..4).flatMap { k -> List(k) { A } + B }
                val n = listOf(9, 12, 14).random(rnd)
                val seq = full.take(n)
                val rule = "${iGa(name(A))} 1번, 2번, 3번… 하나씩 늘어나고, 그 사이마다 ${iGa(name(B))} 한 번 ${if (byAnimal) "와요" else "나와요"}."
                PatternTask(g.kind, seq, n - 1, opts(seq[n - 1], syms), listOf(2, 3, 4, 5), 0, question(byAnimal, false), rule)
            }
            PKind.TWO_COUNT -> {
                val an = animals(rnd, exclude).take(2)
                val s = rnd.nextInt(1, 4)
                val n = rnd.nextInt(5, 7)
                val seq = List(n) { PItem(animal = an[it % 2], count = s + it) }
                val ans = seq[n - 1]
                val other = an.first { it != ans.animal }
                val wrongC = if (rnd.nextBoolean() || ans.count <= 1) ans.count + 1 else ans.count - 1
                val options = listOf(ans, PItem(other, count = ans.count), PItem(ans.animal, count = wrongC), PItem(other, count = wrongC))
                PatternTask(g.kind, seq, n - 1, options.take(nOpt).shuffled(rnd), List((n + 1) / 2) { 2 }, 1,
                    "다음 손님은 누구이고, 붕어빵을 몇 개 살까요?",
                    "${an[0].label}, ${iGa(an[1].label)} 번갈아 오고, 붕어빵은 1개씩 더 많이 사요.")
            }
            PKind.TWO_CYCLE -> {
                val an = animals(rnd, exclude).take(2)
                val fl = fillings.take(4).shuffled(rnd).take(3)
                val n = rnd.nextInt(7, 10)
                val seq = List(n) { PItem(animal = an[it % 2], filling = fl[it % 3]) }
                val a = ask(n, 3)
                val ans = seq[a]
                val other = an.first { it != ans.animal }
                val wrongF = fl.filter { it != ans.filling }.random(rnd)
                val options = listOf(ans, PItem(other, ans.filling), PItem(ans.animal, wrongF), PItem(other, wrongF))
                PatternTask(g.kind, seq, a, options.take(nOpt).shuffled(rnd), emptyList(), 0,
                    if (a < n - 1) "빈칸 손님은 누구이고, 무슨 맛을 샀을까요?" else "다음 손님은 누구이고, 무슨 맛을 살까요?",
                    "손님은 '${an[0].label}, ${an[1].label}' 차례로, 붕어빵 맛은 '${fl.joinToString(", ") { it.label }}' 차례로 돌아요.")
            }
        }.also { check(it.answer in it.options) }
    }

    private fun question(byAnimal: Boolean, middle: Boolean) = when {
        byAnimal && middle -> "빈칸에는 어떤 손님이 왔을까요?"
        byAnimal -> "다음에는 어떤 손님이 올까요?"
        middle -> "빈칸에는 무슨 맛 붕어빵이 있을까요?"
        else -> "다음에는 무슨 맛 붕어빵이 나올까요?"
    }

    /** 처음에 맞히면 1, 도움말 보고 다시 해서 맞히면 반 */
    fun stars(firstTry: Int, retried: Int): Int {
        val score = firstTry + retried * 0.5f
        return when { firstTry >= ROUNDS -> 3; score >= 2.5f -> 2; else -> 1 }
    }
}

// ═══ 9. 손님 마음: 표정·하는 말·물건·통화로 마음을 짐작하고 알맞게 말하기 (사회 인지·상황에 맞는 말) ═══
/** 손님 마음. generic: 그 마음의 손님에게 어울리는 말 · thanks: 알맞은 말을 들은 손님의 대답 */
enum class Feeling(val label: String, val adn: String, val generic: String, val thanks: String) {
    HAPPY("기뻐요", "기쁜", "와, 좋은 일 있었나 봐요! 정말 잘됐어요!", "고마워요! 더 신나요!"),
    SAD("슬퍼요", "슬픈", "속상했겠어요. 따뜻한 붕어빵 먹고 힘내요.", "고마워요. 조금 힘이 나요."),
    ANGRY("화나요", "화난", "기분이 많이 상했군요. 미안해요, 바로 도와줄게요.", "알아줘서 고마워요. 마음이 좀 풀렸어요."),
    WORRIED("걱정돼요", "걱정하는", "걱정되죠? 천천히 해요. 내가 도와줄게요.", "고마워요. 마음이 놓여요."),
    HURRY("급해요", "급한", "바쁘죠? 얼른 담아 줄게요!", "고마워요! 덕분에 안 늦겠어요!"),
    SICK("아파요", "아픈", "몸이 안 좋군요. 따뜻하게 먹고 푹 쉬어요.", "고마워요. 푹 쉴게요."),
}

/** 마음을 알려 주는 단서 */
enum class Channel(val label: String) { FACE("표정"), SAYS("하는 말"), CALL("통화 내용"), PROP("물건·모습") }

/** 손님이 들거나 쓴 것 */
enum class Prop(val label: String) {
    NONE(""), TROPHY("트로피"), GIFT("선물 상자"), MASK("마스크"), UMBRELLA("뒤집힌 우산"), ICECREAM("떨어진 아이스크림"),
    BANDAGE("반창고"), CLOCK("시계"), PAPER("100점 시험지"), BALLOON("풍선"),
}

/**
 * 손님 한 명의 상황. face: 얼굴에 보이는 마음 (null이면 무표정, 마음과 다를 수도 있다)
 * keys: 진짜 마음을 알려 주는 단서 · alsoOk: 그렇게 볼 수도 있는 마음 (틀린 것으로 치지 않는다)
 */
data class MindScene(
    val tier: Int,
    val feeling: Feeling,
    val face: Feeling?,
    val says: String? = null,
    val call: String? = null,
    val prop: Prop = Prop.NONE,
    val keys: Set<Channel>,
    val good: String,
    val why: String,
    val alsoOk: Set<Feeling> = emptySet(),
) {
    val channels: List<Channel> get() = listOfNotNull(Channel.FACE, Channel.SAYS.takeIf { says != null }, Channel.CALL.takeIf { call != null }, Channel.PROP.takeIf { prop != Prop.NONE })
}

data class MindOption(val text: String, val ok: Boolean, val why: String)

data class MindTask(
    val scene: MindScene,
    val animal: Animal,
    val feelOptions: List<Feeling>,
    /** '무엇을 보고 알았어요?' (단서가 여럿이고 그중 헷갈리는 것이 있을 때) */
    val clueOptions: List<Channel>?,
    val sayOptions: List<MindOption>,
)

object Mind {
    const val ROUNDS = 3

    private val H = Feeling.HAPPY; private val S = Feeling.SAD; private val A = Feeling.ANGRY
    private val W = Feeling.WORRIED; private val U = Feeling.HURRY; private val K = Feeling.SICK
    private val FACE = setOf(Channel.FACE); private val SAYS = setOf(Channel.SAYS); private val CALL = setOf(Channel.CALL); private val PROP = setOf(Channel.PROP)

    /** 1: 표정만 (기쁨·슬픔) · 2: 표정만 (여러 마음) · 3: 하는 말·물건 · 4: 통화 · 5: 표정과 속마음이 다름 */
    val scenes: List<MindScene> = listOf(
        MindScene(1, H, H, keys = FACE, good = "어서 와요! 기분 좋아 보여요. 좋은 일 있었어요?", why = "손님이 활짝 웃고 있어요. 웃는 손님에게는 밝게 맞장구쳐요."),
        MindScene(1, H, H, keys = FACE, good = "안녕하세요! 오늘 얼굴이 아주 밝아요!", why = "눈이 웃고 입꼬리가 올라갔어요. 기쁜 마음이에요."),
        MindScene(1, S, S, keys = FACE, good = "어서 와요. 기운이 없어 보여요. 무슨 일 있었어요?", why = "입꼬리가 내려가고 눈물이 났어요. 슬픈 손님에게는 다정하게 물어봐요."),
        MindScene(1, S, S, keys = FACE, good = "어서 와요. 속상한 일 있었어요? 따뜻한 붕어빵 먹고 힘내요.", why = "눈물이 나고 입이 축 처졌어요. 슬픈 마음이에요."),

        MindScene(2, A, A, keys = FACE, good = "어서 와요. 화난 일 있었어요? 천천히 말해 줘요.", why = "눈썹이 치켜 올라가고 얼굴이 빨개요. 화난 손님에게는 차분하게 말해요."),
        MindScene(2, A, A, keys = FACE, good = "어서 와요. 무슨 일 있었어요? 내가 들어 줄게요.", why = "눈썹이 V자이고 입을 앙 다물었어요. 화난 마음이에요."),
        MindScene(2, W, W, keys = FACE, good = "어서 와요. 걱정 있어요? 내가 도와줄 일이 있을까요?", why = "눈썹이 축 내려가고 진땀이 나요. 걱정하는 손님에게는 도움을 건네요.", alsoOk = setOf(S)),
        MindScene(2, W, W, keys = FACE, good = "어서 와요. 걱정되는 일 있어요? 천천히 말해 줘요.", why = "입이 꼬불꼬불하고 땀이 났어요. 걱정하는 마음이에요.", alsoOk = setOf(S)),
        MindScene(2, U, U, keys = FACE, good = "어서 와요! 바쁘죠? 얼른 담아 줄게요.", why = "땀을 흘리며 헐레벌떡 왔어요. 급한 손님에게는 빨리 해 준다고 말해요."),
        MindScene(2, U, U, keys = FACE, good = "헐레벌떡 왔네요! 금방 담아 줄게요.", why = "눈이 동그랗고 입을 벌린 채 뛰어왔어요. 급한 마음이에요."),
        MindScene(2, K, K, keys = FACE, good = "어서 와요. 아파 보여요. 따뜻하게 먹고 푹 쉬어요.", why = "얼굴이 빨갛고 열이 나 보여요. 아픈 손님에게는 몸조심하라고 말해요."),
        MindScene(2, K, K, keys = FACE, good = "많이 아파 보여요. 얼른 집에 가서 쉬어요.", why = "눈에 힘이 없고 볼이 빨개요. 몸이 아픈 거예요."),

        MindScene(3, H, null, says = "오늘 학교에서 칭찬 스티커를 받았어요!", keys = SAYS, good = "칭찬 스티커를 받았어요? 정말 멋져요!", why = "손님이 한 말에 기쁜 일이 들어 있어요."),
        MindScene(3, S, null, says = "아끼던 연필이 부러졌어요…", keys = SAYS, good = "아끼던 거라 많이 속상하겠어요.", why = "아끼던 물건이 부러지면 슬퍼요."),
        MindScene(3, W, null, says = "내일 발표가 있는데 너무 떨려요.", keys = SAYS, good = "떨리죠? 연습한 만큼 잘할 거예요!", why = "'떨려요'는 걱정하는 마음이에요. 응원해 주면 힘이 나요."),
        MindScene(3, K, null, says = "콜록콜록… 목이 아파요.", keys = SAYS, good = "감기에 걸렸군요. 따뜻할 때 먹고 푹 쉬어요.", why = "기침을 하고 목이 아프대요. 몸이 아파요."),
        MindScene(3, U, null, says = "학원 버스가 곧 와요! 빨리 주세요!", keys = SAYS, good = "알겠어요! 얼른 담아 줄게요.", why = "'곧', '빨리'라는 말에서 급한 마음이 보여요."),
        MindScene(3, A, null, says = "줄을 섰는데 누가 새치기했어요!", keys = SAYS, good = "기분 나빴겠어요. 순서대로 바로 줄게요.", why = "새치기를 당하면 화가 나요. 마음을 알아주고 차분하게 말해요."),
        MindScene(3, H, null, says = "오늘 내 생일이에요!", keys = SAYS, good = "생일 축하해요! 제일 맛있는 붕어빵으로 골라 줄게요.", why = "생일은 기쁜 날이에요. 축하해 주면 더 기뻐요."),
        MindScene(3, H, null, says = "붕어빵 주세요.", prop = Prop.TROPHY, keys = PROP, good = "우와, 트로피네요! 상 받았어요? 축하해요!", why = "손에 든 트로피를 보면 기쁜 일이 있었던 걸 알 수 있어요."),
        MindScene(3, S, null, prop = Prop.ICECREAM, keys = PROP, good = "아이스크림을 떨어뜨렸군요. 속상하겠어요.", why = "땅에 떨어진 아이스크림을 보면 속상한 마음을 알 수 있어요."),
        MindScene(3, K, K, prop = Prop.MASK, keys = FACE + PROP, good = "마스크를 썼네요. 감기 조심하고 따뜻하게 먹어요.", why = "마스크를 쓰고 얼굴이 빨개요. 몸이 아픈 거예요."),
        MindScene(3, S, null, prop = Prop.UMBRELLA, keys = PROP, good = "우산이 뒤집혔네요. 비를 맞아서 속상했겠어요.", why = "뒤집힌 우산을 보면 비를 맞아 속상했을 거예요."),
        MindScene(3, H, null, says = "붕어빵 두 개 주세요.", prop = Prop.GIFT, keys = PROP, good = "선물 상자네요! 좋은 날인가 봐요!", why = "예쁜 선물을 들고 있으면 기쁜 날이에요."),
        MindScene(3, H, null, says = "붕어빵 주세요.", prop = Prop.PAPER, keys = PROP, good = "100점이네요! 열심히 공부했군요. 축하해요!", why = "100점 시험지를 들고 있어요. 기쁜 일이에요."),
        MindScene(3, K, null, says = "아야… 넘어졌어요.", prop = Prop.BANDAGE, keys = SAYS + PROP, good = "다쳤군요. 많이 아팠겠어요. 조심히 가요.", why = "반창고를 붙이고 넘어졌대요. 아픈 마음을 알아줘요.", alsoOk = setOf(S)),
        MindScene(3, U, null, prop = Prop.CLOCK, keys = PROP, good = "시간이 없군요! 얼른 담아 줄게요.", why = "시계 생각을 하며 서두르고 있어요. 급한 마음이에요.", alsoOk = setOf(W)),
        MindScene(3, H, null, prop = Prop.BALLOON, keys = PROP, good = "풍선이 예뻐요! 신나는 날인가 봐요!", why = "알록달록 풍선을 들고 있어요. 즐거운 날이에요."),

        MindScene(4, U, null, call = "응, 엄마! 버스를 놓쳤어. 금방 갈게!", keys = CALL, good = "바쁘죠? 얼른 담아 줄게요!", why = "통화를 들어 보니 버스를 놓쳐서 서두르고 있어요."),
        MindScene(4, W, null, call = "강아지가 없어졌다고? 지금 찾으러 갈게…", keys = CALL, good = "강아지가 없어졌어요? 걱정되겠어요. 꼭 찾길 바라요.", why = "강아지가 없어져서 걱정하고 있어요.", alsoOk = setOf(S, U)),
        MindScene(4, H, null, call = "정말? 내가 반장이 됐다고? 야호!", keys = CALL, good = "반장이 됐어요? 축하해요!", why = "통화에서 반장이 된 기쁜 소식을 들었어요."),
        MindScene(4, S, null, call = "응… 할머니 댁에 못 가게 됐어. 많이 보고 싶었는데…", keys = CALL, good = "할머니를 못 봐서 서운하겠어요.", why = "보고 싶은 할머니를 못 만나서 슬퍼요."),
        MindScene(4, K, null, call = "엄마, 나 열이 나서 일찍 왔어…", keys = CALL, good = "열이 나요? 얼른 집에 가서 쉬어요.", why = "열이 난대요. 몸이 아픈 손님이에요."),
        MindScene(4, A, null, call = "또 늦는다고? 한 시간이나 기다렸잖아!", keys = CALL, good = "오래 기다려서 화가 났군요. 붕어빵은 바로 줄게요.", why = "한 시간이나 기다려서 화가 났어요. 기다리지 않게 해 주면 좋아요."),
        MindScene(4, W, null, call = "열쇠를 잃어버렸어. 집에 못 들어가면 어떡하지…", keys = CALL, good = "열쇠를 잃어버렸어요? 걱정되죠. 같이 찾아볼까요?", why = "'어떡하지'는 걱정하는 마음이에요. 도와주겠다고 말해요.", alsoOk = setOf(S)),
        MindScene(4, U, null, says = "붕어빵 두 개요!", call = "벌써 시작했어? 알았어, 뛰어갈게!", keys = CALL, good = "얼른 가 봐요! 빨리 담아 줄게요.", why = "통화를 들어 보니 벌써 시작해서 뛰어가야 해요."),
        MindScene(4, H, null, call = "할머니! 내일 우리 집에 오신다고요? 신난다!", keys = CALL, good = "할머니가 오시는군요! 정말 좋겠어요!", why = "보고 싶은 할머니가 오신대요. 기쁜 마음이에요."),
        MindScene(4, A, null, says = "붕어빵 주세요.", call = "내 자전거를 망가뜨리고 그냥 갔다고? 정말 화나!", keys = CALL, good = "화가 많이 났군요. 붕어빵 먹으면서 마음을 가라앉혀요.", why = "통화에서 '정말 화나'라고 했어요."),
        MindScene(4, S, null, call = "응… 키우던 물고기가 하늘나라에 갔어…", keys = CALL, good = "아끼던 물고기라 많이 슬프겠어요.", why = "키우던 물고기가 죽어서 슬픈 마음이에요."),
        MindScene(4, H, null, call = "아빠! 나 그림 대회에서 상 받았어!", keys = CALL, good = "상을 받았어요? 정말 축하해요!", why = "통화에서 상을 받은 기쁜 소식을 전하고 있어요."),
        MindScene(4, W, null, call = "내일 치과 가는 날이야? 이 뽑으면 아플까 봐 무서워…", keys = CALL, good = "치과 가는 게 걱정되죠? 금방 끝날 거예요.", why = "'무서워'는 걱정하는 마음이에요. 괜찮을 거라고 말해 줘요."),
        MindScene(4, K, null, call = "응, 배가 너무 아파서 일찍 집에 가는 길이야…", keys = CALL, good = "배가 아파요? 따뜻하게 하고 푹 쉬어요.", why = "배가 아파서 일찍 집에 가요. 몸이 아픈 손님이에요."),

        MindScene(5, W, H, says = "하하, 괜찮아요.", call = "지갑을 집에 두고 왔어… 어떡하지?", keys = CALL, good = "괜찮아요, 천천히 다녀와요. 붕어빵은 맡아 둘게요.", why = "웃고 있지만, 통화를 들어 보면 지갑 때문에 걱정하고 있어요."),
        MindScene(5, S, H, says = "헤헤… 시험을 망쳤어요.", keys = SAYS, good = "속상했겠어요. 다음엔 더 잘할 거예요. 힘내요!", why = "웃고 있지만, 시험을 망쳐서 속상한 마음이에요."),
        MindScene(5, H, S, says = "너무 기뻐서 눈물이 나요! 잃어버린 강아지를 찾았어요!", keys = SAYS, good = "강아지를 찾았어요? 정말 다행이에요!", why = "눈물이 나도 기뻐서 우는 거예요. 하는 말을 들어 봐요."),
        MindScene(5, U, H, call = "5분 뒤에 출발이라고? 바로 갈게!", keys = CALL, good = "곧 출발이군요! 얼른 담아 줄게요.", why = "웃고 있지만, 통화를 들어 보면 급한 마음이에요."),
        MindScene(5, S, null, call = "응… 친구가 이사 간대. 이제 자주 못 보겠다…", prop = Prop.BALLOON, keys = CALL, good = "친한 친구가 이사 가서 서운하겠어요.", why = "풍선을 들었지만, 통화를 들어 보면 슬픈 마음이에요."),
        MindScene(5, H, W, says = "떨렸는데… 합격했어요!", keys = SAYS, good = "합격 축하해요! 정말 잘됐어요!", why = "떨리던 얼굴이지만, 말을 들어 보면 기쁜 소식이에요."),
        MindScene(5, K, H, says = "괜찮아요, 콜록콜록.", prop = Prop.MASK, keys = SAYS + PROP, good = "괜찮다고 해도 기침이 나네요. 따뜻하게 먹고 푹 쉬어요.", why = "웃으며 괜찮다고 해도, 기침과 마스크를 보면 아픈 거예요."),
        MindScene(5, W, null, says = "붕어빵 하나요.", call = "엄마가 병원에 가셨다고? 많이 다치신 거야?", keys = CALL, good = "엄마가 걱정되겠어요. 얼른 담아 줄 테니 가 봐요.", why = "평범하게 주문했지만, 통화를 들어 보면 엄마가 걱정돼요.", alsoOk = setOf(S, U)),
        MindScene(5, H, A, says = "으아아! 드디어 줄넘기 100개 성공했어요!", keys = SAYS, good = "100개나요? 정말 대단해요! 축하해요!", why = "얼굴이 빨개서 화난 것 같아도, 말을 들어 보면 신난 거예요."),
        MindScene(5, S, H, says = "하하, 괜찮아요… 우리 강아지가 아파서 병원에 있어요.", keys = SAYS, good = "강아지가 아파서 마음이 많이 아프겠어요. 얼른 낫길 바라요.", why = "웃고 있지만, 강아지가 아파서 슬픈 마음이에요.", alsoOk = setOf(W)),
        MindScene(5, U, null, says = "천천히 주셔도 돼요.", call = "뭐? 수업이 한 시간 빨라졌다고? 지금 갈게!", prop = Prop.CLOCK, keys = CALL + PROP, good = "수업이 빨라졌군요! 얼른 담아 줄게요.", why = "처음엔 천천히 줘도 된다고 했지만, 통화를 하고 나서 급해졌어요."),
        MindScene(5, A, H, says = "하하… 괜찮아요.", call = "내 숙제를 누가 찢어 놨다고? 진짜 너무해!", keys = CALL, good = "웃고 있어도 기분 많이 상했겠어요. 붕어빵은 바로 줄게요.", why = "웃으며 괜찮다고 했지만, 통화를 들어 보면 화가 났어요.", alsoOk = setOf(S)),
    )

    /** 서로 헷갈리지 않는 마음 (틀린 보기는 여기서 고른다) */
    private val far = mapOf(
        H to listOf(S, A, W, U, K), S to listOf(H, U, A, K), A to listOf(H, K, W, S),
        W to listOf(H, K, A), U to listOf(H, S, K), K to listOf(H, U, A),
    )

    /**
     * (단서 종류, 마음 보기 수, 말 보기 수, '무엇을 보고 알았어요?', 기쁨·슬픔만, 모든 마음에서 고르기, 무례한 말 보기, 손님 수)
     */
    private data class L(
        val tiers: Set<Int>, val feelOpts: Int, val sayOpts: Int, val clue: Boolean,
        val hs: Boolean = false, val all: Boolean = false, val rude: Boolean = true, val rounds: Int = ROUNDS,
    )

    /** 30단계: 표정 → 하는 말·물건 → 통화 → 겉과 속이 다른 마음, 보기가 늘고 비슷한 마음끼리, 손님도 넷으로 */
    private val table = listOf(
        L(setOf(1), 2, 2, false, hs = true),
        L(setOf(1), 3, 2, false),
        L(setOf(1, 2), 3, 3, false),
        L(setOf(2), 3, 3, false),
        L(setOf(2), 4, 3, false),
        L(setOf(3), 3, 3, false),
        L(setOf(2, 3), 4, 3, false),
        L(setOf(3), 4, 3, false),
        L(setOf(4), 3, 3, true),
        L(setOf(4), 4, 3, true),
        L(setOf(3, 4), 4, 4, true),
        L(setOf(4), 5, 4, true),
        L(setOf(2, 3, 4), 5, 4, true),
        L(setOf(5), 4, 4, true),
        L(setOf(5), 4, 4, true, all = true),
        L(setOf(4, 5), 5, 4, true, all = true),
        L(setOf(3, 4, 5), 5, 4, true, all = true),
        L(setOf(5), 5, 4, true, all = true),
        L(setOf(3, 4, 5), 6, 4, true, all = true),
        L(setOf(5), 6, 4, true, all = true),
        L(setOf(4, 5), 6, 4, true, all = true, rude = false),
        L(setOf(5), 6, 4, true, all = true, rude = false),
        L(setOf(2, 3, 4, 5), 6, 4, true, all = true, rude = false),
        L(setOf(3, 4), 5, 4, true, all = true, rounds = 4),
        L(setOf(4, 5), 6, 4, true, all = true, rounds = 4),
        L(setOf(5), 6, 4, true, all = true, rounds = 4),
        L(setOf(4, 5), 6, 4, true, all = true, rude = false, rounds = 4),
        L(setOf(3, 4, 5), 6, 4, true, all = true, rude = false, rounds = 4),
        L(setOf(5), 6, 4, true, all = true, rude = false, rounds = 4),
        L(setOf(2, 3, 4, 5), 6, 4, true, all = true, rude = false, rounds = 4),
    )

    private val rude = listOf(
        MindOption("빨리 골라요. 뒤에 손님 기다려요.", false, "손님을 재촉하면 손님 마음이 불편해요."),
        MindOption("다음 손님!", false, "손님 마음을 못 본 척하는 말이에요."),
        MindOption("붕어빵 많이 사 가요!", false, "손님 마음은 살피지 않고 내 할 말만 했어요."),
    )
    private val rudeToSad = MindOption("왜 그런 얼굴이에요? 웃어요!", false, "마음이 힘든 손님에게 웃으라고 하면 더 속상해요.")
    private val rudeToHappy = MindOption("흥, 그게 뭐 대단해요?", false, "기쁜 마음을 깎아내리면 손님이 서운해요.")

    fun make(level: Int, rnd: Random, exclude: Animal? = null): List<MindTask> {
        val l = table.at(level)
        // 서로 다른 마음의 손님 셋 (같은 마음이 겹치지 않게)
        val pool = scenes.filter { it.tier in l.tiers }.shuffled(rnd)
        val picked = ArrayList<MindScene>()
        for (s in pool) if (picked.size < l.rounds && picked.none { it.feeling == s.feeling }) picked += s
        for (s in pool) if (picked.size < l.rounds && s !in picked) picked += s
        val animals = Animal.entries.filter { it != exclude }.shuffled(rnd)
        return picked.mapIndexed { i, s -> task(s, animals[i % animals.size], l, rnd) }
    }

    private fun task(s: MindScene, animal: Animal, l: L, rnd: Random): MindTask {
        val f = s.feeling
        // 마음 고르기: 낮은 단계는 헷갈리지 않는 마음끼리, 높은 단계는 모든 마음 중에서
        val feelOptions = if (l.hs) listOf(H, S).shuffled(rnd) else {
            // 그럴 수도 있는 마음(alsoOk)은 보기가 모자랄 때만 넣는다 (골라도 틀린 것으로 치지 않는다)
            val others = ((if (!l.all) far.getValue(f).shuffled(rnd) + Feeling.entries.shuffled(rnd) else Feeling.entries.shuffled(rnd))
                .filter { it != f && it !in s.alsoOk } + s.alsoOk.shuffled(rnd)).distinct()
            (listOf(f) + others.take(l.feelOpts - 1)).shuffled(rnd)
        }
        // 단서 고르기: 헷갈리게 하는 단서가 있을 때만
        val clue = if (l.clue && s.channels.any { it !in s.keys }) s.channels else null
        // 말 고르기: 알맞은 말 + 다른 마음에 어울리는 말 (+ 마음을 살피지 않는 말)
        val withRude = l.rude && l.sayOpts >= 3
        val nOther = l.sayOpts - 1 - (if (withRude) 1 else 0)
        val trap = s.face?.takeIf { it != f && it in far.getValue(f) }
        val otherFeelings = (listOfNotNull(trap) + far.getValue(f).shuffled(rnd)).distinct().filter { it !in s.alsoOk }.take(nOther)
        val options = ArrayList<MindOption>()
        options += MindOption(s.good, true, s.why)
        otherFeelings.forEach { o -> options += MindOption(o.generic, false, "그 말은 ${o.adn} 손님에게 어울려요. 이 손님은 지금 ${f.label}.") }
        if (withRude) options += when {
            f == H -> rudeToHappy
            rnd.nextInt(3) == 0 -> rudeToSad
            else -> rude.random(rnd)
        }
        return MindTask(s, animal, feelOptions, clue, options.shuffled(rnd))
    }

    /** 마음을 잘못 골랐을 때: 진짜 단서 쪽을 보라고 */
    fun feelHint(s: MindScene): String = when (s.keys.first()) {
        Channel.FACE -> "표정을 다시 봐요. 눈썹과 입 모양이 어때요?"
        Channel.SAYS -> "손님이 한 말을 다시 들어 봐요."
        Channel.CALL -> "통화 내용을 다시 들어 봐요."
        Channel.PROP -> "손님이 들고 있는 것과 모습을 봐요."
    }

    /** 단서를 잘못 골랐을 때 */
    fun clueHint(s: MindScene, picked: Channel): String = when (picked) {
        Channel.FACE -> if (s.face != null && s.face != s.feeling) "표정은 ${s.face.adn} 얼굴이지만, 진짜 마음은 다른 데에서 보여요." else "표정만으로는 마음을 알기 어려워요."
        Channel.SAYS -> "'${s.says}'라는 말만으로는 마음을 알기 어려워요."
        Channel.CALL -> "통화 내용만으로는 마음을 알기 어려워요."
        Channel.PROP -> "${s.prop.label}만으로는 마음을 알기 어려워요."
    } + " 다른 단서를 찾아봐요."

    /** 한 판 별: 처음에 바로 맞힌 정도 */
    fun stars(errors: Int): Int = when { errors == 0 -> 3; errors <= 2 -> 2; else -> 1 }
}

// ═══ 10. 가게 시계: 시계 읽기·맞추기·몇 시간 뒤·몇 시간 동안 (생활 속 시간 개념) ═══
/** 12시간 시계의 한 시각 (h 1~12, m 0~59) */
data class ClockTime(val h: Int, val m: Int) {
    val total: Int get() = (h % 12) * 60 + m
    fun plus(min: Int): ClockTime {
        val t = Math.floorMod(total + min, 12 * 60)
        val hh = t / 60
        return ClockTime(if (hh == 0) 12 else hh, t % 60)
    }
    val text: String get() = if (m == 0) "${h}시" else "${h}시 ${m}분"
    /** '3시로', '3시 30분으로' */
    val textRo: String get() = if (m == 0) "${h}시로" else "${h}시 ${m}분으로"
    val textE: String get() = "${text}에"
}

/** 숫자를 우리말로 읽을 때 받침이 있는지 (1 일, 3 삼, 6 육, 7 칠, 8 팔, 10 십 …) */
fun numBatchim(n: Int): Boolean = when (n % 10) { 0 -> n != 0; 1, 3, 6, 7, 8 -> true; else -> false }
fun numJosa(n: Int, withB: String, without: String) = "$n" + if (numBatchim(n)) withB else without
/** '3시예요', '3시 30분이에요' */
fun yeyo(text: String) = text + if (text.endsWith("분") || text.endsWith("간")) "이에요" else "예요"

fun durationText(min: Int): String = when {
    min % 60 == 0 -> "${min / 60}시간"
    min < 60 -> "${min}분"
    else -> "${min / 60}시간 ${min % 60}분"
}

enum class ClockAsk { READ, SET, LATER, SPAN }

data class ClockQ(
    val ask: ClockAsk,
    /** 보이는 시계 (읽기: 읽을 시각 · 맞추기: 처음 시각 · 몇 시간 뒤/동안: 시작 시각) */
    val shown: ClockTime,
    /** 맞추기: 맞출 시각 · 몇 시간 뒤: 답 · 동안: 끝 시각 */
    val target: ClockTime,
    /** 몇 시간 뒤: 더하는 분 · 동안: 답(분) */
    val minutes: Int,
    /** 고르기 보기 (READ·LATER: 시각, SPAN: 분) */
    val timeOptions: List<ClockTime> = emptyList(),
    val spanOptions: List<Int> = emptyList(),
    /** 맞추기에서 분을 몇 분씩 움직이는지 (0 = 시만) */
    val step: Int = 0,
    /** 긴 바늘 둘레에 분 숫자(5·10·15…)를 보여 주는지 */
    val minuteNumbers: Boolean = false,
    val story: String,
    val explain: String,
)

object Clock {
    const val ROUNDS = 4

    /** (묻는 방식, 분 단위, 보기 수, 분 숫자 도움) */
    private data class L(val asks: List<ClockAsk>, val unit: Int, val options: Int, val numbers: Boolean, val addUnit: Int = 60)

    private val R = ClockAsk.READ; private val S = ClockAsk.SET; private val A = ClockAsk.LATER; private val D = ClockAsk.SPAN

    /** 30단계: 정각 → 30분 → 15분 → 5분 → 1분까지 읽기, 맞추기, 몇 시간 뒤, 몇 시간 동안 (분 숫자 도움은 차츰 없이) */
    private val table = listOf(
        L(listOf(R), 60, 2, false),
        L(listOf(R), 60, 3, false),
        L(listOf(S, R), 60, 3, false),
        L(listOf(R, S), 60, 4, false),
        L(listOf(R), 30, 3, false),
        L(listOf(S, R), 30, 3, false),
        L(listOf(R, S), 30, 4, false),
        L(listOf(R), 15, 3, true),
        L(listOf(S, R), 15, 3, true),
        L(listOf(R), 5, 3, true),
        L(listOf(S, R), 5, 3, true),
        L(listOf(R, S), 5, 4, true),
        L(listOf(R), 15, 3, false),
        L(listOf(R, S), 5, 4, false),
        L(listOf(A), 60, 3, false, 60),
        L(listOf(A, R), 60, 3, false, 60),
        L(listOf(A, R), 30, 3, true, 30),
        L(listOf(A, S), 30, 4, false, 30),
        L(listOf(D), 60, 3, false, 60),
        L(listOf(D, A), 60, 3, false, 60),
        L(listOf(A, R), 5, 3, true, 5),
        L(listOf(A, S, R), 5, 4, false, 5),
        L(listOf(D, A), 30, 4, false, 5),
        L(listOf(D, A, S), 5, 4, true, 5),
        L(listOf(R), 1, 4, true),
        L(listOf(R, S), 1, 4, false),
        L(listOf(A, R), 1, 4, false, 1),
        L(listOf(D, A), 1, 4, false, 1),
        L(listOf(D, A, R, S), 1, 4, false, 1),
        L(listOf(A, D, R), 1, 4, false, 1),
    )

    private val openStories = listOf("가게 문은 %s 열어요.", "단골손님이 %s 오기로 했어요.", "붕어빵 반죽은 %s 시작해요.", "재료 배달이 %s 와요.")

    fun make(level: Int, rnd: Random): List<ClockQ> {
        val l = table.at(level)
        // 새 방식(첫째)이 두 번 이상 나오게
        val asks = (listOf(l.asks[0], l.asks[0]) + List(ROUNDS - 2) { l.asks.random(rnd) }).shuffled(rnd)
        val out = ArrayList<ClockQ>()
        for (a in asks) {
            var q = one(a, l, rnd)
            repeat(6) { if (out.any { it.shown == q.shown && it.ask == q.ask }) q = one(a, l, rnd) }
            out += q
        }
        return out
    }

    private fun randTime(unit: Int, rnd: Random, hours: IntRange = 1..12): ClockTime =
        ClockTime(hours.random(rnd), if (unit >= 60) 0 else rnd.nextInt(60 / unit) * unit)

    private fun one(a: ClockAsk, l: L, rnd: Random): ClockQ = when (a) {
        ClockAsk.READ -> {
            val t = randTime(l.unit, rnd)
            val wrong = LinkedHashSet<ClockTime>()
            // 흔한 실수: 긴 바늘 숫자를 분으로 읽기(3시 3분), 다음 시로 읽기, 바늘을 바꿔 읽기, 작은 눈금 잘못 세기
            if (t.m % 5 != 0) wrong += ClockTime(t.h, (t.m + 5) % 60)
            if (t.m > 0) wrong += ClockTime(t.h, t.m / 5).takeIf { it.m != t.m && t.m % 5 == 0 } ?: ClockTime(t.h % 12 + 1, t.m)
            wrong += ClockTime(t.h % 12 + 1, t.m)
            if (t.m == 0) wrong += ClockTime(12, 0).takeIf { t.h != 12 } ?: ClockTime(6, 0)
            if (t.m >= 30) wrong += ClockTime(t.h, 60 - t.m).takeIf { it.m != t.m && it.m != 0 } ?: ClockTime(if (t.h == 1) 12 else t.h - 1, t.m)
            wrong += ClockTime(if (t.h == 1) 12 else t.h - 1, t.m)
            wrong += ClockTime(t.h, (t.m + 30) % 60)
            val opts = (listOf(t) + wrong.filter { it != t }.distinct().take(l.options - 1)).shuffled(rnd)
            ClockQ(a, t, t, 0, timeOptions = opts, minuteNumbers = l.numbers,
                story = "가게 시계를 봐요. 지금 몇 시일까요?",
                explain = readExplain(t))
        }
        ClockAsk.SET -> {
            val unit = l.unit.coerceAtLeast(5)
            val t = randTime(unit, rnd)
            var start = randTime(unit, rnd)
            if (start == t) start = t.plus(if (unit >= 60) 180 else unit * 3)
            ClockQ(a, start, t, 0, step = if (unit >= 60) 0 else unit, minuteNumbers = l.numbers,
                story = openStories.random(rnd).format(t.textE) + " 시계를 ${t.textRo} 맞춰요.",
                explain = readExplain(t))
        }
        ClockAsk.LATER -> {
            val add = when (l.addUnit) {
                60 -> rnd.nextInt(1, 5) * 60
                30 -> listOf(30, 60, 90, 120).random(rnd)
                5 -> listOf(15, 20, 25, 40, 45).random(rnd)
                else -> listOf(35, 50, 55, 75, 85, 95, 110).random(rnd)
            }
            // 12시를 넘지 않게 (낮 시간 안에서)
            var start = randTime(if (l.addUnit <= 5) 5 else l.addUnit.coerceAtMost(60), rnd, 1..8)
            if (l.addUnit == 30) start = ClockTime(start.h, if (rnd.nextBoolean()) 0 else 30)
            val end = start.plus(add)
            val opts = (listOf(end) + listOf(end.plus(60), end.plus(-60), start.plus(-add), end.plus(if (add % 60 == 0) 30 else -30))
                .filter { it != end }.distinct().take(l.options - 1)).shuffled(rnd)
            val (begin, event) = listOf(
                "가게 문을 %s 열었어요." to "새 손님이 와요",
                "반죽을 %s 만들었어요." to "반죽이 다 부풀어요",
                "붕어빵을 %s 굽기 시작했어요." to "붕어빵 배달을 가요",
            ).random(rnd)
            ClockQ(a, start, end, add, timeOptions = opts, minuteNumbers = l.numbers,
                story = "${begin.format(start.textE)} ${durationText(add)} 뒤에 ${event}. 몇 시일까요?",
                explain = "${start.text}에서 ${durationText(add)}이 지나면 ${yeyo(end.text)}.")
        }
        ClockAsk.SPAN -> {
            val unit = when (l.addUnit) { 5 -> 30; 1 -> 15; else -> 60 }
            val len = when (unit) {
                60 -> rnd.nextInt(2, 6) * 60
                30 -> listOf(90, 150, 210, 120, 180).random(rnd)
                else -> listOf(75, 105, 135, 165, 195, 225, 150).random(rnd)
            }
            val start = ClockTime(rnd.nextInt(1, 6), if (unit < 60) rnd.nextInt(60 / unit) * unit else 0)
            val end = start.plus(len)
            val opts = (listOf(len) + listOf(len + 60, len - 60, end.h * 60, len + 30).filter { it != len && it > 0 }.distinct().take(l.options - 1)).shuffled(rnd)
            ClockQ(a, start, end, len, spanOptions = opts, minuteNumbers = l.numbers,
                story = "가게를 ${start.textE} 열고 ${end.textE} 닫았어요. 몇 시간 동안 장사했을까요?",
                explain = if (len % 60 == 0) "${start.text}부터 ${end.text}까지 짧은 바늘이 지나간 칸을 세어 보면 ${durationText(len)}이에요."
                    else "${start.text}부터 ${end.text}까지: 한 시간씩 먼저 세고, 남은 분을 더하면 ${durationText(len)}이에요.")
        }
    }

    fun readExplain(t: ClockTime): String = when {
        t.m == 0 -> "짧은 바늘이 ${t.h}, 긴 바늘이 12를 가리키면 ${yeyo(t.text)}."
        t.m == 30 -> "짧은 바늘이 ${numJosa(t.h, "과", "와")} ${t.h % 12 + 1} 사이, 긴 바늘이 6을 가리키면 ${t.h}시 30분(${t.h}시 반)이에요."
        t.m % 5 == 0 -> "짧은 바늘이 ${numJosa(t.h, "을", "를")} 조금 지났고, 긴 바늘이 ${numJosa(t.m / 5, "을", "를")} 가리키면 ${t.m}분이에요. 그래서 ${yeyo(t.text)}."
        else -> "짧은 바늘은 ${numJosa(t.h, "과", "와")} ${t.h % 12 + 1} 사이예요. 긴 바늘은 숫자 ${if (t.m / 5 == 0) 12 else t.m / 5}(${t.m / 5 * 5}분)에서 작은 눈금 ${t.m % 5}칸 더 갔어요. ${t.m / 5 * 5}분 + ${t.m % 5}분 = ${t.m}분, 그래서 ${yeyo(t.text)}."
    }

    /** 처음에 맞히면 1, 도움말 보고 다시 맞히면 반 */
    fun stars(firstTry: Int, retried: Int): Int {
        val score = firstTry + retried * 0.5f
        return when { firstTry >= ROUNDS -> 3; score >= 2.5f -> 2; else -> 1 }
    }
}
