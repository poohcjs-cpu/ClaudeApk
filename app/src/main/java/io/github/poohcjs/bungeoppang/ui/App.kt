package io.github.poohcjs.bungeoppang.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.animation.togetherWith
import io.github.poohcjs.bungeoppang.game.DayPlan
import io.github.poohcjs.bungeoppang.game.LevelChange
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.ui.screens.BreakOverlay
import io.github.poohcjs.bungeoppang.ui.screens.LocalProfiles
import io.github.poohcjs.bungeoppang.ui.screens.StudentsScreen
import io.github.poohcjs.bungeoppang.ui.screens.DayEndScreen
import io.github.poohcjs.bungeoppang.ui.screens.DayIntroScreen
import io.github.poohcjs.bungeoppang.ui.screens.FriendsScreen
import io.github.poohcjs.bungeoppang.ui.screens.HomeScreen
import io.github.poohcjs.bungeoppang.ui.screens.MenuScreen
import io.github.poohcjs.bungeoppang.ui.screens.PickScreen
import io.github.poohcjs.bungeoppang.ui.screens.ReportScreen
import io.github.poohcjs.bungeoppang.ui.screens.ResultScreen
import io.github.poohcjs.bungeoppang.ui.screens.SettingsScreen
import io.github.poohcjs.bungeoppang.ui.screens.ShopScreen
import io.github.poohcjs.bungeoppang.ui.games.BakeGame
import io.github.poohcjs.bungeoppang.ui.games.ChangeGame
import io.github.poohcjs.bungeoppang.ui.games.OrderGame
import io.github.poohcjs.bungeoppang.ui.games.PackGame
import io.github.poohcjs.bungeoppang.ui.games.ForecastGame
import io.github.poohcjs.bungeoppang.ui.games.RecipeGame

/** 오늘의 장사 진행 */
data class DayRun(
    val plan: List<Skill>, val index: Int = 0, val results: List<Pair<Skill, Outcome>> = emptyList(), val coins: Int = 0,
    /** 장사를 시작할 때 고른 마음 날씨 */
    val mood: io.github.poohcjs.bungeoppang.game.SelfFeeling? = null,
) {
    val current get() = plan[index]
    val last get() = index >= plan.size - 1
}

sealed interface Route {
    data object Home : Route
    data object Menu : Route
    data class Intro(val day: DayRun) : Route
    data class Play(val skill: Skill, val day: DayRun? = null, val round: Int = 0) : Route
    data class Result(val skill: Skill, val outcome: Outcome, val level: Int, val change: LevelChange, val coins: Int, val day: DayRun?, val round: Int) : Route
    data class DayEnd(val day: DayRun) : Route
    data object Shop : Route
    data object Friends : Route
    data object Report : Route
    data object Settings : Route
    data object Students : Route
    data object Stickers : Route
    data object Calendar : Route
    /** 함께할 친구(가게 주인) 고르기 */
    data class Pick(val first: Boolean) : Route
}

/** 별 하나에 100원 */
const val COINS_PER_STAR = 100

