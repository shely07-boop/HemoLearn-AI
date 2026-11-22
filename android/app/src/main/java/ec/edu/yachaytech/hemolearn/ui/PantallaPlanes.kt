// Después del registro: elegir "Plan Gratis" o "Probar Pro gratis 7 días".
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.Config

@Composable
fun PantallaPlanes(nombre: String, alElegirGratis: () -> Unit, alElegirPrueba: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("¡Listo, ${primerNombre(nombre)}!", style = MaterialTheme.typography.headlineSmall, color = Morado)
        Text("Elige cómo quieres empezar. Puedes cambiar de plan cuando quieras.", color = TextoSuave)

        // Plan Pro (prueba)
        Tarjeta(borde = Morado) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconoEnCaja(Iconos.Estrella, Dorado, 40.dp)
                    Text("Pro · ${Config.DIAS_PRUEBA} días gratis", style = MaterialTheme.typography.titleLarge)
                }
                FilaBeneficio("Todo lo del plan gratis")
                FilaBeneficio("Quizzes ilimitados")
                FilaBeneficio("Modo examen: ${Config.PREGUNTAS_EXAMEN} preguntas con cronómetro")
                FilaBeneficio("IA: Pregúntale a la IA, Modo Laboratorio y foto propia")
                Text(
                    "Al terminar la prueba vuelves solo al plan gratis, sin ningún cobro. " +
                        "Si te gusta, el Pro cuesta ${Config.PRECIO_PRO} (${Config.DETALLE_PRECIO}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSuave,
                )
                Button(onClick = alElegirPrueba, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text("Probar Pro gratis ${Config.DIAS_PRUEBA} días")
                }
            }
        }

        // Plan gratis
        Tarjeta {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconoEnCaja(Iconos.Tarjetas, Morado, 40.dp)
                    Text("Plan Gratis", style = MaterialTheme.typography.titleLarge)
                }
                FilaBeneficio("Flashcards de los 5 leucocitos")
                FilaBeneficio("Quiz de ${Config.PREGUNTAS_QUIZ} preguntas (${Config.QUIZZES_GRATIS_POR_DIA} al día)")
                FilaBeneficio("Mi progreso, racha y logros")
                OutlinedButton(onClick = alElegirGratis, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text("Empezar con el plan gratis")
                }
            }
        }
    }
}

/** Primera palabra del nombre: "Ana María Pérez" → "Ana". */
fun primerNombre(nombre: String): String = nombre.trim().split(" ").first()
