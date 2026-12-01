package io.github.poohcjs.bungeoppang.data

import android.content.Context
import android.content.SharedPreferences
import io.github.poohcjs.bungeoppang.game.Animal
import io.github.poohcjs.bungeoppang.game.Filling
import io.github.poohcjs.bungeoppang.game.Keeper
import io.github.poohcjs.bungeoppang.game.LevelChange
import io.github.poohcjs.bungeoppang.game.LevelState
import io.github.poohcjs.bungeoppang.game.Outcome
import io.github.poohcjs.bungeoppang.game.Shop
import io.github.poohcjs.bungeoppang.game.ShopItem
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Slot
import io.github.poohcjs.bungeoppang.game.SelfFeeling
import io.github.poohcjs.bungeoppang.game.Sticker
import io.github.poohcjs.bungeoppang.game.StickerStats
import org.json.JSONArray
import org.json.JSONObject
import io.github.poohcjs.bungeoppang.game.MonthTheme
import io.github.poohcjs.bungeoppang.game.WeekLog
import io.github.poohcjs.bungeoppang.game.Weekly
import io.github.poohcjs.bungeoppang.game.Weeks
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 한 판 기록 (선생님·보호자 기록 화면) */
data class Play(
    val skill: Skill,
    val at: Long,
    val level: Int,
    val stars: Int,
    val accuracy: Float,
    val confidence: Int,
    val hints: Int,
    val seconds: Int,
)

data class Settings(
    val sfx: Boolean = true,
    val music: Boolean = true,
    val voice: Boolean = true,
    /** 천천히 모드: 시간을 넉넉히 */
    val slow: Boolean = false,
    /** 쉬는 시간 알림 (분, 0 = 끔) */
    val breakMinutes: Int = 20,
    /** 목소리: 읽기 엔진(빈칸 = 앱이 고름) · 목소리 이름(빈칸 = 가장 좋은 것) · 빠르기·높낮이 (0, 1 보통, 2) */
    val voiceEngine: String = "",
    val voiceName: String = "",
    val voiceRate: Int = 1,
    val voicePitch: Int = 1,
)

/**
 * 놀이 기록·돈·가게 꾸미기. 모두 이 기기 안(SharedPreferences)에만 저장한다.
 */
class GameStore(private val prefs: SharedPreferences) {
    constructor(c: Context) : this(c.getSharedPreferences("game", Context.MODE_PRIVATE))

    init { migrate() }

    /** 단계가 6개 → 12개로 세분화됨: 전에 오른 단계를 새 단계로 옮긴다 (1단계는 그대로) */
    /**
     * 단계 수가 바뀌면 지금까지 오른 만큼 새 단계로 옮긴다 (처음부터 다시 하지 않게).
     * v1 → v2: 6단계 → 12단계 · v2 → v3: 12단계 → 30단계 (조금 쉬운 쪽으로, 계단식이라 금방 제자리를 찾는다)
     */
    private fun migrate() {
        val v = prefs.getInt("lvv", 1)
        if (v >= 3) return
        val to12 = mapOf(1 to 1, 2 to 3, 3 to 4, 4 to 6, 5 to 7, 6 to 8)
        val e = prefs.edit()
        Skill.entries.forEach { s ->
            if (prefs.contains("lv_${s.name}")) {
                var lv = prefs.getInt("lv_${s.name}", 1)
                if (v < 2) lv = to12[lv] ?: 1
                e.putInt("lv_${s.name}", to30(lv)).putInt("up_${s.name}", 0).putInt("dn_${s.name}", 0)
            }
        }
        e.putInt("lvv", 3).apply()
    }

    /** 가게 주인 캐릭터 (처음에 고른다) */
    var keeper: Keeper?
        get() = prefs.getString("keeper", null)?.let { runCatching { Keeper.valueOf(it) }.getOrNull() }
        set(v) = prefs.edit().putString("keeper", v?.name).apply()

    var coins: Int
        get() = prefs.getInt("coins", 0)
        private set(v) = prefs.edit().putInt("coins", v.coerceAtLeast(0)).apply()

