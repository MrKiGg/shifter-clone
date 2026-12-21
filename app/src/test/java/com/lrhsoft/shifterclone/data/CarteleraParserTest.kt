package com.lrhsoft.shifterclone.data

import com.lrhsoft.shifterclone.data.CarteleraParser.Code
import com.lrhsoft.shifterclone.data.CarteleraParser.OcrElement
import com.lrhsoft.shifterclone.model.Shift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import java.time.YearMonth

/**
 * Parser de cartelera con geometría sintética que reproduce la foto
 * de Jefe (enero 2027): cabecera bilingüe, días 01–31 y filas Plan
 * teórico / Plan real distintas. Solo manda el Plan real.
 */
class CarteleraParserTest {

    private val realEnero2027 = listOf(
        "D", "D", "D", "M", "M", "D", "M", "M", "M", "D",
        "IG", "BT", "M", "M", "M", "D", "D", "BT", "IG", "BT",
        "M", "M", "D", "D", "M", "BT", "IG", "BT", "M", "D", "D"
    )
    private val teoricoEnero2027 = listOf(
        "BT", "D", "D", "M", "M", "M", "M", "M", "M", "D",
        "IG", "BT", "M", "M", "M", "D", "D", "BT", "IG", "BT",
        "M", "M", "D", "D", "M", "BT", "IG", "BT", "M", "D", "D"
    )

    private fun element(text: String, centerX: Float, centerY: Float) =
        OcrElement(
            text = text,
            left = centerX - 14f, top = centerY - 10f,
            right = centerX + 14f, bottom = centerY + 10f
        )

    /** Tabla sintética: etiquetas a la izquierda, columnas desde x=400. */
    private fun cartelera(
        header: List<String>,
        teorico: List<String?> = teoricoEnero2027,
        real: List<String?> = realEnero2027,
        labels: Boolean = true
    ): List<OcrElement> {
        val elements = mutableListOf<OcrElement>()
        header.forEachIndexed { index, word ->
            elements += element(word, 420f + index * 130f, 40f)
        }
        if (labels) {
            elements += element("Plan", 60f, 140f)
            elements += element("teorikoa", 150f, 140f)
            elements += element("Plan", 60f, 190f)
            elements += element("erreala", 150f, 190f)
            elements += element("Guardiak", 90f, 240f)
        }
        for (day in 1..31) {
            elements += element(
                day.toString().padStart(2, '0'),
                400f + (day - 1) * 44f, 90f
            )
        }
        teorico.forEachIndexed { index, code ->
            if (code != null) {
                elements += element(code, 400f + index * 44f, 140f)
            }
        }
        real.forEachIndexed { index, code ->
            if (code != null) {
                elements += element(code, 400f + index * 44f, 190f)
            }
        }
        return elements
    }

    @Test
    fun `enero 2027 pinta solo el plan real con la secuencia exacta`() {
        val result = CarteleraParser.parse(
            cartelera(listOf("Urtarrila", "/", "Enero", "2027"))
        )
        val parsed = (result as CarteleraParser.Result.Ok).parsed
        assertEquals(YearMonth.of(2027, 1), parsed.yearMonth)
        assertEquals(
            realEnero2027,
            parsed.cells.map { it.code?.name }
        )
        assertTrue(parsed.cells.none { it.doubtful })
        // El teórico difería el día 1 (BT) y el 6 (M): manda el real.
        assertEquals(Code.D, parsed.cells[0].code)
        assertEquals(Code.D, parsed.cells[5].code)
    }

    @Test
    fun `cabecera solo en euskera y solo en castellano`() {
        val eu = CarteleraParser.parse(cartelera(listOf("Urtarrila", "2027")))
        assertEquals(
            YearMonth.of(2027, 1),
            (eu as CarteleraParser.Result.Ok).parsed.yearMonth
        )
        val es = CarteleraParser.parse(cartelera(listOf("Enero", "2027")))
        assertEquals(
            YearMonth.of(2027, 1),
            (es as CarteleraParser.Result.Ok).parsed.yearMonth
        )
    }

    @Test
    fun `sin etiquetas la fila real es la segunda de codigos`() {
        val result = CarteleraParser.parse(
            cartelera(listOf("Urtarrila", "2027"), labels = false)
        )
        val parsed = (result as CarteleraParser.Result.Ok).parsed
        assertEquals(realEnero2027, parsed.cells.map { it.code?.name })
    }

    @Test
    fun `celda desconocida o vacia queda vacia y dudosa`() {
        val real = realEnero2027.toMutableList<String?>()
        real[3] = "X9"
        real[4] = null
        val result = CarteleraParser.parse(
            cartelera(listOf("Enero", "2027"), real = real)
        )
        val parsed = (result as CarteleraParser.Result.Ok).parsed
        assertNull(parsed.cells[3].code)
        assertTrue(parsed.cells[3].doubtful)
        assertNull(parsed.cells[4].code)
        assertTrue(parsed.cells[4].doubtful)
    }

    @Test
    fun `sin mes o sin ano hay error claro y no se pinta`() {
        val sinMes = CarteleraParser.parse(cartelera(listOf("2027")))
        assertTrue(sinMes is CarteleraParser.Result.Error)
        val sinAno = CarteleraParser.parse(cartelera(listOf("Enero")))
        assertTrue(sinAno is CarteleraParser.Result.Error)
    }

    @Test
    fun `confusiones ocr inequivocas y ciclo de la previa`() {
        assertEquals(Code.BT, CarteleraParser.normalizeCode("8T"))
        assertEquals(Code.IG, CarteleraParser.normalizeCode("1G"))
        assertEquals(Code.M, CarteleraParser.normalizeCode("m"))
        assertNull(CarteleraParser.normalizeCode("N"))
        assertEquals(Code.IG, CarteleraParser.nextCode(Code.M))
        assertEquals(Code.BT, CarteleraParser.nextCode(Code.IG))
        assertEquals(Code.D, CarteleraParser.nextCode(Code.BT))
        assertNull(CarteleraParser.nextCode(Code.D))
        assertEquals(Code.M, CarteleraParser.nextCode(null))
    }

