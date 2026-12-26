package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import kotlin.math.roundToInt

/**
 * Espiral metálica del borde superior de la hoja del mes, como en
 * un calendario físico de sobremesa (pedido por Jefe el 2026-12-26
 * a partir de la referencia del paso de hoja).
 *
 * Las anillas son el eje visual del flip: quedan fijas mientras la
 * hoja gira bajo ellas con las flechas, y la hoja se desliza bajo
 * ellas en el parallax al arrastrar. Solo en la vista Mes; Año y
 * Resumen no llevan espiral y la imagen compartida tampoco.
 *
 * Se reserva una franja mínima de [RESERVE_TOP_DP] sobre la hoja
 * para que las anillas sobresalgan sin tapar la fila de días de la
 * semana ni comerse la rejilla. Decorativas: no interceptan
 * toques ni se anuncian en el lector de pantalla.
 */
object SpiralBindingLogic {
    /** Franja reservada sobre la hoja para que sobresalgan. */
    const val RESERVE_TOP_DP = 15f

    /** Alto total del dibujo: sobresale y baja un poco por la hoja. */
    const val HEIGHT_DP = 24f

    private const val TARGET_SPACING_DP = 34f
    private const val SIDE_MARGIN_DP = 22f

    /** Número de anillas según el ancho, entre 9 y 13. */
    fun ringCount(widthDp: Float): Int {
        val usable = (widthDp - SIDE_MARGIN_DP * 2).coerceAtLeast(0f)
        return ((usable / TARGET_SPACING_DP).roundToInt() + 1).coerceIn(9, 13)
    }

    /** Centros X de las anillas, repartidos con margen lateral. */
    fun ringCentersDp(widthDp: Float): List<Float> {
        val count = ringCount(widthDp)
        if (count == 1) return listOf(widthDp / 2f)
        val first = SIDE_MARGIN_DP
        val last = widthDp - SIDE_MARGIN_DP
        return (0 until count).map { i -> first + (last - first) * i / (count - 1) }
    }
}

/**
 * Envuelve la hoja del mes (reposo, parallax o flip) y dibuja la
 * espiral fija sobre su borde superior. El contenido empieza tras
 * la franja reservada, así que el eje de giro del flip —el borde
 * superior de la hoja— queda justo bajo las anillas.
 */
@Composable
fun MonthSheetWithSpiral(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = SpiralBindingLogic.RESERVE_TOP_DP.dp)
        ) { content() }
        SpiralBinding(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(SpiralBindingLogic.HEIGHT_DP.dp)
        )
    }
}

/**
 * La fila de anillas: alambre plateado con degradado (borde
 * oscuro, cuerpo, brillo desplazado), sombra suave, ojal oscuro
 * en la hoja y una inclinación mínima alterna para que no parezca
 * un muelle de juguete. En oscuro el metal va más apagado
 * (tokens `spiralMetal*` del tema).
 */
@Composable
fun SpiralBinding(modifier: Modifier = Modifier) {
    val extra = LocalTxandakaColors.current
    val sheetEdge = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val widthDp = size.width / density
        val sheetTop = SpiralBindingLogic.RESERVE_TOP_DP.dp.toPx()
        val ringWidth = 12.5.dp.toPx()
        val ringHeight = 21.dp.toPx()
        val wire = 2.7.dp.toPx()
        val holeCenterY = sheetTop + 4.dp.toPx()

        // Borde superior de la hoja: una línea fina que las
        // anillas cosen, con su sombra inmediata debajo.
        drawLine(
            color = Color.Black.copy(alpha = 0.10f),
            start = Offset(5.dp.toPx(), sheetTop + 1.2.dp.toPx()),
            end = Offset(size.width - 5.dp.toPx(), sheetTop + 1.2.dp.toPx()),
            strokeWidth = 1.6.dp.toPx()
        )
        drawLine(
            color = sheetEdge.copy(alpha = 0.55f),
            start = Offset(5.dp.toPx(), sheetTop),
            end = Offset(size.width - 5.dp.toPx(), sheetTop),
            strokeWidth = 1.dp.toPx()
        )

        SpiralBindingLogic.ringCentersDp(widthDp).forEachIndexed { index, centerDp ->
            val cx = centerDp.dp.toPx()
            // Variación mínima y determinista: papel y alambre
            // reales no quedan alineados al milímetro.
            val tilt = if (index % 2 == 0) -0.7f else 0.7f
            val top = 1.2.dp.toPx() + (index % 3) * 0.25.dp.toPx()
            val ovalTopLeft = Offset(cx - ringWidth / 2f, top)
            val ovalSize = Size(ringWidth, ringHeight)
            val oval = Path().apply { addOval(Rect(ovalTopLeft, ovalSize)) }
            val shadowOval = Path().apply {
                addOval(Rect(ovalTopLeft + Offset(0f, 1.6.dp.toPx()), ovalSize))
            }

            rotate(degrees = tilt, pivot = Offset(cx, holeCenterY)) {
                // Sombra suave de la anilla sobre la hoja.
                drawPath(
                    path = shadowOval,
                    color = Color.Black.copy(alpha = 0.16f),
                    style = Stroke(width = wire + 1.4.dp.toPx(), cap = StrokeCap.Round)
                )
                // Ojal: el agujero oscuro por el que entra el
                // alambre, con el borde superior en sombra.
                drawOval(
                    color = extra.spiralHole,
                    topLeft = Offset(cx - 3.8.dp.toPx(), holeCenterY - 2.4.dp.toPx()),
                    size = Size(7.6.dp.toPx(), 4.8.dp.toPx())
                )
                drawArc(
                    color = Color.Black.copy(alpha = 0.35f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - 3.8.dp.toPx(), holeCenterY - 2.4.dp.toPx()),
                    size = Size(7.6.dp.toPx(), 4.8.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Contorno oscuro del alambre, un pelo más ancho,
                // para que se recorte sobre fondos claros y oscuros.
                drawPath(
                    path = oval,
                    color = extra.spiralMetalDark.copy(alpha = 0.55f),
                    style = Stroke(width = wire + 1.dp.toPx(), cap = StrokeCap.Round)
                )
                // Cuerpo metálico: degradado horizontal con el
                // brillo desplazado a la izquierda del centro.
                drawPath(
                    path = oval,
                    brush = Brush.horizontalGradient(
                        0f to extra.spiralMetalDark,
                        0.30f to extra.spiralMetalLight,
                        0.48f to extra.spiralMetalMid,
                        0.78f to extra.spiralMetalLight.copy(alpha = 0.85f),
                        1f to extra.spiralMetalDark,
                        startX = cx - ringWidth / 2f,
                        endX = cx + ringWidth / 2f
                    ),
                    style = Stroke(width = wire, cap = StrokeCap.Round)
                )
                // Brillo especular fino en el arco superior
                // izquierdo, donde pegaría la luz.
                drawArc(
                    color = Color.White.copy(alpha = if (extra.darkTheme) 0.35f else 0.65f),
                    startAngle = 165f,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(
                        cx - ringWidth / 2f - 0.7.dp.toPx(),
                        top - 0.7.dp.toPx()
                    ),
                    size = Size(ringWidth + 1.4.dp.toPx(), ringHeight + 1.4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
