// Pantalla de bienvenida (splash): el logo aparece con una animación suave y luego se abre la app.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PantallaBienvenida(alTerminar: () -> Unit) {
    val escala = remember { Animatable(0.6f) }
    val opacidad = remember { Animatable(0f) }

    // Animación: el logo crece con un pequeño rebote mientras aparece; después se pasa a la app
    LaunchedEffect(Unit) {
        launch { opacidad.animateTo(1f, tween(600)) }
        escala.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
        delay(700)
        alTerminar()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Fondo, MoradoClaro))),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.graphicsLayer { alpha = opacidad.value },
        ) {
            Logo(
                Modifier.size(150.dp).graphicsLayer {
                    scaleX = escala.value
                    scaleY = escala.value
                }
            )
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, color = Morado)
            Text(stringResource(R.string.bienvenida_lema), style = MaterialTheme.typography.bodyLarge, color = TextoSuave)
        }
        Text(
            stringResource(R.string.aviso_educativo),
            style = MaterialTheme.typography.bodySmall,
            color = TextoSuave,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp),
        )
    }
}
