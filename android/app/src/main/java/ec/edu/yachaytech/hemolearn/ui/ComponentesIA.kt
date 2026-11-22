// Piezas de interfaz de la IA: botón "Pregúntale a la IA" y tarjeta con la predicción.
package ec.edu.yachaytech.hemolearn.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import ec.edu.yachaytech.hemolearn.ia.Prediccion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Lee una imagen del banco (assets) como Bitmap. */
fun leerImagenDeAssets(context: Context, ruta: String): Bitmap =
    context.assets.open(ruta).use { BitmapFactory.decodeStream(it) }

/**
 * Botón "Pregúntale a la IA" para una imagen del banco. Al pulsarlo, el modelo la clasifica y su
 * respuesta aparece en un diálogo, comparada con la etiqueta del experto.
 * Si el plan no es Pro, abre la tienda ([alNecesitaPro]).
 */
@Composable
fun PreguntarALaIA(
    ruta: String,
    claseExperta: String,
    contenido: ContenidoEducativo,
    clasificador: ClasificadorCelulas,
    esPro: Boolean,
    alNecesitaPro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val corrutinas = rememberCoroutineScope()
    var prediccion by remember(ruta) { mutableStateOf<Prediccion?>(null) }
    var pensando by remember(ruta) { mutableStateOf(false) }

    OutlinedButton(
        onClick = {
            if (!esPro) {
                alNecesitaPro()
                return@OutlinedButton
            }
            pensando = true
            corrutinas.launch {
                // El modelo trabaja fuera del hilo principal para que la pantalla no se congele
                prediccion = withContext(Dispatchers.Default) { clasificador.clasificar(leerImagenDeAssets(context, ruta)) }
                pensando = false
            }
        },
        enabled = !pensando,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().height(46.dp),
    ) {
        if (pensando) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(Iconos.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  " + stringResource(R.string.ia_preguntar))
            if (!esPro) {
                Text("  ")
                Etiqueta(stringResource(R.string.etiqueta_pro))
            }
        }
    }

    // Respuesta en un diálogo
    prediccion?.let { resultado ->
        AlertDialog(
            onDismissRequest = { prediccion = null },
            confirmButton = { TextButton(onClick = { prediccion = null }) { Text(stringResource(R.string.cerrar)) } },
            text = { TarjetaPrediccion(resultado, contenido, claseExperta) },
        )
    }
}

/**
 * Tarjeta con la respuesta de la IA: clase y confianza (o "Revisión manual"), barras de
 * probabilidad y el aviso educativo. Si se conoce la etiqueta del experto, dice si coincide.
 */
@Composable
fun TarjetaPrediccion(prediccion: Prediccion, contenido: ContenidoEducativo, claseExperta: String? = null) {
    val nombre = contenido.celula(prediccion.clase).nombre
    val porcentaje = (prediccion.confianza * 100).toInt()
    Tarjeta(Modifier.fillMaxWidth(), color = MoradoClaro, borde = MoradoClaro) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Iconos.Chat, contentDescription = null, tint = Morado, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.ia_titulo), style = MaterialTheme.typography.titleMedium, color = Morado)
            }

            if (prediccion.revisionManual) {
                // La IA no está segura (p_max < 0.65): no da una respuesta
                Text(stringResource(R.string.ia_revision_manual), style = MaterialTheme.typography.titleLarge, color = RojoSuave)
                Text(stringResource(R.string.ia_revision_manual_detalle, nombre, porcentaje),
                    style = MaterialTheme.typography.bodyMedium, color = MoradoOscuro)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PuntoDeColor(prediccion.clase)
                    Text(nombre, style = MaterialTheme.typography.titleLarge)
                }
                Text(stringResource(R.string.ia_confianza, porcentaje), style = MaterialTheme.typography.bodyMedium, color = MoradoOscuro)
            }

            // Comparación con la etiqueta del experto (validación formativa)
            if (claseExperta != null) {
                val coincide = !prediccion.revisionManual && prediccion.clase == claseExperta
                Text(
                    if (coincide) stringResource(R.string.ia_coincide)
                    else stringResource(R.string.ia_no_coincide, contenido.celula(claseExperta).nombre),
                    color = if (coincide) VerdeAcierto else RojoError,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            // Probabilidad de cada clase, de mayor a menor
            val orden = prediccion.probabilidades.indices.sortedByDescending { prediccion.probabilidades[it] }
            for (i in orden) {
                val clase = prediccion.clases[i]
                BarraProbabilidad(contenido.celula(clase).nombre, clase, prediccion.probabilidades[i])
            }

            Text(stringResource(R.string.ia_aviso), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}

/** Una fila: nombre de la clase, barra con su color y porcentaje. */
@Composable
private fun BarraProbabilidad(nombre: String, clase: String, probabilidad: Float) {
    val color = colorDeCelula(clase)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(nombre, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(92.dp))
        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.15f))) {
            Box(Modifier.fillMaxWidth(probabilidad.coerceIn(0f, 1f)).fillMaxHeight().background(color))
        }
        Text("${(probabilidad * 100).toInt()} %", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(40.dp))
    }
}