@Composable
fun App(start: String = "home") {
    val store = LocalStore.current!!
    var route by remember { mutableStateOf(if (store.keeper == null && start == "home") Route.Pick(true) else startRoute(start)) }
    // 쉬는 시간 알림
    var sessionStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var breakShown by remember { mutableStateOf(false) }
    val needBreak = store.settings.breakMinutes > 0 && !breakShown &&
        System.currentTimeMillis() - sessionStart > store.settings.breakMinutes * 60_000L

    // 화면마다 알맞은 배경 음악: 놀이 중엔 차분하게, 포장하기는 신나게, 그 밖엔 가게 노래
    val audio = LocalAudio.current
    val track = when (val r = route) {
        is Route.Play -> if (r.skill == Skill.PACK) io.github.poohcjs.bungeoppang.audio.Track.RUSH else io.github.poohcjs.bungeoppang.audio.Track.PLAY
        else -> io.github.poohcjs.bungeoppang.audio.Track.HOME
    }
    androidx.compose.runtime.LaunchedEffect(track) { audio?.setTrack(track) }

    BackHandler(enabled = route != Route.Home) {
        route = when (val r = route) {
            is Route.Result -> if (r.day != null) Route.Home else Route.Menu
            is Route.Play -> if (r.day != null) Route.Home else Route.Menu
            else -> Route.Home
        }
    }

    fun finish(play: Route.Play, o: Outcome) {
        val lv = store.level(play.skill).level
        val change = store.record(play.skill, o)
        val coins = o.stars * COINS_PER_STAR + o.bonusCoins
        store.earn(coins)
        val day = play.day?.let { it.copy(results = it.results + (play.skill to o), coins = it.coins + coins) }
        route = Route.Result(play.skill, o, lv, change, coins, day, play.round)
    }

    // 숨 고르기 · 새 칭찬 스티커
    var breathing by remember { mutableStateOf(false) }
    val stickerQueue = remember { androidx.compose.runtime.mutableStateListOf<io.github.poohcjs.bungeoppang.game.Sticker>() }
    fun checkStickers() { if (Auto.stickers) stickerQueue += store.newStickers().filter { it !in stickerQueue } }
    androidx.compose.runtime.LaunchedEffect(route) { checkStickers() }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        // 화면이 바뀔 때 살며시 겹쳐 바뀐다
        androidx.compose.animation.AnimatedContent(
            targetState = route,
            transitionSpec = {
                if (Motion.still) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                else (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(260), initialScale = 0.97f)) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180))
            },
            contentKey = { if (it is Route.Intro) "intro${it.day.index}" else it },
            label = "route",
        ) { r -> when (r) {
            Route.Home -> HomeScreen(
                onDay = { route = Route.Intro(DayRun(DayPlan.forDay(store.daysDone))) },
                onMenu = { route = Route.Menu },
                onShop = { route = Route.Shop },
                onFriends = { route = Route.Friends },
                onReport = { route = Route.Report },
                onSettings = { route = Route.Settings },
                onStickers = { route = Route.Stickers },
                onCalendar = { route = Route.Calendar },
            )
            Route.Menu -> MenuScreen(onBack = { route = Route.Home }) { route = Route.Play(it) }
            is Route.Intro -> DayIntroScreen(
                r.day, onQuit = { route = Route.Home },
                onMood = { m -> store.saveMood(m, end = false); route = Route.Intro(r.day.copy(mood = m)) },
                onBreathe = { breathing = true },
            ) { route = Route.Play(r.day.current, r.day) }
            is Route.Play -> key(r) {
                val lv = store.level(r.skill).level
                val slow = store.settings.slow
                val quit = { route = if (r.day != null) Route.Home else Route.Menu }
                val done = { o: Outcome -> finish(r, o) }
                when (r.skill) {
                    Skill.RECIPE -> RecipeGame(lv, slow, done, quit)
                    Skill.BAKE -> BakeGame(lv, slow, store.fillings, done, quit)
                    Skill.ORDER -> OrderGame(lv, slow, store.fillings, done, quit)
                    Skill.CHANGE -> ChangeGame(lv, done, quit)
                    Skill.PACK -> PackGame(lv, slow, store.fillings, done, quit)
                    Skill.FORECAST -> ForecastGame(lv, done, quit)
                    Skill.TIMER -> io.github.poohcjs.bungeoppang.ui.games.TimerGame(lv, slow, store.fillings, done, quit)
                    Skill.PATTERN -> io.github.poohcjs.bungeoppang.ui.games.PatternGame(lv, done, quit)
                    Skill.MIND -> io.github.poohcjs.bungeoppang.ui.games.MindGame(lv, done, quit)
                    Skill.CLOCK -> io.github.poohcjs.bungeoppang.ui.games.ClockGame(lv, done, quit)
                    Skill.SPOT -> io.github.poohcjs.bungeoppang.ui.games.SpotGame(lv, done, quit)
                    Skill.REGULAR -> io.github.poohcjs.bungeoppang.ui.games.RegularGame(lv, done, quit)
                    Skill.MENU -> io.github.poohcjs.bungeoppang.ui.games.MenuGame(lv, done, quit)
                    Skill.DISPLAY -> io.github.poohcjs.bungeoppang.ui.games.DisplayGame(lv, done, quit)
                    Skill.DELIVERY -> io.github.poohcjs.bungeoppang.ui.games.DeliveryGame(lv, done, quit)
                }
            }
            is Route.Result -> ResultScreen(
                r,
                onNext = {
                    val d = r.day
                    route = when {
                        d == null -> Route.Play(r.skill, null, r.round + 1)
                        d.last -> Route.DayEnd(d)
                        else -> d.copy(index = d.index + 1).let { Route.Intro(it) }
                    }
                },
                onStop = { route = if (r.day != null) Route.Home else Route.Menu },
                onBreathe = { breathing = true },
            )
            is Route.DayEnd -> DayEndScreen(r.day, onMood = { m -> store.saveMood(m, end = true); checkStickers() }) { route = Route.Home }
            Route.Shop -> ShopScreen { route = Route.Home }
            Route.Friends -> FriendsScreen { route = Route.Home }
            Route.Report -> ReportScreen { route = Route.Home }
            Route.Settings -> SettingsScreen(onPick = { route = Route.Pick(false) }, onStudents = { route = Route.Students }) { route = Route.Home }
            Route.Students -> LocalProfiles.current?.let { host -> StudentsScreen(host) { route = Route.Settings } }
            is Route.Pick -> PickScreen(r.first, onBack = { route = Route.Settings }) { route = Route.Home }
            Route.Stickers -> io.github.poohcjs.bungeoppang.ui.screens.StickersScreen { route = Route.Home }
            Route.Calendar -> io.github.poohcjs.bungeoppang.ui.screens.CalendarScreen { route = Route.Home }
        } }
        // 놀이 사이(결과 화면)에서만 쉬는 시간을 권한다
        if (needBreak && route is Route.Result) {
            BreakOverlay(onBreathe = { breakShown = true; sessionStart = System.currentTimeMillis(); breathing = true }) { breakShown = true; sessionStart = System.currentTimeMillis() }
        }
        if (breathing) io.github.poohcjs.bungeoppang.ui.screens.BreathOverlay { finished ->
            breathing = false
            if (finished) { store.addCalm(); checkStickers() }
        }
        stickerQueue.firstOrNull()?.let { st -> io.github.poohcjs.bungeoppang.ui.screens.StickerPopup(st) { stickerQueue.remove(st) } }
    }
}

