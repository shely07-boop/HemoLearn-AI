// Modo Laboratorio de práctica: arma un "frotis simulado" de 100 células con imágenes del banco.
// Como el banco tiene la misma cantidad de cada tipo, cada caso indica cuántas células de cada clase
// se toman (así aparecen distintas situaciones). Las imágenes se pueden repetir.
package ec.edu.yachaytech.hemolearn.ia

import ec.edu.yachaytech.hemolearn.datos.ImagenCelula
import kotlin.random.Random

/** Casos de práctica: cuántas células de cada clase tiene el frotis simulado (suman 100). */
enum class CasoLaboratorio(val neutrofilos: Int, val linfocitos: Int, val monocitos: Int, val eosinofilos: Int, val basofilos: Int) {
    NORMAL(58, 32, 6, 3, 1),
    NEUTROFILIA(78, 20, 1, 1, 0),
    LINFOPENIA(70, 15, 10, 4, 1),
    AL_AZAR(0, 0, 0, 0, 0),   // se sortea en crearFrotis()
}

const val CELULAS_POR_CONTEO = 100

/** Las 5 clases en el orden en que se muestran en un conteo diferencial (de la más a la menos abundante). */
val ORDEN_CLINICO = listOf("neutrophil", "lymphocyte", "monocyte", "eosinophil", "basophil")

/** Elige las 100 imágenes del frotis según el caso, en orden aleatorio. */
fun crearFrotis(caso: CasoLaboratorio, imagenes: List<ImagenCelula>, azar: Random = Random.Default): List<ImagenCelula> {
    val cantidades = if (caso == CasoLaboratorio.AL_AZAR) {
        // Al azar: entre 45 y 85 neutrófilos, entre 8 y 40 linfocitos, y el resto repartido
        val neu = azar.nextInt(45, 86)
        val lin = azar.nextInt(8, minOf(41, CELULAS_POR_CONTEO - neu + 1))
        val resto = CELULAS_POR_CONTEO - neu - lin
        val mon = resto * 6 / 10
        val eos = (resto - mon) * 7 / 10
        mapOf("neutrophil" to neu, "lymphocyte" to lin, "monocyte" to mon, "eosinophil" to eos, "basophil" to resto - mon - eos)
    } else {
        mapOf("neutrophil" to caso.neutrofilos, "lymphocyte" to caso.linfocitos, "monocyte" to caso.monocitos,
            "eosinophil" to caso.eosinofilos, "basophil" to caso.basofilos)
    }
    val porClase = imagenes.groupBy { it.clase }
    return cantidades.flatMap { (clase, cantidad) ->
        List(cantidad) { porClase.getValue(clase).random(azar) }
    }.shuffled(azar)
}

/** Resultado de un conteo: lo que dijo la IA y lo que dice la etiqueta del experto. */
data class ResultadoConteo(
    val caso: CasoLaboratorio,
    val conteoIA: Map<String, Int>,
    val conteoExperto: Map<String, Int>,
    val aRevisionManual: Int,       // células en las que la IA no estaba segura (p_max < 0.65)
    val aciertosIA: Int,            // células en las que la IA coincide con el experto
    val saludIA: ResultadoSalud,
    val saludExperto: ResultadoSalud,
)
