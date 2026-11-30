package io.github.poohcjs.bungeoppang.game

import kotlin.math.abs
import kotlin.random.Random

/*
 * 새 가게 일 다섯 가지 (1년 동안 고루 기르는 힘):
 * 가게 살피기(시각 주의·시각 기억), 진열하기(분류·인지 유연성), 단골손님(얼굴·이름 연합 기억),
 * 차림표 읽기(생활 문해·정보 찾기), 배달 가기(공간·방향·길 계획).
 * 모두 30단계: 1단계는 아주 쉽게, 한 번에 하나씩만 어려워진다.
 */

private fun <T> List<T>.atLevel(level: Int): T = this[(level - 1).coerceIn(0, lastIndex)]

// ═══ 11. 가게 살피기: 두 그림에서 달라진 곳 찾기 (시각 주의·세부 비교·시각 기억) ═══
/** 선반 위 물건. tint: 색을 바꿀 수 있는지 · asym: 좌우가 달라 방향이 보이는지 */
enum class Thing(val label: String, val tint: Boolean, val asym: Boolean) {
    JAR("유리병", true, false), CUP("컵", true, true), KETTLE("주전자", true, true), PLANT("화분", true, true),
    BOOKS("책", true, false), BOTTLE("병", true, false), GIFT("선물 상자", true, false), FISH("붕어빵", false, true),
    APPLE("사과", true, true), CLOCK("탁상시계", true, false),
}

/** 물건 색 (빨강·파랑·노랑·초록·보라·분홍) */
val THING_COLORS = listOf(0xFFEB5043, 0xFF3D9BFF, 0xFFF5B92E, 0xFF2FBF8F, 0xFFB66BF0, 0xFFFF6FA6)
val THING_COLOR_NAMES = listOf("빨간", "파란", "노란", "초록", "보라", "분홍")

data class ShelfItem(val thing: Thing, val color: Int, val flip: Boolean = false, val small: Boolean = false)

enum class SpotChange(val label: String) {
    GONE("없어졌어요"), ADDED("새로 생겼어요"), SWAP("다른 물건으로 바뀌었어요"), COLOR("색이 바뀌었어요"),
    FLIP("방향이 바뀌었어요"), SIZE("크기가 바뀌었어요"),
}

/** 한 그림: 칸마다 물건(또는 빈칸). diffs: 달라진 칸 → 어떻게 · memorySecs: 첫 그림을 보여 주고 가리는 시간 */
data class SpotTask(val cols: Int, val rows: Int, val before: List<ShelfItem?>, val after: List<ShelfItem?>, val diffs: Map<Int, SpotChange>, val memorySecs: Int?)

object Spot {
    const val ROUNDS = 2
    private val G = SpotChange.GONE; private val A = SpotChange.ADDED; private val W = SpotChange.SWAP
    private val C = SpotChange.COLOR; private val F = SpotChange.FLIP; private val Z = SpotChange.SIZE
    private val ALL = listOf(G, A, W, C, F, Z)

    /** (칸 가로, 세로, 다른 곳 수, 바뀌는 방식, 기억 시간) */
    private data class L(val cols: Int, val rows: Int, val diffs: Int, val kinds: List<SpotChange>, val mem: Int? = null)

    /** 30단계: 6칸에서 1곳 → 20칸에서 6곳, 크게 다른 것 → 색·방향·크기처럼 작게 다른 것, 21단계부터는 기억해서 찾기 */
    private val table = listOf(
        L(3, 2, 1, listOf(G)), L(3, 2, 1, listOf(G, W)), L(3, 2, 2, listOf(G, W)), L(4, 2, 2, listOf(G, A, W)), L(4, 2, 2, listOf(G, A, W, C)),
        L(4, 2, 3, listOf(G, A, W, C)), L(4, 3, 2, listOf(G, A, W, C)), L(4, 3, 3, listOf(G, A, W, C)), L(4, 3, 3, listOf(W, C, Z)), L(4, 3, 3, listOf(G, W, C, Z)),
        L(4, 3, 3, ALL), L(4, 3, 4, ALL), L(5, 3, 3, ALL), L(5, 3, 4, ALL), L(5, 3, 4, listOf(C, Z, F)),
        L(5, 3, 5, ALL), L(5, 4, 4, ALL), L(5, 4, 5, ALL), L(5, 4, 5, listOf(W, C, Z, F)), L(5, 4, 6, ALL),
        L(3, 2, 1, ALL, 6), L(4, 2, 2, ALL, 8), L(4, 3, 2, ALL, 8), L(4, 3, 3, ALL, 10), L(5, 3, 3, ALL, 10),
        L(5, 3, 4, ALL, 12), L(5, 4, 3, ALL, 12), L(5, 4, 4, ALL, 12), L(5, 4, 5, ALL, 14), L(5, 4, 6, ALL, 14),
    )

    fun make(level: Int, rnd: Random): List<SpotTask> = List(ROUNDS) { one(table.atLevel(level), rnd) }

    private fun colorsFor(t: Thing) = if (t == Thing.APPLE) listOf(0, 2, 3) else THING_COLORS.indices.toList()

    private fun randomItem(rnd: Random, avoid: Thing? = null): ShelfItem {
        val t = Thing.entries.filter { it != avoid }.random(rnd)
        return ShelfItem(t, colorsFor(t).random(rnd), flip = t.asym && rnd.nextBoolean())
    }

