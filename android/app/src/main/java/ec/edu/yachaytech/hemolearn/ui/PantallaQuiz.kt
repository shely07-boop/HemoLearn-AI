// Quiz: muestra una imagen y 5 opciones. Al responder da feedback inmediato con el texto
// del contenido educativo y guarda el progreso (respuestas, errores y puntaje) en la base de datos.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.Modo
import ec.edu.yachaytech.hemolearn.datos.Pregunta
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.Respuesta
import ec.edu.yachaytech.hemolearn.datos.RespuestaIncorrecta
import ec.edu.yachaytech.hemolearn.datos.ResultadoQuiz
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import kotlinx.coroutines.launch

/**
 * @param esRepaso true si el quiz es para repasar errores (no cuenta para el límite diario ni el promedio).
 * @param alRepetir crea un quiz nuevo (o null si no se ofrece esa opción).
 * @param alNecesitaPro abre la tienda si alguien sin Pro pulsa "Pregúntale a la IA".
 */
@Composable
fun PantallaQuiz(
    preguntas: List<Pregunta>,
    contenido: ContenidoEducativo,
    progresoDao: ProgresoDao,
    clasificador: ClasificadorCelulas,
    esPro: Boolean,
    esRepaso: Boolean,
    alRepetir: (() -> Unit)?,
    alNecesitaPro: () -> Unit,
    alVolver: () -> Unit,
) {
    var numero by remember { mutableIntStateOf(0) }               // pregunta actual (desde 0)
    var elegida by remember { mutableStateOf<String?>(null) }     // opción elegida (null = sin responder)
    var aciertos by remember { mutableIntStateOf(0) }
    var terminado by remember { mutableStateOf(false) }
    val corrutinas = rememberCoroutineScope()                     // para guardar en la base de datos
    val context = LocalContext.current

    PantallaBase(titulo = stringResource(if (esRepaso) R.string.quiz_repaso_titulo else R.string.quiz_titulo), alVolver = alVolver) { margenes ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            if (terminado) {
                val textoCompartir = stringResource(R.string.compartir_quiz, aciertos, preguntas.size)
                ResultadoFinal(
                    aciertos = aciertos,
                    total = preguntas.size,
                    alCompartir = { compartirTexto(context, textoCompartir) },
                    alRepetir = alRepetir,
                    alVolver = alVolver,
                )
                return@Column
            }

            val pregunta = preguntas[numero]
            val correcta = pregunta.imagen.clase

            /** Se ejecuta cuando el estudiante toca una opción. */
            fun responder(clase: String) {
                elegida = clase
                val acerto = clase == correcta
                if (acerto) aciertos++
                val ahora = System.currentTimeMillis()
                corrutinas.launch {
                    progresoDao.guardarRespuesta(Respuesta(fecha = ahora, clase = correcta, acerto = acerto))
                    // Si acierta, la imagen sale de "errores para repasar"; si falla, se guarda (sin duplicarla).
                    progresoDao.borrarErroresDeImagen(pregunta.imagen.ruta)
                    if (!acerto) {
                        progresoDao.guardarError(RespuestaIncorrecta(fecha = ahora, rutaImagen = pregunta.imagen.ruta, claseCorrecta = correcta, claseElegida = clase))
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
                    val resultado = ResultadoQuiz(
                        fecha = System.currentTimeMillis(), aciertos = aciertos, total = preguntas.size,
                        modo = if (esRepaso) Modo.REPASO else Modo.QUIZ,
                    )
                    corrutinas.launch { progresoDao.guardarResultado(resultado) }
                }
            }

            // Progreso y puntaje en vivo
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.quiz_pregunta, numero + 1, preguntas.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Etiqueta(stringResource(R.string.quiz_puntaje, aciertos), Morado)
            }
            BarraProgreso((numero + if (elegida != null) 1f else 0f) / preguntas.size)

            ImagenDeCelula(pregunta.imagen.ruta, Modifier.size(220.dp))
            Text(stringResource(R.string.que_leucocito), style = MaterialTheme.typography.titleLarge)

            // Las 5 opciones. Después de responder: verde = correcta, rojo = la elegida si estaba mal.
            for (clase in pregunta.opciones) {
                val estado = when {
                    elegida == null -> EstadoOpcion.NORMAL
                    clase == correcta -> EstadoOpcion.CORRECTA
                    clase == elegida -> EstadoOpcion.INCORRECTA
                    else -> EstadoOpcion.APAGADA
                }
                OpcionRespuesta(contenido.celula(clase).nombre, clase, estado) { if (elegida == null) responder(clase) }
            }

            // Feedback instantáneo con el texto del contenido educativo
            val respuesta = elegida
            if (respuesta != null) {
                val acerto = respuesta == correcta
                val celulaCorrecta = contenido.celula(correcta)
                Tarjeta(Modifier.fillMaxWidth(), color = if (acerto) VerdeAciertoClaro else RojoErrorClaro, borde = Color.Transparent) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (acerto) Iconos.Correcto else Iconos.Incorrecto, contentDescription = null,
                                tint = if (acerto) VerdeAcierto else RojoError)
                            Text(if (acerto) stringResource(R.string.quiz_correcto) else stringResource(R.string.quiz_incorrecto, celulaCorrecta.nombre),
                                style = MaterialTheme.typography.titleMedium, color = if (acerto) VerdeAcierto else RojoError)
                        }
                        TextoConFormato(if (acerto) celulaCorrecta.feedbackAcierto else celulaCorrecta.feedbackFallo)
                    }
                }
                // La IA solo se puede consultar después de responder (para no dar la respuesta antes)
                PreguntarALaIA(pregunta.imagen.ruta, correcta, contenido, clasificador, esPro, alNecesitaPro)
                Button(onClick = { siguiente() }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text(stringResource(if (numero < preguntas.size - 1) R.string.quiz_siguiente else R.string.quiz_ver_resultado))
                }
            }
        }
    }
}

