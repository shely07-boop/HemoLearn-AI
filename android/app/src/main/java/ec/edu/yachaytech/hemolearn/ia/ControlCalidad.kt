// Control de calidad básico de una foto propia antes de pasarla al modelo.
// Rechaza imágenes demasiado pequeñas o casi uniformes (muy oscuras, muy claras o sin contraste).
package ec.edu.yachaytech.hemolearn.ia

import kotlin.math.sqrt

/** Motivo por el que se rechaza una foto (null = la foto pasa el control). */
enum class ProblemaFoto { MUY_PEQUENA, MUY_OSCURA, MUY_CLARA, SIN_CONTRASTE }

private const val LADO_MINIMO = 100        // píxeles
private const val BRILLO_MINIMO = 30.0     // de 0 a 255
private const val BRILLO_MAXIMO = 245.0
private const val CONTRASTE_MINIMO = 12.0  // desviación estándar del brillo

/** @param pixeles colores 0xAARRGGBB de la imagen (puede ser una versión reducida) */
fun revisarFoto(ancho: Int, alto: Int, pixeles: IntArray): ProblemaFoto? {
    if (minOf(ancho, alto) < LADO_MINIMO) return ProblemaFoto.MUY_PEQUENA

    // Brillo de cada píxel (promedio de R, G y B)
    val brillos = pixeles.map { ((it shr 16 and 0xFF) + (it shr 8 and 0xFF) + (it and 0xFF)) / 3.0 }
    val promedio = brillos.average()
    val desviacion = sqrt(brillos.sumOf { (it - promedio) * (it - promedio) } / brillos.size)

    return when {
        promedio < BRILLO_MINIMO -> ProblemaFoto.MUY_OSCURA
        promedio > BRILLO_MAXIMO -> ProblemaFoto.MUY_CLARA
        desviacion < CONTRASTE_MINIMO -> ProblemaFoto.SIN_CONTRASTE
        else -> null
    }
}
