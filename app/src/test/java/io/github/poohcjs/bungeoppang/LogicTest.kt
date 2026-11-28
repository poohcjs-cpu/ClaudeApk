package io.github.poohcjs.bungeoppang

import io.github.poohcjs.bungeoppang.game.Bake
import io.github.poohcjs.bungeoppang.game.Bakedness
import io.github.poohcjs.bungeoppang.game.Change
import io.github.poohcjs.bungeoppang.game.DayPlan
import io.github.poohcjs.bungeoppang.game.Doneness
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Ingredient
import io.github.poohcjs.bungeoppang.game.LevelChange
import io.github.poohcjs.bungeoppang.game.LevelState
import io.github.poohcjs.bungeoppang.game.MAX_LEVEL
import io.github.poohcjs.bungeoppang.game.Order
import io.github.poohcjs.bungeoppang.game.OrderTask
import io.github.poohcjs.bungeoppang.game.Pack
import io.github.poohcjs.bungeoppang.game.Pricing
import io.github.poohcjs.bungeoppang.game.Recipe
import io.github.poohcjs.bungeoppang.game.RoundResult
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Step
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.eulReul
import io.github.poohcjs.bungeoppang.game.won
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 놀이 규칙: 모든 단계 × 여러 번 만들어 보며 늘 말이 되는지 */
class LogicTest {
    private val starter = listOf(Filling.RED_BEAN, Filling.CUSTARD, Filling.SWEET_POTATO)

    @Test fun staircaseLevels() {
        var s = LevelState()
        var ch: LevelChange
        s.after(3).let { (n, c) -> s = n; ch = c }
        assertEquals(LevelChange.SAME, ch); assertEquals(1, s.level)
        s.after(3).let { (n, c) -> s = n; ch = c }
        assertEquals(LevelChange.UP, ch); assertEquals(2, s.level)
        // 별 2개는 연속을 끊는다
        s = s.after(3).first.after(2).first.after(3).first
        assertEquals(2, s.level)
        s = s.after(1).first
        s.after(1).let { (n, c) -> s = n; ch = c }
        assertEquals(LevelChange.DOWN, ch); assertEquals(1, s.level)
        // 1단계 아래로는 내려가지 않고, 맨 위 위로는 오르지 않는다
        assertEquals(1, LevelState(1).after(1).first.after(1).first.level)
        assertEquals(MAX_LEVEL, LevelState(MAX_LEVEL).after(3).first.after(3).first.level)
    }

    @Test fun recipeTasksMakeSense() {
        val rnd = Random(1)
        for (level in 1..MAX_LEVEL) repeat(50) {
            val t = Recipe.make(level, rnd)
            assertEquals(Ingredient.FLOUR, t.items[0].first)
            assertTrue(t.items.all { it.second in 1..5 })
            assertTrue(t.shelf.containsAll(t.items.map { it.first }))
            assertEquals(t.shelf.size, t.shelf.distinct().size)
            assertTrue("단계가 오르면 재료가 늘거나 같다", t.items.size >= if (level >= 5) 4 else 2)
        }
        val t = Recipe.make(2, Random(5))
        val right = t.items.toMap()
        assertTrue(Recipe.check(t, right).perfect)
        assertEquals(3, Recipe.stars(Recipe.check(t, right), peeked = false))
        assertEquals(2, Recipe.stars(Recipe.check(t, right), peeked = true))
        // 레시피에 없는 재료를 넣으면 틀린 것
        val extra = t.shelf.firstOrNull { it !in right } ?: Ingredient.HONEY
        assertEquals(1, Recipe.check(t, right + (extra to 1)).errors)
    }

    @Test fun bakeTasksMakeSense() {
        for (level in 1..MAX_LEVEL) repeat(30) {
            val t = Bake.make(level, Random(level * 100 + it), starter)
            assertTrue(t.tools.containsAll(t.steps.map { it.tool }))
            assertEquals(Step.TAKE, t.steps.last())
            assertEquals(Step.FLIP, t.steps[t.steps.size - 2])
            assertTrue(t.steps.indexOf(t.cookStartsAfter) < t.steps.indexOf(Step.FLIP))
            if (level < 4) assertEquals(null, t.decoy)
            assertEquals(Doneness.GOOD, t.judge(1f))
            assertEquals(Doneness.UNDER, t.judge(0.5f))
            assertEquals(Doneness.OVER, t.judge(1.6f))
        }
        assertEquals(3, Bake.stars(0, 2))
        assertEquals(2, Bake.stars(1, 2))
        assertEquals(2, Bake.stars(0, 1))
        assertEquals(1, Bake.stars(3, 0))
    }

