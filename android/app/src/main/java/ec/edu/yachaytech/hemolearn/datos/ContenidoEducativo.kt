// Lee el contenido educativo (fichas, feedback, referencias) desde assets/contenido_educativo.json
// (o contenido_educativo_en.json si el celular está en inglés). Esos JSON se generan desde
// docs/contenido_educativo.md y docs/contenido_educativo_en.md con scripts/generar_assets_app.py.
package ec.edu.yachaytech.hemolearn.datos

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Un dato de la ficha de una célula, por ejemplo campo = "Núcleo" y su texto. */
data class Caracteristica(val campo: String, val texto: String)

/** Ficha educativa de un tipo de leucocito. */
data class Celula(
    val clase: String,                       // nombre en inglés, igual que en labels.json ("neutrophil")
    val nombre: String,                      // nombre en español ("Neutrófilo")
    val caracteristicas: List<Caracteristica>,
    val feedbackAcierto: String,             // texto cuando el estudiante acierta
    val feedbackFallo: String,               // texto cuando el estudiante se equivoca
)

/** Una referencia bibliográfica, por ejemplo id = "R1". */
data class Referencia(val id: String, val texto: String)

/** Todo el contenido educativo de la app. */
data class ContenidoEducativo(
    val introduccion: String,
    val avisos: List<String>,
    val notasGenerales: List<String>,
    val celulas: List<Celula>,
    val datosCuriosos: List<String>,
    val referencias: List<Referencia>,
) {
    /** Nombres en inglés de las 5 clases, por ejemplo "monocyte". */
    val clases: List<String> get() = celulas.map { it.clase }

    /** Devuelve la ficha de una clase, por ejemplo celula("monocyte"). */
    fun celula(clase: String): Celula = celulas.first { it.clase == clase }

    companion object {
        /**
         * Abre el archivo JSON de assets y lo convierte en objetos de Kotlin.
         * Si el celular está en inglés usa la versión en inglés; si no, la de español.
         */
        fun cargar(context: Context): ContenidoEducativo {
            val idioma = context.resources.configuration.locales[0].language
            val archivo = if (idioma == "en") "contenido_educativo_en.json" else "contenido_educativo.json"
            val texto = context.assets.open(archivo).bufferedReader().use { it.readText() }
            val json = JSONObject(texto)

            val celulas = json.getJSONArray("celulas").objetos().map { c ->
                Celula(
                    clase = c.getString("clase"),
                    nombre = c.getString("nombre"),
                    caracteristicas = c.getJSONArray("caracteristicas").objetos().map {
                        Caracteristica(it.getString("campo"), it.getString("texto"))
                    },
                    feedbackAcierto = c.getString("feedback_acierto"),
                    feedbackFallo = c.getString("feedback_fallo"),
                )
            }
            val referencias = json.getJSONArray("referencias").objetos().map {
                Referencia(it.getString("id"), it.getString("texto"))
            }

            return ContenidoEducativo(
                introduccion = json.getString("introduccion"),
                avisos = json.getJSONArray("avisos").textos(),
                notasGenerales = json.getJSONArray("notas_generales").textos(),
                celulas = celulas,
                datosCuriosos = json.getJSONArray("datos_curiosos").textos(),
                referencias = referencias,
            )
        }

        // Funciones de ayuda para recorrer listas de JSON
        private fun JSONArray.textos(): List<String> = List(length()) { getString(it) }
        private fun JSONArray.objetos(): List<JSONObject> = List(length()) { getJSONObject(it) }
    }
}
