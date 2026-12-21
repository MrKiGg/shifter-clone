package com.lrhsoft.shifterclone.data

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Importar cartelera desde PDF: extracción de la capa de texto con
 * posiciones, en el propio móvil y sin red (PdfBox-Android, puerto
 * Apache-2.0 de Apache PDFBox). El PDF oficial de Osakidetza trae
 * texto exacto, así que no hace falta OCR: cada palabra sale con su
 * caja y [CarteleraParser] hace el resto igual que antes.
 *
 * Un PDF escaneado (solo imagen, sin capa de texto) no se puede
 * leer así: se avisa en español y no se pinta nada.
 */
object CarteleraPdf {

    sealed class Result {
        data class Ok(
            val parsed: CarteleraParser.Parsed,
            /** Meses con Plan real encontrados en el PDF (>1: se importa el primero). */
            val monthsFound: Int
        ) : Result()

        data class Error(val message: String) : Result()
    }

    suspend fun read(context: Context, uri: Uri): Result =
        withContext(Dispatchers.IO) {
            PDFBoxResourceLoader.init(context.applicationContext)
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("no se pudo abrir el fichero")
            stream.use { parsePages(extractElements(it)) }
        }

    /** Páginas → primer mes con Plan real, o error claro. */
    fun parsePages(pages: List<List<CarteleraParser.TextElement>>): Result {
        val totalChars = pages.sumOf { page -> page.sumOf { it.text.length } }
        if (totalChars < 20) {
            return Result.Error(
                "Este PDF no trae texto (parece escaneado o una foto " +
                    "dentro de un PDF), así que no puedo leer la " +
                    "cartelera. Descarga el PDF original de la " +
                    "cartelera y vuelve a intentarlo."
            )
        }
        val oks = pages.mapNotNull { page ->
            (CarteleraParser.parse(page) as? CarteleraParser.Result.Ok)?.parsed
        }
        if (oks.isNotEmpty()) return Result.Ok(oks.first(), oks.size)
        // Ninguna página parseó: el error de la página con más texto
        // es el más útil (probablemente la de la cartelera).
        val richest = pages.maxByOrNull { page -> page.sumOf { it.text.length } }
            ?: emptyList()
        val error = CarteleraParser.parse(richest) as? CarteleraParser.Result.Error
        return Result.Error(
            error?.message
                ?: "No he encontrado una cartelera en este PDF. " +
                    "Comprueba que es el PDF de la cartelera mensual."
        )
    }

    /**
     * Elementos texto+caja por página. Las coordenadas son puntos
     * PDF con origen arriba a la izquierda (xDirAdj/yDirAdj de
     * PDFBox), el mismo sistema que espera el parser.
     */
    fun extractElements(input: InputStream): List<List<CarteleraParser.TextElement>> {
        PDDocument.load(input).use { document ->
            return (1..document.numberOfPages).map { pageNumber ->
                val stripper = PositionStripper()
                stripper.sortByPosition = true
                stripper.startPage = pageNumber
                stripper.endPage = pageNumber
                stripper.getText(document)
                stripper.elements
            }
        }
    }

    /**
     * Agrupa los glifos de cada fragmento en palabras: un espacio o
     * un hueco claro entre glifos corta la palabra. Cada código de
     * la cartelera (M, D, BT, IG) y cada número de día salen como
     * elemento propio con su caja exacta.
     */
    private class PositionStripper : PDFTextStripper() {
        val elements = mutableListOf<CarteleraParser.TextElement>()

        @Throws(IOException::class)
        override fun writeString(text: String, textPositions: List<TextPosition>) {
            var word = StringBuilder()
            var left = 0f
            var right = 0f
            var top = 0f
            var bottom = 0f
            var prevRight: Float? = null

            fun flush() {
                if (word.isNotEmpty()) {
                    elements += CarteleraParser.TextElement(
                        text = word.toString(),
                        left = left, top = top, right = right, bottom = bottom
                    )
                    word = StringBuilder()
                }
                prevRight = null
            }

            for (pos in textPositions) {
                val glyph = pos.unicode ?: continue
                if (glyph.isBlank()) {
                    flush()
                    continue
                }
                val glyphLeft = pos.xDirAdj
                val glyphRight = glyphLeft + pos.widthDirAdj
                val glyphBottom = pos.yDirAdj
                val glyphTop = glyphBottom - pos.heightDir
                val gap = prevRight?.let { glyphLeft - it }
                // Hueco mayor que un tercio de la altura del glifo:
                // es otra palabra (las letras de una palabra van
                // pegadas; las celdas de la tabla, separadas).
                if (gap != null && gap > maxOf(1.5f, pos.heightDir * 0.35f)) {
                    flush()
                }
                if (word.isEmpty()) {
                    left = glyphLeft
                    top = glyphTop
                    bottom = glyphBottom
                } else {
                    top = minOf(top, glyphTop)
                    bottom = maxOf(bottom, glyphBottom)
                }
                word.append(glyph)
                right = glyphRight
                prevRight = glyphRight
            }
            flush()
        }
    }
}
