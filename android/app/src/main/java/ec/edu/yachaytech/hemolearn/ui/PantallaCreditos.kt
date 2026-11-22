// Créditos: aviso educativo, privacidad, crédito del dataset de imágenes (PBC) y referencias del contenido.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo

@Composable
fun PantallaCreditos(contenido: ContenidoEducativo, alVerificarModelo: () -> Unit, alVolver: () -> Unit) {
    // Aquí sí se deja la franja fija del aviso educativo abajo
    PantallaBase(titulo = "Créditos", alVolver = alVolver, mostrarAviso = true) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Logo(Modifier.size(48.dp))
                Text("HemoLearn AI · Modo Estudio", style = MaterialTheme.typography.titleLarge, color = Morado)
            }

            Seccion("Aviso", Iconos.Info) {
                Text("$AVISO_EDUCATIVO.")
                for (aviso in contenido.avisos) TextoConFormato(aviso)
            }

            Seccion("Privacidad", Iconos.Candado) {
                Text(
                    "Tus datos (perfil, progreso y encuesta) se guardan solo en este celular y no se envían a ningún lado: " +
                        "la app no usa internet y no se incluyen en las copias de seguridad automáticas. " +
                        "Si desinstalas la app, se borran."
                )
            }

            Seccion("Imágenes", Iconos.Camara) {
                Text(
                    "Las imágenes provienen del dataset PBC: Acevedo et al., Mendeley Data, " +
                        "DOI 10.17632/snkd93bnjr.1, licencia CC BY 4.0. " +
                        "Para la app se seleccionaron 20 imágenes por clase y se redujeron de tamaño."
                )
                Text("Íconos: Material Design de Google (licencia Apache 2.0).", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }

            Seccion("Sobre el contenido", Iconos.Documento) {
                TextoConFormato(contenido.introduccion)
                for (nota in contenido.notasGenerales) TextoConFormato("• $nota")
            }

            Seccion("Referencias", Iconos.Tarjetas) {
                for (referencia in contenido.referencias) {
                    TextoConFormato("[${referencia.id}] ${referencia.texto}")
                }
            }

            Seccion("Modelo de IA", Iconos.Chat) {
                Text("MobileNetV2 entrenado con el dataset PBC y convertido a TensorFlow Lite. Funciona dentro del celular, sin internet.")
                OutlinedButton(onClick = alVerificarModelo, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.verificar_boton))
                }
            }
        }
    }
}

/** Tarjeta con un ícono, un título y su contenido. */
@Composable
private fun Seccion(titulo: String, icono: ImageVector, contenido: @Composable () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icono, contentDescription = null, tint = Morado, modifier = Modifier.size(20.dp))
                Text(titulo, style = MaterialTheme.typography.titleMedium)
            }
            contenido()
        }
    }
}
