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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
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
        Text(stringResource(R.string.planes_titulo, primerNombre(nombre)), style = MaterialTheme.typography.headlineSmall, color = Morado)
        Text(stringResource(R.string.planes_explicacion), color = TextoSuave)

        // Plan Pro (prueba)
        Tarjeta(borde = Morado) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconoEnCaja(Iconos.Estrella, Dorado, 40.dp)
                    Text(stringResource(R.string.planes_pro_titulo, Config.DIAS_PRUEBA), style = MaterialTheme.typography.titleLarge)
                }
                FilaBeneficio(stringResource(R.string.beneficio_todo_gratis))
                FilaBeneficio(stringResource(R.string.beneficio_ilimitados))
                FilaBeneficio(stringResource(R.string.beneficio_examen_corto, Config.PREGUNTAS_EXAMEN))
                FilaBeneficio(stringResource(R.string.beneficio_ia_corto))
                Text(
                    stringResource(R.string.planes_pro_nota, Config.PRECIO_PRO),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSuave,
                )
                Button(onClick = alElegirPrueba, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text(stringResource(R.string.planes_probar, Config.DIAS_PRUEBA))
                }
            }
        }

        // Plan gratis
        Tarjeta {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconoEnCaja(Iconos.Tarjetas, Morado, 40.dp)
                    Text(stringResource(R.string.plan_gratis), style = MaterialTheme.typography.titleLarge)
                }
                FilaBeneficio(stringResource(R.string.beneficio_flashcards))
                FilaBeneficio(stringResource(R.string.beneficio_quiz_gratis, Config.PREGUNTAS_QUIZ, Config.QUIZZES_GRATIS_POR_DIA))
                FilaBeneficio(stringResource(R.string.beneficio_progreso))
                OutlinedButton(onClick = alElegirGratis, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text(stringResource(R.string.planes_empezar_gratis))
                }
            }
        }
    }
}

/** Primera palabra del nombre: "Ana María Pérez" → "Ana". */
fun primerNombre(nombre: String): String = nombre.trim().split(" ").first()
