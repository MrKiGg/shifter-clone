package com.lrhsoft.shifterclone.data

import android.content.Context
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
 */
object CarteleraOcr {

    suspend fun recognize(
        context: Context,
        uri: Uri
    ): List<CarteleraParser.OcrElement> {
        val image = InputImage.fromFilePath(context, uri)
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
        }
    }
}