    private fun one(l: L, rnd: Random): SpotTask {
        val n = l.cols * l.rows
        val empties = (0 until n).shuffled(rnd).take(maxOf(1, n / 6)).toSet()
        val before = List(n) { i -> if (i in empties) null else randomItem(rnd) }.toMutableList()
        // 바로 옆 칸이 똑같은 물건이면 헷갈리니 바꾼다
        for (i in 1 until n) if (before[i] != null && before[i] == before[i - 1]) before[i] = randomItem(rnd, before[i]!!.thing)
        val after = before.toMutableList()
        val diffs = LinkedHashMap<Int, SpotChange>()
        var guard = 0
        while (diffs.size < l.diffs && guard++ < 400) {
            val i = rnd.nextInt(n)
            if (i in diffs) continue
            val b = before[i]
            val kind = l.kinds.random(rnd)
            val changed: ShelfItem? = when (kind) {
                SpotChange.GONE -> if (b != null) null else continue
                SpotChange.ADDED -> if (b == null) randomItem(rnd) else continue
                SpotChange.SWAP -> if (b != null) { val t = Thing.entries.filter { it != b.thing }.random(rnd); ShelfItem(t, if (b.color in colorsFor(t)) b.color else colorsFor(t).random(rnd), b.flip && t.asym, b.small) } else continue
                SpotChange.COLOR -> if (b != null && b.thing.tint) b.copy(color = colorsFor(b.thing).filter { it != b.color }.random(rnd)) else continue
                SpotChange.FLIP -> if (b != null && b.thing.asym) b.copy(flip = !b.flip) else continue
                SpotChange.SIZE -> if (b != null) b.copy(small = !b.small) else continue
            }
            after[i] = changed
            diffs[i] = kind
        }
        return SpotTask(l.cols, l.rows, before, after, diffs, l.mem)
    }

    /** 틀리게 누른 수 + 도움 수: 0 → 3, 2까지 → 2 */
    fun stars(wrongTaps: Int, hints: Int): Int = (wrongTaps + hints).let { when { it == 0 -> 3; it <= 2 -> 2; else -> 1 } }
}

// ═══ 12. 진열하기: 규칙대로 빵 접시를 진열장에 (분류·규칙 찾기·생각 바꾸기) ═══
enum class BunShape(val label: String) { FISH("붕어빵"), FLOWER("국화빵"), WALNUT("호두과자"), HEART("하트빵") }

/** 접시 색 (빨강·노랑·초록·파랑) */
val PLATE_COLORS = listOf(0xFFEB5043, 0xFFF5B92E, 0xFF2FBF8F, 0xFF3D9BFF)
val PLATE_NAMES = listOf("빨간", "노란", "초록", "파란")

enum class SortRule(val label: String, val how: String) {
    SHAPE("모양", "같은 모양끼리"), COLOR("접시 색", "같은 접시 색끼리"), COUNT("개수", "같은 개수끼리"),
}

/** 빵 접시 한 장: 모양 · 접시 색 · 빵 개수(1~4) */
data class BunCard(val shape: Int, val color: Int, val count: Int) {
    fun value(r: SortRule) = when (r) { SortRule.SHAPE -> shape; SortRule.COLOR -> color; SortRule.COUNT -> count }
    fun describe() = "${PLATE_NAMES[color]} 접시에 ${BunShape.entries[shape].label} ${count}개"
}

/**
 * TOLD: 규칙을 알려 준다 · SWITCH: 알려 주고 중간에 바꾼다 (바뀐다고 알려 줌)
 * HIDDEN_CUED: 규칙을 스스로 찾고, 바뀌면 알려 준다 · HIDDEN: 규칙도, 바뀌는 때도 스스로 알아챈다
 */
enum class SortMode { TOLD, SWITCH, HIDDEN_CUED, HIDDEN }

data class SortTask(val keys: List<BunCard>, val cards: List<BunCard>, val mode: SortMode, val varying: List<SortRule>, val firstRule: SortRule, val every: Int)

/** 진열하기 한 판의 진행: 규칙이 언제 바뀌는지 정하고, 고른 진열칸을 판정한다 */
class SortRun(val task: SortTask, private val rnd: Random) {
    var rule: SortRule = task.firstRule; private set
    var index = 0; private set
    var streak = 0; private set
    var wrongInRow = 0; private set
    var correct = 0; private set
    var switches = 0; private set
    val done get() = index >= task.cards.size
    val card get() = task.cards[index.coerceAtMost(task.cards.lastIndex)]

    fun basketFor(c: BunCard, r: SortRule = rule) = task.keys.indexOfFirst { it.value(r) == c.value(r) }

    /** 결과: (맞았는지, 다음 카드부터 규칙이 바뀌는지) */
    fun answer(basket: Int): Pair<Boolean, Boolean> {
        val ok = basket == basketFor(card)
        if (ok) { correct++; streak++; wrongInRow = 0 } else { streak = 0; wrongInRow++ }
        index++
        val switch = !done && when (task.mode) {
            SortMode.TOLD -> false
            SortMode.SWITCH -> index % task.every == 0
            SortMode.HIDDEN_CUED, SortMode.HIDDEN -> ok && streak >= task.every
        }
        if (switch) { rule = task.varying.filter { it != rule }.random(rnd); streak = 0; switches++ }
        return ok to switch
    }

    val accuracy get() = if (index == 0) 0f else correct.toFloat() / index
}

object Sort {
    private val S = SortRule.SHAPE; private val C = SortRule.COLOR; private val N = SortRule.COUNT
    private val ALL = listOf(S, C, N)

    /** (진열칸 수, 바뀌는 성질, 방식, 접시 수, 바뀌는 간격 또는 잇달아 맞힐 수, 처음 규칙) */
    private data class L(val baskets: Int, val varying: List<SortRule>, val mode: SortMode, val cards: Int, val every: Int = 99, val first: SortRule? = null)

    /** 30단계: 한 가지만 다른 접시 → 헷갈리는 성질이 섞인 접시 → 규칙 바꾸기 → 스스로 규칙 찾기 */
    private val table = listOf(
        L(2, listOf(S), SortMode.TOLD, 8), L(3, listOf(S), SortMode.TOLD, 9), L(2, listOf(C), SortMode.TOLD, 8),
        L(3, listOf(C), SortMode.TOLD, 9), L(3, listOf(N), SortMode.TOLD, 9), L(3, listOf(S, C), SortMode.TOLD, 10, first = S),
        L(3, listOf(S, C), SortMode.TOLD, 10, first = C), L(3, listOf(C, N), SortMode.TOLD, 10, first = N), L(3, ALL, SortMode.TOLD, 10),
        L(3, listOf(S, C), SortMode.SWITCH, 12, 6), L(3, ALL, SortMode.SWITCH, 12, 6), L(3, ALL, SortMode.SWITCH, 12, 4),
        L(4, ALL, SortMode.TOLD, 12), L(4, ALL, SortMode.SWITCH, 12, 6), L(4, ALL, SortMode.SWITCH, 15, 5),
        L(4, ALL, SortMode.SWITCH, 16, 4), L(3, listOf(S, C), SortMode.HIDDEN_CUED, 12, 4), L(3, ALL, SortMode.HIDDEN_CUED, 14, 4),
        L(3, ALL, SortMode.HIDDEN_CUED, 16, 5), L(4, ALL, SortMode.HIDDEN_CUED, 16, 5), L(3, listOf(S, C), SortMode.HIDDEN, 14, 4),
        L(3, ALL, SortMode.HIDDEN, 16, 4), L(3, ALL, SortMode.HIDDEN, 18, 5), L(4, ALL, SortMode.HIDDEN, 18, 5),
        L(4, ALL, SortMode.HIDDEN, 20, 5), L(4, ALL, SortMode.HIDDEN, 20, 4), L(4, ALL, SortMode.HIDDEN, 22, 4),
        L(4, ALL, SortMode.HIDDEN, 22, 5), L(4, ALL, SortMode.HIDDEN, 24, 5), L(4, ALL, SortMode.HIDDEN, 24, 4),
    )

