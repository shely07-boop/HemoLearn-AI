// Encuesta corta de satisfacción para la prueba piloto. Se guarda en el celular (Room)
// y se puede compartir como texto (CSV). No incluye nombre ni correo.
package ec.edu.yachaytech.hemolearn.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.Config
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.RespuestaEncuesta
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Respuestas posibles de la pregunta 3: se guarda el código y se muestra el texto en el idioma del celular. */
private val OPCIONES_PAGO = listOf("si" to R.string.encuesta_si, "talvez" to R.string.encuesta_talvez, "no" to R.string.encuesta_no)

@Composable
fun PantallaEncuesta(progresoDao: ProgresoDao, alVolver: () -> Unit) {
    val context = LocalContext.current
    val corrutinas = rememberCoroutineScope()
    val encuestas by remember { progresoDao.encuestas() }.collectAsState(initial = emptyList())

    var utilidad by remember { mutableIntStateOf(0) }       // 0 = sin responder
    var facilidad by remember { mutableIntStateOf(0) }
    var pagaria by remember { mutableStateOf("") }          // "si", "talvez" o "no"
    var mejoras by remember { mutableStateOf("") }
    var enviada by remember { mutableStateOf(false) }

    PantallaBase(titulo = stringResource(R.string.encuesta_titulo), alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            if (enviada) {
                // Agradecimiento y opción de compartir
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                    Icon(Iconos.Correcto, contentDescription = null, tint = VerdeAcierto, modifier = Modifier.size(64.dp))
                    Text(stringResource(R.string.encuesta_gracias), style = MaterialTheme.typography.headlineSmall, color = Morado)
                    Text(stringResource(R.string.encuesta_gracias_texto), color = TextoSuave)
                }
                BotonCompartir { compartirTexto(context, encuestasComoCsv(context, encuestas)) }
                OutlinedButton(onClick = alVolver, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text(stringResource(R.string.volver_inicio))
                }
                return@Column
            }

            Tarjeta(color = MoradoClaro, borde = MoradoClaro) {
                Text(stringResource(R.string.encuesta_intro), color = MoradoOscuro, modifier = Modifier.padding(14.dp))
            }

            if (encuestas.isNotEmpty()) {
                Text(pluralStringResource(R.plurals.encuesta_ya_respondiste, encuestas.size, encuestas.size), color = TextoSuave)
                BotonCompartir { compartirTexto(context, encuestasComoCsv(context, encuestas)) }
            }

            PreguntaEscala(stringResource(R.string.encuesta_p1), stringResource(R.string.encuesta_p1_min),
                stringResource(R.string.encuesta_p1_max), utilidad) { utilidad = it }
            PreguntaEscala(stringResource(R.string.encuesta_p2), stringResource(R.string.encuesta_p2_min),
                stringResource(R.string.encuesta_p2_max), facilidad) { facilidad = it }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.encuesta_p3, Config.PRECIO_PRO), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((codigo, texto) in OPCIONES_PAGO) {
                        FilterChip(selected = pagaria == codigo, onClick = { pagaria = codigo }, label = { Text(stringResource(texto)) })
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.encuesta_p4), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = mejoras,
                    onValueChange = { mejoras = it },
                    placeholder = { Text(stringResource(R.string.encuesta_p4_ayuda)) },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                enabled = utilidad > 0 && facilidad > 0 && pagaria.isNotEmpty(),
                onClick = {
                    val respuesta = RespuestaEncuesta(fecha = System.currentTimeMillis(), utilidad = utilidad,
                        facilidad = facilidad, pagaria = pagaria, mejoras = mejoras.trim())
                    corrutinas.launch {
                        progresoDao.guardarEncuesta(respuesta)
                        enviada = true
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(stringResource(R.string.encuesta_guardar)) }
        }
    }
}

/** Pregunta con una escala del 1 al 5 (círculos que se pueden tocar). */
@Composable
private fun PreguntaEscala(pregunta: String, textoMinimo: String, textoMaximo: String, valor: Int, alElegir: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(pregunta, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            for (n in 1..5) {
                val elegido = n == valor
                Surface(
                    onClick = { alElegir(n) },
                    shape = CircleShape,
                    color = if (elegido) Morado else Color.White,
                    border = BorderStroke(2.dp, if (elegido) Morado else Borde),
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("$n", style = MaterialTheme.typography.titleMedium, color = if (elegido) Color.White else TextoPrincipal)
                    }
                }
            }
        }
        Row {
            Text(textoMinimo, style = MaterialTheme.typography.bodySmall, color = TextoSuave, modifier = Modifier.weight(1f))
            Text(textoMaximo, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}

@Composable
private fun BotonCompartir(alPulsar: () -> Unit) {
    Button(onClick = alPulsar, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
        Icon(Iconos.Compartir, contentDescription = null, modifier = Modifier.size(18.dp))
        Text("  " + stringResource(R.string.encuesta_compartir))
    }
}

/** Convierte las encuestas guardadas en texto CSV (se puede pegar en Excel o Google Sheets). */
private fun encuestasComoCsv(context: Context, encuestas: List<RespuestaEncuesta>): String {
    val formato = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    val filas = encuestas.joinToString("\n") { e ->
        val pago = OPCIONES_PAGO.firstOrNull { it.first == e.pagaria }?.let { context.getString(it.second) } ?: e.pagaria
        val mejoras = e.mejoras.replace("\"", "\"\"").replace("\n", " ")   // las comillas se duplican en CSV
        "${formato.format(Date(e.fecha))},${e.utilidad},${e.facilidad},$pago,\"$mejoras\""
    }
    return context.getString(R.string.encuesta_csv_titulo) + "\n" + context.getString(R.string.encuesta_csv_columnas) + "\n" + filas
}
