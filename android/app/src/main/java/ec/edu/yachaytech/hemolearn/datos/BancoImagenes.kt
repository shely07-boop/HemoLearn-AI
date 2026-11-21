// Banco de imágenes de células guardado en assets/imagenes/<clase>/ y creación de quizzes.
package ec.edu.yachaytech.hemolearn.datos

import android.content.Context

/** Una imagen del banco: su ruta dentro de assets y la clase correcta (etiqueta del experto). */
data class ImagenCelula(val ruta: String, val clase: String)

/** Una pregunta del quiz: una imagen y las 5 opciones de respuesta (en orden aleatorio). */
data class Pregunta(val imagen: ImagenCelula, val opciones: List<String>)

object BancoImagenes {

    /** Busca todas las imágenes de todas las clases dentro de assets/imagenes/. */
    fun cargarTodas(context: Context, clases: List<String>): List<ImagenCelula> =
        clases.flatMap { clase ->
            val archivos = context.assets.list("imagenes/$clase").orEmpty().sorted()
            archivos.map { archivo -> ImagenCelula("imagenes/$clase/$archivo", clase) }
        }

    /** Crea un quiz (o examen) con [cantidad] imágenes distintas elegidas al azar. */
    fun crearQuiz(imagenes: List<ImagenCelula>, clases: List<String>, cantidad: Int = 5): List<Pregunta> =
        imagenes.shuffled().take(cantidad).map { Pregunta(it, clases.shuffled()) }

    /** Crea un quiz de repaso con las imágenes en las que el estudiante se equivocó. */
    fun crearRepaso(errores: List<RespuestaIncorrecta>, clases: List<String>, cantidad: Int = 5): List<Pregunta> =
        errores.shuffled().take(cantidad).map {
            Pregunta(ImagenCelula(it.rutaImagen, it.claseCorrecta), clases.shuffled())
        }
}
