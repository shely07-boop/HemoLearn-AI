// Paridad Python–Kotlin de los cálculos que se pueden probar en la computadora:
// normalización de píxeles y softmax(logits / T). Los valores esperados los calculó Python
// (scripts/convertir_a_tflite.py → src/test/resources/paridad_python.csv).
// La parte del modelo (TFLite) se verifica en el celular con la pantalla "Verificar modelo".
package ec.edu.yachaytech.hemolearn.ia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParidadPythonTest {
    // Mismos valores que outputs/preprocessing.json
    private val media = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val desviacion = floatArrayOf(0.229f, 0.224f, 0.225f)
    private val temperatura = 0.9801267430382578f

    /** Filas del CSV de un tipo: (entrada, esperado), cada una como lista de números. */
    private fun filas(tipo: String): List<Pair<List<Float>, List<Float>>> {
        val texto = javaClass.classLoader!!.getResource("paridad_python.csv").readText()
        return texto.lines()
            .filter { it.startsWith("$tipo;") }
            .map { linea ->
                val partes = linea.split(";")
                partes[1].split(",").map { it.toFloat() } to partes[2].split(",").map { it.toFloat() }
            }
    }

    @Test
    fun normalizacionDePixelesIgualQuePython() {
        val casos = filas("pixel")
        assertTrue(casos.isNotEmpty())
        for ((rgb, esperado) in casos) {
            val pixel = (0xFF shl 24) or (rgb[0].toInt() shl 16) or (rgb[1].toInt() shl 8) or rgb[2].toInt()
            val obtenido = normalizarPixeles(intArrayOf(pixel), media, desviacion)
            for (c in 0..2) assertEquals(esperado[c], obtenido[c], 1e-5f)
        }
    }

    @Test
    fun softmaxConTemperaturaIgualQuePython() {
        val casos = filas("softmax")
        assertEquals(10, casos.size)
        for ((logits, esperado) in casos) {
            val obtenido = softmaxConTemperatura(logits.toFloatArray(), temperatura)
            for (i in obtenido.indices) assertEquals(esperado[i], obtenido[i], 1e-5f)
        }
    }
}
