// Flashcards: se pasa de tarjeta deslizando con el dedo. Por delante se ve la imagen de la célula;
// al tocar la tarjeta se voltea y muestra su nombre y sus características (del contenido educativo).
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.Celula
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.ImagenCelula
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import kotlinx.coroutines.launch

/**
 * @param alVerTarjeta se llama cada vez que aparece una tarjeta (cuenta para la racha diaria).
 * @param alNecesitaPro abre la tienda si alguien sin Pro pulsa "Pregúntale a la IA".
 */
@Composable
fun PantallaFlashcards(
    contenido: ContenidoEducativo,
    imagenes: List<ImagenCelula>,
    clasificador: ClasificadorCelulas,
    esPro: Boolean,
    alVerTarjeta: () -> Unit,
    alNecesitaPro: () -> Unit,
    alVolver: () -> Unit,
) {
    val mazo = remember { imagenes.shuffled() }                     // tarjetas en orden aleatorio
    val paginas = rememberPagerState(pageCount = { mazo.size })      // qué tarjeta se está viendo
    val corrutinas = rememberCoroutineScope()

    // Cada vez que cambia la tarjeta visible, se cuenta como vista
    LaunchedEffect(paginas.currentPage) { alVerTarjeta() }

    PantallaBase(titulo = stringResource(R.string.menu_flashcards), alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(margenes).padding(horizontal = 16.dp).padding(bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.flash_tarjeta, paginas.currentPage + 1, mazo.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.flash_desliza), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
            BarraProgreso((paginas.currentPage + 1f) / mazo.size)

            HorizontalPager(
                state = paginas,
                pageSpacing = 16.dp,
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.weight(1f),
            ) { pagina ->
                TarjetaGiratoria(mazo[pagina], contenido)
            }

            // La IA clasifica la tarjeta que se está viendo
            val actual = mazo[paginas.currentPage]
            PreguntarALaIA(actual.ruta, actual.clase, contenido, clasificador, esPro, alNecesitaPro)

            // Botones por si prefiere tocar en vez de deslizar
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                FilledTonalIconButton(
                    onClick = { corrutinas.launch { paginas.animateScrollToPage(paginas.currentPage - 1) } },
                    enabled = paginas.currentPage > 0,
                ) { Icon(Iconos.Anterior, contentDescription = stringResource(R.string.flash_anterior)) }
                Text(stringResource(R.string.flash_toca_voltear), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                FilledTonalIconButton(
                    onClick = { corrutinas.launch { paginas.animateScrollToPage(paginas.currentPage + 1) } },
                    enabled = paginas.currentPage < mazo.size - 1,
                ) { Icon(Iconos.Siguiente, contentDescription = stringResource(R.string.flash_siguiente)) }
            }
        }
    }
}

/** Una tarjeta que gira al tocarla: 0° = frente (imagen), 180° = reverso (ficha). */
@Composable
private fun TarjetaGiratoria(tarjeta: ImagenCelula, contenido: ContenidoEducativo) {
    var volteada by remember { mutableStateOf(false) }
    val angulo by animateFloatAsState(targetValue = if (volteada) 180f else 0f, animationSpec = tween(400), label = "giro")

    Tarjeta(
        alPulsar = { volteada = !volteada },
        modifier = Modifier.fillMaxSize().graphicsLayer {
            rotationY = angulo
            cameraDistance = 12 * density
        },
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
}

/** Frente: solo la imagen (sin colores ni pistas de qué célula es). */
@Composable
private fun FrenteTarjeta(tarjeta: ImagenCelula) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        ImagenDeCelula(tarjeta.ruta, Modifier.fillMaxWidth().aspectRatio(1f))
        Text(stringResource(R.string.que_leucocito), style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Iconos.Repetir, contentDescription = null, tint = TextoSuave, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.flash_toca_respuesta), style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
        }
    }
}

/** Reverso: nombre (con el color de la célula) y sus características. */
@Composable
private fun ReversoTarjeta(celula: Celula) {
    val color = colorDeCelula(celula.clase)
    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().background(color).padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Text(celula.nombre, style = MaterialTheme.typography.headlineSmall, color = Color.White)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        ) {
            for (dato in celula.caracteristicas) {
                Column {
                    Text(dato.campo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
                    TextoConFormato(dato.texto)
                }
            }
        }
    }
}
