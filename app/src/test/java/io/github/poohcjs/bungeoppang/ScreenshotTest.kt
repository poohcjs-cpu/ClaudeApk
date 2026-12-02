package io.github.poohcjs.bungeoppang

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.poohcjs.bungeoppang.data.GameStore
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Shop
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.App
import io.github.poohcjs.bungeoppang.R
import io.github.poohcjs.bungeoppang.ui.LocalStore
import org.junit.Rule
import androidx.test.core.app.ApplicationProvider
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Ingredient
import io.github.poohcjs.bungeoppang.game.Tool
import io.github.poohcjs.bungeoppang.ui.C
import io.github.poohcjs.bungeoppang.ui.art.AnimalArt
import io.github.poohcjs.bungeoppang.ui.art.BreadArt
import io.github.poohcjs.bungeoppang.ui.art.Face
import io.github.poohcjs.bungeoppang.ui.art.IngredientArt
import io.github.poohcjs.bungeoppang.ui.art.MoldArt
import io.github.poohcjs.bungeoppang.ui.art.MoneyArt
import io.github.poohcjs.bungeoppang.ui.art.Mood
import io.github.poohcjs.bungeoppang.ui.art.drawAnimal
import io.github.poohcjs.bungeoppang.ui.art.drawCustomerProps
import io.github.poohcjs.bungeoppang.ui.art.drawFeelingFace
import io.github.poohcjs.bungeoppang.ui.art.ToolArt
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 화면 그림 (-Pscreenshots 로만 실행): build/screenshots 폴더 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-xxhdpi")
class ScreenshotTest {
    init {
        io.github.poohcjs.bungeoppang.ui.Motion.still = true
        io.github.poohcjs.bungeoppang.ui.Auto.howTo = false
        io.github.poohcjs.bungeoppang.ui.Auto.stickers = false
    }

