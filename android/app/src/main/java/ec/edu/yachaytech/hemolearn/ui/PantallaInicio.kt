// Pantalla de inicio: botones para ir a Flashcards, Quiz, Mi progreso y Créditos.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo

@Composable
fun PantallaInicio(
    contenido: ContenidoEducativo,
    alAbrirFlashcards: () -> Unit,
    alEmpezarQuiz: () -> Unit,
    alAbrirProgreso: () -> Unit,
    alAbrirCreditos: () -> Unit,
) {
    // Un dato curioso al azar cada vez que se abre la app
    val datoCurioso = remember { contenido.datosCuriosos.random() }

    PantallaBase(titulo = "HemoLearn AI", alVolver = null) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text("Study Mode", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Aprende a reconocer los 5 tipos de glóbulos blancos en frotis de sangre.",
                style = MaterialTheme.typography.bodyLarge,
            )

            // Aviso educativo bien visible en la pantalla principal
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(
                    "⚠ $AVISO_EDUCATIVO. Sirve para estudiar, no para interpretar muestras de pacientes.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }

            BotonMenu("🃏  Flashcards", alAbrirFlashcards)
            BotonMenu("❓  Quiz (5 preguntas)", alEmpezarQuiz)
            BotonMenu("📈  Mi progreso", alAbrirProgreso)
            OutlinedButton(onClick = alAbrirCreditos, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Créditos y referencias")
            }

            Card {
                Column(Modifier.padding(12.dp)) {
                    Text("¿Sabías que…?", style = MaterialTheme.typography.titleSmall)
                    TextoConFormato(datoCurioso)
                }
            }
        }
    }
}

/** Botón grande del menú principal. */
@Composable
private fun BotonMenu(texto: String, alPulsar: () -> Unit) {
    Button(onClick = alPulsar, modifier = Modifier.fillMaxWidth().height(60.dp)) {
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
}