    fun make(level: Int, rnd: Random): SortTask {
        val l = table.atLevel(level)
        val k = l.baskets
        // 진열칸 견본: 바뀌는 성질은 칸마다 다르게, 안 바뀌는 성질은 모두 같게
        val shapes = (0 until 4).shuffled(rnd).take(k)
        val colors = (0 until 4).shuffled(rnd).take(k)
        val counts = (1..4).shuffled(rnd).take(k)
        val fixShape = rnd.nextInt(4); val fixColor = rnd.nextInt(4); val fixCount = rnd.nextInt(1, 4)
        val keys = List(k) { i ->
            BunCard(if (S in l.varying) shapes[i] else fixShape, if (C in l.varying) colors[i] else fixColor, if (N in l.varying) counts[i] else fixCount)
        }.sortedWith(compareBy({ it.count }, { it.shape }))
        // 접시: 성질마다 견본 중 하나의 값. 성질이 여럿이면 규칙마다 다른 칸을 가리키게 (헷갈림을 이겨 내는 연습)
        fun randomCard() = BunCard(keys.random(rnd).shape, keys.random(rnd).color, keys.random(rnd).count)
        val cards = ArrayList<BunCard>()
        repeat(l.cards) {
            var best = randomCard()
            repeat(60) {
                val c = randomCard()
                val spread = l.varying.map { r -> keys.indexOfFirst { key -> key.value(r) == c.value(r) } }.distinct().size
                val bestSpread = l.varying.map { r -> keys.indexOfFirst { key -> key.value(r) == best.value(r) } }.distinct().size
                if (spread > bestSpread && c != cards.lastOrNull() && c !in keys) best = c
            }
            cards += best
        }
        return SortTask(keys, cards, l.mode, l.varying, l.first ?: l.varying.random(rnd), l.every)
    }

    fun hidden(t: SortTask) = t.mode == SortMode.HIDDEN || t.mode == SortMode.HIDDEN_CUED

    /** 스스로 찾는 방식은 처음에 틀리는 것이 당연하니 더 너그럽게 */
    fun stars(t: SortTask, accuracy: Float): Int = if (hidden(t)) {
        when { accuracy >= 0.75f -> 3; accuracy >= 0.55f -> 2; else -> 1 }
    } else {
        when { accuracy >= 0.9f -> 3; accuracy >= 0.7f -> 2; else -> 1 }
    }
}

// ═══ 13. 단골손님: 이름·좋아하는 맛·사는 개수 기억하기 (연합 기억·얼굴 알아보기) ═══
enum class RegAsk { NAME, FLAVOR, COUNT }

data class Regular(val animal: Animal, val name: String, val likes: Filling, val count: Int) {
    fun intro(asks: List<RegAsk>): String = buildString {
        append("안녕하세요! ")
        if (RegAsk.NAME in asks) append("나는 ${name}${if (hasBatchim(name)) "이에요" else "예요"}. ")
        if (RegAsk.FLAVOR in asks) append("${likes.label} 붕어빵을 좋아해요. ")
        if (RegAsk.COUNT in asks) append("늘 ${countWord(count)} 개씩 사요.")
    }.trim()
}

data class RegQ(val ask: RegAsk, val question: String, val options: List<String>, val answer: Int)

/** 다시 온 손님 한 명: regular가 null이면 처음 온 손님 */
data class Visit(val animal: Animal, val regular: Regular?, val questions: List<RegQ>)

data class RegularTask(val regulars: List<Regular>, val asks: List<RegAsk>, val visits: List<Visit>, val showSecs: Int?)

object Regulars {
    const val STRANGER = "처음 온 손님이에요"
    val NAMES = listOf("모모", "루루", "보리", "하루", "단비", "호두", "쿠키", "별이", "도리", "솜이", "구름", "라라", "콩콩", "망고")

    private val F = RegAsk.FLAVOR; private val N = RegAsk.NAME; private val K = RegAsk.COUNT
    private val NF = listOf(N, F); private val NFK = listOf(N, F, K)

    /** (단골 수, 기억할 것, 보기 수, 보여 주는 시간, 처음 온 손님 수) */
    private data class L(val n: Int, val asks: List<RegAsk>, val opts: Int, val show: Int? = null, val strangers: Int = 0)

    /** 30단계: 한 손님의 좋아하는 맛 → 이름과 맛 → 이름·맛·개수, 손님 1 → 7명, 처음 온 손님 섞기, 잠깐만 보여 주기 */
    private val table = listOf(
        L(1, listOf(F), 2), L(2, listOf(F), 2), L(2, listOf(N), 2), L(2, NF, 2), L(3, listOf(F), 3),
        L(3, listOf(N), 3), L(3, NF, 3), L(3, NF, 3, 8), L(3, NF, 3, strangers = 1), L(4, listOf(N), 3),
        L(4, NF, 3), L(4, NF, 4, strangers = 1), L(4, NF, 4, 8), L(3, NFK, 3), L(4, NFK, 3),
        L(4, NFK, 4, strangers = 1), L(5, NF, 4), L(5, NF, 4, strangers = 1), L(5, NF, 4, 7), L(4, NFK, 4, 8, 1),
        L(5, NFK, 4), L(5, NFK, 4, strangers = 1), L(6, NF, 4), L(6, NF, 4, strangers = 2), L(5, NFK, 4, 7, 1),
        L(6, NFK, 4), L(6, NFK, 4, strangers = 1), L(6, NFK, 4, 7, 2), L(7, NF, 4, 6, 2), L(7, NFK, 4, 6, 2),
    )

