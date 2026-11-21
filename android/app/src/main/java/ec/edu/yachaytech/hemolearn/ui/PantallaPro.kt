// Tienda "Hazte Pro": qué incluye hoy, qué llega después, precio, formulario y código de canje.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.Config
import ec.edu.yachaytech.hemolearn.datos.CodigosCanje
import ec.edu.yachaytech.hemolearn.datos.EstadoPlan
import ec.edu.yachaytech.hemolearn.datos.Perfil
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.TipoPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaPro(perfil: Perfil, plan: EstadoPlan, progresoDao: ProgresoDao, alVolver: () -> Unit) {
    val context = LocalContext.current
    val corrutinas = rememberCoroutineScope()
    var codigo by remember { mutableStateOf("") }
    var comprobando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }       // resultado al activar un código
    var avisoEnlace by remember { mutableStateOf(false) }           // el enlace del formulario no está configurado

    PantallaBase(titulo = "Hazte Pro", alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            // Encabezado con el precio
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Morado, RojoSuave)))
                    .padding(20.dp),
            ) {
                Icon(Iconos.Estrella, contentDescription = null, tint = Color(0xFFFFD27A), modifier = Modifier.size(36.dp))
                Text("HemoLearn Pro", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(Config.PRECIO_PRO, style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text(Config.DETALLE_PRECIO.replaceFirstChar { it.uppercase() } + " · se activa en este celular",
                    style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            }

            if (plan.tipo == TipoPlan.PRO) {
                Tarjeta(Modifier.fillMaxWidth(), color = VerdeAciertoClaro, borde = VerdeAciertoClaro) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Iconos.Correcto, contentDescription = null, tint = VerdeAcierto)
                        Text("Tu plan Pro está activo. ¡Gracias por apoyar HemoLearn AI!", color = VerdeAcierto,
                            style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else if (plan.tipo == TipoPlan.PRUEBA) {
                Text("Estás en la prueba gratis: te quedan ${dias(plan.diasRestantes)}.", color = Morado,
                    style = MaterialTheme.typography.titleMedium)
            }

            // Lo que incluye hoy
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Incluye hoy", style = MaterialTheme.typography.titleMedium)
                    Beneficio(Iconos.Repetir, "Quizzes ilimitados", "El plan gratis tiene ${Config.QUIZZES_GRATIS_POR_DIA} quizzes al día")
                    Beneficio(Iconos.Cronometro, "Modo examen",
                        "${Config.PREGUNTAS_EXAMEN} preguntas con cronómetro de ${Config.MINUTOS_EXAMEN} min y revisión al final")
                    Beneficio(Iconos.Tarjetas, "Todo lo del plan gratis", "Flashcards, quiz, progreso, racha y logros")
                }
            }

            // Lo que llega después (todavía no está disponible)
            Tarjeta(Modifier.fillMaxWidth(), color = Fondo) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Próximamente", style = MaterialTheme.typography.titleMedium)
                        Etiqueta("AÚN NO DISPONIBLE", TextoSuave)
                    }
                    Beneficio(Iconos.Chat, "Pregúntale a la IA", "Resuelve dudas sobre las células", proximamente = true)
                    Beneficio(Iconos.Laboratorio, "Modo Laboratorio de práctica", "Conteo diferencial con reporte PDF", proximamente = true)
                    Beneficio(Iconos.Camara, "Subir foto propia (BETA)", "Clasificación con IA de tus imágenes", proximamente = true)
                    Text("Estas funciones todavía no existen en la app; llegarán en próximas actualizaciones.",
                        style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }

            if (plan.tipo != TipoPlan.PRO) {
                // Paso 1: solicitar el Pro con el formulario
                Button(
                    onClick = { avisoEnlace = !abrirEnlace(context, Config.ENLACE_FORMULARIO) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Iconos.AbrirEnlace, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Solicitar Plan Pro", style = MaterialTheme.typography.titleMedium)
                }
                if (avisoEnlace) {
                    Text("El enlace del formulario aún no está configurado.", color = RojoError, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Completa el formulario con el correo de tu perfil y te enviaremos las instrucciones de pago " +
                        "y tu código de activación.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("Correo de tu perfil: ${perfil.correo}", style = MaterialTheme.typography.bodySmall, color = TextoSuave)

                // Paso 2: escribir el código de activación
                Tarjeta(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Iconos.Llave, contentDescription = null, tint = Morado)
                            Text("¿Ya tienes tu código?", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = codigo,
                            onValueChange = { codigo = it.uppercase(); mensaje = null },
                            label = { Text("Código de activación") },
                            placeholder = { Text("HEMO-XXXX-XXXX") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            enabled = codigo.isNotBlank() && !comprobando,
                            onClick = {
                                comprobando = true
                                corrutinas.launch {
                                    // La comprobación tarda un poco (hash lento), así que se hace fuera del hilo principal
                                    val valido = withContext(Dispatchers.Default) { CodigosCanje.esValido(context, codigo) }
                                    if (valido) {
                                        progresoDao.guardarPerfil(perfil.copy(proActivo = true))
                                        mensaje = "¡Listo! Tu plan Pro está activo."
                                    } else {
                                        mensaje = "Código no válido. Revisa que esté bien escrito (formato HEMO-XXXX-XXXX)."
                                    }
                                    comprobando = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            if (comprobando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Text("Activar Pro")
                        }
                        mensaje?.let {
                            Text(it, color = if (it.startsWith("¡Listo")) VerdeAcierto else RojoError, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/** Un beneficio del plan: ícono, título y descripción. Los "próximamente" se ven más apagados. */
@Composable
private fun Beneficio(icono: ImageVector, titulo: String, descripcion: String, proximamente: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconoEnCaja(icono, if (proximamente) TextoSuave else Morado, 40.dp)
        Column {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = if (proximamente) TextoSuave else TextoPrincipal)
            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}
