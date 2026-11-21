// Quiz: muestra una imagen y 5 opciones. Al responder da feedback inmediato con el texto
// del contenido educativo y guarda el progreso (puntaje y errores) en la base de datos.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.Pregunta
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.RespuestaIncorrecta
import ec.edu.yachaytech.hemolearn.datos.ResultadoQuiz
import kotlinx.coroutines.launch

/**
 * @param esRepaso true si el quiz es para repasar errores (su puntaje no se guarda en "Mi progreso").
 * @param alRepetir crea un quiz nuevo (o null si no se ofrece esa opción).
 */
@Composable
fun PantallaQuiz(
    preguntas: List<Pregunta>,
    contenido: ContenidoEducativo,
    progresoDao: ProgresoDao,
    esRepaso: Boolean,
    alRepetir: (() -> Unit)?,
    alVolver: () -> Unit,
) {
    var numero by remember { mutableIntStateOf(0) }               // pregunta actual (desde 0)
    var elegida by remember { mutableStateOf<String?>(null) }     // opción elegida (null = sin responder)
    var aciertos by remember { mutableIntStateOf(0) }
    var terminado by remember { mutableStateOf(false) }
    val corrutinas = rememberCoroutineScope()                     // para guardar en la base de datos

    val titulo = if (esRepaso) "Repaso de errores" else "Quiz"

    PantallaBase(titulo = titulo, alVolver = alVolver) { margenes ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            if (terminado) {
                ResultadoFinal(aciertos, preguntas.size, alRepetir, alVolver)
                return@Column
            }

            val pregunta = preguntas[numero]
            val correcta = pregunta.imagen.clase

            /** Se ejecuta cuando el estudiante toca una opción. */
            fun responder(clase: String) {
                elegida = clase
                val acerto = clase == correcta
                if (acerto) aciertos++
                corrutinas.launch {
                    // Si acierta, la imagen sale de "errores para repasar"; si falla, se guarda (sin duplicarla).
                    progresoDao.borrarErroresDeImagen(pregunta.imagen.ruta)
                    if (!acerto) {
                        progresoDao.guardarError(
                            RespuestaIncorrecta(
                                fecha = System.currentTimeMillis(),
                                rutaImagen = pregunta.imagen.ruta,
                                claseCorrecta = correcta,
                                claseElegida = clase,
                            )
                        )
                    }
                }
            }

            /** Pasa a la siguiente pregunta o termina el quiz (y guarda el puntaje). */
            fun siguiente() {
                if (numero < preguntas.size - 1) {
                    numero++
                    elegida = null
                } else {
                    terminado = true
                    if (!esRepaso) {
                        val resultado = ResultadoQuiz(fecha = System.currentTimeMillis(), aciertos = aciertos, total = preguntas.size)
                        corrutinas.launch { progresoDao.guardarResultado(resultado) }
                    }
                }
            }

            Text("Pregunta ${numero + 1} de ${preguntas.size}", style = MaterialTheme.typography.titleMedium)
            ImagenDeCelula(pregunta.imagen.ruta, Modifier.size(240.dp))
            Text("¿Qué leucocito es?", style = MaterialTheme.typography.titleLarge)

            // Las 5 opciones. Después de responder: verde = correcta, rojo = la elegida si estaba mal.
            for (clase in pregunta.opciones) {
                val colorFondo = when {
                    elegida == null -> MaterialTheme.colorScheme.primary
                    clase == correcta -> VerdeAcierto
                    clase == elegida -> RojoError
                    else -> Color.Gray
                }
                Button(
                    onClick = { if (elegida == null) responder(clase) },
                    colors = ButtonDefaults.buttonColors(containerColor = colorFondo),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(contenido.celula(clase).nombre, style = MaterialTheme.typography.titleMedium)
                }
            }

            // Feedback instantáneo con el texto del contenido educativo
            val respuesta = elegida
            if (respuesta != null) {
                val acerto = respuesta == correcta
                val celulaCorrecta = contenido.celula(correcta)
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (acerto) VerdeAciertoClaro else RojoErrorClaro),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (acerto) "✔ Correcto" else "✘ Incorrecto",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (acerto) VerdeAcierto else RojoError,
                        )
                        if (!acerto) {
                            Text("Respondiste: ${contenido.celula(respuesta).nombre}")
                        }
                        TextoConFormato(if (acerto) celulaCorrecta.feedbackAcierto else celulaCorrecta.feedbackFallo)
                    }
                }
                Button(onClick = { siguiente() }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (numero < preguntas.size - 1) "Siguiente pregunta" else "Ver resultado")
                }
            }
        }
    }
}

/** Pantalla final del quiz con el puntaje. */
@Composable
private fun ResultadoFinal(aciertos: Int, total: Int, alRepetir: (() -> Unit)?, alVolver: () -> Unit) {
    val mensaje = when {
        aciertos == total -> "¡Perfecto! Reconociste todas las células."
        aciertos >= total / 2 + 1 -> "¡Buen trabajo! Repasa las que fallaste en \"Mi progreso\"."
        else -> "Sigue practicando: las flashcards te ayudarán a reconocer cada célula."
    }
    Text("Resultado", style = MaterialTheme.typography.headlineMedium)
    Text("$aciertos de $total", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
    Text(mensaje, style = MaterialTheme.typography.bodyLarge)
    if (alRepetir != null) {
        Button(onClick = alRepetir, modifier = Modifier.fillMaxWidth()) { Text("Hacer otro quiz") }
    }
    OutlinedButton(onClick = alVolver, modifier = Modifier.fillMaxWidth()) { Text("Volver al inicio") }
}
