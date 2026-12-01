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
import io.github.poohcjs.bungeoppang.game.MonthTheme
import io.github.poohcjs.bungeoppang.game.Weeks
import io.github.poohcjs.bungeoppang.game.Delivery
import io.github.poohcjs.bungeoppang.game.Dir
import io.github.poohcjs.bungeoppang.game.MenuAsk
import io.github.poohcjs.bungeoppang.game.Menus
import io.github.poohcjs.bungeoppang.game.Place
import io.github.poohcjs.bungeoppang.game.RegAsk
import io.github.poohcjs.bungeoppang.game.Regular
import io.github.poohcjs.bungeoppang.game.Regulars
import io.github.poohcjs.bungeoppang.game.Sort
import io.github.poohcjs.bungeoppang.game.SortMode
import io.github.poohcjs.bungeoppang.game.SortRule
import io.github.poohcjs.bungeoppang.game.SortRun
import io.github.poohcjs.bungeoppang.game.Spot
import io.github.poohcjs.bungeoppang.game.SpotChange
import io.github.poohcjs.bungeoppang.game.Order
import io.github.poohcjs.bungeoppang.game.OrderTask
import io.github.poohcjs.bungeoppang.game.Pack
import io.github.poohcjs.bungeoppang.game.Forecast
import io.github.poohcjs.bungeoppang.game.Clue
import io.github.poohcjs.bungeoppang.game.Recipe
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Step
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Feel
import io.github.poohcjs.bungeoppang.game.Channel
import io.github.poohcjs.bungeoppang.game.Feeling
import io.github.poohcjs.bungeoppang.game.Mind
import io.github.poohcjs.bungeoppang.game.Clock
import io.github.poohcjs.bungeoppang.game.ClockAsk
import io.github.poohcjs.bungeoppang.game.ClockTime
import io.github.poohcjs.bungeoppang.game.numJosa
import io.github.poohcjs.bungeoppang.game.yeyo
import io.github.poohcjs.bungeoppang.game.PKind
import io.github.poohcjs.bungeoppang.game.Pattern
import io.github.poohcjs.bungeoppang.game.Tendency
import io.github.poohcjs.bungeoppang.game.Timer
import io.github.poohcjs.bungeoppang.game.TimerMode
import io.github.poohcjs.bungeoppang.game.eulReul
import io.github.poohcjs.bungeoppang.game.won
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
            assertTrue(t.items.all { it.second in 1..8 })
            assertTrue(t.shelf.containsAll(t.items.map { it.first }))
            assertEquals(t.shelf.size, t.shelf.distinct().size)
            assertTrue(t.items.size in 2..7)
            if (level == 1) assertEquals(2, t.items.size)
            if (level == MAX_LEVEL) assertEquals(7, t.items.size)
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
            assertTrue(t.steps.indexOf(Step.FLIP) == t.steps.indexOf(Step.TAKE) - 1)
            assertTrue(t.steps.indexOf(t.cookStartsAfter) < t.steps.indexOf(Step.FLIP))
            if (level < 5) assertEquals(null, t.decoy)
            if (level == 1) assertEquals(4, t.steps.size)
            if (level == MAX_LEVEL) assertEquals(8, t.steps.size)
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

    @Test fun forecastWorldIsConsistent() {
        for (level in 1..MAX_LEVEL) repeat(60) {
            val t = Forecast.make(level, Random(level * 97 + it))
            assertTrue(t.log.size >= 2)
            assertEquals(2, t.days.size)
            (t.log.map { it.customers } + t.actual).forEach { n -> assertTrue("손님 수 $n", n in 1..Forecast.MAX_CUSTOMERS) }
            // 모든 날은 이 놀이의 단서 묶음을 하나씩 가진다
            (t.log.map { it.clues } + t.days).forEach { d -> assertEquals(t.groups.toSet(), d.map { c -> c.group }.toSet()) }
            // 흔들림이 없는 단계: 일지의 손님 수 = 기본 + 단서 영향 (일지를 보면 규칙을 찾을 수 있다)
            if (level <= 16) t.log.forEach { r -> assertEquals(Forecast.expected(t.base, r.clues), r.customers) }
            if (level <= 7) assertTrue("낮은 단계: 오늘은 일지에 있는 날", t.log.any { r -> r.clues == t.days[0] })
            if (level >= 8 && level != 12) assertTrue("높은 단계: 오늘은 일지에 없는 새로운 날 (단계 $level, $it) ${t.log.map { r -> r.clues }} 오늘 ${t.days[0]}", t.log.none { r -> r.clues == t.days[0] })
            // 오늘·내일의 단서는 모두 일지 어딘가에 나와 있다 (경험으로 짐작할 수 있다)
            t.days.flatten().forEach { c -> assertTrue("$c 가 일지에 없음 (단계 $level)", t.log.any { r -> c in r.clues }) }
            // 여름에 눈은 오지 않는다
            t.days.forEach { d -> assertFalse(Clue.SUMMER in d && Clue.SNOW in d) }
            val (opts, ans) = t.reflect
            assertTrue(ans in opts && ans.effect > 0 && opts.count { c -> c.effect > 0 } == 1)
            if (level == 1) assertTrue(t.choices!!.contains(t.actual[0]))
        }
        val t = Forecast.make(5, Random(1))
        assertEquals(3, Forecast.stars(t, t.actual, true))
        assertEquals(2, Forecast.stars(t, t.actual, false))
        assertEquals(1, Forecast.stars(t, t.actual.map { it + 9 }, true))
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

    @Test fun timerRoundsGrowAndGradeFairly() {
        for (level in 1..MAX_LEVEL) repeat(20) {
            val t = Timer.make(level, Random(level * 13 + it))
            assertEquals(Timer.ROUNDS, t.rounds.size)
            t.rounds.forEach { r ->
                assertTrue(r.seconds in 5..45)
                assertTrue(r.visible <= r.seconds)
                if (r.mode == TimerMode.SEE) assertEquals(r.seconds, r.visible)
                if (r.mode == TimerMode.HIDDEN) assertEquals(0, r.visible)
                r.distractAt?.let { d -> assertTrue("손님은 세는 도중에 온다", d > 0 && d < r.seconds) }
                assertEquals(r.mode != TimerMode.SEE, t.askFeel(r))
            }
            if (level == 1) assertTrue(t.rounds.all { r -> r.seconds == 5 && r.mode == TimerMode.SEE })
            if (level == MAX_LEVEL) assertTrue(t.rounds.all { r -> r.mode == TimerMode.HIDDEN && r.distractAt != null })
        }
        // 5초: 0.6초 안은 딱 좋아요, 1.25초 안은 조금 아쉬워요
        assertEquals(3, Timer.grade(5, 5.5f)); assertEquals(3, Timer.grade(5, 4.45f))
        assertEquals(2, Timer.grade(5, 4.0f)); assertEquals(1, Timer.grade(5, 3.0f)); assertEquals(1, Timer.grade(5, 13f))
        // 긴 시간은 더 너그럽게 (20초: 2.4초)
        assertEquals(3, Timer.grade(20, 22.2f)); assertEquals(2, Timer.grade(20, 24f))
        // 천천히 모드는 더 너그럽게
        assertEquals(3, Timer.grade(5, 5.7f, slow = true))
        // 빵 색: 일찍 → 허옇고, 딱 → 노릇, 늦게 → 갈색, 끝까지 → 탐
        assertTrue(Timer.doneness(5, 2f) < 0.6f)
        assertTrue(Timer.doneness(5, 5f) == 1f)
        assertTrue(Timer.doneness(5, 5.4f) in 1f..1.32f && Timer.doneness(5, 4.6f) in 0.72f..1f)
        assertEquals(2f, Timer.doneness(5, 13f), 0.001f)
        assertEquals(Feel.EARLY, Timer.feel(10, 8f)); assertEquals(Feel.RIGHT, Timer.feel(10, 10.8f)); assertEquals(Feel.LATE, Timer.feel(10, 12f))
        assertEquals(Tendency.EARLY, Timer.tendency(listOf(5, 5, 5), listOf(3.9f, 4.2f, 5.1f)))
        assertEquals(Tendency.LATE, Timer.tendency(listOf(5, 5, 5), listOf(6.2f, 6f, 5.1f)))
        assertEquals(Tendency.MIXED, Timer.tendency(listOf(5, 5, 5), listOf(3.9f, 6.2f, 5f)))
        assertEquals(Tendency.ACCURATE, Timer.tendency(listOf(5, 5, 5), listOf(5f, 4.8f, 5.3f)))
        assertEquals(3, Timer.stars(listOf(3, 3, 2))); assertEquals(2, Timer.stars(listOf(3, 2, 2))); assertEquals(1, Timer.stars(listOf(1, 1, 2)))
    }

    @Test fun patternsHaveOneFindableAnswer() {
        for (level in 1..MAX_LEVEL) repeat(80) {
            val tasks = Pattern.make(level, Random(level * 7919 + it), exclude = Animal.CAT)
            assertEquals(Pattern.ROUNDS, tasks.size)
            tasks.forEach { t ->
                val where = "단계 $level, ${t.kind} ${t.seq} ? ${t.ask}"
                assertTrue(where, t.answer in t.options)
                assertEquals(where, t.options.size, t.options.distinct().size)
                assertEquals(where, if (level == 1) 2 else if (level <= 10) 3 else 4, t.options.size)
                assertTrue(where, t.seq.none { p -> p.animal == Animal.CAT })
                assertTrue(where, t.seq.size in 5..14 && t.ask in 1..t.seq.lastIndex)
                // 물어보는 칸 앞에 규칙을 알아볼 만큼 보인다
                assertTrue(where, t.ask >= 2)
                // 규칙이 다른 답을 허락하지 않는다: 보이는 칸들을 만족하는 '되풀이 묶음'이 정답과 다른 답을 내지 않는지
                if (t.kind == PKind.REPEAT) {
                    val period = t.chunks.first()
                    assertTrue(where, t.seq.indices.all { i -> t.seq[i] == t.seq[i % period] })
                    // 정답이 아닌 보기는 그 자리의 규칙과 어긋난다
                    t.options.filter { o -> o != t.answer }.forEach { o -> assertTrue(where, o != t.seq[t.ask % period]) }
                    // 묶음이 적어도 한 번은 통째로 보인 뒤에 묻는다
                    assertTrue(where, t.ask >= period)
                }
                if (t.kind == PKind.COUNT) {
                    assertTrue(where, t.seq.all { p -> p.count in 1..Pattern.MAX_COUNT })
                    assertTrue(where, t.seq.zipWithNext().all { (a, b) -> b.count - a.count == t.step })
                    assertTrue(where, t.options.all { o -> o.count in 1..Pattern.MAX_COUNT })
                }
                if (t.kind == PKind.TWO_CYCLE || t.kind == PKind.TWO_COUNT) {
                    assertTrue(where, t.seq.all { p -> p.animal != null })
                    assertTrue(where, t.options.count { o -> o.animal == t.answer.animal } >= 2)
                }
                if (t.kind == PKind.GROW) assertEquals(where, listOf(2, 3, 4, 5), t.chunks)
                assertTrue(t.rule.isNotBlank() && t.question.endsWith("?"))
                if (level <= 7) assertFalse("낮은 단계는 늘 끝을 묻는다", t.middle)
            }
            if (level == 1) assertTrue(tasks.all { t -> t.kind == PKind.REPEAT && t.chunks.first() == 2 })
        }
        assertEquals(3, Pattern.stars(4, 0)); assertEquals(2, Pattern.stars(3, 0)); assertEquals(2, Pattern.stars(2, 1)); assertEquals(1, Pattern.stars(2, 0))
    }

    @Test fun mindScenesAreFairAndAnswersAreClear() {
        Mind.scenes.forEach { sc ->
            val w = "${sc.tier} ${sc.feeling} ${sc.says} ${sc.call} ${sc.prop}"
            assertTrue(w, sc.keys.isNotEmpty() && sc.channels.containsAll(sc.keys))
            // 표정이 단서면 얼굴에 그 마음이 보여야 하고, 표정과 마음이 다르면 표정은 단서가 아니다
            if (Channel.FACE in sc.keys) assertEquals(w, sc.feeling, sc.face)
            if (sc.face != null && sc.face != sc.feeling) assertFalse(w, Channel.FACE in sc.keys)
            if (sc.tier <= 2) assertEquals(w, setOf(Channel.FACE), sc.keys)
            if (sc.tier == 5) assertTrue("겉과 속이 다른 손님 $w", sc.face != sc.feeling)
            assertFalse(w, sc.feeling in sc.alsoOk)
            assertTrue(w, sc.good.isNotBlank() && sc.why.isNotBlank())
        }
        // 모든 마음이 여러 단계에 고루 나온다
        Feeling.entries.forEach { f -> assertTrue("$f", Mind.scenes.count { it.feeling == f } >= 5) }
        for (level in 1..MAX_LEVEL) repeat(60) {
            val tasks = Mind.make(level, Random(level * 4441 + it), exclude = Animal.BEAR)
            assertEquals(if (level >= 24) 4 else Mind.ROUNDS, tasks.size)
            assertEquals("같은 상황은 한 판에 한 번", tasks.size, tasks.map { t -> t.scene }.distinct().size)
            assertEquals(tasks.size, tasks.map { t -> t.animal }.distinct().size)
            tasks.forEach { t ->
                val sc = t.scene; val w = "단계 $level ${sc.feeling} ${sc.says ?: sc.call ?: sc.prop}"
                assertTrue(w, t.animal != Animal.BEAR)
                assertTrue(w, sc.feeling in t.feelOptions)
                assertEquals(w, t.feelOptions.size, t.feelOptions.distinct().size)
                val spare = Feeling.entries.size - 1 - sc.alsoOk.size
                assertTrue("그럴 수도 있는 마음은 보기가 모자랄 때만 $w", t.feelOptions.count { f -> f in sc.alsoOk } <= maxOf(0, t.feelOptions.size - 1 - spare))
                assertEquals(w, listOf(2, 3, 3, 3, 4, 3, 4, 4, 3, 4, 4, 5, 5, 4, 4, 5, 5, 5, 6, 6, 6, 6, 6, 5, 6, 6, 6, 6, 6, 6)[level - 1], t.feelOptions.size)
                // 알맞은 말은 하나뿐, 틀린 말마다 까닭이 있다
                assertEquals(w, 1, t.sayOptions.count { o -> o.ok })
                assertEquals(w, t.sayOptions.size, t.sayOptions.map { o -> o.text }.distinct().size)
                assertTrue(w, t.sayOptions.all { o -> o.why.isNotBlank() })
                assertEquals(w, if (level <= 2) 2 else if (level <= 10) 3 else 4, t.sayOptions.size)
                // 다른 마음에 어울리는 말이 이 손님에게도 맞을 수 있는 짝은 섞지 않는다
                t.sayOptions.filter { o -> !o.ok }.forEach { o -> assertFalse(w, Feeling.entries.any { f -> o.text == f.generic && (f in sc.alsoOk || f == sc.feeling) }) }
                if (t.clueOptions != null) {
                    assertTrue(w, level >= 9)
                    assertTrue(w, t.clueOptions.any { c -> c in sc.keys } && t.clueOptions.any { c -> c !in sc.keys })
                }
                if (sc.tier == 5 && sc.face != null && sc.face != sc.feeling && level >= 9) {
                    assertTrue("겉으로 보이는 마음에 맞춘 말이 함정으로 나온다 $w", t.sayOptions.any { o -> o.text == sc.face.generic })
                }
            }
            if (level == 1) assertTrue(tasks.all { t -> t.scene.tier == 1 && t.scene.feeling in setOf(Feeling.HAPPY, Feeling.SAD) })
        }
        assertEquals(3, Mind.stars(0)); assertEquals(2, Mind.stars(2)); assertEquals(1, Mind.stars(3))
    }

    @Test fun clockQuestionsHaveOneRightAnswer() {
        assertEquals(ClockTime(12, 30), ClockTime(11, 30).plus(60))
        assertEquals(ClockTime(1, 30), ClockTime(12, 30).plus(60))
        assertEquals(ClockTime(2, 45), ClockTime(3, 0).plus(-15))
        assertEquals("3시예요", yeyo("3시")); assertEquals("3시 30분이에요", yeyo("3시 30분")); assertEquals("2시간이에요", yeyo("2시간"))
        assertEquals("3을", numJosa(3, "을", "를")); assertEquals("2를", numJosa(2, "을", "를")); assertEquals("10을", numJosa(10, "을", "를")); assertEquals("12를", numJosa(12, "을", "를"))
        for (level in 1..MAX_LEVEL) repeat(60) {
            val qs = Clock.make(level, Random(level * 313 + it))
            assertEquals(Clock.ROUNDS, qs.size)
            qs.forEach { q ->
                val w = "단계 $level $q"
                assertTrue(w, q.shown.h in 1..12 && q.shown.m in 0..59 && q.target.h in 1..12)
                when (q.ask) {
                    ClockAsk.READ -> {
                        assertEquals(w, q.shown, q.target)
                        assertTrue(w, q.target in q.timeOptions); assertEquals(w, q.timeOptions.size, q.timeOptions.distinct().size)
                        assertEquals(w, listOf(2, 3, 3, 4, 3, 3, 4, 3, 3, 3, 3, 4, 3, 4, 3, 3, 3, 4, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4)[level - 1], q.timeOptions.size)
                    }
                    ClockAsk.SET -> {
                        assertTrue(w, q.shown != q.target)
                        if (q.step > 0) { assertEquals(w, 0, q.target.m % q.step); assertEquals(w, 0, q.shown.m % q.step) } else { assertEquals(w, 0, q.target.m); assertEquals(w, 0, q.shown.m) }
                    }
                    ClockAsk.LATER -> {
                        assertEquals(w, q.shown.plus(q.minutes), q.target)
                        assertTrue("낮 시간 안에서 (12시를 넘지 않는다) $w", q.shown.total + q.minutes <= 12 * 60)
                        assertTrue(w, q.target in q.timeOptions); assertEquals(w, q.timeOptions.size, q.timeOptions.distinct().size)
                    }
                    ClockAsk.SPAN -> {
                        assertEquals(w, q.shown.plus(q.minutes), q.target)
                        assertTrue(w, q.minutes in q.spanOptions && q.spanOptions.all { m -> m > 0 }); assertEquals(w, q.spanOptions.size, q.spanOptions.distinct().size)
                    }
                }
                assertTrue(w, q.story.isNotBlank() && q.explain.isNotBlank())
            }
            if (level <= 2) assertTrue(qs.all { q -> q.ask == ClockAsk.READ && q.target.m == 0 })
        }
        assertEquals(3, Clock.stars(4, 0)); assertEquals(2, Clock.stars(2, 1)); assertEquals(1, Clock.stars(1, 1))
    }

    @Test fun spotDifferencesAreRealAndOnlyThere() {
        for (level in 1..MAX_LEVEL) repeat(40) {
            Spot.make(level, Random(level * 17 + it)).forEach { t ->
                val n = t.cols * t.rows
                assertEquals(n, t.before.size); assertEquals(n, t.after.size)
                assertTrue("단계 $level", t.diffs.isNotEmpty())
                for (i in 0 until n) if (i in t.diffs) assertNotEquals(t.before[i], t.after[i]) else assertEquals(t.before[i], t.after[i])
                t.diffs.forEach { (i, k) ->
                    val b = t.before[i]; val a = t.after[i]
                    when (k) {
                        SpotChange.GONE -> assertTrue(b != null && a == null)
                        SpotChange.ADDED -> assertTrue(b == null && a != null)
                        SpotChange.SWAP -> assertTrue(b!!.thing != a!!.thing)
                        SpotChange.COLOR -> assertTrue(b!!.thing == a!!.thing && b.color != a.color && b.thing.tint)
                        SpotChange.FLIP -> assertTrue(b!!.thing.asym && b.flip != a!!.flip)
                        SpotChange.SIZE -> assertTrue(b!!.small != a!!.small)
                    }
                }
            }
        }
        assertEquals(1, Spot.make(1, Random(1))[0].diffs.size)
        assertEquals(null, Spot.make(20, Random(1))[0].memorySecs)
        assertTrue(Spot.make(MAX_LEVEL, Random(1))[0].memorySecs != null)
        assertEquals(3, Spot.stars(0, 0)); assertEquals(2, Spot.stars(1, 1)); assertEquals(1, Spot.stars(3, 0))
    }

    @Test fun sortingFollowsTheRuleAndSwitches() {
        for (level in 1..MAX_LEVEL) repeat(30) {
            val rnd = Random(level * 101 + it)
            val t = Sort.make(level, rnd)
            // 견본 칸은 바뀌는 성질마다 값이 모두 다르다 → 어떤 규칙이든 맞는 칸은 하나
            t.varying.forEach { r -> assertEquals("단계 $level $r", t.keys.size, t.keys.map { k -> k.value(r) }.distinct().size) }
            t.cards.forEach { c -> t.varying.forEach { r -> assertTrue(t.keys.any { k -> k.value(r) == c.value(r) }) } }
            // 늘 맞게 놓는 학생: 모두 맞고, 규칙은 정해진 만큼 바뀐다
            val run = SortRun(t, rnd)
            while (!run.done) { val (ok, _) = run.answer(run.basketFor(run.card)); assertTrue(ok) }
            assertEquals(1f, run.accuracy, 0.001f)
            when (t.mode) {
                SortMode.TOLD -> assertEquals(0, run.switches)
                SortMode.SWITCH -> assertEquals((t.cards.size - 1) / t.every, run.switches)
                else -> assertTrue("스스로 찾는 단계도 규칙이 바뀐다", run.switches >= 1)
            }
            assertEquals(3, Sort.stars(t, 1f))
        }
        // 1단계는 모양만 다르고 진열칸 둘
        Sort.make(1, Random(2)).let { t -> assertEquals(2, t.keys.size); assertEquals(listOf(SortRule.SHAPE), t.varying) }
    }

    @Test fun regularsAreRememberedFairly() {
        for (level in 1..MAX_LEVEL) repeat(40) {
            val t = Regulars.make(level, Random(level * 59 + it), exclude = Animal.CAT)
            assertEquals(t.regulars.size, t.regulars.map { r -> r.animal }.distinct().size)
            assertEquals(t.regulars.size, t.regulars.map { r -> r.name }.distinct().size)
            assertTrue(t.visits.none { v -> v.animal == Animal.CAT })
            assertEquals(t.visits.size, t.visits.map { v -> v.animal }.distinct().size)
            t.visits.forEach { v ->
                assertTrue(v.questions.isNotEmpty())
                v.questions.forEach { q ->
                    assertTrue(q.answer in q.options.indices); assertEquals(q.options.size, q.options.distinct().size); assertTrue(q.options.size >= 2)
                }
                if (v.regular == null) {
                    assertEquals(1, v.questions.size); assertEquals(Regulars.STRANGER, v.questions[0].options[v.questions[0].answer])
                } else v.questions.forEach { q ->
                    val right = q.options[q.answer]
                    when (q.ask) {
                        RegAsk.NAME -> assertEquals(v.regular.name, right)
                        RegAsk.FLAVOR -> assertEquals("${v.regular.likes.label} 붕어빵", right)
                        RegAsk.COUNT -> assertEquals("${v.regular.count}개", right)
                    }
                }
            }
        }
        assertEquals("안녕하세요! 나는 모모예요. 팥 붕어빵을 좋아해요. 늘 세 개씩 사요.",
            Regular(Animal.DOG, "모모", Filling.RED_BEAN, 3).intro(listOf(RegAsk.NAME, RegAsk.FLAVOR, RegAsk.COUNT)))
        assertEquals("안녕하세요! 나는 콩콩이에요.", Regular(Animal.DOG, "콩콩", Filling.RED_BEAN, 3).intro(listOf(RegAsk.NAME)))
    }

    @Test fun menuQuestionsHaveOneRightAnswer() {
        for (level in 1..MAX_LEVEL) repeat(60) {
            val t = Menus.make(level, Random(level * 7 + it))
            assertTrue("단계 $level 물음 ${t.questions.size}", t.questions.size >= 3)
            assertEquals(t.board.rows.size, t.board.rows.map { r -> r.price }.distinct().size)
            t.questions.forEach { q ->
                val w = "단계 $level ${q.text} ${q.options}"
                assertTrue(w, q.answer in q.options.indices); assertEquals(w, q.options.size, q.options.distinct().size); assertTrue(w, q.options.size >= 2)
                assertTrue(w, q.text.endsWith("?") && q.explain.isNotBlank())
                q.rows.forEach { i -> assertTrue(w, i in t.board.rows.indices) }
                when (q.ask) {
                    MenuAsk.CHEAPEST -> assertEquals(w, "${t.board.rows.filter { r -> !r.soldOut }.minBy { r -> r.now }.filling.label} 붕어빵", q.options[q.answer])
                    MenuAsk.SOLD_OUT -> assertTrue(w, t.board.rows.first { r -> r.soldOut }.filling.label in q.options[q.answer])
                    MenuAsk.OPEN, MenuAsk.CLOSE, MenuAsk.CLOSED_DAY, MenuAsk.HOURS_SPAN -> assertTrue(w, q.notice)
                    else -> {}
                }
            }
        }
        assertEquals("오전 10시", Menus.timeText(10)); assertEquals("낮 12시", Menus.timeText(12)); assertEquals("저녁 7시", Menus.timeText(19))
    }

    @Test fun deliveryTownsCanBeReached() {
        for (level in 1..MAX_LEVEL) repeat(30) {
            val tasks = Delivery.make(level, Random(level * 13 + it))
            assertEquals(Delivery.rounds(level), tasks.size)
            tasks.forEach { d ->
                val town = d.town
                val shop = town.shop()
                assertEquals(town.buildings.size, town.buildings.map { b -> b.node }.distinct().size)
                town.buildings.forEach { b -> assertTrue("단계 $level ${b.place}", town.distance(shop, b.node) >= 0) }
                assertEquals(d.targets.size, d.targets.distinct().size)
                assertTrue(d.targets.none { p -> p == Place.SHOP })
                assertTrue(d.best > 0)
                // 가장 짧은 길을 따라가면 차례대로 모두 들른다
                var at = shop; var steps = 0
                d.targets.forEach { p -> val path = town.path(at, town.at(p)); assertEquals(town.distance(at, town.at(p)), path.size); steps += path.size; at = town.at(p) }
                assertEquals(d.best, steps)
                assertEquals(3, Delivery.stars(d, 0, d.best))
            }
        }
        assertEquals(Dir.LEFT, Dir.UP.left()); assertEquals(Dir.RIGHT, Dir.UP.right()); assertEquals(Dir.UP, Dir.LEFT.right())
        assertEquals("왼쪽으로 돌아요", Delivery.turnText(Dir.DOWN, Dir.RIGHT))
    }

    @Test fun weeksStartOnMondayAndRotate() {
        val c = java.util.Calendar.getInstance().apply { clear(); set(2026, 10, 30, 15, 0) }   // 2026-11-30 월요일 오후
        val mon = Weeks.weekStart(c.timeInMillis)
        val m = java.util.Calendar.getInstance().apply { timeInMillis = mon }
        assertEquals(java.util.Calendar.MONDAY, m.get(java.util.Calendar.DAY_OF_WEEK)); assertEquals(30, m.get(java.util.Calendar.DAY_OF_MONTH))
        // 일요일 밤은 그 주 월요일로, 다음 월요일은 다음 주
        val sun = java.util.Calendar.getInstance().apply { clear(); set(2026, 11, 6, 23, 0) }.timeInMillis
        assertEquals(mon, Weeks.weekStart(sun))
        val nextMon = java.util.Calendar.getInstance().apply { clear(); set(2026, 11, 7, 0, 30) }.timeInMillis
        assertEquals(Weeks.weekIndex(c.timeInMillis) + 1, Weeks.weekIndex(nextMon))
        // 도전은 주마다 바뀌고, 11주에 한 바퀴
        assertFalse(Weeks.forWeek(100) == Weeks.forWeek(101))
        assertEquals(Weeks.forWeek(100), Weeks.forWeek(100 + Weeks.pool.size.toLong()))
        assertEquals(MonthTheme.NOV, MonthTheme.of(11)); assertEquals(12, MonthTheme.DEC.month)
    }

    @Test fun speechReadsNumbersTheKoreanWay() {
        val n = io.github.poohcjs.bungeoppang.audio.KoreanSpeech::normalize
        assertEquals("팥 붕어빵 세 개랑 슈크림 붕어빵 한 개 주세요!", n("팥 붕어빵 3개랑 슈크림 붕어빵 1개 주세요!"))
        assertEquals("가게를 저녁 일곱 시에 닫아요. 열두 시 30분, 두 시간 동안", n("가게를 저녁 7시에 닫아요. 12시 30분, 2시간 동안"))
        assertEquals("별 세 개를 다섯 번 받기", n("별 3개를 5번 받기"))
        assertEquals("손님 스무 명, 스물한 명, 아흔아홉 개", n("손님 20명, 21명, 99개"))
        assertEquals("첫 번째 손님, 세 번째 손님", n("1번째 손님, 3번째 손님"))
        // 원·분·초·단계는 한자어 수 그대로 (엔진이 읽는다)
        assertEquals("1,500원, 30분, 5초, 12단계, 100개", n("1,500원, 30분, 5초, 12단계, 100개"))
        // 셈 기호는 말로
        assertEquals("1,500원 빼기 300원은 1,200원이에요.", n("1,500원 − 300원 = 1,200원이에요."))
        assertEquals("15분 더하기 2분은 17분", n("15분 + 2분 = 17분"))
        assertEquals("700원 곱하기 3은 2,100원", n("700원 × 3 = 2,100원"))
        // 기호와 그림 글자
        assertEquals("모양, 접시 색, 개수 중에서 골라요!", n("모양·접시 색·개수 중에서 골라요! ✓"))
        assertEquals("손님: 오늘 살 수 없는 붕어빵은?", n("손님: \"오늘 살 수 없는 붕어빵은?\""))
        // 문장마다 쉬기 (아주 짧은 말은 붙인다)
        val sent = io.github.poohcjs.bungeoppang.audio.KoreanSpeech::sentences
        assertEquals(listOf("와! 오늘도 맛있는 붕어빵을 팔아 볼까요?"), sent("와! 오늘도 맛있는 붕어빵을 팔아 볼까요?"))
        assertEquals(listOf("맞아요! 기억해 줘서 고마워요.", "다음 손님이 와요."), sent("맞아요!  기억해 줘서 고마워요. 다음 손님이 와요."))
    }

    @Test fun koreanParticlesAndMoney() {
        assertEquals("팥을", eulReul("팥"))
        assertEquals("고구마를", eulReul("고구마"))
        assertEquals("슈크림을", eulReul("슈크림"))
        assertEquals("1,500원", won(1500))
    }

    @Test fun dayPlansCoverEverySkill() {
        val all = (0 until DayPlan.days).flatMap { DayPlan.forDay(it) }
        assertEquals(Skill.entries.toSet(), all.toSet())
        assertFalse(DayPlan.forDay(DayPlan.days).isEmpty())
        // 고루: 어느 일도 열흘에 두 번보다 적게, 네 번보다 많이 나오지 않는다
        Skill.entries.forEach { s -> assertTrue("$s", all.count { it == s } in 2..4) }
        // 하루는 가게 일의 순서대로: 준비 → 손님 맞이 → 팔기 → 장사 계획, 같은 일은 하루에 한 번
        (0 until DayPlan.days).forEach { d ->
            val p = DayPlan.forDay(d)
            assertTrue(p.zipWithNext().all { (a, b) -> a.stage.ordinal <= b.stage.ordinal })
            assertEquals(4, p.distinct().size)
        }
    }
}
