package com.lrhsoft.shifterclone.data

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Extracción PDF con un PDF sintético generado en el test (nunca el
 * de Jefe): misma geometría que la cartelera oficial de enero 2027.
 */
@RunWith(RobolectricTestRunner::class)
class CarteleraPdfTest {

    private val real = listOf(
        "D", "D", "D", "M", "M", "D", "M", "M", "M", "D", "IG", "BT",
        "M", "M", "M", "D", "D", "BT", "IG", "BT", "M", "M", "D", "D",
        "M", "BT", "IG", "BT", "M", "D", "D"
    )
    private val teorico = listOf(
        "BT", "D", "D", "M", "M", "M", "M", "M", "M", "D", "IG", "BT",
        "M", "M", "M", "D", "D", "BT", "IG", "BT", "M", "M", "D", "D",
        "M", "BT", "IG", "BT", "M", "D", "D"
    )

    private fun syntheticPdf(pages: Int = 1, withText: Boolean = true): ByteArray {
        PDFBoxResourceLoader.init(RuntimeEnvironment.getApplication())
        val out = ByteArrayOutputStream()
        PDDocument().use { document ->
            repeat(pages) {
                val page = PDPage(PDRectangle(842f, 595f))
                document.addPage(page)
                if (!withText) return@repeat
                PDPageContentStream(document, page).use { stream ->
                    fun text(x: Float, y: Float, value: String) {
                        stream.beginText()
                        stream.setFont(PDType1Font.HELVETICA, 9f)
                        stream.newLineAtOffset(x, y)
                        stream.showText(value)
                        stream.endText()
                    }
                    text(40f, 540f, "Hilabetea: / Mes:")
                    text(220f, 540f, "Urtarrila / Enero 2027")
                    val firstX = 220f
                    val spacing = 19f
                    for (day in 1..31) {
                        text(firstX + (day - 1) * spacing, 510f, "%02d".format(day))
                    }
                    text(40f, 485f, "Plan teorikoa / Plan teorico")
                    teorico.forEachIndexed { i, code ->
                        text(firstX + i * spacing, 485f, code)
                    }
                    text(40f, 460f, "Plan erreala / Plan real")
                    real.forEachIndexed { i, code ->
                        text(firstX + i * spacing, 460f, code)
                    }
                    text(40f, 435f, "Guardiak / Guardias")
                    text(40f, 410f, "Lan-absentziak / Ausencias")
                    text(40f, 385f, "Presentziak / Presencias")
                }
            }
            document.save(out)
        }
        return out.toByteArray()
    }

    @Test
    fun `pdf sintetico enero 2027 se lee exacto`() {
        val pages = CarteleraPdf.extractElements(
            ByteArrayInputStream(syntheticPdf())
        )
        val result = CarteleraPdf.parsePages(pages)
        assertTrue(result is CarteleraPdf.Result.Ok)
        val ok = result as CarteleraPdf.Result.Ok
        assertEquals(1, ok.monthsFound)
        assertEquals("2027-01", ok.parsed.yearMonth.toString())
        assertEquals(
            real,
            ok.parsed.cells.map { it.code?.name }
        )
        assertTrue(ok.parsed.cells.none { it.doubtful })
    }

    @Test
    fun `pdf con dos meses importa el primero y avisa`() {
        val pages = CarteleraPdf.extractElements(
            ByteArrayInputStream(syntheticPdf(pages = 2))
        )
        val result = CarteleraPdf.parsePages(pages)
        assertTrue(result is CarteleraPdf.Result.Ok)
        assertEquals(2, (result as CarteleraPdf.Result.Ok).monthsFound)
    }

    @Test
    fun `pdf sin texto da error de escaneado`() {
        val pages = CarteleraPdf.extractElements(
            ByteArrayInputStream(syntheticPdf(withText = false))
        )
        val result = CarteleraPdf.parsePages(pages)
        assertTrue(result is CarteleraPdf.Result.Error)
        assertTrue(
            (result as CarteleraPdf.Result.Error).message
                .contains("no trae texto")
        )
    }
}
