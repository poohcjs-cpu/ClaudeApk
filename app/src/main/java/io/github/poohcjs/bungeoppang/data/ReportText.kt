package io.github.poohcjs.bungeoppang.data

import io.github.poohcjs.bungeoppang.game.LevelTier
import io.github.poohcjs.bungeoppang.game.MAX_LEVEL
import io.github.poohcjs.bungeoppang.game.Skill
import io.github.poohcjs.bungeoppang.game.Stage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 선생님·보호자에게 보내는 학습 기록 요약 (글자만, 메신저·문자·메일로 보내기 좋게).
 * 앱은 인터넷을 쓰지 않는다: 휴대폰의 '공유하기'로 사람이 직접 보낸다.
 */
object ReportText {
    fun make(store: GameStore, student: String, now: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA)
        val plays = store.plays
        val sb = StringBuilder()
        sb.appendLine("[냠냠 붕어빵 가게 학습 기록]")
        sb.appendLine("학생: $student · ${fmt.format(Date(now))}")
        sb.appendLine()
        sb.appendLine("■ 꾸준함")
        sb.appendLine("· 장사한 날 ${store.daysDone}일, 놀이 ${plays.size}판, 놀이 시간 ${plays.sumOf { it.seconds } / 60}분")
        val month = SimpleDateFormat("yyyy-MM", Locale.KOREA).format(Date(now))
        sb.appendLine("· 이달에 가게 문 연 날 ${store.openDays().count { it.startsWith(month) }}일, 달 배지 ${store.monthBadges.size}개, 이번 주 도전 성공 ${store.weeklyDone}번")
        val (w, p, done) = store.weekly(now)
        sb.appendLine("· 이번 주 도전: ${w.title} ($p/${w.target}${if (done) ", 성공" else ""})")
        sb.appendLine()
        sb.appendLine("■ 가게 일별 단계 (최고 ${MAX_LEVEL}단계 · 최근 10판 정확도)")
        Stage.entries.forEach { st ->
            Skill.entries.filter { it.stage == st }.forEach { s ->
                val lv = store.level(s).level
                val mine = plays.filter { it.skill == s }
                val acc = mine.takeLast(10).takeIf { it.isNotEmpty() }?.let { r -> (r.map { it.accuracy }.average() * 100).roundToInt() }
                val first = mine.firstOrNull()?.level
                val grow = if (first != null && lv > first) " (+${lv - first})" else ""
                sb.appendLine("· ${s.title}: ${lv}단계 ${LevelTier.of(lv).label}$grow" + if (acc != null) " · 정확도 $acc% · ${mine.size}판" else " · 아직 안 했어요")
            }
        }
        // 잘하는 일 / 더 연습할 일 (3판 이상 한 일 중에서)
        val enough = Skill.entries.mapNotNull { s -> plays.filter { it.skill == s }.takeLast(10).takeIf { it.size >= 3 }?.let { s to it.map { p -> p.accuracy }.average() } }
        if (enough.size >= 2) {
            sb.appendLine()
            sb.appendLine("■ 한눈에")
            sb.appendLine("· 잘하는 일: ${enough.sortedByDescending { it.second }.take(2).joinToString(", ") { it.first.title }}")
            sb.appendLine("· 더 연습하면 좋은 일: ${enough.sortedBy { it.second }.take(2).joinToString(", ") { it.first.title }}")
        }
        val conf = plays.filter { it.confidence >= 0 }
        if (conf.isNotEmpty()) {
            val ok = conf.count { (it.confidence == 2 && it.stars == 3) || (it.confidence == 0 && it.stars <= 2) || (it.confidence == 1 && it.stars == 2) }
            sb.appendLine("· 스스로 점검(자신감과 결과가 맞은 비율): ${ok * 100 / conf.size}%")
        }
        val moods = store.moods.takeLast(10)
        if (moods.isNotEmpty()) {
            sb.appendLine("· 최근 마음 날씨: " + moods.groupingBy { it.feeling.label }.eachCount().entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key} ${it.value}번" })
        }
        sb.appendLine()
        sb.appendLine("■ 집에서 이어서 해 보기")
        val practice = enough.sortedBy { it.second }.take(2).map { it.first }.ifEmpty { listOf(Skill.RECIPE, Skill.CHANGE) }
        practice.forEach { s -> sb.appendLine("· ${s.title}: ${io.github.poohcjs.bungeoppang.game.homePractice(s)}") }
        return sb.toString().trimEnd()
    }
}
