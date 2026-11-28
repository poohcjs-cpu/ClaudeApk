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
    fun make(level: Int, rnd: Random): RecipeTask {
        // (재료 수, 가장 많은 양, 섞이는 다른 재료 수, 보여 주는 시간)
        val (n, maxAmt, distract, secs) = when (level) {
            1 -> Spec(2, 2, 0, null)
            2 -> Spec(2, 3, 1, null)
            3 -> Spec(3, 3, 1, null)
            4 -> Spec(3, 4, 2, null)
            5 -> Spec(4, 4, 2, null)
            else -> Spec(5, 4, 3, 12)
        }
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
    )
}

private data class Spec(val a: Int, val b: Int, val c: Int, val d: Int?)

// ═══ 2. 붕어빵 굽기: 순서 기억 + 알맞은 때 기다리기 (순서·계획·참기) ═════════════
enum class Tool(val label: String) {
    BRUSH("기름솔"), PITCHER("반죽 주전자"), SCOOP("속 숟가락"), FLIP("뒤집기"), TONGS("집게"),
    SALT("소금통"), SUGAR("설탕통"), WATER("물컵"), OTHER_SCOOP("다른 속"),
}

enum class Step(val tool: Tool) {
    OIL(Tool.BRUSH), BATTER(Tool.PITCHER), FILL(Tool.SCOOP), COVER(Tool.PITCHER), FLIP(Tool.FLIP), TAKE(Tool.TONGS);

    fun label(f: Filling) = when (this) {
        OIL -> "틀에 기름 바르기"
        BATTER -> "반죽 붓기"
        FILL -> "${f.label} 넣기"
        COVER -> "반죽으로 덮기"
        FLIP -> "뒤집기"
        TAKE -> "꺼내기"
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
    /** 이 단계 뒤부터 굽기 시작 (속을 넣거나 덮은 뒤) */
    val cookStartsAfter: Step get() = if (Step.COVER in steps) Step.COVER else Step.FILL

    fun judge(d: Float): Doneness = when {
        d < window.start -> Doneness.UNDER
        d > window.endInclusive -> Doneness.OVER
        else -> Doneness.GOOD
    }
}

object Bake {
    fun make(level: Int, rnd: Random, fillings: List<Filling>, slow: Boolean = false): BakeTask {
        val steps = when (level) {
            1 -> listOf(Step.BATTER, Step.FILL, Step.FLIP, Step.TAKE)
            2 -> listOf(Step.OIL, Step.BATTER, Step.FILL, Step.FLIP, Step.TAKE)
            else -> listOf(Step.OIL, Step.BATTER, Step.FILL, Step.COVER, Step.FLIP, Step.TAKE)
        }
        val filling = fillings.random(rnd)
        val decoy = if (level >= 4) fillings.filter { it != filling }.randomOrNull(rnd) else null
        val extra = when (level) {
            1, 2 -> emptyList()
            3 -> listOf(Tool.SALT)
            4 -> listOf(Tool.SALT, Tool.OTHER_SCOOP)
            else -> listOf(Tool.SALT, Tool.SUGAR, Tool.OTHER_SCOOP)
        }.filter { it != Tool.OTHER_SCOOP || decoy != null }
        val tools = (steps.map { it.tool }.distinct() + extra).shuffled(rnd)
        val speed = when (level) { 1, 2 -> 0.2f; 3 -> 0.23f; 4 -> 0.26f; 5 -> 0.3f; else -> 0.34f } * (if (slow) 0.75f else 1f)
        val window = when (level) { 1, 2 -> 0.72f..1.32f; 3 -> 0.76f..1.28f; 4 -> 0.8f..1.25f; else -> 0.84f..1.2f }
        return BakeTask(steps, tools, filling, decoy, speed, window, if (level >= 6) 8 else null)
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
    private val chats = listOf("오늘 정말 춥네요!", "냄새가 정말 좋아요!", "학교 끝나고 왔어요.", "눈이 펑펑 와요!", "친구랑 나눠 먹을 거예요.")

    fun make(level: Int, rnd: Random, fillings: List<Filling>, slow: Boolean = false): OrderTask {
        val (kinds, maxN, hide) = when (level) {
            1 -> Triple(1, 2, null)
            2 -> Triple(1, 3, 5)
            3 -> Triple(2, 2, 6)
            4 -> Triple(2, 3, 6)
            5 -> Triple(3, 2, 7)
            else -> Triple(3, 3, 7)
        }
        val chosen = fillings.shuffled(rnd).take(kinds.coerceAtMost(fillings.size))
        val items = chosen.map { it to 1 + rnd.nextInt(maxN) }
        // 1단계는 주문한 맛만, 2단계부터는 다른 맛 하나가 섞인다
        val tray = (chosen + fillings.filter { it !in chosen }.shuffled(rnd).take(if (level >= 2) 1 else 0)).sortedBy { it.ordinal }
        return OrderTask(
            Animal.entries.random(rnd), items, hide?.let { if (slow) it + 3 else it }, tray,
            if (level >= 6) chats.random(rnd) else null,
        )
    }

    fun errors(task: OrderTask, given: Map<Filling, Int>): Int {
        val want = task.items.toMap()
        return (want.keys + given.keys).sumOf { abs((want[it] ?: 0) - (given[it] ?: 0)) }
    }

    fun stars(errors: Int, replays: Int, freeReplays: Int) = starsFor(errors, replays > freeReplays)
}

// ═══ 4. 거스름돈: 값 셈하기 + 거스름돈 (수·돈 개념) ══════════════════════
data class ChangeTask(
    val unit: Int,
    val qty: Int,
    /** 손님이 낸 돈 (지폐·동전) */
    val paid: List<Int>,
    /** 내줄 수 있는 동전 */
    val coins: List<Int>,
    /** 먼저 '모두 얼마?'를 묻는다 (두 걸음으로 나눠 풀기) */
    val askTotal: Boolean,
    /** 내준 돈의 합계를 보여 준다 */
    val showRunning: Boolean,
    /** 셈 힌트를 처음부터 펼쳐 둔다 */
    val hintOpen: Boolean,
) {
    val total get() = unit * qty
    val paidSum get() = paid.sum()
    val change get() = paidSum - total
}

object Change {
    val BILLS = listOf(10000, 5000, 1000)