    fun earn(n: Int) { coins += n; totalEarned += n }

    var totalEarned: Int
        get() = prefs.getInt("earned", 0)
        private set(v) = prefs.edit().putInt("earned", v).apply()

    // ── 단계 ──
    fun level(s: Skill): LevelState = LevelState(prefs.getInt("lv_${s.name}", 1), prefs.getInt("up_${s.name}", 0), prefs.getInt("dn_${s.name}", 0))

    private fun saveLevel(s: Skill, l: LevelState) =
        prefs.edit().putInt("lv_${s.name}", l.level).putInt("up_${s.name}", l.ups).putInt("dn_${s.name}", l.downs).apply()

    /** 한 판을 기록하고 단계를 조절한다 */
    fun record(s: Skill, o: Outcome): LevelChange {
        // 다시 도전: 지난번 별 1개였던 놀이에서 별 3개
        if (o.stars == 3 && plays.lastOrNull { it.skill == s }?.stars == 1) prefs.edit().putBoolean("comeback", true).apply()
        val before = level(s)
        val (after, change) = before.after(o.stars)
        saveLevel(s, after)
        val p = Play(s, System.currentTimeMillis(), before.level, o.stars, o.accuracy, o.confidence, o.hints, o.seconds)
        val arr = JSONArray(prefs.getString("plays", "[]"))
        arr.put(JSONObject().put("s", s.name).put("t", p.at).put("l", p.level).put("st", p.stars).put("a", p.accuracy.toDouble())
            .put("c", p.confidence).put("h", p.hints).put("sec", p.seconds))
        // 오래된 것부터 지워 1600판까지만 (하루 네 판씩 1년쯤)
        val keep = JSONArray()
        for (i in maxOf(0, arr.length() - 1600) until arr.length()) keep.put(arr.get(i))
        prefs.edit().putString("plays", keep.toString()).apply()
        o.met.forEach { meet(it) }
        if (change == LevelChange.UP) {
            val ups = JSONArray(prefs.getString("levelups", "[]")).put(p.at)
            val k = JSONArray(); for (i in maxOf(0, ups.length() - 400) until ups.length()) k.put(ups.get(i))
            prefs.edit().putString("levelups", k.toString()).apply()
        }
        updateMonthBadges()
        return change
    }

