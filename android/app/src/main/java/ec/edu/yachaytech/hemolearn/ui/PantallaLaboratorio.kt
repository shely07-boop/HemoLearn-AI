// Modo Laboratorio de práctica (Pro): conteo diferencial de 100 células del banco clasificadas por la IA,
// alertas (neutrofilia / linfopenia relativa) y reporte PDF para compartir.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.ImagenCelula
import ec.edu.yachaytech.hemolearn.ia.CELULAS_POR_CONTEO
import ec.edu.yachaytech.hemolearn.ia.CasoLaboratorio
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import ec.edu.yachaytech.hemolearn.ia.ResultadoConteo
import ec.edu.yachaytech.hemolearn.ia.compartirPdf
import ec.edu.yachaytech.hemolearn.ia.crearFrotis
import ec.edu.yachaytech.hemolearn.ia.crearReportePdf
import ec.edu.yachaytech.hemolearn.ia.nombreCaso
import ec.edu.yachaytech.hemolearn.ia.reglaSalud
import ec.edu.yachaytech.hemolearn.ia.textoAlertas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaLaboratorio(
    contenido: ContenidoEducativo,
    imagenes: List<ImagenCelula>,
    clasificador: ClasificadorCelulas,
    estudiante: String,
    alVolver: () -> Unit,
) {
    val context = LocalContext.current
    val corrutinas = rememberCoroutineScope()
    var caso by remember { mutableStateOf(CasoLaboratorio.NORMAL) }
    var contadas by remember { mutableIntStateOf(0) }                    // avance del conteo
    var contando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<ResultadoConteo?>(null) }

    /** Clasifica las 100 células una por una y calcula el resultado. */
    fun contar() {
        contando = true
        contadas = 0
        resultado = null
        corrutinas.launch {
            val frotis = crearFrotis(caso, imagenes)
            val conteoIA = contenido.clases.associateWith { 0 }.toMutableMap()
            val conteoExperto = contenido.clases.associateWith { 0 }.toMutableMap()
            var aRevision = 0
            var aciertos = 0
            for (celula in frotis) {
                // Cada célula se clasifica fuera del hilo principal
                val prediccion = withContext(Dispatchers.Default) { clasificador.clasificar(leerImagenDeAssets(context, celula.ruta)) }
                conteoIA[prediccion.clase] = conteoIA.getValue(prediccion.clase) + 1
                conteoExperto[celula.clase] = conteoExperto.getValue(celula.clase) + 1
                if (prediccion.revisionManual) aRevision++
                if (prediccion.clase == celula.clase) aciertos++
                contadas++
            }
            resultado = ResultadoConteo(caso, conteoIA, conteoExperto, aRevision, aciertos,
                reglaSalud(conteoIA, contenido.clases), reglaSalud(conteoExperto, contenido.clases))
            contando = false
        }
    }

    PantallaBase(titulo = stringResource(R.string.lab_titulo), alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Tarjeta(color = MoradoClaro, borde = MoradoClaro) {
                Text(stringResource(R.string.lab_explicacion), color = MoradoOscuro, modifier = Modifier.padding(14.dp))
            }

            // Elegir el caso de práctica
            Text(stringResource(R.string.lab_elige_caso), style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (fila in CasoLaboratorio.entries.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in fila) {
                            FilterChip(selected = caso == c, enabled = !contando, onClick = { caso = c },
                                label = { Text(stringResource(nombreCaso(c))) })
                        }
                    }
                }
            }

            Button(onClick = { contar() }, enabled = !contando, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Iconos.Laboratorio, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  " + stringResource(R.string.lab_contar, CELULAS_POR_CONTEO))
            }

            if (contando) {
                Text(stringResource(R.string.lab_contando, contadas, CELULAS_POR_CONTEO), color = TextoSuave)
                BarraProgreso(contadas.toFloat() / CELULAS_POR_CONTEO)
            }

            resultado?.let { r ->
                TablaConteo(r, contenido)
                TarjetaAlertas(r)
                Button(
                    onClick = { compartirPdf(context, crearReportePdf(context, r, contenido, estudiante)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Iconos.Documento, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  " + stringResource(R.string.lab_compartir_pdf))
                }
                OutlinedButton(onClick = { contar() }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text(stringResource(R.string.lab_nuevo_conteo))
                }
            }
        }
    }
}

/** Tabla: cuántas células de cada tipo contó la IA y cuántas hay según el experto. */
@Composable
private fun TablaConteo(r: ResultadoConteo, contenido: ContenidoEducativo) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.lab_resultado, r.saludIA.total), style = MaterialTheme.typography.titleMedium)
            Row {
                Text(stringResource(R.string.pdf_col_celula), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.pdf_col_ia), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(90.dp))
                Text(stringResource(R.string.pdf_col_experto), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(90.dp))
            }
            for (clase in listOf("neutrophil", "lymphocyte", "monocyte", "eosinophil", "basophil")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PuntoDeColor(clase, 10.dp)
                        Text(contenido.celula(clase).nombre, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("${r.conteoIA[clase]} (${"%.0f".format(r.saludIA.porcentajes[clase])} %)",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(90.dp))
                    Text("${r.conteoExperto[clase]} (${"%.0f".format(r.saludExperto.porcentajes[clase])} %)",
                        style = MaterialTheme.typography.bodyMedium, color = TextoSuave, modifier = Modifier.width(90.dp))
                }
            }
            Text(stringResource(R.string.lab_revision_manual, r.aRevisionManual), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            Text(stringResource(R.string.lab_aciertos_ia, r.aciertosIA, CELULAS_POR_CONTEO), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}

/** Alertas según la IA y según el experto (solo de práctica). */
@Composable
private fun TarjetaAlertas(r: ResultadoConteo) {
    val context = LocalContext.current
    val hayAlertas = r.saludIA.alertas.isNotEmpty()
    Tarjeta(Modifier.fillMaxWidth(), color = if (hayAlertas) RojoClaro else VerdeAciertoClaro, borde = Color.Transparent) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.pdf_alertas_ia), style = MaterialTheme.typography.titleMedium)
            Text(textoAlertas(context, r.saludIA.alertas), style = MaterialTheme.typography.titleMedium,
                color = if (hayAlertas) RojoSuave else VerdeAcierto)
            Text(stringResource(R.string.pdf_alertas_experto) + " " + textoAlertas(context, r.saludExperto.alertas),
                style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.lab_reglas), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            Text(stringResource(R.string.pdf_aviso), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}
