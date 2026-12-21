package com.lrhsoft.shifterclone.data

import com.lrhsoft.shifterclone.model.Shift
import java.text.Normalizer
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs

/**
 * Importar cartelera desde foto: lógica pura, sin Android ni ML Kit.
 *
 * La entrada es la lista de elementos OCR (texto + caja) que produce
 * el reconocedor en el móvil. El formato de cartelera es una tabla:
 * cabecera con mes/año en euskera y castellano («Urtarrila / Enero
 * 2027»), columnas de días 01..N y filas Plan teórico / Plan real /
 * Guardias / Ausencias / Presencias. Solo manda la fila Plan real
 * (decisión de Jefe, 2026-12-20); D es descanso.
 *
 * Códigos de la fila real: M = Mañana, IG = Tarde, BT = turno BT,
 * D = descanso (Libre). Una celda vacía o con un código desconocido
 * queda vacía y marcada dudosa: nunca se inventa un turno, lo decide
 * el usuario en la vista previa editable.
 */
object CarteleraParser {

    /** Elemento OCR: una palabra con su caja en píxeles de la foto. */
    data class OcrElement(
        val text: String,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    ) {
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
        val height: Float get() = bottom - top
    }

    enum class Code { M, IG, BT, D }

    data class Cell(
        val day: Int,
        val code: Code?,
        /** true si la celda venía vacía, desconocida o en conflicto. */
        val doubtful: Boolean,
        val raw: String? = null
    )

    data class Parsed(
        val yearMonth: YearMonth,
        val cells: List<Cell>
    )

    sealed class Result {
        data class Ok(val parsed: Parsed) : Result()
        data class Error(val message: String) : Result()
    }

    private val MONTHS: Map<String, Int> = mapOf(
        "enero" to 1, "urtarrila" to 1,
        "febrero" to 2, "otsaila" to 2,
        "marzo" to 3, "martxoa" to 3,
        "abril" to 4, "apirila" to 4,
        "mayo" to 5, "maiatza" to 5,
        "junio" to 6, "ekaina" to 6,
        "julio" to 7, "uztaila" to 7,
        "agosto" to 8, "abuztua" to 8,
        "septiembre" to 9, "setiembre" to 9, "iraila" to 9,
        "octubre" to 10, "urria" to 10,
        "noviembre" to 11, "azaroa" to 11,
        "diciembre" to 12, "abendua" to 12
    )

    /**
     * Confusiones OCR que dentro del conjunto {M, D, BT, IG} son
     * inequívocas. Todo lo demás queda desconocido y dudoso.
     */
    private val OCR_FIXES: Map<String, Code> = mapOf(
        "8T" to Code.BT,
        "B7" to Code.BT,
        "1G" to Code.IG,
        "I6" to Code.IG,
        "LG" to Code.IG
    )

    fun parse(elements: List<OcrElement>): Result {
        val tokens = deskewTokens(expandTokens(elements))
        if (tokens.isEmpty()) {
            return Result.Error(
                "No he leído ningún texto en la foto. Prueba con una " +
                    "foto más cercana, recta y con buena luz."
            )
        }

        val yearMonth = detectYearMonth(tokens)
            ?: return Result.Error(
                "No he encontrado el mes y el año en la cabecera de la " +
                    "cartelera. Asegúrate de que se vea la línea del mes " +
                    "(por ejemplo «Urtarrila / Enero 2027») y vuelve a intentarlo."
            )
        val daysInMonth = yearMonth.lengthOfMonth()

        val header = detectDayHeader(tokens, daysInMonth)
            ?: return Result.Error(
                "No he encontrado la fila de días (01, 02, 03…) de la " +
                    "cartelera. Haz la foto de frente, con la tabla " +
                    "entera dentro del encuadre."
            )

        val rowY = detectRealRowY(tokens, header)
            ?: return Result.Error(
                "No he encontrado la fila «Plan real» de la cartelera. " +
                    "Asegúrate de que se vean las etiquetas de la izquierda."
            )

        val tolerance = rowTolerance(tokens, header, rowY)
        val spacing = header.spacing
        val firstX = header.columns.getValue(1)
        val lastX = header.columns.getValue(daysInMonth)

        // Tokens de la fila real dentro de la banda de la tabla.
        val inRow = tokens.filter { token ->
            abs(token.centerY - rowY) <= tolerance &&
                token.centerX >= firstX - spacing * 0.65f &&
                token.centerX <= lastX + spacing * 0.65f &&
                !isRowLabel(token)
        }
        if (inRow.none { normalizeCode(it.text) != null }) {
            return Result.Error(
                "La fila «Plan real» parece vacía o no se ha podido leer. " +
                    "Prueba con una foto más nítida de la tabla."
            )
        }

        // Cada token va a la columna de día más cercana.
        val byDay = mutableMapOf<Int, MutableList<OcrElement>>()
        for (token in inRow) {
            val day = (1..daysInMonth).minByOrNull {
                abs(header.columns.getValue(it) - token.centerX)
            } ?: continue
            if (abs(header.columns.getValue(day) - token.centerX) > spacing * 0.65f) {
                continue
            }
            byDay.getOrPut(day) { mutableListOf() }.add(token)
        }

        val cells = (1..daysInMonth).map { day ->
            val dayTokens = byDay[day].orEmpty()
            val codes = dayTokens.mapNotNull { normalizeCode(it.text) }.distinct()
            when {
                codes.size == 1 && dayTokens.size == 1 ->
                    Cell(day, codes.single(), doubtful = false, raw = dayTokens.single().text)
                codes.size == 1 ->
                    // Mismo código leído dos veces en la celda: vale,
                    // pero que lo revise en la previa.
                    Cell(day, codes.single(), doubtful = true,
                        raw = dayTokens.joinToString(" ") { it.text })
                else ->
                    // Vacía, desconocida o en conflicto: vacía y dudosa.
                    Cell(day, null, doubtful = true,
                        raw = dayTokens.joinToString(" ") { it.text }.ifBlank { null })
            }
        }
        return Result.Ok(Parsed(yearMonth, cells))
    }