    fun make(level: Int, rnd: Random): ChangeTask {
        fun pick(vararg v: Int) = v[rnd.nextInt(v.size)]
        val (unit, qty) = when (level) {
            1 -> 500 to 1
            2 -> pick(300, 600, 700, 800) to 1
            3 -> pick(300, 500) to 2 + rnd.nextInt(2)
            4 -> pick(300, 400, 500, 600) to 2 + rnd.nextInt(3)
            5 -> pick(350, 450, 550) to 1 + rnd.nextInt(3)
            else -> pick(250, 350, 450, 650, 750) to 2 + rnd.nextInt(3)
        }
        val total = unit * qty
        val paid = if (level >= 6) comboOver(total, rnd) else paidFor(total)
        val change = paid.sum() - total
        val coins = when (level) { 1, 2, 3, 4 -> listOf(500, 100); 5 -> listOf(500, 100, 50); else -> listOf(500, 100, 50, 10) }
        // 거스름돈이 천 원을 넘으면 천 원짜리도 내줄 수 있게
        val money = (if (change >= 1000) listOf(1000) else emptyList()) + coins
        return ChangeTask(unit, qty, paid, money, askTotal = level >= 3, showRunning = level <= 4, hintOpen = level <= 3)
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
        val wrong = listOf(t.unit * (t.qty + 1), t.unit * (t.qty - 1), t.unit + t.qty * 100, t.total + 100, t.total - 100)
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

// ═══ 5. 가격 정하기: 해 보고 살펴보고 생각하기 (탐색·예측·되돌아보기) ═══════════
enum class Weather(val label: String, val delta: Int, val count: Int, val note: String) {
    COLD("추운 날", 200, 12, "추운 날엔 붕어빵이 더 먹고 싶어져요"),
    MILD("포근한 날", -100, 8, "포근한 날엔 손님이 조금 적어요"),
}

data class Shopper(val animal: Animal, val maxPay: Int)

data class PriceDay(
    val shoppers: List<Shopper>,
    /** 붕어빵 하나 만드는 데 드는 돈 (0이면 생각하지 않음) */
    val unitCost: Int,
    /** 고를 수 있는 값 (null이면 + − 로 자유롭게) */
    val choices: List<Int>?,
    val weather: Weather?,
    /** 옆 가게 값 */
    val rival: Int?,
    val rounds: Int,
)

data class RoundResult(val price: Int, val buys: List<Boolean>, val predicted: Int) {
    val sold get() = buys.count { it }
}

object Pricing {
    const val MIN = 200
    const val MAX = 2000
    const val STEP = 100

    fun make(level: Int, rnd: Random): PriceDay {
        val weather = if (level >= 4) Weather.entries.random(rnd) else null
        val n = weather?.count ?: 10
        val shoppers = List(n) {
            val base = (900 + rnd.nextGaussian() * 320 + (weather?.delta ?: 0)).roundToInt()
            Shopper(Animal.entries.random(rnd), (base / 100 * 100).coerceIn(300, 1900))
        }
        return PriceDay(
            shoppers = shoppers,
            unitCost = if (level >= 3) 300 else 0,
            choices = when (level) { 1 -> listOf(300, 800, 1500); 2 -> listOf(300, 600, 900, 1400); else -> null },
            weather = weather,
            rival = if (level >= 5) listOf(700, 800, 900).random(rnd) else null,
            rounds = if (level >= 6) 4 else 3,
        )
    }

    /** 이 값이면 누가 살까: 낼 수 있는 돈 이하이고, 옆 가게보다 비싸면 단골(여유 있는 손님)만 산다 */
    fun buys(day: PriceDay, price: Int): List<Boolean> = day.shoppers.map { s ->
        price <= s.maxPay && (day.rival == null || price <= day.rival || s.maxPay >= price + 400)
    }

    fun profit(day: PriceDay, price: Int): Int = buys(day, price).count { it } * (price - day.unitCost)

    fun candidates(day: PriceDay): List<Int> = day.choices ?: (MIN..MAX step STEP).toList()

    /** 가장 많이 버는 값 (같으면 더 싼 값) */
    fun best(day: PriceDay): Int = candidates(day).sorted().maxBy { profit(day, it) }

    /**
     * 별: 해 본 값 중 가장 많이 번 이익이 가장 좋은 값의 이익에 얼마나 가까운지 + 되돌아보기 답이 맞았는지.
     * 예측이 잘 맞으면(±1명) 따로 칭찬한다.
     */
    fun stars(day: PriceDay, rounds: List<RoundResult>, reflectionRight: Boolean): Int {
        val bestProfit = profit(day, best(day)).coerceAtLeast(1)
        val got = rounds.maxOfOrNull { profit(day, it.price) } ?: 0
        val ratio = got.toFloat() / bestProfit
        return when {
            ratio >= 0.85f && reflectionRight -> 3
            ratio >= 0.6f || reflectionRight -> 2
            else -> 1
        }
    }

    fun predictionHits(rounds: List<RoundResult>) = rounds.count { abs(it.predicted - it.sold) <= 1 }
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

    fun make(level: Int, rnd: Random, owned: List<Filling>, slow: Boolean = false): PackTask {
        val two = owned.take(2).ifEmpty { listOf(Filling.RED_BEAN, Filling.CUSTARD) }
        val three = owned.take(3)
        val pick = two.random(rnd)
        val (dur, spawn, life, ratio) = when (level) {
            1 -> Quad(30_000L, 1600L, 2800L, 0.7f)
            2 -> Quad(30_000L, 1400L, 2400L, 0.6f)
            3 -> Quad(30_000L, 1300L, 2300L, 0.55f)
            4 -> Quad(35_000L, 1200L, 2100L, 0.5f)
            5 -> Quad(40_000L, 1150L, 2000L, 0.5f)
            else -> Quad(40_000L, 1050L, 1850L, 0.45f)
        }
        val k = if (slow) 1.3f else 1f
        val rules: List<Pair<Long, PackRule>> = when (level) {
            1, 2 -> listOf(0L to golden())
            3 -> listOf(0L to only(pick))
            4 -> listOf(0L to only(three.random(rnd)))
            5 -> listOf(0L to golden(), (dur * k / 2).toLong() to only(pick))
            else -> listOf(0L to goldenAnd(pick), (dur * k / 2).toLong() to only(two.first { it != pick }))
        }
        val fillings = when (level) { 1, 2, 3 -> two; else -> three }
        val bakes = when (level) { 1, 2 -> Bakedness.entries; 3, 4 -> listOf(Bakedness.GOLDEN); else -> Bakedness.entries }
        val items = ArrayList<PackItem>()
        var t = 900L
        val busy = LongArray(SLOTS)
        val total = (dur * k).toLong()
        val spawnK = (spawn * k).toLong()
        val lifeK = (life * k).toLong()
        // 끝나기 전에 사라질 수 있는 것만 낸다 (마지막에 나와서 누를 틈도 없이 끝나지 않게)
        while (t + lifeK <= total) {
            val free = (0 until SLOTS).filter { busy[it] <= t }
            if (free.isNotEmpty()) {
                val slot = free.random(rnd)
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

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/** 정규분포 (Kotlin Random에는 없음) */
fun Random.nextGaussian(): Double {
    var u: Double; var v: Double; var s: Double
    do { u = nextDouble() * 2 - 1; v = nextDouble() * 2 - 1; s = u * u + v * v } while (s >= 1 || s == 0.0)
    return u * kotlin.math.sqrt(-2 * kotlin.math.ln(s) / s)
}
