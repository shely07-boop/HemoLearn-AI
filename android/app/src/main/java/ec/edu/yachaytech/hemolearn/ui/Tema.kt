// Colores de la app, inspirados en la tinción de Wright/Giemsa (morados y rosados).
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Morado = Color(0xFF5B2A86)
val MoradoClaro = Color(0xFFEADDF2)
val Rosado = Color(0xFFB0447A)
val Fondo = Color(0xFFFBF8FC)
val VerdeAcierto = Color(0xFF2E7D32)
val VerdeAciertoClaro = Color(0xFFE3F1E4)
val RojoError = Color(0xFFC62828)
val RojoErrorClaro = Color(0xFFFBE4E4)

private val colores = lightColorScheme(
    primary = Morado,
    onPrimary = Color.White,
    primaryContainer = MoradoClaro,
    onPrimaryContainer = Color(0xFF2A0D45),
    secondary = Rosado,
    onSecondary = Color.White,
    background = Fondo,
    surface = Fondo,
)

/** Aplica los colores de HemoLearn a todo lo que esté dentro. */
@Composable
fun TemaHemoLearn(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, content = contenido)
}
