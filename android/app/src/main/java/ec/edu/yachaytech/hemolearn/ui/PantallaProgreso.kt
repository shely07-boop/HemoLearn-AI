// Mi progreso: resumen, gráfico de aciertos por tipo de célula, últimos quizzes y errores para repasar.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.AciertosClase
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.Estadisticas
import ec.edu.yachaytech.hemolearn.datos.Modo
import ec.edu.yachaytech.hemolearn.datos.RespuestaIncorrecta
import ec.edu.yachaytech.hemolearn.datos.ResultadoQuiz
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PantallaProgreso(
    contenido: ContenidoEducativo,
    estadisticas: Estadisticas,
    resultados: List<ResultadoQuiz>,
    errores: List<RespuestaIncorrecta>,
    alRepasarErrores: (List<RespuestaIncorrecta>) -> Unit,
    alHacerQuiz: () -> Unit,
    alVolver: () -> Unit,
) {
    PantallaBase(titulo = stringResource(R.string.progreso_titulo), alVolver = alVolver) { margenes ->
        // Si todavía no hay nada, se muestra una ilustración y un botón para empezar
        if (resultados.isEmpty() && errores.isEmpty()) {
            ProgresoVacio(Modifier.padding(margenes), alHacerQuiz)
            return@PantallaBase
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize().padding(margenes),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Dato(Iconos.Examen, "${estadisticas.quizzes}", stringResource(R.string.dato_quizzes), Modifier.weight(1f))
                    Dato(Iconos.Correcto, "${estadisticas.porcentaje} %", stringResource(R.string.dato_aciertos), Modifier.weight(1f))
                    Dato(Iconos.Fuego, "${estadisticas.racha}", stringResource(R.string.dato_racha), Modifier.weight(1f))
                }
            }

            item { GraficoPorClase(estadisticas.porClase, contenido) }

            val ultimos = resultados.take(5)
            if (ultimos.isNotEmpty()) {
                item { Text(stringResource(R.string.progreso_ultimos), style = MaterialTheme.typography.titleMedium) }
                item {
                    Tarjeta(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in ultimos) {
                                Row {
                                    Text(stringResource(nombreModo(r.modo)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(80.dp))
                                    Text(formatearFecha(r.fecha), style = MaterialTheme.typography.bodyMedium, color = TextoSuave, modifier = Modifier.weight(1f))
                                    Text("${r.aciertos}/${r.total}", style = MaterialTheme.typography.titleMedium, color = Morado)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.progreso_repasar, errores.size), style = MaterialTheme.typography.titleMedium)
                    if (errores.isEmpty()) {
                        Text(stringResource(R.string.progreso_sin_errores), color = TextoSuave)
                    } else {
                        Text(stringResource(R.string.progreso_errores_nota), color = TextoSuave,
                            style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { alRepasarErrores(errores) }, shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            Icon(Iconos.Repetir, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  " + stringResource(R.string.progreso_repasar_boton))
                        }
                    }
                }
            }

            items(errores) { error -> TarjetaError(error, contenido) }
        }
    }
}

/** Pantalla vacía: ilustración y botón "Haz tu primer quiz". */
@Composable
private fun ProgresoVacio(modifier: Modifier, alHacerQuiz: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize().padding(32.dp),
    ) {
        IlustracionCelulas(Modifier.size(200.dp))
        Text(stringResource(R.string.progreso_vacio_titulo), style = MaterialTheme.typography.headlineSmall, color = Morado)
        Text(
            stringResource(R.string.progreso_vacio_texto),
            textAlign = TextAlign.Center,
            color = TextoSuave,
        )
        Button(onClick = alHacerQuiz, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text(stringResource(R.string.progreso_primer_quiz))
        }
    }
}

/** Un número destacado con su ícono y descripción. */
@Composable
private fun Dato(icono: ImageVector, valor: String, descripcion: String, modifier: Modifier) {
    Tarjeta(modifier) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icono, contentDescription = null, tint = Morado, modifier = Modifier.size(22.dp))
            Text(valor, style = MaterialTheme.typography.titleLarge, color = Morado)
            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}

/** Gráfico de barras: % de aciertos de cada célula, con su color. */
@Composable
private fun GraficoPorClase(porClase: List<AciertosClase>, contenido: ContenidoEducativo) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.progreso_grafico), style = MaterialTheme.typography.titleMedium)
            for (c in porClase) {
                val color = colorDeCelula(c.clase)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PuntoDeColor(c.clase, 10.dp)
                        Text(contenido.celula(c.clase).nombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            if (c.total == 0) stringResource(R.string.sin_datos) else "${c.porcentaje} % (${c.aciertos}/${c.total})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSuave,
                        )
                    }
                    // La barra: fondo claro y, encima, la parte rellena según el porcentaje
                    Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.15f))) {
                        if (c.total > 0) {
                            Box(Modifier.fillMaxWidth(c.porcentaje / 100f).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(color))
                        }
                    }
                }
            }
        }
    }
}

/** Una pregunta fallada: la imagen, qué respondió, qué era y la explicación. */
@Composable
private fun TarjetaError(error: RespuestaIncorrecta, contenido: ContenidoEducativo) {
    val correcta = contenido.celula(error.claseCorrecta)
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImagenDeCelula(error.rutaImagen, Modifier.size(100.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.respondiste, contenido.celula(error.claseElegida).nombre), color = RojoError)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PuntoDeColor(correcta.clase)
                        Text(stringResource(R.string.era, correcta.nombre), color = VerdeAcierto, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(formatearFecha(error.fecha), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }
            TextoConFormato(correcta.feedbackFallo)
        }
    }
}

private fun nombreModo(modo: String): Int = when (modo) {
    Modo.EXAMEN -> R.string.modo_examen
    Modo.REPASO -> R.string.modo_repaso
    else -> R.string.modo_quiz
}

/** Convierte la fecha guardada (milisegundos) en texto, por ejemplo "21/11/2026 15:30". */
private fun formatearFecha(milisegundos: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(milisegundos))
