package com.lrhsoft.shifterclone.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * OCR de la cartelera en el propio móvil (ML Kit bundled): la foto
 * no sale del dispositivo ni se sube a ningún servidor. Devuelve los
 * elementos (palabras) con su caja para que [CarteleraParser] haga
 * la geometría de la tabla con lógica pura testeable.
 *
 * La imagen se escala antes de ML Kit según [CarteleraImageScale]:
 * una captura pequeña (1280×223) tiene celdas de ~30px y el
 * reconocedor pierde los números de día; ampliada 2-3× los lee. En
 * fotos grandes de cámara se limita el lado mayor para no disparar
 * la memoria. La orientación EXIF se aplica al bitmap, porque al
 * decodificar a mano `InputImage.fromBitmap` ya no la corrige.
 */
object CarteleraOcr {

    suspend fun recognize(
        context: Context,
        uri: Uri
    ): List<CarteleraParser.OcrElement> {
        val bitmap = loadScaledBitmap(context, uri)
        val image = if (bitmap != null) {
            InputImage.fromBitmap(bitmap, 0)
        } else {
            // Si no se pudo decodificar a mano, la vía directa de
            // ML Kit (que sí aplica el EXIF) como último recurso.
            InputImage.fromFilePath(context, uri)
        }
        val recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )
        try {
            val text = suspendCancellableCoroutine { continuation ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (continuation.isActive) continuation.resume(result)
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) {
                            continuation.resumeWithException(error)
                        }
                    }
            }
            return text.textBlocks.flatMap { block ->
                block.lines.flatMap { line ->
                    line.elements.mapNotNull { element ->
                        val box = element.boundingBox ?: return@mapNotNull null
                        CarteleraParser.OcrElement(
                            text = element.text,
                            left = box.left.toFloat(),
                            top = box.top.toFloat(),
                            right = box.right.toFloat(),
                            bottom = box.bottom.toFloat()
                        )
                    }
                }
            }
        } finally {
            recognizer.close()
            bitmap?.recycle()
        }
    }

    /**
     * Bitmap listo para OCR: decodificado con muestreo si la foto es
     * enorme, escalado al objetivo y con la orientación EXIF ya
     * aplicada. Null si la imagen no se puede decodificar.
     */
    private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Muestreo previo solo para no cargar en memoria una foto de
        // cámara gigante que luego se va a reducir igual.
        var sampleSize = 1
        while (
            maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >=
            CarteleraImageScale.TARGET_LONG_SIDE
        ) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val decoded = resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val factor = CarteleraImageScale.factor(decoded.width, decoded.height)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL ->
                matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL ->
                matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        if (factor == 1f && matrix.isIdentity) return decoded
        matrix.postScale(factor, factor)
        val scaled = try {
            Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height, matrix, true
            )
        } catch (e: OutOfMemoryError) {
            // Sin memoria para escalar: mejor la foto tal cual que nada.
            return decoded
        }
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
