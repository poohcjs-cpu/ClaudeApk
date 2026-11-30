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

    @Test fun oldLevelsMoveToTwelveSteps() {
        val prefs = ApplicationProvider.getApplicationContext<android.content.Context>().getSharedPreferences("old", 0)
        prefs.edit().putInt("lv_RECIPE", 3).putInt("lv_BAKE", 6).apply()
        val s = GameStore(prefs)
        assertEquals(4, s.level(Skill.RECIPE).level)
        assertEquals(8, s.level(Skill.BAKE).level)
        assertEquals(8, GameStore(prefs).level(Skill.BAKE).level)   // 두 번 옮기지 않는다
    }

    @Test fun resetKeepsSettings() {
        store.settings = Settings(sfx = false, music = false, voice = true, slow = true, breakMinutes = 10)
        store.earn(500); store.daysDone = 3; store.stampToday()
        assertEquals(1, store.streak())
        store.resetProgress()
        assertEquals(0, store.coins); assertEquals(0, store.daysDone)
        assertEquals(Settings(sfx = false, music = false, voice = true, slow = true, breakMinutes = 10), store.settings)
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
}
