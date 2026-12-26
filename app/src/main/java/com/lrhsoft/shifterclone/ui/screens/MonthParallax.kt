package com.lrhsoft.shifterclone.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sin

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
 * Paso de hoja con las flechas (híbrido elegido por Jefe el
 * 2026-12-26, referencia: calendario de sobremesa con anillas).
 *
 * La hoja gira sobre su borde superior: al ir al mes siguiente la
 * hoja actual se levanta mostrando el reverso en blanco y revela
 * el entrante, que ya está montado debajo; al ir al anterior, la
 * hoja del mes anterior baja desplegándose sobre el actual. El
 * arrastre horizontal sigue con el parallax de arriba.
 */
object MonthFlipLogic {
    const val DURATION_MS = 620

    /** Ángulo de la hoja: 0 = plana sobre el mes, 180 = pasada. */
    fun angleDegrees(progress: Float, direction: Int): Float {
        val p = progress.coerceIn(0f, 1f)
        return if (direction > 0) 180f * p else 180f * (1f - p)
    }

    /** Pasados los 90° se ve el reverso en blanco, no la rejilla. */
    fun showBack(angleDegrees: Float): Boolean = angleDegrees > 90f

    /** Sombra difusa sobre la hoja de debajo, máxima a mitad. */
    fun shadowAlpha(progress: Float): Float =
        0.20f * sin(PI * progress.coerceIn(0f, 1f)).toFloat()

    /** Leve inclinación de papel, máxima a mitad de giro. */
    fun tiltDegrees(progress: Float): Float =
        -1.1f * sin(PI * progress.coerceIn(0f, 1f)).toFloat()

    /**
     * La hoja se desvanece al final del paso (siguiente) o aparece
     * al principio (anterior), para no aparecer/desaparecer de
     * golpe por encima de la cabecera.
     */
    fun sheetAlpha(progress: Float, direction: Int): Float {
        val p = progress.coerceIn(0f, 1f)
        return if (direction > 0) {
            if (p <= 0.86f) 1f else 1f - (p - 0.86f) / 0.14f
        } else {
            if (p >= 0.14f) 1f else p / 0.14f
        }
    }

    /** La cara impresa se oscurece al girar alejándose de la luz. */
    fun frontShadeAlpha(angleDegrees: Float): Float =
        0.12f * (angleDegrees.coerceIn(0f, 90f) / 90f)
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

    /** Progreso del paso de hoja con flechas, 0..1. */
    val flipProgress = Animatable(0f)

    /** +1/-1 mientras la hoja gira con las flechas; 0 en reposo. */
    var flipDirection by mutableIntStateOf(0)
        private set

    // Toques de flecha durante el giro: se encolan (con tope) y se
    // ejecutan uno tras otro, sin perder saltos de mes.
    private var queuedFlipSteps = 0

    val isActive: Boolean
        get() = settling || progress.value != 0f || flipDirection != 0

    fun incomingMonth(): YearMonth = when {
        flipDirection > 0 -> baseMonth.plusMonths(1)
        flipDirection < 0 -> baseMonth.minusMonths(1)
        else -> when (MonthTransitionLogic.directionFor(progress.value)) {
            1 -> baseMonth.plusMonths(1)
            -1 -> baseMonth.minusMonths(1)
            else -> baseMonth
        }
    }

    /** Cambios externos (Hoy, abrir desde Año, contrato enfocado). */
    fun syncExternal(month: YearMonth) {
        if (!isActive) baseMonth = month
    }

    suspend fun dragTo(newProgress: Float) {
        if (!settling && flipDirection == 0) {
            progress.snapTo(newProgress.coerceIn(-1f, 1f))
        }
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
        if (settling || flipDirection != 0) return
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

    /**
     * Flechas: paso de hoja (flip) sobre el borde superior. Los
     * toques durante el giro se encolan y se ejecutan en orden;
     * durante un arrastre/parallax se ignoran, como antes.
     */
    suspend fun animateDirection(
        direction: Int,
        animationsEnabled: Boolean,
        onCommit: (Int) -> Unit
    ) {
        if (flipDirection != 0) {
            queuedFlipSteps = (queuedFlipSteps + direction).coerceIn(-4, 4)
            return
        }
        if (settling || progress.value != 0f) return
        if (!animationsEnabled) {
            baseMonth = if (direction > 0) {
                baseMonth.plusMonths(1)
            } else {
                baseMonth.minusMonths(1)
            }
            onCommit(direction)
            return
        }
        var step = direction
        while (step != 0) {
            flipDirection = step
            try {
                flipProgress.snapTo(0f)
                flipProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = MonthFlipLogic.DURATION_MS,
                        // Ease-out con arranque decidido y frenada
                        // suave, sin rebote ni overshoot.
                        easing = CubicBezierEasing(0.22f, 0.61f, 0.21f, 1f)
                    )
                )
                baseMonth = if (step > 0) {
                    baseMonth.plusMonths(1)
                } else {
                    baseMonth.minusMonths(1)
                }
                onCommit(step)
                flipProgress.snapTo(0f)
            } finally {
                flipDirection = 0
            }
            step = when {
                queuedFlipSteps > 0 -> 1
                queuedFlipSteps < 0 -> -1
                else -> 0
            }
            if (step != 0) queuedFlipSteps -= step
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

/**
 * Las dos capas del paso de hoja con flechas. Sin clip: el reverso
 * invade por encima de la fila de pestañas, como en la referencia.
 * [below] es el mes que queda al descubierto y [sheet] la cara
 * impresa de la hoja que gira; pasados los 90° la hoja muestra su
 * reverso en blanco con degradado y borde curvado sombreado.
 */
@Composable
internal fun MonthFlipLayers(
    progress: () -> Float,
    direction: Int,
    showBack: Boolean,
    modifier: Modifier = Modifier,
    below: @Composable () -> Unit,
    sheet: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) { below() }
        // Sombra difusa de la hoja sobre el mes de debajo.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = MonthFlipLogic.shadowAlpha(progress()) }
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black,
                        0.45f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress()
                    val angle = MonthFlipLogic.angleDegrees(p, direction)
                    rotationX = angle
                    rotationZ = MonthFlipLogic.tiltDegrees(p)
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    cameraDistance = 16f * density
                    alpha = MonthFlipLogic.sheetAlpha(p, direction)
                }
                .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(
                    if (showBack) {
                        // Reverso: gris junto al eje, blanco hacia el
                        // borde libre y sombreado de rollo al final.
                        Brush.verticalGradient(
                            0f to colors.surfaceVariant,
                            0.72f to colors.surface,
                            1f to colors.surfaceVariant
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(colors.background, colors.background)
                        )
                    }
                )
        ) {
            if (!showBack) {
                sheet()
                // La cara impresa se oscurece al alejarse de la luz.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = MonthFlipLogic.frontShadeAlpha(
                                MonthFlipLogic.angleDegrees(progress(), direction)
                            )
                        }
                        .background(Color.Black)
                )
            }
        }
    }
}
