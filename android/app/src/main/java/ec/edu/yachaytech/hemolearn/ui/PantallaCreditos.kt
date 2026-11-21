// Créditos: aviso educativo, crédito del dataset de imágenes (PBC) y referencias del contenido.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo

@Composable
fun PantallaCreditos(contenido: ContenidoEducativo, alVolver: () -> Unit) {
    PantallaBase(titulo = "Créditos", alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text("HemoLearn AI · Study Mode", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)

            Seccion("Aviso") {
                Text("$AVISO_EDUCATIVO.")
                for (aviso in contenido.avisos) TextoConFormato(aviso)
            }

            Seccion("Imágenes") {
                Text(
                    "Las imágenes provienen del dataset PBC: Acevedo et al., Mendeley Data, " +
                        "DOI 10.17632/snkd93bnjr.1, licencia CC BY 4.0. " +
                        "Para la app se seleccionaron 20 imágenes por clase y se redujeron de tamaño."
                )
            }

            Seccion("Sobre el contenido") {
                TextoConFormato(contenido.introduccion)
                for (nota in contenido.notasGenerales) TextoConFormato("• $nota")
            }

            Seccion("Referencias") {
                for (referencia in contenido.referencias) {
                    TextoConFormato("[${referencia.id}] ${referencia.texto}")
                }
            }
        }
    }
}

/** Tarjeta con un título y su contenido. */
@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            contenido()
        }
    }
}
