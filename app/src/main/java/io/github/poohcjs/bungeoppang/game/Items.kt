package io.github.poohcjs.bungeoppang.game

/** 반죽 재료 (비밀 레시피 놀이) */
enum class Ingredient(val label: String, val unit: String) {
    FLOUR("밀가루", "컵"),
    SUGAR("설탕", "숟가락"),
    SALT("소금", "꼬집"),
    MILK("우유", "컵"),
    EGG("달걀", "개"),
    BUTTER("버터", "조각"),
    HONEY("꿀", "숟가락"),
    BEAN("팥", "국자"),
    WATER("물", "컵"),
    OIL("식용유", "숟가락"),
    POWDER("베이킹파우더", "숟가락"),
    CINNAMON("계피", "꼬집"),
}

/** 붕어빵 속 (맛). 팥·슈크림·고구마·초코는 처음부터, 나머지는 가게에서 산다 */
enum class Filling(val label: String, val short: String, val argb: Long, val price: Int) {
    RED_BEAN("팥", "팥", 0xFF7A2E2A, 0),
    CUSTARD("슈크림", "슈", 0xFFF2C94C, 0),
    SWEET_POTATO("고구마", "고", 0xFF9B6BD6, 0),
    CHOCO("초코", "초", 0xFF5B3A26, 0),
    CHEESE("치즈", "치", 0xFFFFA928, 900),
    MATCHA("녹차", "녹", 0xFF5FA845, 1200),
    PIZZA("피자", "피", 0xFFE5533D, 1500),
}

/** 손님 (동물 친구). 이름은 Enum.name과 겹치지 않게 nick */
enum class Animal(val label: String, val nick: String, val likes: Filling) {
    CAT("고양이", "나비", Filling.CUSTARD),
    DOG("강아지", "콩이", Filling.RED_BEAN),
    RABBIT("토끼", "토토", Filling.SWEET_POTATO),
    BEAR("곰", "곰돌이", Filling.RED_BEAN),
    PENGUIN("펭귄", "펭펭", Filling.CUSTARD),
    FOX("여우", "여울", Filling.SWEET_POTATO),
    PANDA("판다", "빵빵", Filling.RED_BEAN),
    PIG("돼지", "꿀꿀이", Filling.CHOCO),
    CHICK("병아리", "삐약이", Filling.CUSTARD),
    HAMSTER("햄스터", "도토리", Filling.CHEESE),
}

/** 가게 주인 캐릭터 (학생이 고른다). animal이 있으면 그 동물은 손님으로 나오지 않는다 */
enum class Keeper(val nick: String, val label: String, val animal: Animal?) {
    BOY("준이", "남자아이", null),
    GIRL("하나", "여자아이", null),
    CAT("냥냥", "고양이", Animal.CAT),
    BEAR("곰곰", "곰", Animal.BEAR),
    RABBIT("깡총", "토끼", Animal.RABBIT),
    PENGUIN("뒤뚱", "펭귄", Animal.PENGUIN),
}

/** 우리말 수 (손님 말·목소리): 한 개, 두 개 … */
fun countWord(n: Int): String = when (n) {
    1 -> "한"; 2 -> "두"; 3 -> "세"; 4 -> "네"; 5 -> "다섯"; 6 -> "여섯"; 7 -> "일곱"; 8 -> "여덟"; 9 -> "아홉"; 10 -> "열"
    else -> n.toString()
}

/** 돈 글자: 1500 → "1,500원" */
fun won(n: Int): String = "%,d원".format(n)

/** 받침이 있으면 true (조사 고르기: 을/를, 이/가, 과/와) */
fun hasBatchim(word: String): Boolean {
    val c = word.lastOrNull() ?: return false
    if (c in '가'..'힣') return (c - '가') % 28 != 0
    return c in "013678LMNlmn"   // 숫자·영문 끝소리 대충
}

fun eulReul(word: String) = word + if (hasBatchim(word)) "을" else "를"
fun iGa(word: String) = word + if (hasBatchim(word)) "이" else "가"
fun eunNeun(word: String) = word + if (hasBatchim(word)) "은" else "는"

// ── 가게 꾸미기 ──────────────────────────────────────────────
enum class Slot(val label: String) { FILLING("새 맛"), AWNING("차양 색"), LIGHTS("반짝이 전구"), FRIEND("가게 친구"), HAT("모자") }

data class ShopItem(val id: String, val slot: Slot, val label: String, val price: Int, val desc: String)

object Shop {
    val items: List<ShopItem> = buildList {
        Filling.entries.filter { it.price > 0 }.forEach { add(ShopItem("filling:${it.name}", Slot.FILLING, "${it.label} 붕어빵", it.price, "새 맛을 팔 수 있어요")) }
        add(ShopItem("awning:red", Slot.AWNING, "빨강 차양", 0, "처음 차양"))
        add(ShopItem("awning:blue", Slot.AWNING, "파랑 차양", 700, "시원한 파랑"))
        add(ShopItem("awning:green", Slot.AWNING, "초록 차양", 700, "싱그러운 초록"))
        add(ShopItem("awning:pink", Slot.AWNING, "분홍 차양", 700, "사랑스러운 분홍"))
        add(ShopItem("awning:yellow", Slot.AWNING, "노랑 차양", 700, "밝은 노랑"))
        add(ShopItem("lights:none", Slot.LIGHTS, "전구 없음", 0, ""))
        add(ShopItem("lights:warm", Slot.LIGHTS, "따뜻한 전구", 800, "노란 불빛이 반짝반짝"))
        add(ShopItem("lights:rainbow", Slot.LIGHTS, "무지개 전구", 1200, "알록달록 반짝반짝"))
        add(ShopItem("friend:none", Slot.FRIEND, "친구 없음", 0, ""))
        add(ShopItem("friend:snowman", Slot.FRIEND, "눈사람", 900, "가게 옆을 지켜 줘요"))
        add(ShopItem("friend:cat", Slot.FRIEND, "고양이 점원", 1000, "손님을 반겨 줘요"))
        add(ShopItem("friend:tree", Slot.FRIEND, "반짝 트리", 1100, "겨울 분위기 가득"))
        add(ShopItem("hat:none", Slot.HAT, "모자 없음", 0, ""))
        add(ShopItem("hat:ribbon", Slot.HAT, "리본", 500, "깜찍한 빨간 리본"))
        add(ShopItem("hat:beanie", Slot.HAT, "털모자", 600, "따뜻한 방울 털모자"))
        add(ShopItem("hat:chef", Slot.HAT, "요리사 모자", 800, "진짜 요리사처럼"))
        add(ShopItem("hat:crown", Slot.HAT, "왕관", 2000, "붕어빵 왕!"))
    }

    fun byId(id: String) = items.firstOrNull { it.id == id }

    /** 처음부터 가진 것 */
    val starter = setOf("awning:red", "lights:none", "friend:none", "hat:none")
    val defaults = mapOf(Slot.AWNING to "awning:red", Slot.LIGHTS to "lights:none", Slot.FRIEND to "friend:none", Slot.HAT to "hat:none")
}
