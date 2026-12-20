package com.lrhsoft.shifterclone.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

/**
 * Representa un tipo de turno configurable (Mañana, Tarde, Noche, Libre, etc.)
 */
data class Shift(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val abbreviation: String,
    val color: Long,
    val textColor: Long = 0xFFFFFFFF,
    val startHour: Int? = null,
    val startMinute: Int? = null,
    val endHour: Int? = null,
    val endMinute: Int? = null,
    val isRest: Boolean = false,
    /** Tarifa por hora (€ u otra moneda). null = no calcular ingresos */
    val hourlyRate: Double? = null,
    /** Si true, al pintar este turno se programa automáticamente una alarma */
    val autoAlarm: Boolean = false,
    /** Hora por defecto de la alarma automática (0-23) */
    val alarmHour: Int? = null,
    /** Minuto por defecto de la alarma automática (0-59) */
    val alarmMinute: Int? = null,
    /** Si true, la alarma suena el día anterior al turno */
    val alarmDayBefore: Boolean = false,
    /**
     * Si true, al pintar este turno (o guardarlo con días pintados) se
     * muestra el mensaje «Alarma programada: día, hora». Por defecto
     * false: la alarma se programa igual, pero en silencio.
     */
    val alarmToastEnabled: Boolean = false
) {
    fun toComposeColor(): Color = Color(color)
    fun toTextComposeColor(): Color = Color(textColor)

    /**
     * Duración en horas decimales.
     * Si el fin es anterior al inicio (turno nocturno), se asume que cruza medianoche.
     */
    fun durationHours(): Double? {
        if (startHour == null || endHour == null) return null
        val startMin = startHour * 60 + (startMinute ?: 0)
        var endMin = endHour * 60 + (endMinute ?: 0)
        if (endMin <= startMin) {
            endMin += 24 * 60 // cruza medianoche
        }
        return (endMin - startMin) / 60.0
    }

    companion object {
        val DEFAULT_SHIFTS = listOf(
            Shift(
                id = "default-manana",
                name = "Mañana",
                abbreviation = "M",
                color = 0xFF4CAF50,
                startHour = 7, startMinute = 0,
                endHour = 15, endMinute = 0,
                hourlyRate = 12.0,
                autoAlarm = true,
                alarmHour = 6,
                alarmMinute = 30
            ),
            Shift(
                id = "default-tarde",
                name = "Tarde",
                abbreviation = "T",
                color = 0xFFFF9800,
                startHour = 15, startMinute = 0,
                endHour = 23, endMinute = 0,
                hourlyRate = 12.0,
                autoAlarm = true,
                alarmHour = 13,
                alarmMinute = 0
            ),
            Shift(
                id = "default-bt",
                name = "BT",
                abbreviation = "BT",
                // Morado: se distingue de Mañana (verde) y Tarde (naranja).
                color = 0xFF8E24AA,
                startHour = 7, startMinute = 30,
                endHour = 14, endMinute = 30,
                hourlyRate = 12.0
                // Sin alarma automática por defecto: se activa en el
                // editor si se quiere, como el resto de opciones.
            ),
            Shift(
                id = "default-noche",
                name = "Noche",
                abbreviation = "N",
                color = 0xFF3F51B5,
                textColor = 0xFFFFFFFF,
                startHour = 23, startMinute = 0,
                endHour = 7, endMinute = 0,
                hourlyRate = 14.0,
                autoAlarm = true,
                alarmHour = 21,
                alarmMinute = 0
            ),
            Shift(
                id = "default-libre",
                name = "Libre",
                abbreviation = "L",
                color = 0xFF9E9E9E,
                isRest = true
            ),
            Shift(
                id = "default-vacaciones",
                name = "Vacaciones",
                abbreviation = "V",
                color = 0xFF00BCD4,
                isRest = true
            )
        )
    }
}
