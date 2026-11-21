// Piezas de interfaz que usan varias pantallas.
package ec.edu.yachaytech.hemolearn.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

const val AVISO_EDUCATIVO = "Herramienta educativa, no de diagnóstico"

/**
 * Estructura común de cada pantalla: barra superior con título (y botón "volver"),
 * el contenido en el medio y el aviso educativo siempre visible abajo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaBase(
    titulo: String,
    alVolver: (() -> Unit)?,
    contenido: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    if (alVolver != null) {
                        TextButton(onClick = alVolver) { Text("← Volver", color = MaterialTheme.colorScheme.onPrimary) }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        bottomBar = { AvisoEducativo() },
        content = contenido,
    )
}

/** Franja inferior con el aviso "Herramienta educativa, no de diagnóstico". */
@Composable
fun AvisoEducativo() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = "⚠ $AVISO_EDUCATIVO",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(8.dp),
        )
    }
}

/** Muestra una imagen del banco (guardada en assets) a partir de su ruta. */
@Composable
fun ImagenDeCelula(ruta: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // remember: la imagen se lee del archivo una sola vez, no en cada redibujado
    val imagen = remember(ruta) {
        context.assets.open(ruta).use { BitmapFactory.decodeStream(it) }.asImageBitmap()
    }
    Image(
        bitmap = imagen,
        contentDescription = "Imagen de un leucocito en un frotis de sangre",
        contentScale = ContentScale.Fit,
        modifier = modifier.clip(RoundedCornerShape(12.dp)),
    )
}

/**
 * Muestra un texto del contenido educativo respetando su formato:
 * **texto** se ve en negrita y *texto* en cursiva (como en el archivo markdown).
 */
@Composable
fun TextoConFormato(texto: String, modifier: Modifier = Modifier, estilo: TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(text = aplicarFormato(texto), style = estilo, modifier = modifier)
}

/** Convierte las marcas ** y * del markdown en negrita y cursiva. */
fun aplicarFormato(texto: String): AnnotatedString = buildAnnotatedString {
    val marcas = Regex("""\*\*(.+?)\*\*|\*(.+?)\*""")
    var posicion = 0
    for (marca in marcas.findAll(texto)) {
        append(texto.substring(posicion, marca.range.first))   // texto normal antes de la marca
        val negrita = marca.groups[1]?.value
        if (negrita != null) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(negrita) }
        } else {
            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(marca.groups[2]!!.value) }
        }
        posicion = marca.range.last + 1
    }
    append(texto.substring(posicion))                           // texto normal que queda al final
}
