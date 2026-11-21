// Colores y letras de la app. Paleta inspirada en hematología: morados (núcleos teñidos)
// y rojos suaves (glóbulos rojos) sobre un fondo claro.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

val Morado = Color(0xFF5B2A86)
val MoradoOscuro = Color(0xFF3A1659)
val MoradoClaro = Color(0xFFEFE4F6)
val RojoSuave = Color(0xFFC8435E)
val RojoClaro = Color(0xFFFBE7EB)
val Fondo = Color(0xFFFBF7FA)
val TextoPrincipal = Color(0xFF241A2A)
val TextoSuave = Color(0xFF6E6175)
val Borde = Color(0xFFE8DEEC)
val VerdeAcierto = Color(0xFF2E7D4F)
val VerdeAciertoClaro = Color(0xFFE4F3EA)
val RojoError = Color(0xFFC62828)
val RojoErrorClaro = Color(0xFFFCE6E6)
val Dorado = Color(0xFFD99A1E)

/** Cada tipo de célula tiene su color (se usa en flashcards, quiz, progreso y logros). */
fun colorDeCelula(clase: String): Color = when (clase) {
    "neutrophil" -> Color(0xFFB0559F)   // lila rosado
    "lymphocyte" -> Color(0xFF3F6FD1)   // azul
    "monocyte" -> Color(0xFF23907F)     // verde azulado
    "eosinophil" -> Color(0xFFE0583C)   // rojo anaranjado
    "basophil" -> Color(0xFF5B3FB0)     // índigo
    else -> Morado
}

private val colores = lightColorScheme(
    primary = Morado,
    onPrimary = Color.White,
    primaryContainer = MoradoClaro,
    onPrimaryContainer = MoradoOscuro,
    secondary = RojoSuave,
    onSecondary = Color.White,
    secondaryContainer = RojoClaro,
    onSecondaryContainer = Color(0xFF5A1022),
    background = Fondo,
    onBackground = TextoPrincipal,
    surface = Fondo,
    onSurface = TextoPrincipal,
    surfaceVariant = Color(0xFFF3EAF4),
    onSurfaceVariant = TextoSuave,
    outline = Color(0xFFCDBFD3),
    outlineVariant = Borde,
)

// Títulos en negrita; el resto, la letra normal de Android
private val letras = Typography().let {
    it.copy(
        headlineLarge = it.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = it.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = it.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = it.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = it.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Aplica los colores y letras de HemoLearn a todo lo que esté dentro. */
@Composable
fun TemaHemoLearn(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, typography = letras, content = contenido)
}
