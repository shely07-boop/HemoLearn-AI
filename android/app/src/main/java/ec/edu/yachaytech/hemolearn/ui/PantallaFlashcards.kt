// Flashcards: por delante se ve la imagen de la célula; al tocar la tarjeta se voltea y
// muestra su nombre y sus características (tomadas del contenido educativo).
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.Celula
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.ImagenCelula

@Composable
fun PantallaFlashcards(contenido: ContenidoEducativo, imagenes: List<ImagenCelula>, alVolver: () -> Unit) {
    val mazo = remember { imagenes.shuffled() }               // tarjetas en orden aleatorio
    var indice by remember { mutableIntStateOf(0) }           // tarjeta actual
    var volteada by remember { mutableStateOf(false) }        // ¿se ve la respuesta?

    // Ángulo de giro animado: 0° = frente (imagen), 180° = reverso (respuesta)
    val angulo by animateFloatAsState(targetValue = if (volteada) 180f else 0f, animationSpec = tween(400), label = "giro")

    val tarjeta = mazo[indice]

    PantallaBase(titulo = "Flashcards", alVolver = alVolver) { margenes ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().padding(margenes).padding(16.dp),
        ) {
            Text("Tarjeta ${indice + 1} de ${mazo.size}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer {
                        rotationY = angulo
                        cameraDistance = 12 * density
                    }
                    .clickable { volteada = !volteada },
            ) {
                if (angulo <= 90f) {
                    FrenteTarjeta(tarjeta)
                } else {
                    // El reverso se gira otros 180° para que el texto no se vea al revés
                    Box(Modifier.graphicsLayer { rotationY = 180f }) {
                        ReversoTarjeta(contenido.celula(tarjeta.clase))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { indice--; volteada = false },
                    enabled = indice > 0,
                    modifier = Modifier.weight(1f),
                ) { Text("Anterior") }
                Button(
                    onClick = { indice++; volteada = false },
                    enabled = indice < mazo.size - 1,
                    modifier = Modifier.weight(1f),
                ) { Text("Siguiente") }
            }
        }
    }
}

/** Frente de la tarjeta: solo la imagen. */
@Composable
private fun FrenteTarjeta(tarjeta: ImagenCelula) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        ImagenDeCelula(tarjeta.ruta, Modifier.size(280.dp))
        Spacer(Modifier.height(16.dp))
        Text("¿Qué leucocito es? Toca la tarjeta para ver la respuesta.", style = MaterialTheme.typography.bodyLarge)
    }
}

/** Reverso de la tarjeta: nombre y características de la célula. */
@Composable
private fun ReversoTarjeta(celula: Celula) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Text(celula.nombre, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        for (dato in celula.caracteristicas) {
            Column {
                Text(dato.campo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                TextoConFormato(dato.texto)
            }
        }
        Text("Toca la tarjeta para volver a la imagen.", style = MaterialTheme.typography.bodySmall)
    }
}
