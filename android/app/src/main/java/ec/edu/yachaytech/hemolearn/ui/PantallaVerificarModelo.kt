// "Verificar modelo": prueba de paridad Python–Kotlin en el celular. Clasifica 10 imágenes del banco
// con el modelo TFLite y compara los logits con los que calculó PyTorch (assets/paridad_python.json).
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.abs

/** Resultado de una imagen: diferencia máxima de logits y si la clase coincide. */
private data class FilaParidad(val ruta: String, val diferencia: Float, val mismaClase: Boolean)

@Composable
fun PantallaVerificarModelo(clasificador: ClasificadorCelulas, alVolver: () -> Unit) {
    val context = LocalContext.current
    var filas by remember { mutableStateOf<List<FilaParidad>?>(null) }
    var tolerancia by remember { mutableStateOf(0f) }

    // Al abrir la pantalla: clasificar las 10 imágenes y comparar con Python
    LaunchedEffect(Unit) {
        filas = withContext(Dispatchers.Default) {
            val json = JSONObject(context.assets.open("paridad_python.json").bufferedReader().use { it.readText() })
            tolerancia = json.getDouble("tolerancia").toFloat()
            val imagenes = json.getJSONArray("imagenes")
            List(imagenes.length()) { i ->
                val item = imagenes.getJSONObject(i)
                val ruta = item.getString("ruta")
                val python = item.getJSONArray("logits").let { l -> FloatArray(l.length()) { l.getDouble(it).toFloat() } }
                val kotlin = clasificador.logits(leerImagenDeAssets(context, ruta))
                val diferencia = python.indices.maxOf { abs(python[it] - kotlin[it]) }
                FilaParidad(ruta, diferencia, python.indices.maxBy { python[it] } == kotlin.indices.maxBy { kotlin[it] })
            }
        }
    }

    PantallaBase(titulo = stringResource(R.string.verificar_titulo), alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.verificar_explicacion), color = TextoSuave)
            val lista = filas
            if (lista == null) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                return@Column
            }

            val iguales = lista.count { it.mismaClase }
            val maxima = lista.maxOf { it.diferencia }
            val todoBien = iguales == lista.size && maxima <= tolerancia
            Tarjeta(Modifier.fillMaxWidth(), color = if (todoBien) VerdeAciertoClaro else RojoErrorClaro, borde = Borde) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(if (todoBien) R.string.verificar_ok else R.string.verificar_falla),
                        style = MaterialTheme.typography.titleLarge, color = if (todoBien) VerdeAcierto else RojoError)
                    Text(stringResource(R.string.verificar_resumen, iguales, lista.size, "%.4f".format(maxima), "%.2f".format(tolerancia)))
                }
            }
            for (fila in lista) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val bien = fila.mismaClase && fila.diferencia <= tolerancia
                    Icon(if (bien) Iconos.Correcto else Iconos.Incorrecto, contentDescription = null,
                        tint = if (bien) VerdeAcierto else RojoError, modifier = Modifier.size(20.dp))
                    Text(fila.ruta.substringAfterLast("/"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("Δ %.4f".format(fila.diferencia), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }
        }
    }
}
