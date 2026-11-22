// Pantalla de inicio: saludo, resumen del progreso, aviso educativo y tarjetas del menú.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.Config
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.EstadoPlan
import ec.edu.yachaytech.hemolearn.datos.Estadisticas
import ec.edu.yachaytech.hemolearn.datos.TipoPlan

@Composable
fun PantallaInicio(
    contenido: ContenidoEducativo,
    nombre: String,
    plan: EstadoPlan,
    estadisticas: Estadisticas,
    alAbrirFlashcards: () -> Unit,
    alEmpezarQuiz: () -> Unit,
    alEmpezarExamen: () -> Unit,
    alAbrirLaboratorio: () -> Unit,
    alAbrirFoto: () -> Unit,
    alAbrirProgreso: () -> Unit,
    alAbrirPerfil: () -> Unit,
    alAbrirPro: () -> Unit,
    alAbrirEncuesta: () -> Unit,
    alAbrirCreditos: () -> Unit,
) {
    // Un dato curioso al azar cada vez que se abre la app
    val datoCurioso = remember { contenido.datosCuriosos.random() }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // Saludo y resumen
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Hola, ${primerNombre(nombre)}", style = MaterialTheme.typography.headlineMedium, color = Morado)
                Text("Modo Estudio", style = MaterialTheme.typography.titleMedium, color = TextoSuave)
            }
            Column(Modifier.clip(CircleShape).clickable(onClick = alAbrirPerfil)) { Avatar(nombre, 48.dp) }
        }
        TarjetaResumen(estadisticas)

        // Aviso educativo: se muestra una sola vez, aquí
        Tarjeta(color = MoradoClaro, borde = MoradoClaro) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Iconos.Info, contentDescription = null, tint = Morado, modifier = Modifier.size(22.dp))
                Text(
                    "$AVISO_EDUCATIVO. Sirve para estudiar, no para interpretar muestras de pacientes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoradoOscuro,
                )
            }
        }

        // Menú
        val quizzesRestantes = (Config.QUIZZES_GRATIS_POR_DIA - estadisticas.quizzesHoy).coerceAtLeast(0)
        TarjetaMenu(Iconos.Tarjetas, colorDeCelula("basophil"), "Flashcards",
            "Imagen por delante, ficha de la célula por detrás", alPulsar = alAbrirFlashcards)
        TarjetaMenu(Iconos.Pregunta, RojoSuave, "Quiz de ${Config.PREGUNTAS_QUIZ} preguntas",
            if (plan.esPro) "Feedback inmediato · ilimitados" else "Feedback inmediato · te quedan $quizzesRestantes hoy",
            alPulsar = alEmpezarQuiz)
        TarjetaMenu(Iconos.Cronometro, colorDeCelula("monocyte"), "Modo examen",
            "${Config.PREGUNTAS_EXAMEN} preguntas con cronómetro de ${Config.MINUTOS_EXAMEN} min",
            etiqueta = "PRO", bloqueada = !plan.esPro, alPulsar = alEmpezarExamen)
        TarjetaMenu(Iconos.Laboratorio, colorDeCelula("neutrophil"), "Modo Laboratorio",
            "Conteo diferencial de 100 células con la IA y reporte PDF",
            etiqueta = "PRO", bloqueada = !plan.esPro, alPulsar = alAbrirLaboratorio)
        TarjetaMenu(Iconos.Camara, RojoSuave, "Foto propia",
            "Sube una foto de una célula y pregúntale a la IA (BETA)",
            etiqueta = "PRO", bloqueada = !plan.esPro, alPulsar = alAbrirFoto)
        TarjetaMenu(Iconos.Grafico, colorDeCelula("lymphocyte"), "Mi progreso",
            "Puntajes, aciertos por célula y errores para repasar", alPulsar = alAbrirProgreso)
        when (plan.tipo) {
            TipoPlan.GRATIS -> TarjetaMenu(Iconos.Estrella, Dorado, "Hazte Pro",
                "Quizzes ilimitados y modo examen por ${Config.PRECIO_PRO}", alPulsar = alAbrirPro)
            TipoPlan.PRUEBA -> TarjetaMenu(Iconos.Estrella, Dorado, "Prueba Pro activa",
                "Te quedan ${dias(plan.diasRestantes)} · ver el plan Pro", alPulsar = alAbrirPro)
            TipoPlan.PRO -> {}
        }
        TarjetaMenu(Iconos.Comentario, colorDeCelula("eosinophil"), "Encuesta",
            "Cuéntanos qué te parece la app (prueba piloto)", alPulsar = alAbrirEncuesta)
        TarjetaMenu(Iconos.Documento, TextoSuave, "Créditos",
            "Referencias, imágenes y privacidad", alPulsar = alAbrirCreditos)

        // Dato curioso
        Tarjeta {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("¿Sabías que…?", style = MaterialTheme.typography.titleMedium, color = Morado)
                TextoConFormato(datoCurioso)
            }
        }
    }
}

/** Resumen: "Llevas X quizzes · Y % de aciertos · racha de Z días". */
@Composable
private fun TarjetaResumen(estadisticas: Estadisticas) {
    Tarjeta(color = Morado, borde = Morado) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Iconos.Fuego, contentDescription = null, tint = Color(0xFFFFB86B), modifier = Modifier.size(34.dp))
            Text(
                if (estadisticas.quizzes == 0 && estadisticas.racha == 0) {
                    "Aún no haces quizzes. ¡Empieza hoy tu racha!"
                } else {
                    "Llevas ${estadisticas.quizzes} ${if (estadisticas.quizzes == 1) "quiz" else "quizzes"} · " +
                        "${estadisticas.porcentaje} % de aciertos · racha de ${dias(estadisticas.racha)}"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }
    }
}

/** Tarjeta del menú: ícono, título y una línea de descripción. */
@Composable
private fun TarjetaMenu(
    icono: ImageVector,
    color: Color,
    titulo: String,
    descripcion: String,
    etiqueta: String? = null,
    bloqueada: Boolean = false,
    alPulsar: () -> Unit,
) {
    Tarjeta(Modifier.fillMaxWidth(), alPulsar = alPulsar) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoEnCaja(icono, color)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(titulo, style = MaterialTheme.typography.titleMedium)
                    if (etiqueta != null) Etiqueta(etiqueta)
                }
                Text(descripcion, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
            Icon(
                if (bloqueada) Iconos.Candado else Iconos.Siguiente,
                contentDescription = null,
                tint = TextoSuave,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** "1 día" o "3 días". */
fun dias(n: Int): String = if (n == 1) "1 día" else "$n días"
