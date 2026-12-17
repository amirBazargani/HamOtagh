package ir.dormitory.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp

// Draw at a fixed aspect ratio so the building stays proportional across widths.
@Composable
fun Campus() {
    Canvas(Modifier.fillMaxWidth().aspectRatio(2.55f).clip(RoundedCornerShape(24.dp))) {
        scale(size.width / 360, size.height / 141, pivot = Offset.Zero) {
            fun rect(x: Int, y: Int, w: Int, h: Int, c: Color, r: Int = 0) =
                drawRoundRect(c, Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()), CornerRadius(r.toFloat()))
            fun circle(x: Int, y: Int, r: Int, c: Color) = drawCircle(c, r.toFloat(), Offset(x.toFloat(), y.toFloat()))
            fun poly(c: Color, vararg xy: Int) = drawPath(Path().apply {
                moveTo(xy[0].toFloat(), xy[1].toFloat())
                for (i in 2 until xy.size step 2) lineTo(xy[i].toFloat(), xy[i + 1].toFloat())
                close()
            }, c)
            val teal = Color(0xFF247F74)
            val gold = Color(0xFFFFBC54)
            val leaf = Color(0xFF59AC8B)
            val cream = Color(0xFFFFF6DE)
            val shade = Color(0xFFEAC596)
            val light = Color(0xFFB2DFBB)
            rect(0, 0, 360, 141, Color(0xFFD5F0E9))
            circle(276, 42, 24, gold)
            for ((x,y) in listOf(34 to 36, 296 to 52, 94 to 17)) {
                circle(x + 13, y, 7, Color.White)
                circle(x + 23, y - 2, 10, Color.White)
                rect(x, y, 45, 7, Color.White, 4)
            }
            circle(24, 164, 92, light)
            circle(340, 170, 98, light)
            circle(70, 200, 113, leaf)
            circle(302, 209, 119, leaf)
            rect(0, 122, 360, 19, teal)
            rect(87, 67, 186, 57, shade)
            rect(88, 71, 175, 53, cream)
            rect(81, 60, 198, 10, Pine, 2)
            rect(105, 46, 16, 15, teal, 1)
            rect(102, 44, 22, 4, Pine, 1)
            for (x in listOf(98, 122, 224, 248)) for (y in listOf(78, 101)) {
                rect(x, y, 13, 16, teal, 2)
                rect(x + 2, y + 3, 9, 13, if ((x + y) % 3 == 0) gold else Ink, 1)
                rect(x + 6, y + 2, 1, 14, cream)
                rect(x - 2, y + 15, 17, 3, shade)
            }
            rect(145, 54, 70, 70, shade)
            poly(cream, 149, 53, 180, 28, 211, 53, 211, 124, 149, 124)
            poly(Pine, 137, 54, 180, 20, 223, 54, 218, 60, 180, 31, 142, 60)
            circle(180, 55, 10, shade)
            circle(180, 55, 7, teal)
            rect(179, 50, 2, 6, cream)
            rect(180, 54, 4, 2, cream)
            circle(180, 93, 17, Pine)
            rect(163, 93, 34, 31, Pine)
            rect(167, 94, 26, 30, gold)
            rect(179, 94, 2, 30, Pine)
            rect(155, 123, 50, 5, light, 1)
            rect(149, 128, 62, 4, cream, 1)
            poly(shade, 156,132,204,132,222,141,138,141)
            for ((x, h) in listOf(25 to 33, 65 to 62, 297 to 52, 333 to 38)) {
                rect(x - 3, 101, 6, 28, Ink, 2)
                rect(x - 14, 114 - h, 28, h, Pine, 14)
                rect(x - 13, 114 - h, 20, h - 4, teal, 10)
                rect(x - 1, 92, 2, 35, Ink, 1)
                circle(x + 13, 124, 8, leaf)
                circle(x - 15, 127, 6, gold)
            }
        }
    }
}