/** 시험·바로가기용: "play:RECIPE", "shop" 등 */
private fun startRoute(s: String): Route = when {
    s.startsWith("play:") -> Route.Play(Skill.valueOf(s.removePrefix("play:")))
    s == "menu" -> Route.Menu
    s == "calendar" -> Route.Calendar
    s == "shop" -> Route.Shop
    s == "friends" -> Route.Friends
    s == "report" -> Route.Report
    s == "settings" -> Route.Settings
    s == "pick" -> Route.Pick(true)
    s.startsWith("intro:") -> Route.Intro(DayRun(DayPlan.forDay(s.removePrefix("intro:").toInt())))
    s.startsWith("introm:") -> Route.Intro(DayRun(DayPlan.forDay(s.removePrefix("introm:").toInt()), mood = io.github.poohcjs.bungeoppang.game.SelfFeeling.WORRIED))
    s == "stickers" -> Route.Stickers
    s.startsWith("result:") -> Route.Result(Skill.valueOf(s.removePrefix("result:")), Outcome(3, 1f, "레시피를 모두 기억했어요!", confidence = 2), 2, LevelChange.UP, 300, null, 0)
    s == "dayend" -> Route.DayEnd(DayRun(DayPlan.forDay(0), 3, DayPlan.forDay(0).mapIndexed { i, k -> k to Outcome(3 - i % 2, 0.9f, "") }, 1100))
    else -> Route.Home
}
