// Modo examen (Pro): 20 preguntas con cronómetro. No hay feedback hasta el final;
// al terminar se muestran el puntaje y las respuestas que fallaste.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.Config
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.Modo
import ec.edu.yachaytech.hemolearn.datos.Pregunta
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.Respuesta
import ec.edu.yachaytech.hemolearn.datos.RespuestaIncorrecta
import ec.edu.yachaytech.hemolearn.datos.ResultadoQuiz
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PantallaExamen(
    preguntas: List<Pregunta>,
    contenido: ContenidoEducativo,
    progresoDao: ProgresoDao,
    alRepetir: () -> Unit,
    alVolver: () -> Unit,
) {
    val segundosTotales = Config.MINUTOS_EXAMEN * 60
    var numero by remember { mutableIntStateOf(0) }
    val elegidas = remember { mutableStateListOf<String?>().apply { repeat(preguntas.size) { add(null) } } }
    var segundosRestantes by remember { mutableIntStateOf(segundosTotales) }
    var terminado by remember { mutableStateOf(false) }
    val corrutinas = rememberCoroutineScope()
    val context = LocalContext.current

    /** Cuenta las respuestas correctas (se calcula al momento, con las respuestas actuales). */
    fun contarAciertos(): Int = preguntas.indices.count { elegidas[it] == preguntas[it].imagen.clase }

    /** Termina el examen y guarda todo en la base de datos. */
    fun terminar() {
        if (terminado) return
        terminado = true
        val ahora = System.currentTimeMillis()
        val aciertos = contarAciertos()
        corrutinas.launch {
            preguntas.forEachIndexed { i, pregunta ->
                val elegida = elegidas[i] ?: return@forEachIndexed      // las que quedaron sin responder no se guardan
                val correcta = pregunta.imagen.clase
                progresoDao.guardarRespuesta(Respuesta(fecha = ahora, clase = correcta, acerto = elegida == correcta))
                progresoDao.borrarErroresDeImagen(pregunta.imagen.ruta)
                if (elegida != correcta) {
                    progresoDao.guardarError(RespuestaIncorrecta(fecha = ahora, rutaImagen = pregunta.imagen.ruta, claseCorrecta = correcta, claseElegida = elegida))
                }
            }
            progresoDao.guardarResultado(ResultadoQuiz(fecha = ahora, aciertos = aciertos, total = preguntas.size, modo = Modo.EXAMEN))
        }
    }

    // Cronómetro: resta un segundo cada segundo; si llega a 0, el examen termina solo
    LaunchedEffect(Unit) {
        while (segundosRestantes > 0 && !terminado) {
            delay(1000)
            segundosRestantes--
        }
        terminar()
    }

    PantallaBase(titulo = stringResource(R.string.menu_examen), alVolver = alVolver) { margenes ->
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
                val usados = segundosTotales - segundosRestantes
                val aciertos = contarAciertos()
                val textoCompartir = stringResource(R.string.compartir_examen, aciertos, preguntas.size)
                ResultadoFinal(
                    aciertos = aciertos,
                    total = preguntas.size,
                    detalle = stringResource(R.string.examen_tiempo_usado, formatoTiempo(usados)),
                    alCompartir = { compartirTexto(context, textoCompartir) },
                    alRepetir = alRepetir,
                    textoRepetir = stringResource(R.string.examen_otro),
                    alVolver = alVolver,
                )
                RevisionExamen(preguntas, elegidas, contenido)
                return@Column
            }

            val pregunta = preguntas[numero]

            // Cronómetro y avance
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.quiz_pregunta, numero + 1, preguntas.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(Iconos.Cronometro, contentDescription = stringResource(R.string.examen_tiempo_restante), tint = if (segundosRestantes < 60) RojoError else Morado,
                    modifier = Modifier.size(20.dp))
                Text(" ${formatoTiempo(segundosRestantes)}", style = MaterialTheme.typography.titleMedium,
                    color = if (segundosRestantes < 60) RojoError else Morado)
            }
            BarraProgreso(elegidas.count { it != null }.toFloat() / preguntas.size)

            ImagenDeCelula(pregunta.imagen.ruta, Modifier.size(220.dp))
            Text(stringResource(R.string.que_leucocito), style = MaterialTheme.typography.titleLarge)

            // En el examen se puede cambiar la respuesta; no se dice si es correcta hasta el final
            for (clase in pregunta.opciones) {
                val estado = if (elegidas[numero] == clase) EstadoOpcion.SELECCIONADA else EstadoOpcion.NORMAL
                OpcionRespuesta(contenido.celula(clase).nombre, clase, estado) { elegidas[numero] = clase }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { numero-- }, enabled = numero > 0, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)) { Text(stringResource(R.string.anterior)) }
                if (numero < preguntas.size - 1) {
                    Button(onClick = { numero++ }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                        Text(stringResource(R.string.siguiente))
                    }
                } else {
                    Button(onClick = { terminar() }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                        Text(stringResource(R.string.examen_terminar))
                    }
                }
            }
            val sinResponder = elegidas.count { it == null }
            if (sinResponder > 0) {
                Text(stringResource(R.string.examen_faltan, sinResponder),
                    style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
        }
    }
}

/** Lista de las preguntas falladas o sin responder, con la respuesta correcta. */
@Composable
private fun RevisionExamen(preguntas: List<Pregunta>, elegidas: List<String?>, contenido: ContenidoEducativo) {
    val falladas = preguntas.indices.filter { elegidas[it] != preguntas[it].imagen.clase }
    if (falladas.isEmpty()) return
    Text(stringResource(R.string.examen_revisa), style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    Text(stringResource(R.string.examen_revisa_nota), style = MaterialTheme.typography.bodySmall,
        color = TextoSuave, modifier = Modifier.fillMaxWidth())
    for (i in falladas) {
        val elegida = elegidas[i]
        val correcta = contenido.celula(preguntas[i].imagen.clase)
        Tarjeta(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ImagenDeCelula(preguntas[i].imagen.ruta, Modifier.size(84.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.examen_pregunta_n, i + 1), style = MaterialTheme.typography.labelLarge, color = TextoSuave)
                    Text(if (elegida == null) stringResource(R.string.examen_sin_responder) else stringResource(R.string.respondiste, contenido.celula(elegida).nombre), color = RojoError)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PuntoDeColor(correcta.clase)
                        Text(stringResource(R.string.era, correcta.nombre), style = MaterialTheme.typography.titleMedium, color = VerdeAcierto)
                    }
                }
            }
        }
    }
}

/** 125 segundos → "02:05". */
private fun formatoTiempo(segundos: Int): String = "%02d:%02d".format(segundos / 60, segundos % 60)
