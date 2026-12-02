package io.github.poohcjs.bungeoppang.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** 학생 한 명 (교실에서 기기 하나를 여럿이 함께 쓸 때) */
data class Profile(val id: String, val name: String)

/**
 * 학생 목록. 학생마다 놀이 기록·단계·돈·가게 꾸미기를 따로 저장한다 (SharedPreferences 파일을 따로).
 * 처음 학생("main")은 예전 저장 파일("game")을 그대로 쓴다: 업데이트해도 기록이 그대로 남는다.
 */
class Profiles(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("profiles", Context.MODE_PRIVATE)

    val list: List<Profile>
        get() {
            val arr = JSONArray(prefs.getString("list", "[]"))
            val out = (0 until arr.length()).map { i -> arr.getJSONObject(i).let { Profile(it.getString("id"), it.getString("name")) } }
            return out.ifEmpty { listOf(Profile(MAIN, "학생 1")) }
        }

    private fun save(l: List<Profile>) {
        val arr = JSONArray()
        l.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name)) }
        prefs.edit().putString("list", arr.toString()).apply()
    }

    /** 지금 놀이하는 학생 */
    var current: String
        get() = prefs.getString("current", MAIN)!!.takeIf { id -> list.any { it.id == id } } ?: list.first().id
        set(v) = prefs.edit().putString("current", v).apply()

    fun name(id: String) = list.firstOrNull { it.id == id }?.name ?: ""

    fun add(name: String): Profile {
        val p = Profile("p" + System.currentTimeMillis().toString(36) + list.size, clean(name, list.size + 1))
        save(list + p)
        return p
    }

    fun rename(id: String, name: String) = save(list.map { if (it.id == id) it.copy(name = clean(name, list.indexOf(it) + 1)) else it })

    /** 학생 지우기 (기록도 함께). 마지막 한 명은 지우지 않는다 */
    fun remove(id: String): Boolean {
        val l = list
        if (l.size <= 1 || l.none { it.id == id }) return false
        save(l.filter { it.id != id })
        prefsFor(id).edit().clear().apply()
        if (id != MAIN) runCatching { context.deleteSharedPreferences(fileOf(id)) }
        if (current == id) current = list.first().id
        return true
    }

    fun prefsFor(id: String): SharedPreferences = context.getSharedPreferences(fileOf(id), Context.MODE_PRIVATE)

    fun storeFor(id: String) = GameStore(prefsFor(id))

    private fun fileOf(id: String) = if (id == MAIN) "game" else "game_$id"

    private fun clean(name: String, n: Int) = name.trim().take(10).ifEmpty { "학생 $n" }

    companion object { const val MAIN = "main" }
}