    private val flavors = Filling.entries.take(6)

    fun make(level: Int, rnd: Random, exclude: Animal? = null): RegularTask {
        val l = table.atLevel(level)
        val animals = Animal.entries.filter { it != exclude }.shuffled(rnd)
        val names = NAMES.shuffled(rnd)
        // 좋아하는 맛은 될 수 있는 대로 서로 다르게 (같으면 헷갈린다)
        val likes = (flavors.shuffled(rnd) + flavors.shuffled(rnd)).take(l.n)
        val regs = List(l.n) { i -> Regular(animals[i], names[i], likes[i], rnd.nextInt(1, 6)) }
        val strangers = animals.drop(l.n).take(l.strangers)
        val order = (regs.map { it.animal to it } + strangers.map { it to null }).shuffled(rnd)
        val visits = order.map { (a, r) -> Visit(a, r, questions(r, regs, l, rnd)) }
        return RegularTask(regs, l.asks, visits, l.show)
    }

    private fun questions(r: Regular?, regs: List<Regular>, l: L, rnd: Random): List<RegQ> {
        val out = ArrayList<RegQ>()
        if (RegAsk.NAME in l.asks) {
            val answer = r?.name ?: STRANGER
            val others = regs.map { it.name }.filter { it != answer }.shuffled(rnd)
            val opts = (listOf(answer) + others).take(l.opts - (if (l.strangers > 0 && r != null) 1 else 0)).let {
                if (l.strangers > 0 && STRANGER !in it) it + STRANGER else it
            }.distinct()
            val shuffled = opts.filter { it != STRANGER }.shuffled(rnd) + opts.filter { it == STRANGER }
            out += RegQ(RegAsk.NAME, "이 손님은 누구예요?", shuffled, shuffled.indexOf(answer))
        }
        if (r == null) return out
        if (RegAsk.FLAVOR in l.asks) {
            // 다른 단골이 좋아하는 맛을 먼저 섞는다 (기억이 섞이지 않게 연습)
            val others = (regs.map { it.likes }.shuffled(rnd) + flavors.shuffled(rnd)).filter { it != r.likes }.distinct()
            val opts = (listOf(r.likes) + others.take(l.opts - 1)).shuffled(rnd)
            out += RegQ(RegAsk.FLAVOR, if (RegAsk.NAME in l.asks) "${r.name}${if (hasBatchim(r.name)) "이" else "가"} 좋아하는 맛은?" else "이 손님이 좋아하는 맛은?",
                opts.map { "${it.label} 붕어빵" }, opts.indexOf(r.likes))
        }
        if (RegAsk.COUNT in l.asks) {
            val others = (regs.map { it.count }.shuffled(rnd) + (1..5).shuffled(rnd)).filter { it != r.count }.distinct()
            val opts = (listOf(r.count) + others.take(l.opts - 1)).sorted()
            out += RegQ(RegAsk.COUNT, "늘 몇 개씩 사요?", opts.map { "${it}개" }, opts.indexOf(r.count))
        }
        return out
    }

    /** 처음에 맞힌 비율: 90% → 3, 65% → 2 */
    fun stars(firstTry: Int, total: Int): Int {
        val r = if (total == 0) 0f else firstTry.toFloat() / total
        return when { r >= 0.9f -> 3; r >= 0.65f -> 2; else -> 1 }
    }
}

// ═══ 14. 차림표 읽기: 차림표·안내문에서 필요한 정보 찾기 (생활 문해·셈) ═══
data class MenuRow(val filling: Filling, val price: Int, val soldOut: Boolean = false, val sale: Int = 0) {
    val now get() = price - sale
}

/** 차림표: 줄들 + 여는 때·닫는 때(시, 24시간) + 쉬는 날 + 묶음 (개수, 값) */
data class MenuBoard(val rows: List<MenuRow>, val pictures: Boolean, val open: Int?, val close: Int?, val closedDay: String?, val bundle: Pair<Int, Int>?)

enum class MenuAsk {
    PRICE, CHEAPEST, PRICIEST, SOLD_OUT, COMPARE, TOTAL, BUDGET, OPEN, CLOSE, CLOSED_DAY,
    SALE_PRICE, BUNDLE_SAVE, CHANGE_BACK, TOTAL_MIX, HOURS_SPAN, BUDGET_COUNT,
}

/** rows: 도움을 받을 때 밝혀 줄 줄 · notice: 아래 안내문을 봐야 하는지 */
data class MenuQ(val ask: MenuAsk, val text: String, val options: List<String>, val answer: Int, val rows: List<Int>, val notice: Boolean, val explain: String)

data class MenuTask(val board: MenuBoard, val questions: List<MenuQ>)

object Menus {
    private val days = listOf("월요일", "화요일", "수요일", "목요일", "금요일", "토요일", "일요일")

    private data class L(
        val items: Int, val pictures: Boolean, val asks: List<MenuAsk>, val opts: Int,
        val notice: Boolean = false, val sold: Int = 0, val sale: Boolean = false, val bundle: Boolean = false,
    )

    private val P = MenuAsk.PRICE; private val CH = MenuAsk.CHEAPEST; private val PR = MenuAsk.PRICIEST; private val SO = MenuAsk.SOLD_OUT
    private val CO = MenuAsk.COMPARE; private val TO = MenuAsk.TOTAL; private val BU = MenuAsk.BUDGET; private val OP = MenuAsk.OPEN
    private val CL = MenuAsk.CLOSE; private val CD = MenuAsk.CLOSED_DAY; private val SP = MenuAsk.SALE_PRICE; private val BS = MenuAsk.BUNDLE_SAVE
    private val CB = MenuAsk.CHANGE_BACK; private val TM = MenuAsk.TOTAL_MIX; private val HS = MenuAsk.HOURS_SPAN; private val BC = MenuAsk.BUDGET_COUNT