    private fun capture(name: String, root: View, w: Int = 1236, h: Int = 2676) {
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, w, h)
        repeat(3) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(700)) }
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }


    private fun compose(name: String, h: Int = 2676, content: @Composable () -> Unit) {
        rule.setContent { content() }
        rule.mainClock.advanceTimeBy(500)
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }


    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    /** 화면을 띄우고(필요하면 몇 번 누르고) 찍는다 */
    private fun shot(name: String, route: String, setup: GameStore.() -> Unit = {}, big: Boolean = false, steps: () -> Unit = {}) {
        val store = GameStore(rule.activity).apply(setup)
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            MaterialTheme {
                CompositionLocalProvider(
                    LocalStore provides store,
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale * if (big) io.github.poohcjs.bungeoppang.ui.Look.BIG else 1f),
                ) { App(route) }
            }
        }
        rule.mainClock.advanceTimeBy(2500)
        steps()
        rule.mainClock.advanceTimeBy(2500)
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tap(text: String) { val n = rule.onNodeWithText(text); runCatching { n.performScrollTo() }; n.performClick(); rule.mainClock.advanceTimeBy(800) }
    private fun tag(t: String) { val n = rule.onNodeWithTag(t, useUnmergedTree = true); runCatching { n.performScrollTo() }; n.performClick(); rule.mainClock.advanceTimeBy(800) }

    /** 가게를 조금 꾸민 상태 (돈·도장·꾸미기·손님) */
    private val decorated: GameStore.() -> Unit = {
        keeper = io.github.poohcjs.bungeoppang.game.Keeper.RABBIT
        earn(5200)
        buy(Shop.byId("lights:warm")!!); buy(Shop.byId("friend:snowman")!!); buy(Shop.byId("hat:beanie")!!)
        stampToday()
        record(Skill.ORDER, Outcome(3, 1f, "", met = listOf(io.github.poohcjs.bungeoppang.game.Animal.CAT, io.github.poohcjs.bungeoppang.game.Animal.RABBIT, io.github.poohcjs.bungeoppang.game.Animal.PANDA)))
    }

    /** 앱 아이콘: 둥근 모양(휴대폰 화면처럼)과 스토어용 512×512 (꽉 찬 네모) */
    @Test fun appIcon() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val d = ctx.getDrawable(R.mipmap.ic_launcher) as android.graphics.drawable.AdaptiveIconDrawable
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        fun save(name: String, round: Boolean) {
            val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            if (round) c.clipPath(android.graphics.Path().apply { addCircle(256f, 256f, 256f, android.graphics.Path.Direction.CW) })
            listOf(d.background, d.foreground).forEach { l -> l.setBounds(-128, -128, 640, 640); l.draw(c) }
            File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        save("icon_round", true); save("icon_store_512", false)
    }

    // 학생 여러 명 · 글씨 크게
    private fun students(name: String, manage: Boolean) {
        val ps = io.github.poohcjs.bungeoppang.data.Profiles(rule.activity)
        ps.storeFor("main").apply { keeper = io.github.poohcjs.bungeoppang.game.Keeper.BOY; daysDone = 12 }
        ps.rename("main", "하준")
        ps.add("민지").let { p -> ps.storeFor(p.id).apply { keeper = io.github.poohcjs.bungeoppang.game.Keeper.CAT; daysDone = 5; buy(Shop.byId("hat:ribbon")!!) } }
        ps.add("서윤").let { p -> ps.storeFor(p.id).keeper = io.github.poohcjs.bungeoppang.game.Keeper.RABBIT }
        val host = io.github.poohcjs.bungeoppang.ui.screens.ProfileHost(ps, null)
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(io.github.poohcjs.bungeoppang.ui.screens.LocalProfiles provides host, LocalStore provides host.store) {
                    if (manage) io.github.poohcjs.bungeoppang.ui.screens.StudentsScreen(host) {} else io.github.poohcjs.bungeoppang.ui.screens.WhoScreen(host) {}
                }
            }
        }
        rule.mainClock.advanceTimeBy(1500)
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun g1_who() = students("g1_who", false)
    @Test fun g2_students() = students("g2_students", true)
    @Test fun g3_bigHome() = shot("g3_big_home", "home", decorated, big = true)
    @Test fun g4_bigMenu() = shot("g4_big_menu", "menu", big = true)
    @Test fun g5_bigMind() = shot("g5_big_mind", "play:MIND", lv(Skill.MIND, 11), big = true) { tag("mindf:ok"); runCatching { tag("mindc:ok") } }
    @Test fun g6_bigChange() = shot("g6_big_change", "play:CHANGE", big = true)
    @Test fun g7_bigIntro() = shot("g7_big_intro", "intro:0", big = true)
    @Test fun g8_bigSettings() = shot("g8_big_settings", "settings", big = true)
    @Test fun g9_bigMenuRead() = shot("g9_big_menu_read", "play:MENU", lv(Skill.MENU, 20), big = true)
    @Test fun ga_bigShop() = shot("ga_big_shop", "shop", decorated, big = true)
    @Test fun gb_bigOrder() = shot("gb_big_order", "play:ORDER", big = true)
    @Test fun gc_bigReport() = shot("gc_big_report", "report", { listOf(Skill.RECIPE, Skill.ORDER, Skill.SPOT).forEach { record(it, Outcome(3, 0.9f, "")) } }, big = true)

    @Test fun s00_pick() = shot("00_pick", "pick")
    @Test fun s01_home() = shot("01_home", "home", { keeper = io.github.poohcjs.bungeoppang.game.Keeper.BOY })
    @Test fun s02_homeDecorated() = shot("02_home_decorated", "home", decorated)
    @Test fun s03_menu() = shot("03_menu", "menu")
    @Test fun s04_intro() = shot("04_intro", "intro:0")
    @Test fun s05_introWorried() = shot("05_intro_worried", "introm:1")
    @Test fun s06_breath() = shot("06_breath", "introm:1") { tag("intro:breathe") }
    @Test fun s07_stickers() = shot("07_stickers", "stickers", {
        repeat(3) { record(Skill.CLOCK, Outcome(3, 1f, "", met = listOf(Animal.CAT, Animal.DOG))) }
        earn(1500); buy(Shop.byId("hat:santa")!!); addCalm(); newStickers()
    })
    @Test fun s08_stickerPopup() = shot("08_sticker_popup", "home", {
        io.github.poohcjs.bungeoppang.ui.Auto.stickers = true
        keeper = io.github.poohcjs.bungeoppang.game.Keeper.CAT
        record(Skill.ORDER, Outcome(3, 1f, ""))
    })
    @Test fun s09_howTo() = shot("09_howto", "play:CLOCK", { io.github.poohcjs.bungeoppang.ui.Auto.howTo = true })
    @Test fun s10_recipeLook() = shot("10_recipe_look", "play:RECIPE")
    @Test fun s11_recipeSure() = shot("11_recipe_sure", "play:RECIPE") { tap("다 외웠어요!") }
    @Test fun s12_recipeMix() = shot("12_recipe_mix", "play:RECIPE") { tap("다 외웠어요!"); tap("자신 있어요"); tag("ing:FLOUR"); tag("ing:FLOUR") }
    @Test fun s13_recipeCheck() = shot("13_recipe_check", "play:RECIPE") { tap("다 외웠어요!"); tap("조금 헷갈려요"); tag("ing:FLOUR"); tap("다 넣었어요!") }
    @Test fun s20_bakeLearn() = shot("20_bake_learn", "play:BAKE")
    @Test fun s21_bakePlay() = shot("21_bake_play", "play:BAKE") { tap("다 외웠어요! 굽기 시작"); tag("tool:PITCHER") }
    @Test fun s22_bakeCooking() = shot("22_bake_cooking", "play:BAKE") { tap("다 외웠어요! 굽기 시작"); tag("tool:PITCHER"); tag("tool:SCOOP") }
    @Test fun s30_orderListen() = shot("30_order_listen", "play:ORDER")
    @Test fun s31_orderPack() = shot("31_order_pack", "play:ORDER") { tap("기억했어요!") }
    @Test fun s40_change() = shot("40_change", "play:CHANGE") { tag("money:500") }
    @Test fun s41_changeL4() = shot("41_change_l4", "play:CHANGE", { repeat(6) { record(Skill.CHANGE, Outcome(3, 1f, "")) } })
    @Test fun s50_packRule() = shot("50_pack_rule", "play:PACK")
    @Test fun s51_packPlay() = shot("51_pack_play", "play:PACK") { tap("준비됐어요!"); rule.mainClock.advanceTimeBy(3000) }
    @Test fun s60_forecastPlan() = shot("60_forecast_plan", "play:FORECAST", { repeat(10) { record(Skill.FORECAST, Outcome(3, 1f, "")) } })
    @Test fun s61_forecastOpen() = shot("61_forecast_open", "play:FORECAST", { repeat(10) { record(Skill.FORECAST, Outcome(3, 1f, "")) } }) { rule.onNodeWithText("굽고 가게 열기", substring = true).performScrollTo().performClick(); rule.mainClock.advanceTimeBy(800) }
    private fun lv(skill: Skill, level: Int): GameStore.() -> Unit = { repeat((level - 1) * 2) { record(skill, Outcome(3, 1f, "")) } }
    @Test fun s90_timerReady() = shot("90_timer_ready", "play:TIMER", lv(Skill.TIMER, 5))
    @Test fun s91_timerSee() = shot("91_timer_see", "play:TIMER") { tag("timer:start") }
    @Test fun s92_timerHiddenVisitor() = shot("92_timer_hidden", "play:TIMER", lv(Skill.TIMER, 20)) { tag("timer:start") }
    @Test fun s93_timerFeel() = shot("93_timer_feel", "play:TIMER", lv(Skill.TIMER, 5)) { tag("timer:start"); rule.mainClock.advanceTimeBy(1000); tag("timer:tap") }
    @Test fun s94_timerReveal() = shot("94_timer_reveal", "play:TIMER", lv(Skill.TIMER, 5)) { tag("timer:start"); rule.mainClock.advanceTimeBy(1000); tag("timer:tap"); tag("feel:EARLY") }
    @Test fun s95_timerEnd() = shot("95_timer_end", "play:TIMER") { repeat(3) { tag("timer:start"); rule.mainClock.advanceTimeBy(1000); tag("timer:tap"); tag("timer:next") } }
    @Test fun s96_pattern() = shot("96_pattern", "play:PATTERN")
    @Test fun s97_patternHint() = shot("97_pattern_hint", "play:PATTERN", lv(Skill.PATTERN, 6)) { tag("popt:ok"); tag("pattern:next"); wrongOption() }
    @Test fun s98_patternCount() = shot("98_pattern_count", "play:PATTERN", lv(Skill.PATTERN, 10)) { tag("popt:ok"); tag("pattern:next"); wrongOption() }
    @Test fun s99_patternTwo() = shot("99_pattern_two", "play:PATTERN", lv(Skill.PATTERN, 22)) { tag("popt:ok"); tag("pattern:next"); wrongOption() }
    @Test fun s9a_patternSolved() = shot("9a_pattern_solved", "play:PATTERN", lv(Skill.PATTERN, 14)) { tag("popt:ok"); tag("pattern:next"); tag("popt:ok") }
    @Test fun s9b_introB() = shot("9b_intro_b", "intro:1")

    @Test fun s9k_clockRead() = shot("9k_clock_read", "play:CLOCK")
    @Test fun s9l_clockQuarter() = shot("9l_clock_quarter", "play:CLOCK", lv(Skill.CLOCK, 10))
    @Test fun s9m_clockSet() = shot("9m_clock_set", "play:CLOCK", lv(Skill.CLOCK, 11))
    @Test fun s9n_clockSpan() = shot("9n_clock_span", "play:CLOCK", lv(Skill.CLOCK, 20))
    @Test fun s9o_clockSolved() = shot("9o_clock_solved", "play:CLOCK", lv(Skill.CLOCK, 17)) { runCatching { tag("clock:ok") } }
    @Test fun s9c_mindFace() = shot("9c_mind_face", "play:MIND", lv(Skill.MIND, 3))
    @Test fun s9d_mindHint() = shot("9d_mind_hint", "play:MIND", lv(Skill.MIND, 6)) { wrong("mindf:no") }
    @Test fun s9e_mindCall() = shot("9e_mind_call", "play:MIND", lv(Skill.MIND, 9)) { tag("mindf:ok") }
    @Test fun s9f_mindMasked() = shot("9f_mind_masked", "play:MIND", lv(Skill.MIND, 14)) { tag("mindf:ok"); wrong("mindc:no") }
    @Test fun s9g_mindSay() = shot("9g_mind_say", "play:MIND", lv(Skill.MIND, 7)) { tag("mindf:ok"); runCatching { tag("mindc:ok") } }
    @Test fun s9h_mindDone() = shot("9h_mind_done", "play:MIND", lv(Skill.MIND, 11)) { tag("mindf:ok"); runCatching { tag("mindc:ok") }; tag("minds:ok"); rule.mainClock.advanceTimeBy(1500) }
    // 새 가게 일 (같은 문제가 나오게 seed를 정한다)
    private fun seeded(block: () -> Unit) { io.github.poohcjs.bungeoppang.ui.Auto.seed = 7L; try { block() } finally { io.github.poohcjs.bungeoppang.ui.Auto.seed = null } }
    @Test fun sa1_spot() = seeded { shot("a1_spot", "play:SPOT", lv(Skill.SPOT, 12)) }
    @Test fun sa2_spotFound() = seeded { shot("a2_spot_found", "play:SPOT", lv(Skill.SPOT, 6)) { rule.onAllNodesWithTag("spot:ok", useUnmergedTree = true)[0].performClick(); rule.mainClock.advanceTimeBy(300) } }
    @Test fun sa3_spotMemory() = seeded { shot("a3_spot_memory", "play:SPOT", lv(Skill.SPOT, 24)) }
    @Test fun sb1_display() = seeded { shot("b1_display", "play:DISPLAY", lv(Skill.DISPLAY, 9)) }
    @Test fun sb2_displayHidden() = seeded { shot("b2_display_hidden", "play:DISPLAY", lv(Skill.DISPLAY, 24)) { rule.onAllNodesWithTag("sort:no0", useUnmergedTree = true).fetchSemanticsNodes().let { if (it.isNotEmpty()) tag("sort:no0") else tag("sort:no1") } } }
    @Test fun sc1_regularLearn() = seeded { shot("c1_regular_learn", "play:REGULAR", lv(Skill.REGULAR, 14)) }
    @Test fun sc2_regularRecall() = seeded { shot("c2_regular_recall", "play:REGULAR", lv(Skill.REGULAR, 7)) { repeat(3) { tag("reg:learned") }; tag("reg:start") } }
    @Test fun sd1_menu() = seeded { shot("d1_menu", "play:MENU", lv(Skill.MENU, 5)) }
    @Test fun sd2_menuHint() = seeded { shot("d2_menu_hint", "play:MENU", lv(Skill.MENU, 20)) { wrong("menu:no") } }
    @Test fun se1_delivery() = seeded { shot("e1_delivery", "play:DELIVERY", lv(Skill.DELIVERY, 4)) }
    @Test fun se2_deliveryRelative() = seeded { shot("e2_delivery_relative", "play:DELIVERY", lv(Skill.DELIVERY, 21)) { tag("deliv:hint") } }
    @Test fun se3_deliveryPlan() = seeded { shot("e3_delivery_plan", "play:DELIVERY", lv(Skill.DELIVERY, 12)) { tag("dir:RIGHT"); tag("dir:DOWN") } }
    @Test fun sf1_calendar() = shot("f1_calendar", "calendar", {
        decorated(this)
        listOf(Skill.SPOT, Skill.RECIPE, Skill.MIND, Skill.ORDER, Skill.CHANGE).forEach { record(it, Outcome(3, 1f, "")) }
    })
    @Test fun sf2_homeWeekly() = shot("f2_home_weekly", "home", decorated)
    @Test fun sf3_monthBadges() = shot("f3_month_badges", "calendar", decorated) { rule.onNodeWithText("달 배지 모음", substring = true).performScrollTo(); rule.mainClock.advanceTimeBy(500) }
    /** 크게 보기: 머리·목·몸이 자연스럽게 이어지는지 */
    @Test fun bigCharacters() = compose("00_big") {
        Column(Modifier.fillMaxSize().background(C.Cream).padding(4.dp)) {
            Row { io.github.poohcjs.bungeoppang.game.Keeper.entries.take(3).forEach { io.github.poohcjs.bungeoppang.ui.art.KeeperArt(it, Modifier.size(134.dp, 150.dp)) } }
            Row { io.github.poohcjs.bungeoppang.game.Keeper.entries.drop(3).forEach { io.github.poohcjs.bungeoppang.ui.art.KeeperArt(it, Modifier.size(134.dp, 150.dp)) } }
            Row { Animal.entries.take(4).forEach { AnimalArt(it, Modifier.size(100.dp, 110.dp), Mood.NORMAL) } }
            Row { Animal.entries.drop(4).take(3).forEach { AnimalArt(it, Modifier.size(134.dp, 146.dp), Mood.HAPPY) } }
            Row { Animal.entries.drop(7).forEach { AnimalArt(it, Modifier.size(134.dp, 146.dp), Mood.NORMAL) } }
        }
    }

    @Test fun moodGallery() = compose("00_moods") {
        Column(Modifier.fillMaxSize().background(C.Cream).padding(8.dp)) {
            listOf(Animal.CAT, Animal.PANDA, Animal.PENGUIN).forEach { a ->
                Row { Mood.entries.forEach { m -> AnimalArt(a, Modifier.size(44.dp, 48.dp), m) } }
            }
            Row { io.github.poohcjs.bungeoppang.game.Feeling.entries.forEach { f -> androidx.compose.foundation.Canvas(Modifier.size(64.dp)) { drawFeelingFace(f) } } }
            Row {
                io.github.poohcjs.bungeoppang.game.Prop.entries.drop(1).take(5).forEach { p ->
                    androidx.compose.foundation.Canvas(Modifier.size(78.dp, 96.dp)) {
                        val h = size.height * 0.7f
                        run { val ph = p == io.github.poohcjs.bungeoppang.game.Prop.TROPHY; drawAnimal(Animal.DOG, androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.95f), h, Mood.NORMAL, io.github.poohcjs.bungeoppang.ui.art.propHands(p, ph)); drawCustomerProps(p, ph, androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.95f), h, null, io.github.poohcjs.bungeoppang.ui.art.pawColor(Animal.DOG)) }
                    }
                }
            }
            Row {
                io.github.poohcjs.bungeoppang.game.Prop.entries.drop(6).forEach { p ->
                    androidx.compose.foundation.Canvas(Modifier.size(78.dp, 96.dp)) {
                        val h = size.height * 0.7f
                        run { drawAnimal(Animal.RABBIT, androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.95f), h, Mood.NORMAL, io.github.poohcjs.bungeoppang.ui.art.propHands(p, false)); drawCustomerProps(p, false, androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.95f), h, null, io.github.poohcjs.bungeoppang.ui.art.pawColor(Animal.RABBIT)) }
                    }
                }
            }
        }
    }

    private fun wrong(prefix: String) {
        val m = androidx.compose.ui.test.SemanticsMatcher("wrong") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith(prefix) == true
        }
        rule.onAllNodes(m, useUnmergedTree = true)[0].performClick(); rule.mainClock.advanceTimeBy(800)
    }

    private fun wrongOption() {
        val m = androidx.compose.ui.test.SemanticsMatcher("wrong") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("popt:no") == true
        }
        rule.onAllNodes(m, useUnmergedTree = true)[0].performClick(); rule.mainClock.advanceTimeBy(800)
    }

    @Test fun s70_result() = shot("70_result", "result:RECIPE")
    @Test fun s71_dayEnd() = shot("71_dayend", "dayend")
    @Test fun s80_shop() = shot("80_shop", "shop", { earn(3000) }) { tap("반짝이 전구"); tap("무지개 전구") }
    @Test fun s81_friends() = shot("81_friends", "friends", decorated)
    @Test fun s84_shopAccessory() = shot("84_shop_accessory", "shop", { earn(9000) }) { tap("액세서리"); tap("산타 모자") }
    @Test fun s85_shopSign() = shot("85_shop_sign", "shop", { earn(9000) }) { tap("간판"); tap("네온 간판") }
    @Test fun s86_shopFriend() = shot("86_shop_friend", "shop", { earn(9000) }) { tap("가게 친구"); tap("아기 펭귄") }
    @Test fun s87_shopAwning() = shot("87_shop_awning", "shop", { earn(9000) }) { tap("밤하늘 차양") }
    @Test fun s89_tabLights() = shot("89_tab_lights", "shop", { earn(9000) }) { tap("반짝이 전구") }
    @Test fun s8a_tabFriend() = shot("8a_tab_friend", "shop", { earn(9000) }) { tap("가게 친구") }
    @Test fun s8b_tabAccessory() = shot("8b_tab_accessory", "shop", { earn(9000) }) { tap("액세서리") }
    @Test fun s88_shopLights() = shot("88_shop_lights", "shop", { earn(9000) }) { tap("반짝이 전구"); tap("종이 등불") }
    @Test fun accessoryGallery() = compose("00_accessories") {
        Column(Modifier.fillMaxSize().background(C.Cream).padding(4.dp)) {
            val hats = Shop.items.filter { it.slot == io.github.poohcjs.bungeoppang.game.Slot.HAT }.map { it.id }
            listOf(io.github.poohcjs.bungeoppang.game.Keeper.GIRL, io.github.poohcjs.bungeoppang.game.Keeper.BOY, io.github.poohcjs.bungeoppang.game.Keeper.CAT, io.github.poohcjs.bungeoppang.game.Keeper.RABBIT).forEach { k ->
                hats.drop(1).chunked(8).forEach { row -> Row { row.forEach { h -> io.github.poohcjs.bungeoppang.ui.art.KeeperArt(k, Modifier.size(50.dp, 62.dp), Face.HAPPY, h) } } }
            }
        }
    }
    @Test fun stallGallery() = compose("00_stalls") {
        Column(Modifier.fillMaxSize().background(C.Cream)) {
            listOf(
                listOf("awning:star", "sign:neon", "lights:star", "friend:lamp"),
                listOf("awning:dots", "sign:cloud", "lights:heart", "friend:balloons"),
                listOf("awning:rainbow", "sign:gold", "lights:lantern", "friend:penguins"),
                listOf("awning:mint", "sign:chalk", "lights:snow", "friend:flowers"),
            ).chunked(2).forEach { row ->
                Row { row.forEach { (a, sg, l, f) ->
                    io.github.poohcjs.bungeoppang.ui.art.StallScene(Modifier.size(205.dp, 300.dp), 3.2f, a, l, f, keeper = io.github.poohcjs.bungeoppang.game.Keeper.BEAR, hat = "hat:santa", sign = sg)
                } }
            }
        }
    }
    @Test fun s82_report() = shot("82_report", "report", {
        repeat(5) { i -> record(Skill.RECIPE, Outcome(if (i % 3 == 0) 2 else 3, 0.8f, "", confidence = 2)) }
        repeat(3) { record(Skill.BAKE, Outcome(2, 0.7f, "")) }
        reflect(Skill.PACK, Skill.CHANGE); daysDone = 4
    })
    @Test fun s83_settings() = shot("83_settings", "settings")

    @Test fun keeperGallery() = compose("00_keepers") {
        Column(Modifier.fillMaxSize().background(C.Cream).padding(8.dp)) {
            Row { io.github.poohcjs.bungeoppang.game.Keeper.entries.take(3).forEach { io.github.poohcjs.bungeoppang.ui.art.KeeperArt(it, Modifier.size(130.dp, 145.dp)) } }
            Row { io.github.poohcjs.bungeoppang.game.Keeper.entries.drop(3).forEach { io.github.poohcjs.bungeoppang.ui.art.KeeperArt(it, Modifier.size(130.dp, 145.dp)) } }
            Row { listOf(Face.CHEER, Face.WOW, Face.THINK, Face.SLEEPY).forEach { io.github.poohcjs.bungeoppang.ui.art.KeeperArt(io.github.poohcjs.bungeoppang.game.Keeper.GIRL, Modifier.size(98.dp, 110.dp), it) } }
            Row { listOf("hat:beanie", "hat:chef", "hat:crown", "hat:ribbon").forEach { io.github.poohcjs.bungeoppang.ui.art.KeeperArt(io.github.poohcjs.bungeoppang.game.Keeper.BOY, Modifier.size(98.dp, 110.dp), Face.HAPPY, it) } }
            Row { listOf(io.github.poohcjs.bungeoppang.game.Keeper.CAT to Face.CHEER, io.github.poohcjs.bungeoppang.game.Keeper.BEAR to Face.WOW, io.github.poohcjs.bungeoppang.game.Keeper.RABBIT to Face.THINK, io.github.poohcjs.bungeoppang.game.Keeper.PENGUIN to Face.SLEEPY).forEach { (k, f) -> io.github.poohcjs.bungeoppang.ui.art.KeeperArt(k, Modifier.size(98.dp, 110.dp), f) } }
        }
    }

    @Test fun artGallery() = compose("00_art") {
        Column(Modifier.fillMaxSize().background(C.Cream).padding(8.dp)) {
            Row { listOf(0f, 0.5f, 1f, 1.4f, 1.9f).forEach { BreadArt(Modifier.size(78.dp, 56.dp), it) } }
            Row {
                BreadArt(Modifier.size(110.dp, 80.dp), 1f, Filling.RED_BEAN)
                BreadArt(Modifier.size(110.dp, 80.dp), 1f, Filling.CUSTARD, flip = true)
                BreadArt(Modifier.size(110.dp, 80.dp), 1f, face = Face.HAPPY, hat = "hat:chef")
            }
            Row {
                listOf(Face.CHEER to "hat:crown", Face.WOW to "hat:beanie", Face.THINK to "hat:ribbon").forEach { (f, h) -> BreadArt(Modifier.size(110.dp, 86.dp), 1f, face = f, hat = h) }
            }
            Row { Animal.entries.take(5).forEachIndexed { i, a -> AnimalArt(a, Modifier.size(78.dp, 84.dp), Mood.entries[i % Mood.entries.size]) } }
            Row { Animal.entries.drop(5).forEach { AnimalArt(it, Modifier.size(78.dp, 84.dp), Mood.HAPPY) } }
            Row { Ingredient.entries.forEach { IngredientArt(it, Modifier.size(48.dp)) } }
            Row { Tool.entries.forEach { ToolArt(it, Filling.RED_BEAN, Filling.CUSTARD, Modifier.size(44.dp)) } }
            Row { listOf(10, 50, 100, 500).forEach { MoneyArt(it, Modifier.size(56.dp)) }; listOf(1000, 5000).forEach { MoneyArt(it, Modifier.size(96.dp, 56.dp)) } }
            Row {
                MoldArt(Modifier.size(130.dp, 96.dp), oiled = true, batter = 1, filling = Filling.RED_BEAN, cook = null, flip = 0f, t = 1f, heat = false)
                MoldArt(Modifier.size(130.dp, 96.dp), oiled = true, batter = 2, filling = null, cook = 0.9f, flip = 0f, t = 1f, heat = true)
                MoldArt(Modifier.size(130.dp, 96.dp), oiled = true, batter = 2, filling = null, cook = 1.2f, flip = 0.3f, t = 1f, heat = true)
            }
        }
    }
}
