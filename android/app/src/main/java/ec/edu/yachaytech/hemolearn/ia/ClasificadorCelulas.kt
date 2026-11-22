// Clasificador de leucocitos con TensorFlow Lite (LiteRT), cargado igual que en el lab15.
// Entrada: imagen de 224×224 normalizada (NHWC). Salida: 5 logits → softmax(logits / T).
package ec.edu.yachaytech.hemolearn.ia

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/** Resultado de la IA para una imagen. */
data class Prediccion(
    val clase: String,                  // clase más probable ("neutrophil")
    val confianza: Float,               // su probabilidad (0 a 1)
    val probabilidades: FloatArray,     // probabilidad de cada clase...
    val clases: List<String>,           // ...en este orden (el de labels.json)
    val revisionManual: Boolean,        // true si confianza < umbral (0.65): la IA no está segura
)

class ClasificadorCelulas(context: Context) {
    companion object {
        const val LADO = 224            // el modelo espera imágenes de 224 × 224
        const val CANALES = 3           // R, G, B
        const val BYTES_POR_FLOAT = 4   // un float32 ocupa 4 bytes
    }

    // Clases en el orden de labels.json (el modelo depende de ese orden)
    val clases: List<String>
    private val media: FloatArray
    private val desviacion: FloatArray
    private val temperatura: Float
    private val umbral: Float
    private val interprete: Interpreter

    init {
        // 1) Ajustes del preprocesado, los mismos que usa Python (preprocessing.json)
        val pre = JSONObject(leerTexto(context, "preprocessing.json"))
        media = pre.getJSONArray("mean").aFloats()
        desviacion = pre.getJSONArray("std").aFloats()
        temperatura = pre.getDouble("temperature").toFloat()
        umbral = pre.getDouble("umbral_revision_manual").toFloat()

        // 2) Clases y modelo (se cargan una sola vez)
        clases = JSONArray(leerTexto(context, "labels.json")).let { lista -> List(lista.length()) { lista.getString(it) } }
        interprete = Interpreter(cargarModelo(context))
    }

    /** Abre model.tflite de assets como MappedByteBuffer (por eso no debe ir comprimido en el APK). */
    private fun cargarModelo(context: Context): MappedByteBuffer {
        val descriptor = context.assets.openFd("model.tflite")
        FileInputStream(descriptor.fileDescriptor).use { entrada ->
            return entrada.channel.map(FileChannel.MapMode.READ_ONLY, descriptor.startOffset, descriptor.declaredLength)
        }
    }

    /**
     * Logits del modelo para una imagen. Si no mide 224×224, se redimensiona (bilineal, sin recorte).
     * @Synchronized: el intérprete no se puede usar desde dos hilos a la vez.
     */
    @Synchronized
    fun logits(imagen: Bitmap): FloatArray {
        // 1) Preprocesado → ByteBuffer float32 [1, 224, 224, 3]
        val argb = if (imagen.config == Bitmap.Config.ARGB_8888) imagen else imagen.copy(Bitmap.Config.ARGB_8888, false)
        val cuadrada = if (argb.width == LADO && argb.height == LADO) argb else Bitmap.createScaledBitmap(argb, LADO, LADO, true)
        val pixeles = IntArray(LADO * LADO)
        cuadrada.getPixels(pixeles, 0, LADO, 0, 0, LADO, LADO)

        val entrada = ByteBuffer.allocateDirect(LADO * LADO * CANALES * BYTES_POR_FLOAT).order(ByteOrder.nativeOrder())
        for (valor in normalizarPixeles(pixeles, media, desviacion)) entrada.putFloat(valor)
        entrada.rewind()   // volver al inicio para que el intérprete lea todo

        // 2) Salida: float32 [1, 5] (logits, sin softmax)
        val salida = Array(1) { FloatArray(clases.size) }
        interprete.run(entrada, salida)
        return salida[0]
    }

    /** Clasifica una imagen: clase, confianza y si debe ir a revisión manual. */
    fun clasificar(imagen: Bitmap): Prediccion {
        val probabilidades = softmaxConTemperatura(logits(imagen), temperatura)
        val mejor = probabilidades.indices.maxBy { probabilidades[it] }
        return Prediccion(clases[mejor], probabilidades[mejor], probabilidades, clases, probabilidades[mejor] < umbral)
    }

    /** Libera la memoria del intérprete. */
    fun cerrar() = interprete.close()

    private fun leerTexto(context: Context, archivo: String) =
        context.assets.open(archivo).bufferedReader().use { it.readText() }

    private fun JSONArray.aFloats() = FloatArray(length()) { getDouble(it).toFloat() }
}
