package io.github.poohcjs.bungeoppang.audio

import io.github.poohcjs.bungeoppang.game.hasBatchim
import io.github.poohcjs.bungeoppang.game.numBatchim

/**
 * 목소리로 읽기 전에 글을 '말'로 다듬는다. 엔진마다 읽는 법이 달라서 앱이 미리 정해 준다.
 * - 개수·사람·횟수·시각은 우리말 수로: 3개 → 세 개, 2명 → 두 명, 5시 → 다섯 시, 1번째 → 첫 번째
 * - 셈 기호는 말로: 1,000원 − 300원 = 700원 → 1,000원 빼기 300원은 700원
 * - 읽으면 어색한 기호(가운뎃점·따옴표·화살표·그림 글자)는 쉼표나 빈칸으로
 */
object KoreanSpeech {
    /** 우리말 수 (꾸미는 꼴): 한, 두, 세 … 아흔아홉. 100 이상은 null */
    fun native(n: Int): String? {
        if (n !in 1..99) return null
        val tens = listOf("", "열", "스물", "서른", "마흔", "쉰", "예순", "일흔", "여든", "아흔")[n / 10]
        val ones = listOf("", "한", "두", "세", "네", "다섯", "여섯", "일곱", "여덟", "아홉")[n % 10]
        return if (n == 20) "스무" else tens + ones
    }

    /** 우리말 수로 읽는 단위 (긴 것부터: '시간'이 '시'보다 먼저) */
    private val nativeUnits = listOf("번째", "시간", "가지", "군데", "마리", "접시", "송이", "개", "명", "번", "시", "잔", "살", "칸", "판", "장", "줄", "곳", "달")

    private val counter = Regex("(?<![\\d,.])(\\d{1,2})\\s?(${nativeUnits.joinToString("|")})")

    fun normalize(text: String): String {
        var s = text
        // 그림 글자(이모지)·표시 기호
        s = s.replace(Regex("[\\p{So}\\p{Cn}]"), " ").replace("✓", " ").replace("★", " ")
        // 따옴표는 읽지 않고, 가운뎃점·말줄임·화살표·빗금은 잠깐 쉼
        s = s.replace(Regex("[\"'‘’“”]"), "")
        s = s.replace("·", ", ").replace("…", ", ").replace("→", ", ").replace(" / ", ", ")
        // 셈 기호
        s = s.replace(Regex("\\s[−-]\\s"), " 빼기 ").replace(Regex("\\s\\+\\s"), " 더하기 ").replace(Regex("\\s?×\\s?(?=\\d)"), " 곱하기 ").replace("×", " ")
        s = Regex("(\\S)\\s?=\\s?").replace(s) { m ->
            val prev = m.groupValues[1]
            val c = prev.last()
            val b = if (c.isDigit()) numBatchim(c.digitToInt()) else hasBatchim(prev)
            prev + (if (b) "은 " else "는 ")
        }
        // 우리말 수 (첫 번째는 '첫')
        s = counter.replace(s) { m ->
            val n = m.groupValues[1].toInt(); val unit = m.groupValues[2]
            when {
                unit == "번째" && n == 1 -> "첫 번째"
                else -> native(n)?.let { "$it $unit" } ?: m.value
            }
        }
        return s.replace(Regex("\\s+"), " ").replace(Regex("\\s+([,.!?])"), "$1").trim()
    }

    /**
     * 문장 단위로 나눈다 (문장 사이에 잠깐 쉬면 천천히 이야기하듯 들린다).
     * 아주 짧은 조각('네!', '와!')은 다음 문장과 붙인다.
     */
    fun sentences(text: String): List<String> {
        val parts = Regex("(?<=[.!?])\\s+").split(text).map { it.trim() }.filter { it.isNotEmpty() }
        val out = ArrayList<String>()
        var carry = ""
        for (p in parts) {
            val joined = if (carry.isEmpty()) p else "$carry $p"
            if (joined.length < 6) carry = joined else { out += joined; carry = "" }
        }
        if (carry.isNotEmpty()) { if (out.isEmpty()) out += carry else out[out.lastIndex] = out.last() + " " + carry }
        return out
    }
}
