package io.github.poohcjs.bungeoppang

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import io.github.poohcjs.bungeoppang.data.GameStore
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.App
import io.github.poohcjs.bungeoppang.ui.LocalStore
import io.github.poohcjs.bungeoppang.ui.Motion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 놀이를 처음부터 끝까지 눌러 보며, 결과 화면까지 막힘없이 가는지 (멈춤·튕김 없는지).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-xxhdpi")
class GameFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var store: GameStore

    private fun start(route: String, howTo: Boolean = false, setup: GameStore.() -> Unit = {}) {
        Motion.still = false
        io.github.poohcjs.bungeoppang.ui.Auto.howTo = howTo
        io.github.poohcjs.bungeoppang.ui.Auto.stickers = false
        store = GameStore(rule.activity).apply(setup)
        rule.setContent {
            MaterialTheme { CompositionLocalProvider(LocalStore provides store) { App(route) } }
        }
        rule.waitForIdle()
    }

    private fun SemanticsNodeInteraction.go() { runCatching { performScrollTo() }; performClick(); rule.waitForIdle() }
    private fun tap(text: String) = rule.onNodeWithText(text).go()
    private fun tag(t: String) = rule.onNodeWithTag(t, useUnmergedTree = true).go()
    private fun dump(label: String) {
        val texts = rule.onAllNodes(androidx.compose.ui.test.hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .mapNotNull { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.joinToString() }
        println("[$label] " + texts.joinToString(" | "))
    }
    private fun resultShown() = rule.onNodeWithText("별 하나에 100원씩 벌었어요").assertExists()

    @Test fun recipe() {
        start("play:RECIPE")
        tap("다 외웠어요!")
        tap("자신 있어요")
        tag("ing:FLOUR"); tag("ing:FLOUR")
        tap("다 넣었어요!")
        tap("결과 보기")
        resultShown()
        assertEquals(1, store.plays.size)
        assertEquals(2, store.plays[0].confidence)
        assertTrue(store.coins >= 100)
    }

    @Test fun bakeToTheEnd() {
        start("play:BAKE")   // 1단계: 반죽 붓기 → 속 넣기 → 뒤집기 → 꺼내기
        tap("다 외웠어요! 굽기 시작")
        tag("tool:FLIP")     // 아직 반죽도 안 부었는데 뒤집기 → 순서 실수
        rule.onNodeWithText("앗, 그 전에 할 일이 있어요. 다시 생각해 봐요!", substring = true).assertExists()
        tag("tool:PITCHER")
        tag("tool:SCOOP")    // 굽기 시작: 시간이 흘러 다 탈 때까지 기다린 셈
        rule.onNodeWithText("앗, 탔어요! 그래도 뒤집어 봐요.").assertExists()
        tag("tool:FLIP")
        tag("tool:TONGS")
        rule.mainClock.advanceTimeBy(1_500)
        tap("결과 보기")
        resultShown()
        // 순서 실수 1번 + 앞뒤 모두 탐 → 별 1개
        assertEquals(1, store.plays.single().stars)
    }

    @Test fun orderTwoCustomers() {
        start("play:ORDER")
        repeat(2) { i ->
            tap("기억했어요!")
            val f = io.github.poohcjs.bungeoppang.game.Filling.entries.first { rule.onAllNodesWithTag("tray:${it.name}", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            tag("tray:${f.name}")
            tap("드리기")
            tap(if (i == 0) "다음 손님 받기" else "결과 보기")
        }
        resultShown()
        assertEquals(Skill.ORDER, store.plays.single().skill)
    }

    @Test fun changeLevelOne() {
        start("play:CHANGE")   // 500원짜리 1개, 1000원 → 거스름돈 500원
        repeat(2) { i ->
            tag("money:500")
            tap("다 줬어요!")
            tap(if (i == 0) "다음 손님" else "결과 보기")
        }
        resultShown()
        assertEquals(3, store.plays.single().stars)
    }

    @Test fun packRunsToTheEnd() {
        start("play:PACK")
        tap("준비됐어요!")
        rule.mainClock.advanceTimeBy(40_000)
        rule.waitForIdle()
        tap("결과 보기")
        resultShown()
    }

    @Test fun forecastTwoDaysAndReflect() {
        start("play:FORECAST")
        repeat(2) { d ->
            rule.onNodeWithText("굽고 가게 열기", substring = true).go()
            rule.mainClock.advanceTimeBy(15_000)
            rule.waitForIdle()
            tap(if (d == 0) "내일 장사 준비하기" else "되돌아보기")
        }
        val reflect = androidx.compose.ui.test.SemanticsMatcher("reflect") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("reflect:") == true
        }
        rule.onAllNodes(reflect, useUnmergedTree = true)[0].go()
        tap("결과 보기")
        resultShown()
        assertEquals(Skill.FORECAST, store.plays.single().skill)
    }

    @Test fun timerWaitingTooLongStillFinishes() {
        start("play:TIMER")   // 1단계: 보면서 5초 × 3번. 누르지 않으면 끝까지 구워져(탐) 저절로 꺼낸다
        repeat(3) { i ->
            tag("timer:start")
            rule.mainClock.advanceTimeBy(15_000)
            rule.waitForIdle()
            rule.onNodeWithText("탔어요", substring = true).assertExists()
            tag("timer:next")
        }
        rule.onNodeWithText("결과 보기").assertExists()
        tap("결과 보기")
        resultShown()
        assertEquals(1, store.plays.single().stars)
        assertEquals(Skill.TIMER, store.plays.single().skill)
    }

    @Test fun timerOnTimeIsGolden() {
        start("play:TIMER")
        rule.mainClock.autoAdvance = false
        tag("timer:start")
        rule.mainClock.advanceTimeBy(1_400)   // 뚜껑 덮기 + 준비…
        rule.mainClock.advanceTimeBy(5_000)   // 5초 세기
        tag("timer:tap")
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        dump("timer")
        rule.onNodeWithText("노릇노릇 딱 좋아요!", substring = true).assertExists()
    }

    @Test fun patternAllRight() {
        start("play:PATTERN")
        repeat(4) { tag("popt:ok"); tag("pattern:next") }
        resultShown()
        assertEquals(3, store.plays.single().stars)
    }

    @Test fun patternWrongShowsHintThenRetry() {
        start("play:PATTERN")
        val wrong = androidx.compose.ui.test.SemanticsMatcher("wrong") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("popt:no") == true
        }
        rule.onAllNodes(wrong, useUnmergedTree = true)[0].go()
        rule.onNodeWithText("앗, 다시 생각해 봐요", substring = true).assertExists()
        tag("popt:ok")
        rule.onAllNodes(androidx.compose.ui.test.hasText("맞아요!", substring = true))[0].assertExists()
        tag("pattern:next")
        repeat(3) { tag("popt:ok"); tag("pattern:next") }
        resultShown()
        assertEquals(2, store.plays.single().stars)
        assertEquals(1, store.plays.single().hints)
    }

    @Test fun mindThreeCustomersWithAMistake() {
        start("play:MIND")   // 1단계: 표정 → 마음 고르기 → 알맞은 말 고르기
        val wrongFeel = androidx.compose.ui.test.SemanticsMatcher("wrong") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("mindf:no") == true
        }
        rule.onAllNodes(wrongFeel, useUnmergedTree = true)[0].go()
        rule.onNodeWithText("표정을 다시 봐요", substring = true).assertExists()
        repeat(3) { i ->
            tag("mindf:ok")
            tag("minds:ok")
            rule.onNodeWithText("잘했어요!", substring = true).assertExists()
            tag("mind:next")
        }
        resultShown()
        assertEquals(2, store.plays.single().stars)
        assertEquals(Skill.MIND, store.plays.single().skill)
    }

    @Test fun mindMaskedFeelingsAskForTheClue() {
        // 9단계: 겉으로 보이는 표정과 속마음이 다른 손님 → 무엇을 보고 알았는지 묻는다
        start("play:MIND") { repeat(16) { record(Skill.MIND, io.github.poohcjs.bungeoppang.game.Outcome(3, 1f, "")) } }
        val wrongClue = androidx.compose.ui.test.SemanticsMatcher("wrong") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("mindc:no") == true
        }
        repeat(3) { i ->
            tag("mindf:ok")
            if (i == 0) {
                rule.onAllNodes(wrongClue, useUnmergedTree = true)[0].go()
                rule.onNodeWithText("다른 단서를 찾아봐요", substring = true).assertExists()
            }
            tag("mindc:ok")
            tag("minds:ok")
            tag("mind:next")
        }
        resultShown()
        assertEquals(2, store.plays.last().stars)
    }

    @Test fun clockReadAllRight() {
        start("play:CLOCK")   // 1단계: 정각 읽기 네 문제
        repeat(4) { tag("clock:ok"); tag("clock:next") }
        resultShown()
        assertEquals(3, store.plays.single().stars)
    }

    @Test fun clockSetOrReadWithMistakes() {
        start("play:CLOCK") { repeat(4) { record(Skill.CLOCK, io.github.poohcjs.bungeoppang.game.Outcome(3, 1f, "")) } }   // 3단계: 시계 맞추기 + 읽기
        repeat(4) {
            if (rule.onAllNodesWithTag("clock:done", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
                tag("clock:done"); tag("clock:done")   // 처음 시각 그대로 두면 틀리고, 두 번째에 정답을 보여 준다
            } else tag("clock:ok")
            tag("clock:next")
        }
        resultShown()
        assertEquals(Skill.CLOCK, store.plays.last().skill)
    }

    @Test fun moodCheckInAndBreathing() {
        start("intro:0")
        tag("mood:SAD")
        assertEquals(io.github.poohcjs.bungeoppang.game.SelfFeeling.SAD, store.moods.single().feeling)
        tag("intro:breathe")
        rule.onNodeWithText("숨 고르기").assertExists()
        rule.mainClock.advanceTimeBy(35_000)
        rule.waitForIdle()
        tag("breath:done")
        assertEquals(1, store.calms)
        tap("1번째 놀이 시작!")
        rule.onNodeWithText(io.github.poohcjs.bungeoppang.game.Skill.RECIPE.title).assertExists()
    }

    @Test fun howToShowsOnFirstPlay() {
        start("play:CLOCK", howTo = true)
        rule.onNodeWithText("놀이 방법").assertExists()
        tag("howto:ok")
        assertTrue(store.seenHowTo(Skill.CLOCK))
        rule.onNodeWithText("놀이 방법").assertDoesNotExist()
    }

    @Test fun dayEndCountsTheDay() {
        start("dayend")
        Motion.still = true   // 가게(첫 화면)로 돌아가면 눈이 계속 내리므로
        rule.mainClock.advanceTimeBy(3_000)
        tap("가게로 돌아가기")
        assertEquals(1, store.daysDone)
        assertEquals(1, store.streak())
    }

    // ═══ 새 가게 일 다섯 가지: 처음부터 결과까지 ═══
    @Test fun spotFindsTheDifference() {
        start("play:SPOT")
        tag("spot:ok")
        tap("다음 가게 보기")
        rule.onAllNodesWithTag("spot:no", useUnmergedTree = true)[0].go(); tag("spot:ok")   // 한 번 틀려도 찾으면 끝
        tap("결과 보기")
        resultShown()
        assertEquals(Skill.SPOT, store.plays.last().skill)
    }

    @Test fun displaySortsEveryPlate() {
        start("play:DISPLAY")
        repeat(8) { tag("sort:ok") }
        tag("sort:done")
        resultShown()
        assertEquals(3, store.plays.last().stars)
    }

    @Test fun regularIsRemembered() {
        start("play:REGULAR")
        tag("reg:learned")
        tag("reg:start")
        tag("reg:ok")
        tag("reg:next")
        resultShown()
        assertEquals(3, store.plays.last().stars)
    }

    @Test fun menuIsRead() {
        start("play:MENU")
        repeat(3) { tag("menu:ok"); tag("menu:next") }
        resultShown()
    }

    @Test fun deliveryFollowsTheShortestPath() {
        io.github.poohcjs.bungeoppang.ui.Auto.seed = 42L
        try {
            start("play:DELIVERY")
            val tasks = io.github.poohcjs.bungeoppang.game.Delivery.make(1, kotlin.random.Random(42L))
            tasks.forEachIndexed { r, d ->
                var at = d.town.shop()
                d.targets.forEach { p ->
                    d.town.path(at, d.town.at(p)).forEach { m ->
                        val (ax, ay) = d.town.xy(at); val (bx, by) = d.town.xy(m)
                        val dir = io.github.poohcjs.bungeoppang.game.Dir.entries.first { it.dx == bx - ax && it.dy == by - ay }
                        tag("dir:${dir.name}"); rule.mainClock.advanceTimeBy(400)
                        at = m
                    }
                }
                rule.mainClock.advanceTimeBy(1200)
                tag("deliv:next")
            }
            resultShown()
            assertEquals(3, store.plays.last().stars)
        } finally { io.github.poohcjs.bungeoppang.ui.Auto.seed = null }
    }

    @Test fun deliveryPlanStopsWhenAllDelivered() {
        io.github.poohcjs.bungeoppang.ui.Auto.seed = 9L
        try {
            start("play:DELIVERY") { repeat(18) { record(Skill.DELIVERY, io.github.poohcjs.bungeoppang.game.Outcome(3, 1f, "")) } }   // 10단계: 미리 길 짜기
            val tasks = io.github.poohcjs.bungeoppang.game.Delivery.make(10, kotlin.random.Random(9L))
            assertTrue(tasks.all { it.plan })
            tasks.forEach { d ->
                var at = d.town.shop()
                var last = io.github.poohcjs.bungeoppang.game.Dir.UP
                d.targets.forEach { p ->
                    d.town.path(at, d.town.at(p)).forEach { m ->
                        val (ax, ay) = d.town.xy(at); val (bx, by) = d.town.xy(m)
                        last = io.github.poohcjs.bungeoppang.game.Dir.entries.first { it.dx == bx - ax && it.dy == by - ay }
                        tag("dir:${last.name}")
                        at = m
                    }
                }
                tag("dir:${last.name}")   // 배달한 뒤에 한 칸 더 (막힌 길이어도 배달은 그대로)
                tag("plan:go")
                rule.mainClock.advanceTimeBy(3000)
                tag("deliv:next")
            }
            resultShown()
            assertEquals(3, store.plays.last().stars)
        } finally { io.github.poohcjs.bungeoppang.ui.Auto.seed = null }
    }

    @Test fun studentsPickTheirOwnShop() {
        io.github.poohcjs.bungeoppang.ui.Auto.howTo = false; io.github.poohcjs.bungeoppang.ui.Auto.stickers = false
        Motion.still = true   // 집 화면의 계속 도는 움직임을 멈춰야 기다림이 끝난다
        val ps = io.github.poohcjs.bungeoppang.data.Profiles(rule.activity)
        ps.storeFor("main").keeper = io.github.poohcjs.bungeoppang.game.Keeper.BOY
        val minji = ps.add("민지"); ps.storeFor(minji.id).keeper = io.github.poohcjs.bungeoppang.game.Keeper.CAT
        val host = io.github.poohcjs.bungeoppang.ui.screens.ProfileHost(ps, null)
        rule.setContent {
            MaterialTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    io.github.poohcjs.bungeoppang.ui.screens.LocalProfiles provides host, LocalStore provides host.store,
                ) {
                    if (host.picking) io.github.poohcjs.bungeoppang.ui.screens.WhoScreen(host) {} else androidx.compose.runtime.key(host.store) { App("home") }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("누가 장사할까요?").assertExists()
        tag("who:민지")
        rule.onNodeWithText("민지네 붕어빵 가게").assertExists()
        assertEquals(minji.id, ps.current)
        // 제목을 누르면 다시 학생 고르기
        tag("home:student")
        rule.onNodeWithText("누가 장사할까요?").assertExists()
        tag("who:학생 1")
        rule.onNodeWithText("학생 1네 붕어빵 가게").assertExists()
    }
}
