// Créditos: aviso educativo, privacidad, crédito del dataset de imágenes (PBC), contenido, referencias
// y el modelo de IA (con el botón "Verificar modelo").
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
    PantallaBase(titulo = stringResource(R.string.creditos_titulo), alVolver = alVolver, mostrarAviso = true) { margenes ->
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
                Text(stringResource(R.string.app_name) + " · " + stringResource(R.string.modo_estudio),
                    style = MaterialTheme.typography.titleLarge, color = Morado)
            }

            Seccion(stringResource(R.string.creditos_aviso), Iconos.Info) {
                Text(stringResource(R.string.aviso_educativo) + ".")
                for (aviso in contenido.avisos) TextoConFormato(aviso)
            }

            Seccion(stringResource(R.string.creditos_privacidad), Iconos.Candado) {
                Text(stringResource(R.string.creditos_privacidad_texto))
            }

            Seccion(stringResource(R.string.creditos_imagenes), Iconos.Camara) {
                Text(stringResource(R.string.creditos_imagenes_texto))
                Text(stringResource(R.string.creditos_iconos), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }

            Seccion(stringResource(R.string.creditos_contenido), Iconos.Documento) {
                TextoConFormato(contenido.introduccion)
                for (nota in contenido.notasGenerales) TextoConFormato("• $nota")
            }

            Seccion(stringResource(R.string.creditos_referencias), Iconos.Tarjetas) {
                for (referencia in contenido.referencias) {
                    TextoConFormato("[${referencia.id}] ${referencia.texto}")
                }
            }

            Seccion(stringResource(R.string.creditos_modelo), Iconos.Chat) {
                Text(stringResource(R.string.creditos_modelo_texto))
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