    /** Normaliza un token a código de cartelera, o null si no es uno. */
    fun normalizeCode(raw: String): Code? {
        val cleaned = raw.trim().uppercase(Locale.ROOT)
            .trim('.', ',', ';', ':', '|', '/', '\\', '(', ')', '[', ']')
        return when (cleaned) {
            "M" -> Code.M
            "D" -> Code.D
            "BT" -> Code.BT
            "IG" -> Code.IG
            else -> OCR_FIXES[cleaned]
        }
    }

    /** Ciclo al tocar un día en la previa: M → IG → BT → D → vacío. */
    fun nextCode(current: Code?): Code? = when (current) {
        null -> Code.M
        Code.M -> Code.IG
        Code.IG -> Code.BT
        Code.BT -> Code.D
        Code.D -> null
    }

    /**
     * Turno de la app para cada código, buscado por abreviatura y
     * luego por nombre. IG es el turno Tarde que ya existe y D el
     * descanso (Libre). Null si falta: la previa avisa; BT solo se crea si el usuario
     * lo elige explícitamente (ver [effectiveCode]).
     */
    fun resolveShift(code: Code, shifts: List<Shift>): Shift? {
        fun byAbbreviation(vararg abbreviations: String): Shift? =
            shifts.firstOrNull { shift ->
                abbreviations.any {
                    shift.abbreviation.equals(it, ignoreCase = true)
                }
            }
        fun byName(vararg names: String): Shift? =
            shifts.firstOrNull { shift ->
                names.any { normalizeWord(shift.name) == it }
            }
        return when (code) {
            Code.M -> byAbbreviation("M") ?: byName("manana")
            Code.IG -> byAbbreviation("T", "IG") ?: byName("tarde")
            Code.BT -> byAbbreviation("BT") ?: byName("bt")
            Code.D -> byAbbreviation("L", "D") ?: byName("libre", "descanso")
        }
    }

    /**
     * Código que realmente se pintará. BT es especial: si Jefe borró
     * el turno BT, importar no lo resucita en silencio; esos días
     * quedan vacíos salvo que en la previa elija crear BT
     * explícitamente ([createMissingBt]).
     */
    fun effectiveCode(
        code: Code?,
        shifts: List<Shift>,
        createMissingBt: Boolean
    ): Code? =
        if (code == Code.BT && !createMissingBt &&
            resolveShift(Code.BT, shifts) == null
        ) null else code

    /** Plantilla por defecto para crear el turno que falte. */
    fun defaultShiftFor(code: Code): Shift {
        val abbreviation = when (code) {
            Code.M -> "M"
            Code.IG -> "T"
            Code.BT -> "BT"
            Code.D -> "L"
        }
        return Shift.DEFAULT_SHIFTS.first { it.abbreviation == abbreviation }
    }

    // --- Detección geométrica ----------------------------------------

    private data class DayHeader(
        val columns: Map<Int, Float>,
        val centerY: Float,
        val height: Float,
        val spacing: Float
    )

