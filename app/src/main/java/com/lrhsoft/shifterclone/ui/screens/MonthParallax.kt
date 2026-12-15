package com.lrhsoft.shifterclone.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.sign

/**
 * Transición entre meses con deslizamiento y parallax (opción B
 * elegida por Jefe el 2026-12-15, frente al giro 3D de Shifter).
 *
 * El progreso es el desplazamiento del dedo como fracción del ancho:
 * negativo = arrastrar a la izquierda = mes siguiente; positivo =
 * mes anterior. El mes actual sigue el dedo 1:1 encogiendo y
 * atenuándose un poco; el entrante va detrás, desplazado solo una
 * fracción (parallax), creciendo y ganando opacidad hasta aterrizar.
 * Ver docs/DESIGN_TXANDAKA.md.
 */
object MonthTransitionLogic {
    /** Fracción del ancho a partir de la cual soltar completa el cambio. */
    const val COMPLETE_THRESHOLD = 0.30f

    /** Velocidad (fracciones de ancho/segundo) que cuenta como fling. */
    const val FLING_VELOCITY = 1.1f

    /** Desplazamiento inicial del mes entrante, como fracción del ancho. */
    const val PARALLAX_FRACTION = 0.35f

    const val MIN_SCALE = 0.96f
    const val CURRENT_MIN_ALPHA = 0.80f
    const val INCOMING_MIN_ALPHA = 0.60f

    /** +1 = mes siguiente, -1 = mes anterior, 0 = sin dirección aún. */
    fun directionFor(progress: Float): Int = when {
        progress < 0f -> 1
        progress > 0f -> -1
        else -> 0
    }

    /**
     * Al soltar: completa si se superó el umbral de distancia, o si
     * hay un fling claro en la misma dirección del arrastre. Un fling
     * en contra devuelve el mes a su sitio aunque se hubiera pasado
     * el umbral, como en un pager.
     */
    fun shouldComplete(progress: Float, velocityPerSecond: Float): Boolean {
        if (progress == 0f) return false
        val fling = abs(velocityPerSecond) >= FLING_VELOCITY
        if (fling && sign(velocityPerSecond) != sign(progress)) return false
        if (abs(progress) >= COMPLETE_THRESHOLD) return true
        return fling && abs(progress) >= 0.04f
    }

    fun currentScale(progress: Float): Float =
        1f - (1f - MIN_SCALE) * abs(progress).coerceIn(0f, 1f)

    fun currentAlpha(progress: Float): Float =
        1f - (1f - CURRENT_MIN_ALPHA) * abs(progress).coerceIn(0f, 1f)

    /** Desplazamiento del entrante como fracción del ancho, con signo. */
    fun incomingTranslation(progress: Float): Float {
        val remaining = 1f - abs(progress).coerceIn(0f, 1f)
        // Entra desde la derecha si vamos al mes siguiente
        // (progreso negativo) y desde la izquierda si vamos al anterior.
        return -sign(progress) * PARALLAX_FRACTION * remaining
    }

    fun incomingScale(progress: Float): Float =
        MIN_SCALE + (1f - MIN_SCALE) * abs(progress).coerceIn(0f, 1f)

    fun incomingAlpha(progress: Float): Float =
        INCOMING_MIN_ALPHA +
            (1f - INCOMING_MIN_ALPHA) * abs(progress).coerceIn(0f, 1f)
}

/**
 * Estado compartido de la transición: lo crea CalendarScreen para que
 * las flechas de la cabecera y el título animen lo mismo que el
 * arrastre en MonthPane.
 *
 * [baseMonth] es el mes en reposo que se está mostrando; solo cambia
 * al completar la transición, a la vez que se avisa al ViewModel,
 * para que no haya salto visual al aterrizar.
 */
class MonthTransitionState(initialMonth: YearMonth) {
    var baseMonth by mutableStateOf(initialMonth)
        private set

    /** Desplazamiento como fracción del ancho; ver MonthTransitionLogic. */
    val progress = Animatable(0f)

