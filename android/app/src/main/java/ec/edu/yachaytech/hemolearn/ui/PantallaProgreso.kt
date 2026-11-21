// Mi progreso: resumen de puntajes guardados con Room y lista de preguntas falladas para repasar.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.RespuestaIncorrecta
import ec.edu.yachaytech.hemolearn.datos.ResultadoQuiz
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PantallaProgreso(
    contenido: ContenidoEducativo,
    progresoDao: ProgresoDao,
    alRepasarErrores: (List<RespuestaIncorrecta>) -> Unit,
    alVolver: () -> Unit,
) {
    // collectAsState: la pantalla se actualiza sola cuando cambian los datos en Room
    val resultados by remember { progresoDao.resultados() }.collectAsState(initial = emptyList())
    val errores by remember { progresoDao.errores() }.collectAsState(initial = emptyList())

    PantallaBase(titulo = "Mi progreso", alVolver = alVolver) { margenes ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize().padding(margenes),
        ) {
            item { Resumen(resultados) }

            if (resultados.isNotEmpty()) {
                item { Text("Últimos quizzes", style = MaterialTheme.typography.titleMedium) }
                items(resultados.take(10)) { resultado ->
                    Text("${formatearFecha(resultado.fecha)}  —  ${resultado.aciertos} de ${resultado.total}")
                }
            }

            item {
                Text("Preguntas para repasar (${errores.size})", style = MaterialTheme.typography.titleMedium)
                if (errores.isEmpty()) {
                    Text("No tienes errores pendientes. Cuando falles una pregunta aparecerá aquí.")
                } else {
                    Text("Si aciertas una de estas imágenes en un quiz o repaso, sale de la lista.")
                    Button(onClick = { alRepasarErrores(errores) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Repasar mis errores")
                    }
                }
            }

            items(errores) { error -> TarjetaError(error, contenido) }
        }
    }
}

/** Resumen general: cuántos quizzes hizo, promedio y mejor puntaje. */
@Composable
private fun Resumen(resultados: List<ResultadoQuiz>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (resultados.isEmpty()) {
                Text("Aún no has hecho ningún quiz.", style = MaterialTheme.typography.bodyLarge)
            } else {
                val totalAciertos = resultados.sumOf { it.aciertos }
                val totalPreguntas = resultados.sumOf { it.total }
                val porcentaje = 100 * totalAciertos / totalPreguntas
                val mejor = resultados.maxBy { it.aciertos }
                Text("Quizzes realizados: ${resultados.size}", style = MaterialTheme.typography.bodyLarge)
                Text("Aciertos en total: $totalAciertos de $totalPreguntas ($porcentaje %)", style = MaterialTheme.typography.bodyLarge)
                Text("Mejor puntaje: ${mejor.aciertos} de ${mejor.total}", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Una pregunta fallada: la imagen, qué respondió, qué era y la explicación. */
@Composable
private fun TarjetaError(error: RespuestaIncorrecta, contenido: ContenidoEducativo) {
    val correcta = contenido.celula(error.claseCorrecta)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImagenDeCelula(error.rutaImagen, Modifier.size(110.dp))
                Column {
                    Text("Respondiste: ${contenido.celula(error.claseElegida).nombre}", color = RojoError)
                    Text("Era: ${correcta.nombre}", color = VerdeAcierto, style = MaterialTheme.typography.titleMedium)
                    Text(formatearFecha(error.fecha), style = MaterialTheme.typography.bodySmall)
                }
            }
            TextoConFormato(correcta.feedbackFallo)
        }
    }
}

/** Convierte la fecha guardada (milisegundos) en texto, por ejemplo "21/11/2026 15:30". */
private fun formatearFecha(milisegundos: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(milisegundos))
