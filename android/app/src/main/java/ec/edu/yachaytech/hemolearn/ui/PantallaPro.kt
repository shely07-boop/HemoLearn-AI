// Tienda "Hazte Pro": qué incluye, precio, formulario para solicitarlo y código de canje.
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.Config
import ec.edu.yachaytech.hemolearn.R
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
    var codigoValido by remember { mutableStateOf<Boolean?>(null) }    // null = todavía no se comprobó
    var avisoEnlace by remember { mutableStateOf(false) }               // el enlace del formulario no está configurado

    PantallaBase(titulo = stringResource(R.string.pro_titulo), alVolver = alVolver) { margenes ->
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
                Text(stringResource(R.string.pro_nombre), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(Config.PRECIO_PRO, style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text(stringResource(R.string.pro_pago_unico), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            }

            if (plan.tipo == TipoPlan.PRO) {
                Tarjeta(Modifier.fillMaxWidth(), color = VerdeAciertoClaro, borde = VerdeAciertoClaro) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Iconos.Correcto, contentDescription = null, tint = VerdeAcierto)
                        Text(stringResource(R.string.pro_activo), color = VerdeAcierto, style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else if (plan.tipo == TipoPlan.PRUEBA) {
                Text(stringResource(R.string.pro_en_prueba, dias(plan.diasRestantes)), color = Morado, style = MaterialTheme.typography.titleMedium)
            }

            // Lo que incluye el plan Pro (todo ya está disponible)
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.pro_incluye), style = MaterialTheme.typography.titleMedium)
                    Beneficio(Iconos.Repetir, stringResource(R.string.beneficio_ilimitados),
                        stringResource(R.string.beneficio_ilimitados_desc, Config.QUIZZES_GRATIS_POR_DIA))
                    Beneficio(Iconos.Cronometro, stringResource(R.string.menu_examen),
                        stringResource(R.string.beneficio_examen_desc, Config.PREGUNTAS_EXAMEN, Config.MINUTOS_EXAMEN))
                    Beneficio(Iconos.Chat, stringResource(R.string.ia_preguntar), stringResource(R.string.beneficio_ia_desc))
                    Beneficio(Iconos.Laboratorio, stringResource(R.string.beneficio_lab), stringResource(R.string.beneficio_lab_desc))
                    Beneficio(Iconos.Camara, stringResource(R.string.beneficio_foto), stringResource(R.string.beneficio_foto_desc))
                    Beneficio(Iconos.Tarjetas, stringResource(R.string.beneficio_todo_gratis), stringResource(R.string.beneficio_todo_gratis_desc))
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
                    Text("  " + stringResource(R.string.pro_solicitar), style = MaterialTheme.typography.titleMedium)
                }
                if (avisoEnlace) {
                    Text(stringResource(R.string.pro_enlace_falta), color = RojoError, style = MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.pro_formulario_nota), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.pro_tu_correo, perfil.correo), style = MaterialTheme.typography.bodySmall, color = TextoSuave)

                // Paso 2: escribir el código de activación
                Tarjeta(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Iconos.Llave, contentDescription = null, tint = Morado)
                            Text(stringResource(R.string.pro_tienes_codigo), style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = codigo,
                            onValueChange = { codigo = it.uppercase(); codigoValido = null },
                            label = { Text(stringResource(R.string.pro_codigo)) },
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
                                    if (valido) progresoDao.guardarPerfil(perfil.copy(proActivo = true))
                                    codigoValido = valido
                                    comprobando = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            if (comprobando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.pro_activar))
                        }
                        when (codigoValido) {
                            true -> Text(stringResource(R.string.pro_codigo_ok), color = VerdeAcierto)
                            false -> Text(stringResource(R.string.pro_codigo_error), color = RojoError)
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

/** Un beneficio del plan: ícono, título y descripción. */
@Composable
private fun Beneficio(icono: ImageVector, titulo: String, descripcion: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconoEnCaja(icono, Morado, 40.dp)
        Column {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = TextoPrincipal)
            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}