    /**
     * Separa elementos con varias palabras («Plan erreala / Plan
     * real», o una fila que el OCR devuelve como una sola línea) en
     * tokens con caja estimada proporcional a su posición en el texto.
     */
    private fun expandTokens(elements: List<OcrElement>): List<OcrElement> {
        val out = mutableListOf<OcrElement>()
        for (element in elements) {
            val text = element.text.trim()
            if (text.isEmpty()) continue
            val parts = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (parts.size <= 1) {
                out += element.copy(text = text)
                continue
            }
            val width = element.right - element.left
            var cursor = 0
            for (part in parts) {
                val start = text.indexOf(part, cursor)
                val end = start + part.length
                cursor = end
                val left = element.left + width * start / text.length
                val right = element.left + width * end / text.length
                out += OcrElement(part, left, element.top, right, element.bottom)
            }
        }
        return out
    }

    /**
     * Corrección de inclinación: una foto girada ~1-2° desplaza la
     * Y de la derecha de la tabla decenas de píxeles y la agrupación
     * por filas se rompe. Se estima la pendiente (dy/dx) por
     * regresión sobre los números de día 01..31, que forman una fila
     * larga y regular, y se normaliza la Y de cada token según su X.
     * Pendientes absurdas (>~5°) se descartan: eso ya no es una
     * cartelera ligeramente inclinada.
     */
    private fun deskewTokens(tokens: List<OcrElement>): List<OcrElement> {
        val dayTokens = tokens.mapNotNull { token ->
            val value = token.text.trim().trim('.', ',', '|')
                .toIntOrNull()?.takeIf { it in 1..31 }
            value?.let { token }
        }
        val distinctDays = dayTokens.map {
            it.text.trim().trim('.', ',', '|').toInt()
        }.distinct()
        if (distinctDays.size < 10) return tokens
        val meanX = dayTokens.map { it.centerX }.average()
        val meanY = dayTokens.map { it.centerY }.average()
        var covariance = 0.0
        var variance = 0.0
        for (token in dayTokens) {
            val dx = token.centerX - meanX
            covariance += dx * (token.centerY - meanY)
            variance += dx * dx
        }
        if (variance <= 0.0) return tokens
        val slope = (covariance / variance).toFloat()
        // tan(5°) ≈ 0,0875; por debajo de ~0,1° no hay nada que corregir.
        if (abs(slope) < 0.002f || abs(slope) > 0.0875f) return tokens
        val refX = meanX.toFloat()
        return tokens.map { token ->
            val shift = slope * (token.centerX - refX)
            token.copy(top = token.top - shift, bottom = token.bottom - shift)
        }
    }

    private fun detectYearMonth(tokens: List<OcrElement>): YearMonth? {
        val yearRegex = Regex("""(19|20)\d{2}""")
        val years = tokens.mapNotNull { token ->
            yearRegex.find(token.text)?.value?.toIntOrNull()
                ?.let { it to token }
        }
        val months = tokens.mapNotNull { token ->
            MONTHS[normalizeWord(token.text)]?.let { it to token }
        }
        if (years.isEmpty() || months.isEmpty()) return null
        // La cabecera trae el mes en euskera y castellano: el mismo.
        // Si hubiera meses distintos, manda el más cercano al año.
        val year = years.first().first
        val yearToken = years.first().second
        val month = months.minByOrNull { (_, token) ->
            abs(token.centerY - yearToken.centerY) * 4f +
                abs(token.centerX - yearToken.centerX)
        }?.first ?: return null
        return YearMonth.of(year, month)
    }

    private fun detectDayHeader(
        tokens: List<OcrElement>,
        daysInMonth: Int
    ): DayHeader? {
        val numeric = tokens.mapNotNull { token ->
            val value = token.text.trim().trim('.', ',', '|')
                .toIntOrNull()?.takeIf { it in 1..31 }
            value?.let { it to token }
        }
        if (numeric.isEmpty()) return null

        // Agrupa por filas (centro Y parecido) y quédate con la que
        // más días distintos trae: esa es la cabecera 01..N.
        val rows = mutableListOf<MutableList<Pair<Int, OcrElement>>>()
        for (item in numeric.sortedBy { it.second.centerY }) {
            val row = rows.lastOrNull()
            val tolerance = maxOf(10f, item.second.height * 0.9f)
            if (row != null &&
                abs(item.second.centerY - row.first().second.centerY) <= tolerance
            ) {
                row += item
            } else {
                rows += mutableListOf(item)
            }
        }
        val best = rows.maxByOrNull { row ->
            row.map { it.first }.distinct().size
        } ?: return null
        val distinctDays = best.map { it.first }.distinct()
        if (distinctDays.size < daysInMonth - 2 || 1 !in distinctDays) return null

        val columns = mutableMapOf<Int, Float>()
        for ((day, token) in best) {
            // Si un día se lee dos veces en la fila, la primera manda.
            columns.putIfAbsent(day, token.centerX)
        }
        val known = columns.keys.sorted()
        val spacing = known.zipWithNext { a, b ->
            (columns.getValue(b) - columns.getValue(a)) / (b - a)
        }.sorted().let { diffs ->
            if (diffs.isEmpty()) 40f else diffs[diffs.size / 2]
        }
        if (spacing <= 0f) return null
        // Columnas no leídas: se interpolan desde las vecinas.
        val anchorDay = known.first()
        val anchorX = columns.getValue(anchorDay)
        for (day in 1..daysInMonth) {
            columns.putIfAbsent(day, anchorX + (day - anchorDay) * spacing)
        }
        return DayHeader(
            columns = columns,
            centerY = best.map { it.second.centerY }.average().toFloat(),
            height = best.map { it.second.height }.average().toFloat(),
            spacing = spacing
        )
    }