    @Test
    fun `mapeo a turnos existentes IG es Tarde y D es Libre`() {
        val shifts = Shift.DEFAULT_SHIFTS
        assertEquals("Mañana", CarteleraParser.resolveShift(Code.M, shifts)?.name)
        assertEquals("Tarde", CarteleraParser.resolveShift(Code.IG, shifts)?.name)
        assertEquals("BT", CarteleraParser.resolveShift(Code.BT, shifts)?.name)
        assertEquals("Libre", CarteleraParser.resolveShift(Code.D, shifts)?.name)
        val sinBt = shifts.filter { it.abbreviation != "BT" }
        assertNull(CarteleraParser.resolveShift(Code.BT, sinBt))
        assertEquals("BT", CarteleraParser.defaultShiftFor(Code.BT).abbreviation)
    }

    /** Gira los centros como una foto inclinada; cajas axis-aligned. */
    private fun rotated(elements: List<OcrElement>, degrees: Double): List<OcrElement> {
        val cx = 1060.0
        val cy = 140.0
        val radians = Math.toRadians(degrees)
        return elements.map { e ->
            val dx = e.centerX - cx
            val dy = e.centerY - cy
            val x = cx + dx * cos(radians) - dy * sin(radians)
            val y = cy + dx * sin(radians) + dy * cos(radians)
            element(e.text, x.toFloat(), y.toFloat())
        }
    }

    @Test
    fun `foto inclinada uno y dos grados en ambos sentidos`() {
        val base = cartelera(listOf("Urtarrila", "/", "Enero", "2027"))
        for (degrees in listOf(1.0, -1.0, 2.0, -2.0)) {
            val result = CarteleraParser.parse(rotated(base, degrees))
            val parsed = (result as? CarteleraParser.Result.Ok)?.parsed
                ?: throw AssertionError(
                    "Inclinación $degrees°: ${(result as CarteleraParser.Result.Error).message}"
                )
            assertEquals(
                "Inclinación $degrees°",
                realEnero2027,
                parsed.cells.map { it.code?.name }
            )
            assertTrue(
                "Inclinación $degrees° sin dudosas",
                parsed.cells.none { it.doubtful }
            )
        }
    }

    @Test
    fun `sin etiquetas la foto inclinada tambien lee el plan real`() {
        val base = cartelera(listOf("Urtarrila", "2027"), labels = false)
        val result = CarteleraParser.parse(rotated(base, 1.5))
        val parsed = (result as CarteleraParser.Result.Ok).parsed
        assertEquals(realEnero2027, parsed.cells.map { it.code?.name })
    }

    @Test
    fun `BT borrado no resucita al importar sin eleccion explicita`() {
        val sinBt = Shift.DEFAULT_SHIFTS.filter { it.abbreviation != "BT" }
        // Sin elegir crear BT: los días BT se pintan vacíos.
        assertNull(
            CarteleraParser.effectiveCode(Code.BT, sinBt, createMissingBt = false)
        )
        // Eligiendo crear BT en la previa: se pinta BT.
        assertEquals(
            Code.BT,
            CarteleraParser.effectiveCode(Code.BT, sinBt, createMissingBt = true)
        )
        // Con BT existente, la elección no importa.
        assertEquals(
            Code.BT,
            CarteleraParser.effectiveCode(
                Code.BT, Shift.DEFAULT_SHIFTS, createMissingBt = false
            )
        )
        // El resto de códigos no se ve afectado.
        assertEquals(
            Code.M,
            CarteleraParser.effectiveCode(Code.M, sinBt, createMissingBt = false)
        )
        assertNull(
            CarteleraParser.effectiveCode(null, sinBt, createMissingBt = false)
        )
    }

    @Test
    fun `BT por defecto de 7 y media a 14 y media`() {
        val bt = Shift.DEFAULT_SHIFTS.first { it.abbreviation == "BT" }
        assertEquals(7, bt.startHour)
        assertEquals(30, bt.startMinute)
        assertEquals(14, bt.endHour)
        assertEquals(30, bt.endMinute)
        assertEquals(7.0, bt.durationHours()!!, 0.001)
    }

    @Test
    fun `BT se anade una sola vez y no resucita si se borra`() {
        val antiguos = Shift.DEFAULT_SHIFTS.filter { it.abbreviation != "BT" }
        val primera = DefaultShiftMigration.ensureBt(antiguos, alreadyAdded = false)
        assertTrue(primera.markAdded)
        assertEquals(1, primera.shifts.count { it.abbreviation == "BT" })
        // Tras Tarde, como en la lista por defecto.
        val tarde = primera.shifts.indexOfFirst { it.abbreviation == "T" }
        assertEquals("BT", primera.shifts[tarde + 1].abbreviation)

        // Jefe lo borra: con el flag puesto no vuelve.
        val borrado = primera.shifts.filter { it.abbreviation != "BT" }
        val segunda = DefaultShiftMigration.ensureBt(borrado, alreadyAdded = true)
        assertEquals(borrado, segunda.shifts)

        // Si ya existía, solo se pone el flag sin duplicar.
        val yaEstaba = DefaultShiftMigration.ensureBt(
            Shift.DEFAULT_SHIFTS, alreadyAdded = false
        )
        assertTrue(yaEstaba.markAdded)
        assertEquals(1, yaEstaba.shifts.count { it.abbreviation == "BT" })
    }
}
