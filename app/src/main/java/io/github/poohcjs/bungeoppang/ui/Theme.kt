package io.github.poohcjs.bungeoppang.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.poohcjs.bungeoppang.R

/** 붕어빵 가게 색: 따뜻한 크림·노릇한 금빛·차양 빨강, 겨울 저녁 하늘 */
object C {
    val Cream = Color(0xFFFFF4E0)
    val Paper = Color(0xFFFFFBF3)
    val Ink = Color(0xFF4A2C17)
    val InkSoft = Color(0xFF8C6A4E)
    val Line = Color(0xFFEBD8BC)
    val Gold = Color(0xFFF2B045)
    val GoldDeep = Color(0xFFD08626)
    val GoldLight = Color(0xFFFFE2A6)
    val Red = Color(0xFFEB5043)
    val RedDeep = Color(0xFFB8352B)
    val Mint = Color(0xFF2FBF8F)
    val MintDeep = Color(0xFF1F8E68)
    val Sky = Color(0xFF3D9BFF)
    val SkyDeep = Color(0xFF2671C9)
    val Pink = Color(0xFFFF7FA6)
    val Purple = Color(0xFF9B6CF0)
    val PurpleDeep = Color(0xFF7146C9)
    val Night1 = Color(0xFF1E2558)
    val Night2 = Color(0xFF3B2F72)
    val Night3 = Color(0xFF7C4C86)
    val Wood = Color(0xFFC98B4F)
    val WoodDeep = Color(0xFF94592C)
    val Snow = Color(0xFFF4F7FF)
    val Kitchen = Color(0xFFFFEFD3)
    val Tile = Color(0xFFFBE3BF)

    fun of(argb: Long) = Color(argb)

    /** 색을 어둡게 (단추 아래 그림자 등) */
    fun Color.darker(f: Float = 0.78f) = Color(red * f, green * f, blue * f, alpha)
    fun Color.lighter(f: Float = 0.35f) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
}

/** 둥글고 귀여운 글씨 (주아체, OFL) */
val Jua = FontFamily(Font(R.font.jua))

fun jua(size: TextUnit, color: Color = C.Ink, lineHeight: TextUnit = size * 1.3f) =
    TextStyle(fontFamily = Jua, fontSize = size, color = color, lineHeight = lineHeight)

val TitleStyle = jua(30.sp)