    /** True mientras el muelle cierra (completando o volviendo). */
    var settling by mutableStateOf(false)
        private set

    val isActive: Boolean get() = settling || progress.value != 0f

    fun incomingMonth(): YearMonth = when (MonthTransitionLogic.directionFor(progress.value)) {
        1 -> baseMonth.plusMonths(1)
        -1 -> baseMonth.minusMonths(1)
        else -> baseMonth
    }

    /** Cambios externos (Hoy, abrir desde Año, contrato enfocado). */
    fun syncExternal(month: YearMonth) {
        if (!settling && progress.value == 0f) baseMonth = month
    }

    suspend fun dragTo(newProgress: Float) {
        if (!settling) progress.snapTo(newProgress.coerceIn(-1f, 1f))
    }

    /**
     * Cierra el gesto: completa al mes entrante o vuelve al actual.
     * [onCommit] recibe +1 (siguiente) o -1 (anterior) solo si el
     * cambio se completa.
     */
    suspend fun settle(
        velocityPerSecond: Float,
        animationsEnabled: Boolean,
        onCommit: (Int) -> Unit
    ) {
        if (settling) return
        val direction = MonthTransitionLogic.directionFor(progress.value)
        if (direction == 0) return
        val complete = MonthTransitionLogic.shouldComplete(progress.value, velocityPerSecond)
        if (!animationsEnabled) {
            if (complete) {
                baseMonth = incomingMonth()
                onCommit(direction)
            }
            progress.snapTo(0f)
            return
        }
        settling = true
        try {
            val target = if (complete) -direction.toFloat() else 0f
            progress.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialVelocity = velocityPerSecond
            )
            if (complete) {
                baseMonth = incomingMonth()
                onCommit(direction)
            }
            progress.snapTo(0f)
        } finally {
            settling = false
        }
    }

    /** Flechas de la cabecera: transición completa sin arrastre. */
    suspend fun animateDirection(
        direction: Int,
        animationsEnabled: Boolean,
        onCommit: (Int) -> Unit
    ) {
        if (settling || progress.value != 0f) return
        if (!animationsEnabled) {
            baseMonth = if (direction > 0) baseMonth.plusMonths(1) else baseMonth.minusMonths(1)
            onCommit(direction)
            return
        }
        settling = true
        try {
            progress.animateTo(
                targetValue = -direction.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.92f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            baseMonth = if (direction > 0) baseMonth.plusMonths(1) else baseMonth.minusMonths(1)
            onCommit(direction)
            progress.snapTo(0f)
        } finally {
            settling = false
        }
    }
}

@Composable
fun rememberMonthTransitionState(initialMonth: YearMonth): MonthTransitionState =
    remember { MonthTransitionState(initialMonth) }

/**
 * Las dos capas del parallax. [progress] se lee solo dentro de
 * graphicsLayer, así que el arrastre no recompone las celdas: solo
 * mueve, escala y atenúa las capas ya compuestas. El mes entrante
 * va detrás y solo se compone si [showIncoming].
 */
@Composable
internal fun MonthParallaxLayers(
    progress: () -> Float,
    showIncoming: Boolean,
    modifier: Modifier = Modifier,
    incoming: @Composable () -> Unit,
    current: @Composable () -> Unit
) {
    Box(modifier = modifier.clipToBounds()) {
        if (showIncoming) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = progress()
                        translationX = MonthTransitionLogic.incomingTranslation(p) * size.width
                        val scale = MonthTransitionLogic.incomingScale(p)
                        scaleX = scale
                        scaleY = scale
                        alpha = MonthTransitionLogic.incomingAlpha(p)
                    }
                    .background(MaterialTheme.colorScheme.background)
            ) { incoming() }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress()
                    translationX = p * size.width
                    val scale = MonthTransitionLogic.currentScale(p)
                    scaleX = scale
                    scaleY = scale
                    alpha = MonthTransitionLogic.currentAlpha(p)
                }
                .background(MaterialTheme.colorScheme.background)
        ) { current() }
    }
}
