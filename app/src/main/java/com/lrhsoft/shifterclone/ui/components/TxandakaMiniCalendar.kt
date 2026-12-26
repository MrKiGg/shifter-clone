package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.lrhsoft.shifterclone.ui.theme.TxandakaColors

/**
 * Mini calendario de la cabecera (opción A elegida por Jefe el
 * 2026-12-26): cuerpo blanco redondeado, banda superior en Azul
 * Osakidetza ([TxandakaColors.OsakidetzaBlue], solo el color, sin
 * su logo), dos anillas menta Txandaka y rejilla de puntitos 3×2.
 *
 * Decorativo: va junto al texto «TXANDAKA», que es lo que anuncia
 * el lector de pantalla, así que no lleva contentDescription.
 * Mide 32×36dp; la fila de cabecera la sigue marcando el botón
 * de menú de 40dp, así que la cabecera no crece en alto.
 */
@Composable
fun TxandakaMiniCalendar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 32.dp, height = 36.dp)) {
        val w = size.width
        val bodyTop = 4.dp.toPx()
        val bodyHeight = size.height - bodyTop
        val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())

        // Cuerpo blanco.
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(0f, bodyTop),
            size = Size(w, bodyHeight),
            cornerRadius = corner
        )
        // Banda superior azul, recortada a las esquinas del cuerpo.
        val bodyPath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = bodyTop,
                    right = w,
                    bottom = bodyTop + bodyHeight,
                    cornerRadius = corner
                )
            )
        }
        clipPath(bodyPath) {
            drawRect(
                color = TxandakaColors.OsakidetzaBlue,
                topLeft = Offset(0f, bodyTop),
                size = Size(w, 9.dp.toPx())
            )
        }
        // Anillas menta sobresaliendo por arriba.
        val ringWidth = 3.dp.toPx()
        val ringHeight = 8.dp.toPx()
        listOf(6.dp.toPx(), w - 6.dp.toPx() - ringWidth).forEach { x ->
            drawRoundRect(
                color = TxandakaColors.Mint,
                topLeft = Offset(x, 0f),
                size = Size(ringWidth, ringHeight),
                cornerRadius = CornerRadius(ringWidth / 2, ringWidth / 2)
            )
        }
        // Puntitos 3×2: azul oficial con menta en las esquinas
        // inferiores, como la maqueta aprobada.
        val dotRadius = 2.dp.toPx()
        val columns = listOf(9.dp.toPx(), w / 2, w - 9.dp.toPx())
        val rows = listOf(bodyTop + 16.dp.toPx(), bodyTop + 23.dp.toPx())
        rows.forEachIndexed { row, y ->
            columns.forEachIndexed { column, x ->
                val mint = row == 1 && column != 1
                drawCircle(
                    color = if (mint) TxandakaColors.Mint
                    else TxandakaColors.OsakidetzaBlue,
                    radius = dotRadius,
                    center = Offset(x, y)
                )
            }
        }
    }
}