    @Test fun orderSpeechSoundsNatural() {
        val t = OrderTask(Animal.CAT, listOf(Filling.RED_BEAN to 2, Filling.CUSTARD to 1), 5, starter, null)
        assertEquals("팥 붕어빵 두 개랑 슈크림 붕어빵 한 개 주세요!", t.speech())
        assertEquals("팥 2개, 슈크림 1개", t.short())
        assertEquals(0, Order.errors(t, mapOf(Filling.RED_BEAN to 2, Filling.CUSTARD to 1)))
        assertEquals(2, Order.errors(t, mapOf(Filling.RED_BEAN to 3, Filling.SWEET_POTATO to 0, Filling.CUSTARD to 0)))
        for (level in 1..MAX_LEVEL) repeat(30) {
            val o = Order.make(level, Random(it), starter)
            assertTrue(o.tray.containsAll(o.items.map { it.first }))
            assertEquals(o.items.size, o.items.map { it.first }.distinct().size)
        }
    }

    @Test fun changeIsAlwaysPayableWithOfferedMoney() {
        for (level in 1..MAX_LEVEL) repeat(200) {
            val t = Change.make(level, Random(level * 1000 + it))
            assertTrue("값보다 많이 낸다 $t", t.paidSum > t.total)
            assertTrue(t.change > 0)
            assertTrue("내줄 수 있는 돈으로 거스름돈을 만들 수 있다 $t", Change.fewestCoins(t.change, t.coins) < 30)
            val ch = Change.totalChoices(t, Random(it))
            assertTrue(t.total in ch); assertEquals(3, ch.distinct().size); assertTrue(ch.all { it > 0 })
        }
        assertEquals(3, Change.fewestCoins(700, listOf(500, 100)))
    }

    @Test fun pricingFindsBestAndFewerBuyAtHigherPrice() {
        for (level in 1..MAX_LEVEL) repeat(30) {
            val d = Pricing.make(level, Random(level * 7 + it))
            val best = Pricing.best(d)
            assertTrue(Pricing.candidates(d).all { Pricing.profit(d, it) <= Pricing.profit(d, best) })
            if (d.rival == null) {
                var last = Int.MAX_VALUE
                for (p in Pricing.MIN..Pricing.MAX step Pricing.STEP) {
                    val n = Pricing.buys(d, p).count { it }
                    assertTrue(n <= last); last = n
                }
            }
        }
        val d = Pricing.make(3, Random(2))
        val best = Pricing.best(d)
        val r = listOf(RoundResult(best, Pricing.buys(d, best), 5))
        assertEquals(3, Pricing.stars(d, r, reflectionRight = true))
        assertTrue(Pricing.stars(d, listOf(RoundResult(Pricing.MAX, Pricing.buys(d, Pricing.MAX), 0)), false) <= 2)
    }

    @Test fun packScheduleFollowsRules() {
        for (level in 1..MAX_LEVEL) repeat(20) {
            val t = Pack.make(level, Random(level * 31 + it), starter)
            assertTrue(t.items.size >= 12)
            assertTrue(t.items.all { it.at + it.life <= t.durationMs })
            // 같은 칸에 두 개가 겹치지 않는다
            t.items.groupBy { it.slot }.values.forEach { list ->
                list.sortedBy { it.at }.zipWithNext().forEach { (a, b) -> assertTrue(b.at >= a.at + a.life) }
            }
            t.items.forEach { assertEquals(it.target, t.ruleAt(it.at).test(it.bake, it.filling)) }
            val targets = t.items.count { it.target }
            assertTrue("담을 것과 참을 것이 모두 나온다", targets > 0 && targets < t.items.size)
        }
        val t = Pack.make(1, Random(3), starter)
        val all = t.items.indices.filter { t.items[it].target }.toSet()
        assertEquals(1f, Pack.score(t, all).accuracy, 0.001f)
        assertEquals(3, Pack.score(t, all).stars)
        assertTrue(Pack.score(t, t.items.indices.toSet()).accuracy < 1f)
        assertEquals(Bakedness.GOLDEN, Bakedness.entries.first { Pack.golden().test(it, Filling.RED_BEAN) })
    }

    @Test fun koreanParticlesAndMoney() {
        assertEquals("팥을", eulReul("팥"))
        assertEquals("고구마를", eulReul("고구마"))
        assertEquals("슈크림을", eulReul("슈크림"))
        assertEquals("1,500원", won(1500))
    }

    @Test fun dayPlansCoverEverySkill() {
        val all = (0 until 4).flatMap { DayPlan.forDay(it) }.toSet()
        assertEquals(Skill.entries.toSet(), all)
        assertFalse(DayPlan.forDay(5).isEmpty())
    }
}