    /** 30단계: 그림 있는 두 줄 값 찾기 → 견주기·품절·여는 시간 → 그림 없이 셈하기 → 할인·묶음·거스름돈·두 가지 섞어 사기 */
    private val table = listOf(
        L(2, true, listOf(P, CH), 2), L(3, true, listOf(P), 3), L(3, true, listOf(P, CH), 3), L(3, true, listOf(P, CH, PR), 3),
        L(4, true, listOf(SO, P, CH), 3, sold = 1), L(4, true, listOf(CO, SO, P), 3, sold = 1), L(4, true, listOf(OP, CL, P), 3, notice = true),
        L(4, true, listOf(CD, CL, CO), 3, notice = true), L(5, true, listOf(TO, P, CH), 3), L(5, true, listOf(TO, SO, OP), 4, notice = true, sold = 1),
        L(5, false, listOf(P, PR, CO), 4), L(5, false, listOf(TO, CD, SO), 4, notice = true, sold = 1), L(5, false, listOf(BU, P, TO), 4),
        L(5, false, listOf(SP, P, BU), 4, sale = true), L(6, false, listOf(SP, TO, CL), 4, notice = true, sale = true),
        L(6, false, listOf(BS, P, CH), 4, bundle = true), L(6, false, listOf(CB, TO, SO), 4, sold = 1),
        L(6, false, listOf(BU, SP, CD), 4, notice = true, sale = true), L(6, false, listOf(BS, CB, CO), 4, bundle = true),
        L(7, false, listOf(TO, BU, SP, CB), 4, notice = true, sold = 1, sale = true, bundle = true),
        L(7, false, listOf(TM, BU, SO), 4, sold = 1), L(7, false, listOf(HS, SP, TM), 4, notice = true, sale = true),
        L(7, false, listOf(BC, BS, CD), 4, notice = true, bundle = true), L(7, false, listOf(CB, TM, HS), 4, notice = true),
        L(7, false, listOf(BC, SP, TM, CB), 4, sale = true), L(7, false, listOf(HS, BS, BU, TM), 4, notice = true, bundle = true),
        L(7, false, listOf(TM, CB, BC, SO), 4, sold = 1), L(7, false, listOf(SP, TM, HS, BS), 4, notice = true, sale = true, bundle = true),
        L(7, false, listOf(CB, BC, TM, SP), 4, notice = true, sold = 1, sale = true), L(7, false, listOf(TM, BS, CB, BC), 4, notice = true, sold = 1, sale = true, bundle = true),
    )

    fun timeText(h: Int) = when { h < 12 -> "오전 ${h}시"; h == 12 -> "낮 12시"; h < 18 -> "오후 ${h - 12}시"; else -> "저녁 ${h - 12}시" }

    fun make(level: Int, rnd: Random): MenuTask {
        val l = table.atLevel(level)
        val fills = Filling.entries.shuffled(rnd).take(l.items)
        val prices = (5..15).map { it * 100 }.shuffled(rnd).take(l.items)
        var rows = fills.mapIndexed { i, f -> MenuRow(f, prices[i]) }
        if (l.sold > 0) {
            val k = rnd.nextInt(rows.size)
            rows = rows.mapIndexed { i, r -> if (i == k) r.copy(soldOut = true) else r }
        }
        if (l.sale) {
            val k = rows.indices.filter { !rows[it].soldOut }.random(rnd)
            rows = rows.mapIndexed { i, r -> if (i == k) r.copy(sale = listOf(100, 200, 300).random(rnd)) else r }
        }
        val board = MenuBoard(
            rows, l.pictures,
            open = if (l.notice) listOf(9, 10, 11).random(rnd) else null,
            close = if (l.notice) listOf(17, 18, 19, 20).random(rnd) else null,
            closedDay = if (l.notice) days.random(rnd) else null,
            bundle = if (l.bundle) { val n = 3; val cheap = rows.filter { !it.soldOut }.minOf { it.now }; n to (cheap * n - listOf(200, 300, 500).random(rnd)).coerceAtLeast(cheap * 2) } else null,
        )
        // 손님 물음: 단계의 물음 종류를 차례로 돌며 3개(높은 단계 4개), 같은 물음은 두 번 하지 않는다
        val want = if (l.asks.size >= 4) 4 else 3
        val qs = ArrayList<MenuQ>()
        val asks = l.asks.shuffled(rnd)
        var k = 0
        // 모자라면 이 단계에 알맞은 쉬운 물음으로 채운다 (값 찾기·견주기)
        val spare = listOf(P, CO, CH, if (l.items >= 5) TO else P)
        while (qs.size < want && k < 60) {
            val a = if (k < 30) asks[k % asks.size] else spare[k % spare.size]
            one(a, board, l.opts, rnd)?.let { q -> if (qs.none { it.text == q.text }) qs += q }
            k++
        }
        return MenuTask(board, qs)
    }

    private fun opts(answer: String, pool: List<String>, n: Int, rnd: Random, keepOrder: Boolean = false): Pair<List<String>, Int> {
        val o = (listOf(answer) + pool.filter { it != answer }.distinct().shuffled(rnd)).take(n)
        val out = if (keepOrder) o.sortedBy { s -> s.filter { it.isDigit() }.toIntOrNull() ?: 0 } else o.shuffled(rnd)
        return out to out.indexOf(answer)
    }

    private fun near(v: Int, step: Int = 100) = listOf(v + step, v - step, v + 2 * step, v - 2 * step, v + 5 * step, v + 10 * step).filter { it > 0 }

