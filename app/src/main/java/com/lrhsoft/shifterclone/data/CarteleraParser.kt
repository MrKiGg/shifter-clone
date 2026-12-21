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

        // Cabecera de días tolerante (parcial vale) y, si ni así se
        // lee, rejilla inferida desde la propia fila Plan real.
        val detectedHeader = detectDayHeader(tokens, daysInMonth)
        val inferred = if (detectedHeader == null) {
            inferGridFromRealRow(tokens, daysInMonth)
        } else {
            null
        }
        val header = detectedHeader ?: inferred?.header
            ?: return Result.Error(
                "No he encontrado la fila de días (01, 02, 03…) de la " +
                    "cartelera. Haz la foto de frente, con la tabla " +
                    "entera dentro del encuadre."
            )

        val rowY = inferred?.rowY ?: detectRealRowY(tokens, header)
            ?: return Result.Error(
                "No he encontrado la fila «Plan real» de la cartelera. " +
                    "Asegúrate de que se vean las etiquetas de la izquierda."
            )

        val tolerance = inferred?.tolerance
            ?: rowTolerance(tokens, header, rowY)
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
                    Cell(
                        day, codes.single(),
                        // Rejilla inferida sin ancla: todo a revisar.
                        doubtful = header.uncertain,
                        raw = dayTokens.single().text
                    )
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
        val spacing: Float,
        /** Rejilla inferida sin ancla segura: todo queda dudoso. */
        val uncertain: Boolean = false
    )

    /**
     * Número de día leído por el OCR, con las confusiones de dígito
     * inequívocas en este contexto («O1» por 01, «l0» por 10, «2O»
     * por 20). Solo 1-2 caracteres y valor 1..31; el resto no es un
     * día y no se acepta como tal.
     */
    private fun parseDayNumber(raw: String): Int? {
        val cleaned = raw.trim().trim('.', ',', '|', ':', ';')
            .uppercase(Locale.ROOT)
        if (cleaned.length !in 1..2) return null
        val digits = cleaned.map { char ->
            when (char) {
                in '0'..'9' -> char
                'O', 'Q' -> '0'
                'I', 'L', '|' -> '1'
                else -> return null
            }
        }.joinToString("")
        return digits.toIntOrNull()?.takeIf { it in 1..31 }
    }

    /** Regresión lineal y = intercept + slope·x; null si degenera. */
    private fun linearFit(
        points: List<Pair<Double, Double>>
    ): Pair<Double, Double>? {
        if (points.size < 2) return null
        val meanX = points.map { it.first }.average()
        val meanY = points.map { it.second }.average()
        var covariance = 0.0
        var variance = 0.0
        for ((x, y) in points) {
            covariance += (x - meanX) * (y - meanY)
            variance += (x - meanX) * (x - meanX)
        }
        if (variance <= 0.0) return null
        val slope = covariance / variance
        return slope to (meanY - slope * meanX)
    }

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
        val dayTokens = tokens.filter { parseDayNumber(it.text) != null }
        val distinctDays = dayTokens.mapNotNull {
            parseDayNumber(it.text)
        }.distinct()
        // Sin cabecera legible, los códigos de las filas teórico/real
        // también forman filas largas y paralelas: su pendiente vale
        // igual para enderezar antes del fallback de rejilla.
        val anchors = when {
            distinctDays.size >= 8 -> dayTokens
            else -> tokens.filter { normalizeCode(it.text) != null }
                .takeIf { it.size >= 20 } ?: return tokens
        }
        val meanX = anchors.map { it.centerX }.average()
        val meanY = anchors.map { it.centerY }.average()
        val fit = linearFit(
            anchors.map { it.centerX.toDouble() to it.centerY.toDouble() }
        ) ?: return tokens
        val slope = fit.first.toFloat()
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

    /**
     * Cabecera de días tolerante: en una imagen pequeña las celdas
     * miden ~30px y el OCR pierde números, así que no se exige casi
     * toda la fila ni el día 1. Con al menos medio mes de días
     * distintos en una fila regular basta: la regresión día→X
     * interpola/extrapola las columnas 1..N y los números que no
     * encajan en la rejilla (residuo grande) se descartan.
     */
    private fun detectDayHeader(
        tokens: List<OcrElement>,
        daysInMonth: Int
    ): DayHeader? {
        val numeric = tokens.mapNotNull { token ->
            parseDayNumber(token.text)?.let { it to token }
        }
        if (numeric.isEmpty()) return null

        // Agrupa por filas (centro Y parecido): la cabecera es la
        // fila regular con más días distintos que encajan.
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

        val minDays = maxOf(12, (daysInMonth + 1) / 2)
        var best: DayHeader? = null
        var bestInliers = 0
        for (row in rows) {
            // Un X por día (mediana si se leyó dos veces).
            val byDay = row.groupBy({ it.first }, { it.second })
                .mapValues { (_, dayTokens) ->
                    dayTokens.map { it.centerX }.sorted()
                        .let { it[it.size / 2] }
                }
            if (byDay.size < minDays) continue
            val fit = linearFit(
                byDay.map { (day, x) -> day.toDouble() to x.toDouble() }
            ) ?: continue
            val (slope, intercept) = fit
            if (slope <= 0.0) continue
            val inliers = byDay.filter { (day, x) ->
                abs(x - (intercept + slope * day)) <=
                    maxOf(6.0, slope * 0.4)
            }
            if (inliers.size < minDays || inliers.size <= bestInliers) {
                continue
            }
            val refit = linearFit(
                inliers.map { (day, x) -> day.toDouble() to x.toDouble() }
            ) ?: continue
            val (spacing, origin) = refit
            if (spacing <= 0.0) continue
            val rowTokens = row.filter { it.first in inliers }
            val height = rowTokens.map { it.second.height }
                .average().toFloat()
            // Columnas más estrechas que el alto del número no son
            // una cartelera: es ruido.
            if (spacing < height * 0.7) continue
            bestInliers = inliers.size
            best = DayHeader(
                columns = (1..daysInMonth).associateWith { day ->
                    (origin + spacing * day).toFloat()
                },
                centerY = rowTokens.map { it.second.centerY }
                    .average().toFloat(),
                height = height,
                spacing = spacing.toFloat()
            )
        }
        return best
    }

    private data class InferredGrid(
        val header: DayHeader,
        val rowY: Float,
        val tolerance: Float
    )

    /**
     * Fallback sin cabecera de días legible: la rejilla se infiere
     * de la propia fila Plan real. Con la etiqueta («erreala» /
     * «real») y >=20 códigos en fila regular equiespaciada, el orden
     * y los huecos dan las columnas 1..N por regresión. Si faltan
     * columnas al principio o al final y no hay números de día que
     * anclen el desplazamiento, la rejilla se marca incierta y toda
     * la previa queda dudosa para revisar. Si la geometría no
     * convence, null y manda el error de siempre.
     */
    private fun inferGridFromRealRow(
        tokens: List<OcrElement>,
        daysInMonth: Int
    ): InferredGrid? {
        val label = tokens.firstOrNull { token ->
            val word = normalizeWord(token.text)
            word == "erreala" || word == "real"
        } ?: return null
        val rowY = label.centerY
        val teorico = tokens.firstOrNull { token ->
            val word = normalizeWord(token.text)
            word == "teorikoa" || word == "teorico"
        }
        val tolerance = if (teorico != null && teorico.centerY < rowY) {
            maxOf(8f, (rowY - teorico.centerY) / 2f)
        } else {
            maxOf(12f, label.height * 1.1f)
        }
        val codes = tokens.filter { token ->
            abs(token.centerY - rowY) <= tolerance &&
                token.centerX > label.right &&
                normalizeCode(token.text) != null
        }.sortedBy { it.centerX }
        if (codes.size < 20) return null

        val diffs = codes.zipWithNext { a, b -> b.centerX - a.centerX }
            .filter { it > 1f }.sorted()
        if (diffs.isEmpty()) return null
        // Cuartil bajo: los huecos (celdas no leídas) inflan la mediana.
        val spacing0 = diffs[diffs.size / 4]
        if (spacing0 <= 0f) return null
        val firstX = codes.first().centerX
        val indexed = codes.map { token ->
            Math.round((token.centerX - firstX) / spacing0) to token
        }
        val slots = (indexed.maxOf { it.first } + 1)
        if (slots > daysInMonth) return null
        val fit = linearFit(
            indexed.map { (index, token) ->
                index.toDouble() to token.centerX.toDouble()
            }
        ) ?: return null
        val (spacing, origin) = fit
        if (spacing <= 0.0) return null
        val height = codes.map { it.height }.average().toFloat()
        if (spacing < height * 0.7) return null
        val fitting = indexed.count { (index, token) ->
            abs(token.centerX - (origin + spacing * index)) <=
                maxOf(6.0, spacing * 0.4)
        }
        if (fitting < codes.size * 0.9) return null

        var offset = 0
        var uncertain = false
        if (slots < daysInMonth) {
            // ¿Faltan días al principio o al final? Solo lo resuelven
            // los números de día que sí se hayan leído sobre la fila.
            val dayAnchors = tokens.mapNotNull { token ->
                if (token.centerY >= rowY - tolerance) {
                    return@mapNotNull null
                }
                parseDayNumber(token.text)?.let { it to token.centerX }
            }.groupBy({ it.first }, { it.second })
                .mapValues { (_, xs) -> xs.sorted()[xs.size / 2] }
            val anchorFit = if (dayAnchors.size >= 3) {
                linearFit(
                    dayAnchors.map { (day, x) ->
                        day.toDouble() to x.toDouble()
                    }
                )
            } else {
                null
            }
            val anchored = anchorFit?.takeIf { (anchorSlope, _) ->
                abs(anchorSlope - spacing) <= spacing * 0.25
            }?.let { (anchorSlope, anchorOrigin) ->
                val dayOneX = anchorOrigin + anchorSlope
                Math.round((origin - dayOneX) / spacing).toInt()
            }
            if (anchored != null && anchored in 0..(daysInMonth - slots)) {
                offset = anchored
            } else {
                uncertain = true
            }
        }
        val header = DayHeader(
            columns = (1..daysInMonth).associateWith { day ->
                (origin + spacing * (day - 1 - offset)).toFloat()
            },
            centerY = rowY - tolerance * 2f,
            height = height,
            spacing = spacing.toFloat(),
            uncertain = uncertain
        )
        return InferredGrid(header, rowY, tolerance)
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

/**
 * Escalado previo al OCR, lógica pura. En una imagen pequeña
 * (1280×223 la de Jefe) las celdas miden ~30px y ML Kit pierde los
 * números de día; ampliar 2-3× con filtrado le da texto legible.
 * En fotos grandes de cámara no se amplía y se limita el lado
 * mayor para no disparar la memoria.
 */
object CarteleraImageScale {

    /** Lado mayor objetivo tras escalar, en píxeles. */
    const val TARGET_LONG_SIDE = 3600

    /** Tope de píxeles del bitmap que entra al OCR (~16 MP). */
    const val MAX_PIXELS = 16_000_000L

    fun factor(width: Int, height: Int): Float {
        if (width <= 0 || height <= 0) return 1f
        val longSide = maxOf(width, height)
        var factor = when {
            longSide < TARGET_LONG_SIDE ->
                (TARGET_LONG_SIDE.toFloat() / longSide).coerceAtMost(3.5f)
            else -> TARGET_LONG_SIDE.toFloat() / longSide
        }
        // Que el resultado no pase del tope de píxeles.
        val pixels = width.toDouble() * height * factor * factor
        if (pixels > MAX_PIXELS) {
            factor = Math.sqrt(
                MAX_PIXELS.toDouble() / (width.toDouble() * height)
            ).toFloat()
        }
        return factor
    }
}