    val plays: List<Play>
        get() {
            val arr = JSONArray(prefs.getString("plays", "[]"))
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val s = runCatching { Skill.valueOf(o.getString("s")) }.getOrNull() ?: return@mapNotNull null
                Play(s, o.getLong("t"), o.getInt("l"), o.getInt("st"), o.getDouble("a").toFloat(), o.optInt("c", -1), o.optInt("h", 0), o.optInt("sec", 0))
            }
        }

    // ── 오늘의 장사 ──
    var daysDone: Int
        get() = prefs.getInt("days", 0)
        set(v) = prefs.edit().putInt("days", v).apply()

    /** 놀이한 날짜 (출석 도장) */
    val stamps: Set<String> get() = prefs.getStringSet("stamps", emptySet())!!.toSet()

    fun stampToday() { prefs.edit().putStringSet("stamps", stamps + today()).apply(); updateMonthBadges() }

    // ── 1년 달력: 가게 문 연 날·달 배지·이번 주 도전 ──
    /** 가게 문을 연 날 (놀이를 한 날 + 오늘의 장사를 마친 날), "yyyy-MM-dd" */
    fun openDays(): Set<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)
        return stamps + plays.map { fmt.format(Date(it.at)) }
    }

    /** 달 배지를 받은 달 "yyyy-MM" (한 달에 ${MonthTheme.GOAL}일 이상 가게 문을 열면) */
    val monthBadges: Set<String> get() = prefs.getStringSet("monthBadges", emptySet())!!.toSet()

    private fun updateMonthBadges() {
        val got = openDays().groupBy { it.take(7) }.filter { it.value.size >= MonthTheme.GOAL }.keys
        if (!monthBadges.containsAll(got)) prefs.edit().putStringSet("monthBadges", monthBadges + got).apply()
    }

    /** 이번 주에 한 일 */
    fun weekLog(now: Long = System.currentTimeMillis()): WeekLog {
        val start = Weeks.weekStart(now)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)
        val days = stamps.count { d -> runCatching { fmt.parse(d)!!.time >= start }.getOrDefault(false) }
        val ups = JSONArray(prefs.getString("levelups", "[]")).let { a -> (0 until a.length()).count { a.getLong(it) >= start } }
        return WeekLog(plays.filter { it.at >= start }, days, moods.count { it.at >= start }, ups)
    }

    /** 이번 주 도전: (도전, 해낸 만큼, 상을 받았는지) */
    fun weekly(now: Long = System.currentTimeMillis()): Triple<Weekly, Int, Boolean> {
        val idx = Weeks.weekIndex(now)
        val w = Weeks.forWeek(idx)
        return Triple(w, Weeks.progress(w, weekLog(now)), prefs.getBoolean("wk_$idx", false))
    }

    /** 다 해냈으면 상(돈)을 받는다. 받은 돈 (못 받으면 0) */
    fun claimWeekly(now: Long = System.currentTimeMillis()): Int {
        val (w, p, claimed) = weekly(now)
        if (claimed || p < w.target) return 0
        prefs.edit().putBoolean("wk_${Weeks.weekIndex(now)}", true).putInt("weeklyDone", weeklyDone + 1).apply()
        earn(w.reward)
        return w.reward
    }

    val weeklyDone: Int get() = prefs.getInt("weeklyDone", 0)

    /** 오늘을 포함해 며칠 잇달아 왔는지 */
    fun streak(): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)
        val days = stamps
        var n = 0
        var t = System.currentTimeMillis()
        if (fmt.format(Date(t)) !in days) t -= 86_400_000L   // 오늘 아직이면 어제부터
        while (fmt.format(Date(t)) in days) { n++; t -= 86_400_000L }
        return n
    }

    /** 하루 끝 되돌아보기: 재미있던 놀이, 어려웠던 놀이 */
    fun reflect(fun_: Skill?, hard: Skill?) {
        val arr = JSONArray(prefs.getString("reflect", "[]"))
        arr.put(JSONObject().put("t", System.currentTimeMillis()).put("fun", fun_?.name ?: "").put("hard", hard?.name ?: ""))
        prefs.edit().putString("reflect", arr.toString()).apply()
    }

    val reflections: List<Pair<Skill?, Skill?>>
        get() {
            val arr = JSONArray(prefs.getString("reflect", "[]"))
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                runCatching { Skill.valueOf(o.getString("fun")) }.getOrNull() to runCatching { Skill.valueOf(o.getString("hard")) }.getOrNull()
            }
        }

    // ── 가게 꾸미기 ──
    val owned: Set<String> get() = Shop.starter + prefs.getStringSet("owned", emptySet())!!

    fun buy(item: ShopItem): Boolean {
        if (item.id in owned || coins < item.price) return false
        coins -= item.price
        prefs.edit().putStringSet("owned", owned + item.id).apply()
        if (item.slot != Slot.FILLING) equip(item)
        return true
    }

    fun equipped(slot: Slot): String = prefs.getString("eq_${slot.name}", null) ?: Shop.defaults[slot] ?: ""

    fun equip(item: ShopItem) { if (item.id in owned) prefs.edit().putString("eq_${item.slot.name}", item.id).apply() }

    /** 팔 수 있는 맛 (처음 셋 + 산 것) */
    val fillings: List<Filling> get() = Filling.entries.filter { it.price == 0 || "filling:${it.name}" in owned }

    // ── 손님 도감 ──
    fun met(a: Animal): Int = prefs.getInt("met_${a.name}", 0)
    private fun meet(a: Animal) = prefs.edit().putInt("met_${a.name}", met(a) + 1).apply()

    // ── 설정 ──
    var settings: Settings
        get() = Settings(
            prefs.getBoolean("sfx", true), prefs.getBoolean("music", true), prefs.getBoolean("voice", true),
            prefs.getBoolean("slow", false), prefs.getInt("break", 20),
            prefs.getString("vEngine", "") ?: "", prefs.getString("vName", "") ?: "", prefs.getInt("vRate", 1), prefs.getInt("vPitch", 1),
        )
        set(v) = prefs.edit().putBoolean("sfx", v.sfx).putBoolean("music", v.music).putBoolean("voice", v.voice)
            .putBoolean("slow", v.slow).putInt("break", v.breakMinutes)
            .putString("vEngine", v.voiceEngine).putString("vName", v.voiceName).putInt("vRate", v.voiceRate).putInt("vPitch", v.voicePitch).apply()

    // ── 마음 날씨 · 숨 고르기 ──
    data class MoodLog(val at: Long, val end: Boolean, val feeling: SelfFeeling)

    fun saveMood(f: SelfFeeling, end: Boolean) {
        val arr = JSONArray(prefs.getString("moods", "[]"))
        arr.put(JSONObject().put("t", System.currentTimeMillis()).put("e", end).put("f", f.name))
        val keep = JSONArray()
        for (i in maxOf(0, arr.length() - 400) until arr.length()) keep.put(arr.get(i))
        prefs.edit().putString("moods", keep.toString()).apply()
    }

    val moods: List<MoodLog>
        get() {
            val arr = JSONArray(prefs.getString("moods", "[]"))
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val f = runCatching { SelfFeeling.valueOf(o.getString("f")) }.getOrNull() ?: return@mapNotNull null
                MoodLog(o.getLong("t"), o.optBoolean("e"), f)
            }
        }

    val calms: Int get() = prefs.getInt("calms", 0)
    fun addCalm() = prefs.edit().putInt("calms", calms + 1).apply()

    // ── 놀이 방법 (처음 한 번 저절로) ──
    fun seenHowTo(s: Skill) = prefs.getBoolean("howto_${s.name}", false)
    fun markHowTo(s: Skill) = prefs.edit().putBoolean("howto_${s.name}", true).apply()

    // ── 칭찬 스티커 ──
    val stickers: Set<Sticker> get() = prefs.getStringSet("stickers", emptySet())!!.mapNotNull { runCatching { Sticker.valueOf(it) }.getOrNull() }.toSet()

    fun stickerStats(): StickerStats {
        val ps = plays
        return StickerStats(
            plays = ps.size, star3 = ps.count { it.stars == 3 }, days = daysDone, streak = streak(),
            skillsTried = ps.map { it.skill }.distinct().size, maxLevel = Skill.entries.maxOf { level(it).level },
            bought = (owned - Shop.starter).size, metKinds = Animal.entries.count { met(it) > 0 }, calms = calms,
            moods = moods.size, comeback = prefs.getBoolean("comeback", false), earned = totalEarned,
            weeklyDone = weeklyDone, monthBadges = monthBadges.size, minLevel = Skill.entries.minOf { level(it).level },
        )
    }

    /** 새로 받은 칭찬 스티커 (받은 것으로 기록한다) */
    fun newStickers(): List<Sticker> {
        val have = stickers
        val st = stickerStats()
        val fresh = Sticker.entries.filter { it !in have && it.test(st) }
        if (fresh.isNotEmpty()) prefs.edit().putStringSet("stickers", (have + fresh).map { it.name }.toSet()).apply()
        return fresh
    }

    /** 기록만 지우기 (설정은 그대로) */
    fun resetProgress() {
        val keep = settings
        val k = keeper
        prefs.edit().clear().putInt("lvv", 3).apply()
        settings = keep
        keeper = k
    }

    companion object {
        /** 12단계의 단계 → 30단계의 단계 */
        fun to30(old: Int): Int = (1 + (old.coerceIn(1, 12) - 1) * 19f / 11f + 0.5f).toInt()

        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(Date())
    }
}