    private fun one(a: MenuAsk, b: MenuBoard, n: Int, rnd: Random): MenuQ? {
        val rows = b.rows
        val avail = rows.filter { !it.soldOut }
        fun idx(r: MenuRow) = rows.indexOf(r)
        fun name(r: MenuRow) = "${r.filling.label} 붕어빵"
        return when (a) {
            MenuAsk.PRICE -> {
                val r = avail.random(rnd)
                val (o, i) = opts(won(r.now), rows.map { won(it.now) } + near(r.now).map { won(it) }, n, rnd, true)
                MenuQ(a, "${name(r)}은 하나에 얼마예요?", o, i, listOf(idx(r)), false, "${name(r)} 줄을 따라가면 ${won(r.now)}이에요.")
            }
            MenuAsk.CHEAPEST, MenuAsk.PRICIEST -> {
                val r = if (a == MenuAsk.CHEAPEST) avail.minBy { it.now } else avail.maxBy { it.now }
                val (o, i) = opts(name(r), avail.map { name(it) }, n, rnd)
                MenuQ(a, if (a == MenuAsk.CHEAPEST) "지금 살 수 있는 것 중 가장 싼 붕어빵은?" else "지금 살 수 있는 것 중 가장 비싼 붕어빵은?", o, i, listOf(idx(r)), false,
                    "값을 하나씩 견주어 보면 ${name(r)}이 ${won(r.now)}으로 가장 ${if (a == MenuAsk.CHEAPEST) "싸요" else "비싸요"}.")
            }
            MenuAsk.SOLD_OUT -> {
                val r = rows.firstOrNull { it.soldOut } ?: return null
                val (o, i) = opts(name(r), rows.map { name(it) }, n, rnd)
                MenuQ(a, "오늘 살 수 없는 붕어빵은?", o, i, listOf(idx(r)), false, "'다 팔렸어요' 표가 붙은 것은 ${name(r)}이에요.")
            }
            MenuAsk.COMPARE -> {
                val two = avail.shuffled(rnd).take(2).takeIf { it.size == 2 } ?: return null
                val hi = two.maxBy { it.now }
                val (o, i) = opts(name(hi), two.map { name(it) } + "값이 같아요", minOf(n, 3), rnd)
                MenuQ(a, "${two[0].filling.label} 붕어빵과 ${two[1].filling.label} 붕어빵 중 더 비싼 것은?", o, i, two.map { idx(it) }, false,
                    "${won(two[0].now)}과 ${won(two[1].now)}을 견주면 ${name(hi)}이 더 비싸요.")
            }
            MenuAsk.TOTAL -> {
                val r = avail.random(rnd); val k = rnd.nextInt(2, 4)
                val t = r.now * k
                val (o, i) = opts(won(t), near(t).map { won(it) } + won(r.now) + won(r.now * (k + 1)), n, rnd, true)
                MenuQ(a, "${name(r)} ${countWord(k)} 개는 모두 얼마예요?", o, i, listOf(idx(r)), false, "${won(r.now)}씩 ${k}개: ${(1..k).joinToString(" + ") { won(r.now) }} = ${won(t)}이에요.")
            }
            MenuAsk.BUDGET -> {
                // 가진 돈으로 살 수 있는 것이 딱 하나가 되게
                val sorted = avail.sortedBy { it.now }
                if (sorted.size < 2 || sorted[0].now == sorted[1].now) return null
                val money = sorted[0].now + (sorted[1].now - sorted[0].now) / 2 / 100 * 100
                if (money < sorted[0].now || money >= sorted[1].now) return null
                val r = sorted[0]
                val (o, i) = opts(name(r), avail.map { name(it) }, n, rnd)
                MenuQ(a, "${won(money)}이 있어요. 하나 살 수 있는 붕어빵은?", o, i, listOf(idx(r)), false, "${won(money)}보다 싸거나 같은 것은 ${name(r)}(${won(r.now)})뿐이에요.")
            }
            MenuAsk.OPEN, MenuAsk.CLOSE -> {
                val h = (if (a == MenuAsk.OPEN) b.open else b.close) ?: return null
                val pool = listOf(b.open!!, b.close!!, h + 1, h - 1, h + 2).map { timeText(it) }
                val (o, i) = opts(timeText(h), pool, n, rnd)
                MenuQ(a, if (a == MenuAsk.OPEN) "가게는 몇 시에 문을 열어요?" else "가게는 몇 시에 문을 닫아요?", o, i, emptyList(), true,
                    "아래 안내문의 '${if (a == MenuAsk.OPEN) "여는 시간" else "닫는 시간"}'을 보면 ${timeText(h)}예요.")
            }
            MenuAsk.CLOSED_DAY -> {
                val d = b.closedDay ?: return null
                val (o, i) = opts(d, days, n, rnd)
                MenuQ(a, "가게가 쉬는 날은 무슨 요일이에요?", o, i, emptyList(), true, "안내문에 '쉬는 날: ${d}'이라고 쓰여 있어요.")
            }
            MenuAsk.SALE_PRICE -> {
                val r = rows.firstOrNull { it.sale > 0 } ?: return null
                val (o, i) = opts(won(r.now), listOf(won(r.price), won(r.sale), won(r.price + r.sale)) + near(r.now).map { won(it) }, n, rnd, true)
                MenuQ(a, "오늘 할인하는 ${name(r)}은 얼마예요?", o, i, listOf(idx(r)), false, "${won(r.price)}에서 ${won(r.sale)} 할인하면 ${won(r.price)} − ${won(r.sale)} = ${won(r.now)}이에요.")
            }
            MenuAsk.BUNDLE_SAVE -> {
                val (k, v) = b.bundle ?: return null
                val r = avail.minBy { it.now }
                val save = r.now * k - v
                if (save <= 0) return null
                val (o, i) = opts(won(save), near(save).map { won(it) } + won(v), n, rnd, true)
                MenuQ(a, "${name(r)} ${k}개를 하나씩 사는 것보다 '${k}개 묶음'으로 사면 얼마를 아껴요?", o, i, listOf(idx(r)), true,
                    "하나씩 사면 ${won(r.now)} × ${k} = ${won(r.now * k)}, 묶음은 ${won(v)}. ${won(r.now * k)} − ${won(v)} = ${won(save)}을 아껴요.")
            }
            MenuAsk.CHANGE_BACK -> {
                val r = avail.random(rnd); val k = rnd.nextInt(1, 4)
                val t = r.now * k
                val paid = listOf(1000, 2000, 5000, 10000).first { it > t }
                val ch = paid - t
                val (o, i) = opts(won(ch), near(ch).map { won(it) } + won(t), n, rnd, true)
                MenuQ(a, "${name(r)} ${countWord(k)} 개를 사고 ${won(paid)}을 냈어요. 거스름돈은?", o, i, listOf(idx(r)), false,
                    "값은 ${won(t)}. ${won(paid)} − ${won(t)} = ${won(ch)}을 돌려받아요.")
            }
            MenuAsk.TOTAL_MIX -> {
                val two = avail.shuffled(rnd).take(2).takeIf { it.size == 2 } ?: return null
                val k1 = rnd.nextInt(1, 3); val k2 = rnd.nextInt(1, 3)
                val t = two[0].now * k1 + two[1].now * k2
                val (o, i) = opts(won(t), near(t).map { won(it) } + won(two[0].now * k1) + won(two[0].now + two[1].now), n, rnd, true)
                MenuQ(a, "${two[0].filling.label} 붕어빵 ${countWord(k1)} 개와 ${two[1].filling.label} 붕어빵 ${countWord(k2)} 개는 모두 얼마예요?", o, i, two.map { idx(it) }, false,
                    "${won(two[0].now * k1)} + ${won(two[1].now * k2)} = ${won(t)}이에요.")
            }
            MenuAsk.HOURS_SPAN -> {
                val o0 = b.open ?: return null; val c0 = b.close ?: return null
                val span = c0 - o0
                val (o, i) = opts("${span}시간", listOf(abs(c0 - 12 - o0), span - 1, span + 1, span + 2).filter { it > 0 && it != span }.map { "${it}시간" }, n, rnd, true)
                MenuQ(a, "가게는 하루에 몇 시간 동안 문을 열어요?", o, i, emptyList(), true, "${timeText(o0)}부터 ${timeText(c0)}까지 한 시간씩 세면 ${span}시간이에요.")
            }
            MenuAsk.BUDGET_COUNT -> {
                val r = avail.random(rnd)
                val money = listOf(2000, 3000, 5000).random(rnd)
                val k = money / r.now
                if (k < 1) return null
                val (o, i) = opts("${k}개", listOf(k - 1, k + 1, k + 2).filter { it > 0 }.map { "${it}개" }, n, rnd, true)
                MenuQ(a, "${won(money)}으로 ${name(r)}을 몇 개까지 살 수 있어요?", o, i, listOf(idx(r)), false,
                    "${won(r.now)}씩 더해 보면 ${k}개에 ${won(r.now * k)}. 하나 더 사면 ${won(r.now * (k + 1))}이라 돈이 모자라요.")
            }
        }
    }

