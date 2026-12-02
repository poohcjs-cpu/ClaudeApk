package io.github.poohcjs.bungeoppang

import androidx.test.core.app.ApplicationProvider
import io.github.poohcjs.bungeoppang.data.GameStore
import io.github.poohcjs.bungeoppang.data.Settings
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.LevelChange
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Shop
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 기록·돈·가게 꾸미기 저장 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoreTest {
    private val store = GameStore(ApplicationProvider.getApplicationContext<android.content.Context>())

    @Test fun recordsPlaysAndAdjustsLevel() {
        assertEquals(1, store.level(Skill.RECIPE).level)
        assertEquals(LevelChange.SAME, store.record(Skill.RECIPE, Outcome(3, 1f, "", confidence = 2, met = listOf(Animal.CAT))))
        assertEquals(LevelChange.UP, store.record(Skill.RECIPE, Outcome(3, 1f, "")))
        assertEquals(2, store.level(Skill.RECIPE).level)
        assertEquals(2, store.plays.size)
        assertEquals(2, store.plays.first().confidence)
        assertEquals(1, store.met(Animal.CAT))
    }

    @Test fun buyEquipAndUnlockFillings() {
        assertEquals(listOf(Filling.RED_BEAN, Filling.CUSTARD, Filling.SWEET_POTATO, Filling.CHOCO), store.fillings)
        val cheese = Shop.byId("filling:CHEESE")!!
        assertFalse("돈이 모자라면 못 산다", store.buy(cheese))
        store.earn(2000)
        assertTrue(store.buy(cheese))
        assertEquals(2000 - cheese.price, store.coins)
        assertTrue(Filling.CHEESE in store.fillings)
        val blue = Shop.byId("awning:blue")!!
        assertTrue(store.buy(blue))
        assertEquals("awning:blue", store.equipped(Slot.AWNING))
        store.equip(Shop.byId("awning:red")!!)
        assertEquals("awning:red", store.equipped(Slot.AWNING))
        assertFalse("두 번 사지 않는다", store.buy(blue))
    }

    @Test fun oldLevelsMoveToThirtySteps() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        // 6단계 시절 기록 (v1): 3 → 12단계의 4 → 30단계의 6, 6 → 8 → 13
        val prefs = ctx.getSharedPreferences("old", 0)
        prefs.edit().putInt("lv_RECIPE", 3).putInt("lv_BAKE", 6).apply()
        val s = GameStore(prefs)
        assertEquals(6, s.level(Skill.RECIPE).level)
        assertEquals(13, s.level(Skill.BAKE).level)
        assertEquals(13, GameStore(prefs).level(Skill.BAKE).level)   // 두 번 옮기지 않는다
        // 12단계 시절 기록 (v2): 1 → 1, 12 → 20
        val p2 = ctx.getSharedPreferences("old2", 0)
        p2.edit().putInt("lvv", 2).putInt("lv_RECIPE", 1).putInt("lv_CLOCK", 12).putInt("lv_PACK", 7).apply()
        val s2 = GameStore(p2)
        assertEquals(1, s2.level(Skill.RECIPE).level)
        assertEquals(20, s2.level(Skill.CLOCK).level)
        assertEquals(11, s2.level(Skill.PACK).level)
        assertEquals((1..12).map { GameStore.to30(it) }, listOf(1, 3, 4, 6, 8, 10, 11, 13, 15, 17, 18, 20))
    }

    @Test fun resetKeepsSettings() {
        store.settings = Settings(sfx = false, music = false, slow = true, breakMinutes = 10)
        store.earn(500); store.daysDone = 3; store.stampToday()
        assertEquals(1, store.streak())
        store.resetProgress()
        assertEquals(0, store.coins); assertEquals(0, store.daysDone)
        assertEquals(Settings(sfx = false, music = false, slow = true, breakMinutes = 10), store.settings)
    }

    @Test fun stickersAreGivenOnce() {
        val store = io.github.poohcjs.bungeoppang.data.GameStore(androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>())
        store.resetProgress()
        assertTrue(store.newStickers().isEmpty())
        store.record(io.github.poohcjs.bungeoppang.game.Skill.CLOCK, io.github.poohcjs.bungeoppang.game.Outcome(1, 0.3f, ""))
        assertEquals(setOf(io.github.poohcjs.bungeoppang.game.Sticker.FIRST_PLAY), store.newStickers().toSet())
        store.record(io.github.poohcjs.bungeoppang.game.Skill.CLOCK, io.github.poohcjs.bungeoppang.game.Outcome(3, 1f, ""))
        // 별 1개 뒤 별 3개 = 다시 도전
        assertEquals(setOf(io.github.poohcjs.bungeoppang.game.Sticker.FIRST_STAR, io.github.poohcjs.bungeoppang.game.Sticker.COMEBACK), store.newStickers().toSet())
        assertTrue("두 번 주지 않는다", store.newStickers().isEmpty())
        store.saveMood(io.github.poohcjs.bungeoppang.game.SelfFeeling.WORRIED, end = false)
        store.saveMood(io.github.poohcjs.bungeoppang.game.SelfFeeling.GOOD, end = true)
        assertEquals(2, store.moods.size)
        assertFalse(store.seenHowTo(io.github.poohcjs.bungeoppang.game.Skill.CLOCK)); store.markHowTo(io.github.poohcjs.bungeoppang.game.Skill.CLOCK); assertTrue(store.seenHowTo(io.github.poohcjs.bungeoppang.game.Skill.CLOCK))
    }

    @Test fun weeklyChallengeAndMonthBadge() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = ctx.getSharedPreferences("year", 0)
        val st = GameStore(prefs)
        val (w0, p0, c0) = st.weekly()
        assertEquals(0, p0); assertFalse(c0)
        assertEquals(0, st.claimWeekly())                 // 아직 다 못 했으면 상이 없다
        // 이번 주에 무엇이든 다 해낸 학생: 모든 일 한 번씩 (별 3개, 도움 없이) + 단계 오름 + 마음 날씨 + 장사 3일
        Skill.entries.forEach { st.record(it, Outcome(3, 1f, "")) }
        st.record(Skill.RECIPE, Outcome(3, 1f, ""))       // 별 3개 두 번 → 한 단계 위로
        st.record(Skill.CLOCK, Outcome(3, 1f, ""))
        repeat(3) { st.saveMood(io.github.poohcjs.bungeoppang.game.SelfFeeling.GOOD, false) }
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.KOREA)
        val mon = io.github.poohcjs.bungeoppang.game.Weeks.weekStart()
        prefs.edit().putStringSet("stamps", (0 until 3).map { fmt.format(java.util.Date(mon + it * 86_400_000L + 3_600_000L)) }.toSet()).apply()
        val (w, p, claimed) = st.weekly()
        assertEquals(w0, w)
        assertEquals("$w", w.target, p); assertFalse(claimed)
        val coins = st.coins
        assertEquals(w.reward, st.claimWeekly())
        assertEquals(coins + w.reward, st.coins)
        assertEquals(0, st.claimWeekly())                 // 한 주에 한 번만
        assertTrue(st.weekly().third); assertEquals(1, st.weeklyDone)
        // 이번 주의 모든 도전 종류가 다 채워진다
        val log = st.weekLog()
        io.github.poohcjs.bungeoppang.game.Weeks.pool.forEach { x -> assertEquals("$x", x.target, io.github.poohcjs.bungeoppang.game.Weeks.progress(x, log)) }
        // 달 배지: 이달에 10일 문을 열면
        val cal = java.util.Calendar.getInstance()
        val key = "%04d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
        assertFalse(key in st.monthBadges)
        prefs.edit().putStringSet("stamps", (1..10).map { "$key-%02d".format(it) }.toSet()).apply()
        st.stampToday()
        assertTrue(key in st.monthBadges)
        assertTrue(io.github.poohcjs.bungeoppang.game.Sticker.MONTH1.test(st.stickerStats()))
    }

    @Test fun studentsKeepTheirOwnRecords() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ps = io.github.poohcjs.bungeoppang.data.Profiles(ctx)
        // 처음엔 한 명 (예전 기록 파일 그대로)
        assertEquals(listOf("main"), ps.list.map { it.id })
        val old = ps.storeFor("main"); old.earn(500)
        assertEquals(500, GameStore(ctx).coins)
        val minji = ps.add("  민지  "); val hajun = ps.add("")
        assertEquals(listOf("학생 1", "민지", "학생 3"), ps.list.map { it.name })
        // 학생마다 따로
        ps.storeFor(minji.id).apply { earn(300); record(Skill.RECIPE, Outcome(3, 1f, "")) }
        assertEquals(500, ps.storeFor("main").coins)
        assertEquals(300, ps.storeFor(minji.id).coins)
        assertEquals(0, ps.storeFor(hajun.id).plays.size)
        ps.current = minji.id; assertEquals(minji.id, ps.current)
        ps.rename(minji.id, "민지(3반)"); assertEquals("민지(3반)", ps.name(minji.id))
        // 지우면 기록도 사라지고, 지금 학생이었으면 다른 학생으로
        assertTrue(ps.remove(minji.id))
        assertEquals(0, ps.storeFor(minji.id).coins)
        assertTrue(ps.current != minji.id)
        assertTrue(ps.remove(hajun.id)); assertFalse("마지막 한 명은 지우지 않는다", ps.remove("main"))
    }

    @Test fun reportTextSummarizesForTeachers() {
        repeat(4) { store.record(Skill.RECIPE, Outcome(3, 0.9f, "")) }
        repeat(3) { store.record(Skill.CHANGE, Outcome(1, 0.4f, "")) }
        store.saveMood(io.github.poohcjs.bungeoppang.game.SelfFeeling.GOOD, false)
        val t = io.github.poohcjs.bungeoppang.data.ReportText.make(store, "민지")
        assertTrue(t, t.startsWith("[냠냠 붕어빵 가게 학습 기록]"))
        assertTrue(t, "학생: 민지" in t)
        assertTrue(t, "반죽 만들기: 3단계 새싹 (+2) · 정확도 90% · 4판" in t)
        assertTrue(t, "잘하는 일: 반죽 만들기" in t && "더 연습하면 좋은 일: 계산하기" in t)
        assertTrue(t, "최근 마음 날씨: 좋아요 1번" in t)
        Skill.entries.forEach { s -> assertTrue("${s.title} 줄", "· ${s.title}:" in t) }
    }
}
