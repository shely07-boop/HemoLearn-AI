// Piezas de interfaz que usan varias pantallas.
package ec.edu.yachaytech.hemolearn.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.ia.ORDEN_CLINICO

/**
 * Estructura común de cada pantalla: barra superior con título y botón "volver", y el contenido.
 * [mostrarAviso] = true pone abajo la franja con el aviso educativo (solo se usa en Créditos).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaBase(
    titulo: String,
    alVolver: (() -> Unit)?,
    mostrarAviso: Boolean = false,
    acciones: @Composable RowScope.() -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(titulo, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (alVolver != null) {
                        IconButton(onClick = alVolver) { Icon(Iconos.Volver, contentDescription = stringResource(R.string.volver)) }
                    }
                },
                actions = acciones,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary,
                    actionIconContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
        bottomBar = { if (mostrarAviso) AvisoEducativo() },
        content = contenido,
    )
}

/**
 * Contenido de una pantalla: columna con desplazamiento vertical y márgenes iguales en toda la app.
 * [centrada] = true centra los elementos (quiz y examen).
 */
@Composable
fun ColumnaDePantalla(
    margenes: PaddingValues,
    espacio: Dp = 14.dp,
    centrada: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(
        horizontalAlignment = if (centrada) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(espacio),
        modifier = Modifier
            .fillMaxSize()
            .padding(margenes)
            .verticalScroll(rememberScrollState())
            .imePadding()                       // deja espacio al teclado
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        content = contenido,
    )
}

/** Forma redondeada de todos los botones. */
val FORMA_BOTON = RoundedCornerShape(14.dp)

/** Botón principal (relleno de color). Ocupa todo el ancho, salvo que se pase otro [modifier]. */
@Composable
fun BotonPrincipal(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    cargando: Boolean = false,          // true = muestra una ruedita en vez del texto
) {
    Button(onClick = alPulsar, enabled = habilitado && !cargando, shape = FORMA_BOTON, modifier = modifier.height(50.dp)) {
        ContenidoBoton(texto, icono, cargando)
    }
}

/** Botón secundario (solo con borde). Mismos parámetros que [BotonPrincipal]. */
@Composable
fun BotonSecundario(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    cargando: Boolean = false,
) {
    OutlinedButton(onClick = alPulsar, enabled = habilitado && !cargando, shape = FORMA_BOTON, modifier = modifier.height(50.dp)) {
        ContenidoBoton(texto, icono, cargando)
    }
}

/** Lo que va dentro de un botón: ruedita de carga, o ícono (opcional) y texto. */
@Composable
private fun ContenidoBoton(texto: String, icono: ImageVector?, cargando: Boolean) {
    if (cargando) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        return
    }
    if (icono != null) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
    }
    Text(texto)
}

/** Franja inferior con el aviso "Herramienta educativa, no de diagnóstico". */
@Composable
fun AvisoEducativo() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = stringResource(R.string.aviso_educativo),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp),
        )
    }
}

/** Tarjeta blanca con borde suave y esquinas redondeadas. Si tiene [alPulsar], se puede tocar. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    alPulsar: (() -> Unit)? = null,
    color: Color = Color.White,
    borde: Color = Borde,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(20.dp)
    val colores = CardDefaults.cardColors(containerColor = color)
    if (alPulsar != null) {
        Card(onClick = alPulsar, modifier = modifier, shape = forma, colors = colores, border = BorderStroke(1.dp, borde), content = contenido)
    } else {
        Card(modifier = modifier, shape = forma, colors = colores, border = BorderStroke(1.dp, borde), content = contenido)
    }
}

/** Ícono dentro de un cuadrado de color suave (se usa en las tarjetas del menú). */
@Composable
fun IconoEnCaja(icono: ImageVector, color: Color, tamano: Dp = 48.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(tamano).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.13f)),
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(tamano * 0.52f))
    }
}

/** Barra de progreso redondeada (valor de 0 a 1). */
@Composable
fun BarraProgreso(valor: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    LinearProgressIndicator(
        progress = { valor },
        color = color,
        trackColor = MaterialTheme.colorScheme.primaryContainer,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier = modifier.fillMaxWidth().height(8.dp),
    )
}

/** Etiqueta pequeña, por ejemplo "PRO" o "BETA". */
@Composable
fun Etiqueta(texto: String, color: Color = Dorado) {
    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(50)) {
        Text(
            texto,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Punto con el color de una célula. */
@Composable
fun PuntoDeColor(clase: String, tamano: Dp = 12.dp) {
    Box(Modifier.size(tamano).clip(CircleShape).background(colorDeCelula(clase)))
}

/** Círculo con la inicial del nombre (avatar del perfil). */
@Composable
fun Avatar(nombre: String, tamano: Dp = 48.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(tamano).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
    ) {
        Text(
            nombre.trim().take(1).uppercase().ifEmpty { "?" },
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (tamano.value * 0.42f).sp,
        )
    }
}

/** Logo de HemoLearn AI (gota con un leucocito). */
@Composable
fun Logo(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.logo_hemolearn), contentDescription = stringResource(R.string.desc_logo), modifier = modifier)
}

/** Ilustración sencilla: los 5 leucocitos, cada uno con su color (para pantallas vacías). */
@Composable
fun IlustracionCelulas(modifier: Modifier = Modifier) {
    // Posición (x, y) y tamaño de cada célula, en proporción al dibujo
    val posiciones = listOf(Triple(0.5f, 0.42f, 0.22f), Triple(0.2f, 0.3f, 0.13f), Triple(0.8f, 0.28f, 0.15f),
        Triple(0.25f, 0.75f, 0.14f), Triple(0.76f, 0.74f, 0.12f))
    Canvas(modifier) {
        ORDEN_CLINICO.zip(posiciones).forEach { (clase, p) ->
            val color = colorDeCelula(clase)
            val centro = Offset(size.width * p.first, size.height * p.second)
            val radio = size.minDimension * p.third
            drawCircle(color.copy(alpha = 0.18f), radio, centro)
            drawCircle(color.copy(alpha = 0.45f), radio, centro, style = Stroke(3f))
            drawCircle(color, radio * 0.45f, centro + Offset(-radio * 0.15f, -radio * 0.1f))
        }
    }
}

/** Fila con un ícono de "check" y un texto (listas de beneficios). */
@Composable
fun FilaBeneficio(texto: String, icono: ImageVector = Iconos.Check, color: Color = VerdeAcierto) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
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
        contentDescription = stringResource(R.string.desc_imagen_celula),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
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

/** Abre el menú de Android para compartir un texto (WhatsApp, Instagram, correo…). */
fun compartirTexto(context: Context, texto: String) {
    val intento = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    context.startActivity(Intent.createChooser(intento, context.getString(R.string.compartir_con)))
}

/** Abre un enlace en el navegador. Devuelve false si no se pudo. La app no usa internet: lo hace el navegador. */
fun abrirEnlace(context: Context, enlace: String): Boolean {
    if (!enlace.startsWith("http")) return false
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