    fun stars(firstTry: Int, total: Int): Int = Regulars.stars(firstTry, total)
}

// ═══ 15. 배달 가기: 마을 지도에서 길 찾기 (공간·방향·계획) ═══
enum class Dir(val dx: Int, val dy: Int, val label: String) {
    UP(0, -1, "위"), RIGHT(1, 0, "오른쪽"), DOWN(0, 1, "아래"), LEFT(-1, 0, "왼쪽");

    fun left() = entries[(ordinal + 3) % 4]
    fun right() = entries[(ordinal + 1) % 4]
}

/** 마을 건물: 집은 지붕 색으로, 나머지는 이름으로 구별한다 */
enum class Place(val label: String, val roof: Long) {
    SHOP("붕어빵 가게", 0xFFEB5043),
    RED("빨간 지붕 집", 0xFFE5533D), BLUE("파란 지붕 집", 0xFF3D7FE0), YELLOW("노란 지붕 집", 0xFFF2B630),
    GREEN("초록 지붕 집", 0xFF2FA86A), PURPLE("보라 지붕 집", 0xFF9B6CF0), PINK("분홍 지붕 집", 0xFFFF6FA6),
    SCHOOL("학교", 0xFFC9774A), PARK("공원", 0xFF5FB86B), LIBRARY("도서관", 0xFF7A8BA6), HOSPITAL("병원", 0xFFF4F4F4),
}

/** 건물: 길모퉁이(문 앞 node)와, 그 모퉁이에 붙은 구역 쪽(dx, dy: ±1) */
data class Building(val place: Place, val node: Int, val sx: Int, val sy: Int)

/** 길: 두 node 사이 (작은 번호 먼저) */
data class Road(val a: Int, val b: Int) { companion object { fun of(x: Int, y: Int) = if (x < y) Road(x, y) else Road(y, x) } }

data class Town(val cols: Int, val rows: Int, val blocked: Set<Road>, val buildings: List<Building>) {
    fun xy(n: Int) = n % cols to n / cols
    fun node(x: Int, y: Int) = y * cols + x
    fun inside(x: Int, y: Int) = x in 0 until cols && y in 0 until rows
    /** 갈 수 있으면 다음 node, 아니면 null (마을 밖·공사 중) */
    fun step(n: Int, d: Dir): Int? {
        val (x, y) = xy(n); val nx = x + d.dx; val ny = y + d.dy
        if (!inside(nx, ny)) return null
        val m = node(nx, ny)
        return if (Road.of(n, m) in blocked) null else m
    }
    fun shop() = buildings.first { it.place == Place.SHOP }.node
    fun at(p: Place) = buildings.first { it.place == p }.node

    /** 가장 짧은 길 (지나는 길모퉁이들, from 빼고). 못 가면 빈 목록 */
    fun path(from: Int, to: Int): List<Int> {
        val prev = IntArray(cols * rows) { -2 }; prev[from] = -1
        val q = ArrayDeque<Int>(); q += from
        while (q.isNotEmpty()) {
            val n = q.removeFirst()
            if (n == to) break
            for (d in Dir.entries) { val m = step(n, d) ?: continue; if (prev[m] == -2) { prev[m] = n; q += m } }
        }
        if (prev[to] == -2) return emptyList()
        val out = ArrayList<Int>(); var at = to
        while (at != from) { out += at; at = prev[at] }
        return out.reversed()
    }

    /** 가장 짧은 길의 칸 수 (못 가면 -1) */
    fun distance(from: Int, to: Int): Int {
        val dist = IntArray(cols * rows) { -1 }; dist[from] = 0
        val q = ArrayDeque<Int>(); q += from
        while (q.isNotEmpty()) {
            val n = q.removeFirst()
            if (n == to) return dist[n]
            for (d in Dir.entries) { val m = step(n, d) ?: continue; if (dist[m] < 0) { dist[m] = dist[n] + 1; q += m } }
        }
        return -1
    }
}

/** 배달 한 번: 차례대로 갈 곳, 처음 바라보는 쪽 (앞으로·돌기 단추를 쓸 때) */
data class DeliveryTask(
    val town: Town, val targets: List<Place>, val facing: Dir,
    val shortest: Boolean, val plan: Boolean, val relative: Boolean, val pin: Boolean,
) {
    /** 가게에서 차례대로 모두 들르는 가장 짧은 칸 수 */
    val best: Int get() {
        var at = town.shop(); var sum = 0
        targets.forEach { p -> val t = town.at(p); sum += town.distance(at, t); at = t }
        return sum
    }
}