    /**
     * Y de la fila Plan real: por su etiqueta («Plan erreala» /
     * «Plan real») y, si la etiqueta no se lee, geométricamente la
     * segunda fila de códigos bajo la cabecera de días (la primera
     * es el Plan teórico).
     */
    private fun detectRealRowY(
        tokens: List<OcrElement>,
        header: DayHeader
    ): Float? {
        val label = tokens.firstOrNull { token ->
            val word = normalizeWord(token.text)
            word == "erreala" || word == "real"
        }
        if (label != null && label.centerY > header.centerY) {
            return label.centerY
        }

        val firstX = header.columns.getValue(1)
        val codeTokens = tokens.filter { token ->
            token.centerY > header.centerY + header.height &&
                token.centerX >= firstX - header.spacing * 0.65f &&
                (normalizeCode(token.text) != null ||
                    token.text.trim().length <= 3)
        }.sortedBy { it.centerY }
        val rows = mutableListOf<MutableList<OcrElement>>()
        for (token in codeTokens) {
            val row = rows.lastOrNull()
            val tolerance = maxOf(10f, token.height * 0.9f)
            if (row != null &&
                abs(token.centerY - row.first().centerY) <= tolerance
            ) {
                row += token
            } else {
                rows += mutableListOf(token)
            }
        }
        val dataRows = rows.filter { row ->
            row.count { normalizeCode(it.text) != null } >= 5
        }
        return dataRows.getOrNull(1)?.map { it.centerY }
            ?.average()?.toFloat()
    }

    private fun rowTolerance(
        tokens: List<OcrElement>,
        header: DayHeader,
        rowY: Float
    ): Float {
        // Si se ve la etiqueta del teórico, la mitad de la distancia
        // entre filas separa una de otra sin mezclarlas.
        val teorico = tokens.firstOrNull { token ->
            val word = normalizeWord(token.text)
            word == "teorikoa" || word == "teorico"
        }
        if (teorico != null && teorico.centerY < rowY) {
            return maxOf(8f, (rowY - teorico.centerY) / 2f)
        }
        return maxOf(12f, header.height * 1.1f)
    }

    private fun isRowLabel(token: OcrElement): Boolean {
        val word = normalizeWord(token.text)
        return word in setOf(
            "plan", "teorikoa", "teorico", "erreala", "real",
            "guardiak", "guardias", "lan-absentziak", "ausencias",
            "presentziak", "presencias", "hilabetea", "mes"
        )
    }

    /** Minúsculas sin acentos: «teórico» → «teorico», «Mañana» → «manana». */
    private fun normalizeWord(raw: String): String {
        val lowered = raw.trim().lowercase(Locale.ROOT)
            .trim('.', ',', ';', ':', '|', '/', '\\', '(', ')')
        val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "")
    }
}

/**
 * Añadir el turno BT por defecto una sola vez en instalaciones que ya
 * existían: si el flag ya está puesto no se toca nada (si Jefe lo
 * borra después, no resucita); si BT ya existe, solo se pone el flag.
 */
object DefaultShiftMigration {

    data class Outcome(
        val shifts: List<Shift>,
        val markAdded: Boolean
    )

    fun ensureBt(shifts: List<Shift>, alreadyAdded: Boolean): Outcome {
        if (alreadyAdded) return Outcome(shifts, markAdded = false)
        val exists = shifts.any {
            it.abbreviation.equals("BT", ignoreCase = true) || it.id == "default-bt"
        }
        if (exists) return Outcome(shifts, markAdded = true)
        val bt = Shift.DEFAULT_SHIFTS.first { it.abbreviation == "BT" }
        // Tras Tarde, como en la lista por defecto.
        val tardeIndex = shifts.indexOfFirst {
            it.abbreviation.equals("T", ignoreCase = true)
        }
        val updated = if (tardeIndex >= 0) {
            shifts.toMutableList().apply { add(tardeIndex + 1, bt) }
        } else {
            shifts + bt
        }
        return Outcome(updated, markAdded = true)
    }
}
