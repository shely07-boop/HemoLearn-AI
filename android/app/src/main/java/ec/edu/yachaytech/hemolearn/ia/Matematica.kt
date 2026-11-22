// Cálculos del modelo que no dependen de Android (por eso se pueden probar en la computadora,
// con las pruebas de app/src/test): preprocesado de los píxeles y softmax con temperatura.
package ec.edu.yachaytech.hemolearn.ia

import kotlin.math.exp

/**
 * Convierte los píxeles de una imagen de 224×224 en la entrada del modelo, igual que en Python
 * (preprocessing.json): RGB → /255 → (x - media) / desviación. Orden NHWC: fila por fila,
 * y en cada píxel R, G, B seguidos (como en el lab15).
 *
 * @param pixeles colores en formato 0xAARRGGBB (lo que devuelve Bitmap.getPixels)
 */
fun normalizarPixeles(pixeles: IntArray, media: FloatArray, desviacion: FloatArray): FloatArray {
    val resultado = FloatArray(pixeles.size * 3)
    for ((i, pixel) in pixeles.withIndex()) {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        resultado[i * 3] = (r / 255f - media[0]) / desviacion[0]
        resultado[i * 3 + 1] = (g / 255f - media[1]) / desviacion[1]
        resultado[i * 3 + 2] = (b / 255f - media[2]) / desviacion[2]
    }
    return resultado
}

/**
 * p = softmax(logits / T). La temperatura T (calibrada en Python) hace que la confianza sea realista.
 * Se resta el máximo antes de exp() para que los números no se desborden (no cambia el resultado).
 */
fun softmaxConTemperatura(logits: FloatArray, temperatura: Float): FloatArray {
    val escalados = logits.map { it / temperatura }
    val maximo = escalados.max()
    val exponenciales = escalados.map { exp((it - maximo).toDouble()) }
    val suma = exponenciales.sum()
    return FloatArray(logits.size) { (exponenciales[it] / suma).toFloat() }
}