/** Cómo se ve una opción: sin responder, correcta, incorrecta, apagada o seleccionada (examen). */
enum class EstadoOpcion { NORMAL, CORRECTA, INCORRECTA, APAGADA, SELECCIONADA }

/** Una opción de respuesta con borde; se pinta de verde o rojo al responder. */
@Composable
fun OpcionRespuesta(texto: String, clase: String, estado: EstadoOpcion, alPulsar: () -> Unit) {
    val (borde, fondo) = when (estado) {
        EstadoOpcion.NORMAL -> Borde to Color.White
        EstadoOpcion.CORRECTA -> VerdeAcierto to VerdeAciertoClaro
        EstadoOpcion.INCORRECTA -> RojoError to RojoErrorClaro
        EstadoOpcion.APAGADA -> Borde to Color.White.copy(alpha = 0.6f)
        EstadoOpcion.SELECCIONADA -> Morado to MoradoClaro
    }
    Surface(
        onClick = alPulsar,
        shape = RoundedCornerShape(14.dp),
        color = fondo,
        border = BorderStroke(2.dp, borde),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
            PuntoDeColor(clase)
            Text(
                texto,
                style = MaterialTheme.typography.titleMedium,
                color = if (estado == EstadoOpcion.APAGADA) TextoSuave else TextoPrincipal,
                modifier = Modifier.weight(1f),
            )
            when (estado) {
                EstadoOpcion.CORRECTA -> Icon(Iconos.Correcto, contentDescription = stringResource(R.string.quiz_correcta), tint = VerdeAcierto)
                EstadoOpcion.INCORRECTA -> Icon(Iconos.Incorrecto, contentDescription = stringResource(R.string.quiz_incorrecta), tint = RojoError)
                else -> {}
            }
        }
    }
}

/** Pantalla final (quiz y examen): puntaje en un círculo, mensaje motivador y botones. */
@Composable
fun ResultadoFinal(
    aciertos: Int,
    total: Int,
    alCompartir: () -> Unit,
    alRepetir: (() -> Unit)?,
    alVolver: () -> Unit,
    detalle: String? = null,
    textoRepetir: String = stringResource(R.string.quiz_otro),
) {
    val fraccion = aciertos.toFloat() / total
    val mensaje = stringResource(
        when {
            aciertos == total -> R.string.resultado_perfecto
            fraccion >= 0.8f -> R.string.resultado_excelente
            fraccion >= 0.6f -> R.string.resultado_bien
            else -> R.string.resultado_sigue
        }
    )
    val color = if (fraccion >= 0.6f) VerdeAcierto else RojoSuave

    Text(stringResource(R.string.resultado_titulo), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
        CircularProgressIndicator(
            progress = { fraccion },
            color = color,
            trackColor = MoradoClaro,
            strokeWidth = 12.dp,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            modifier = Modifier.size(170.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$aciertos/$total", style = MaterialTheme.typography.displaySmall, color = Morado)
            Text("${(fraccion * 100).toInt()} %", style = MaterialTheme.typography.titleMedium, color = TextoSuave)
        }
    }
    Text(mensaje, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodyMedium, color = TextoSuave)

    Button(onClick = alCompartir, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
        Icon(Iconos.Compartir, contentDescription = null, modifier = Modifier.size(18.dp))
        Text("  " + stringResource(R.string.resultado_compartir))
    }
    if (alRepetir != null) {
        OutlinedButton(onClick = alRepetir, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text(textoRepetir)
        }
    }
    OutlinedButton(onClick = alVolver, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
        Text(stringResource(R.string.volver_inicio))
    }
}