object Delivery {
    /** (가로 길모퉁이 수, 세로, 공사 중 길, 배달할 곳 수, 가장 짧게, 미리 길 짜기, 앞으로·돌기 단추, 핀 보이기) */
    private data class L(
        val cols: Int, val rows: Int, val blocked: Int, val targets: Int,
        val shortest: Boolean = false, val plan: Boolean = false, val relative: Boolean = false, val pin: Boolean = false,
    )

    /** 30단계: 핀 보고 가기 → 말로만 듣고 가기 → 가장 짧은 길 → 미리 길 짜기 → 두세 곳 → 내 쪽에서 왼쪽·오른쪽 */
    private val table = listOf(
        L(3, 3, 0, 1, pin = true), L(4, 3, 0, 1, pin = true), L(4, 3, 1, 1, pin = true), L(4, 4, 1, 1, pin = true), L(4, 4, 1, 1),
        L(4, 4, 1, 1, shortest = true, pin = true), L(4, 4, 2, 1, shortest = true), L(5, 4, 2, 1, shortest = true), L(5, 4, 3, 1, shortest = true),
        L(4, 4, 1, 1, plan = true, pin = true), L(4, 4, 2, 1, plan = true), L(5, 4, 2, 1, shortest = true, plan = true), L(5, 4, 3, 1, shortest = true, plan = true),
        L(4, 4, 1, 2, shortest = true), L(5, 4, 2, 2, shortest = true), L(5, 5, 3, 2, shortest = true),
        L(4, 4, 0, 1, relative = true, pin = true), L(4, 4, 1, 1, relative = true), L(5, 4, 2, 1, relative = true), L(5, 4, 2, 1, shortest = true, relative = true),
        L(5, 5, 3, 1, shortest = true, relative = true), L(5, 4, 2, 2, shortest = true, plan = true), L(5, 5, 3, 2, shortest = true, plan = true),
        L(4, 4, 1, 1, plan = true, relative = true), L(5, 4, 2, 1, plan = true, relative = true), L(5, 4, 2, 2, shortest = true, relative = true),
        L(5, 5, 3, 2, shortest = true, relative = true), L(5, 5, 3, 2, plan = true, relative = true), L(5, 5, 4, 3, shortest = true),
        L(5, 5, 4, 3, shortest = true, plan = true, relative = true),
    )

    fun rounds(level: Int) = if (table.atLevel(level).targets >= 2) 2 else 3

    fun make(level: Int, rnd: Random): List<DeliveryTask> {
        val l = table.atLevel(level)
        val town = town(l, rnd)
        // 같은 마을에서 여러 번 (지도에 익숙해지게), 갈 곳은 매번 다르게
        val houses = town.buildings.map { it.place }.filter { it != Place.SHOP }.shuffled(rnd)
        return List(rounds(level)) { r ->
            val t = (houses.drop(r * l.targets) + houses).take(l.targets).distinct()
            DeliveryTask(town, t, Dir.entries.random(rnd), l.shortest, l.plan, l.relative, l.pin)
        }
    }

    private fun town(l: L, rnd: Random): Town {
        repeat(200) {
            // 구역(길로 둘러싸인 네모)마다 건물 하나까지, 문은 구역의 네 모퉁이 중 하나
            val blocks = (0 until (l.cols - 1) * (l.rows - 1)).shuffled(rnd)
            val placesWanted = listOf(Place.SHOP) + (listOf(Place.RED, Place.BLUE, Place.YELLOW, Place.GREEN, Place.PURPLE, Place.PINK).shuffled(rnd).take(3) +
                listOf(Place.SCHOOL, Place.PARK, Place.LIBRARY, Place.HOSPITAL).shuffled(rnd)).take(minOf(blocks.size - 1, 3 + l.targets * 2))
            val used = HashSet<Int>()
            val bs = ArrayList<Building>()
            for ((k, p) in placesWanted.withIndex()) {
                val b = blocks.getOrNull(k) ?: break
                val bx = b % (l.cols - 1); val by = b / (l.cols - 1)
                val corners = listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1).shuffled(rnd)
                val c = corners.firstOrNull { (cx, cy) -> (by + cy) * l.cols + bx + cx !in used } ?: continue
                val node = (by + c.second) * l.cols + bx + c.first
                used += node
                // 건물은 문 앞 모퉁이에서 구역 쪽으로
                bs += Building(p, node, if (c.first == 0) 1 else -1, if (c.second == 0) 1 else -1)
            }
            val roads = ArrayList<Road>()
            for (y in 0 until l.rows) for (x in 0 until l.cols) {
                val n = y * l.cols + x
                if (x + 1 < l.cols) roads += Road.of(n, n + 1)
                if (y + 1 < l.rows) roads += Road.of(n, n + l.cols)
            }
            val blocked = roads.shuffled(rnd).take(l.blocked).toSet()
            val t = Town(l.cols, l.rows, blocked, bs)
            val shop = t.shop()
            // 모든 건물에 갈 수 있고, 가게와 너무 가깝지 않게
            if (bs.size >= 2 && bs.all { t.distance(shop, it.node) >= 0 } && bs.filter { it.place != Place.SHOP }.all { t.distance(shop, it.node) >= 1 }) return t
        }
        error("마을을 만들 수 없어요")
    }

    /** 부딪힘(막힌 길·마을 밖)과 더 간 칸: 가장 짧게 단계는 더 간 칸도 센다 */
    fun stars(task: DeliveryTask, bumps: Int, steps: Int): Int {
        val extra = (steps - task.best).coerceAtLeast(0)
        val slack = if (task.shortest) 0 else 2
        return when {
            bumps == 0 && extra <= slack -> 3
            bumps <= 2 && extra <= slack + 4 -> 2
            else -> 1
        }
    }

    /** 앞으로·돌기 단추: 바라보는 쪽에서 왼쪽·오른쪽 */
    fun turnText(from: Dir, to: Dir): String = when (to) {
        from -> "앞으로"
        from.left() -> "왼쪽으로 돌아요"
        from.right() -> "오른쪽으로 돌아요"
        else -> "뒤로 돌아요"
    }
}
