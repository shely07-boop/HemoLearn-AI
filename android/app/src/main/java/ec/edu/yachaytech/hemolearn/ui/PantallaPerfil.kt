// Mi perfil: datos del estudiante (se pueden editar), plan actual, racha y logros.
package ec.edu.yachaytech.hemolearn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.EstadoPlan
import ec.edu.yachaytech.hemolearn.datos.Estadisticas
import ec.edu.yachaytech.hemolearn.datos.Logro
import ec.edu.yachaytech.hemolearn.datos.Perfil
import ec.edu.yachaytech.hemolearn.datos.TipoPlan

@Composable
fun PantallaPerfil(
    perfil: Perfil,
    plan: EstadoPlan,
    estadisticas: Estadisticas,
    alGuardar: (Perfil) -> Unit,
    alAbrirPro: () -> Unit,
    alVolver: () -> Unit,
) {
    var editando by remember { mutableStateOf(false) }

    PantallaBase(
        titulo = if (editando) "Editar perfil" else "Mi perfil",
        alVolver = if (editando) ({ editando = false }) else alVolver,
        acciones = {
            if (!editando) IconButton(onClick = { editando = true }) { Icon(Iconos.Editar, contentDescription = "Editar perfil") }
        },
    ) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            if (editando) {
                FormularioPerfil(inicial = perfil, textoBoton = "Guardar cambios") {
                    alGuardar(it)
                    editando = false
                }
                return@Column
            }

            // Datos del estudiante
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Avatar(perfil.nombre, 72.dp)
                Column {
                    Text(perfil.nombre, style = MaterialTheme.typography.titleLarge)
                    Text(perfil.correo, style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
                    val estudios = listOf(perfil.carrera, perfil.universidad,
                        perfil.semestre.takeIf { it.isNotBlank() }?.let { "Semestre $it" } ?: "")
                        .filter { it.isNotBlank() }
                    if (estudios.isNotEmpty()) {
                        Text(estudios.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                    }
                }
            }

            TarjetaPlan(plan, alAbrirPro)

            // Racha
            Tarjeta(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconoEnCaja(Iconos.Fuego, RojoSuave)
                    Column {
                        Text("Racha de ${dias(estadisticas.racha)}", style = MaterialTheme.typography.titleMedium)
                        Text("Tu mejor racha: ${dias(estadisticas.mejorRacha)}. Cuenta un día con un quiz terminado " +
                            "o 10 flashcards vistas.", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                    }
                }
            }

            // Logros, en dos columnas
            val obtenidos = estadisticas.logros.count { it.obtenido }
            Text("Logros ($obtenidos de ${estadisticas.logros.size})", style = MaterialTheme.typography.titleMedium)
            for (fila in estadisticas.logros.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (logro in fila) TarjetaLogro(logro, Modifier.weight(1f))
                    if (fila.size == 1) Column(Modifier.weight(1f)) {}
                }
            }
        }
    }
}

/** Plan actual y, si está en prueba, cuántos días quedan. */
@Composable
private fun TarjetaPlan(plan: EstadoPlan, alAbrirPro: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth(), borde = if (plan.esPro) Dorado else Borde) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoEnCaja(Iconos.Estrella, Dorado)
                Column {
                    Text("Plan actual", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                    Text(plan.nombre, style = MaterialTheme.typography.titleLarge)
                }
            }
            val detalle = when (plan.tipo) {
                TipoPlan.PRO -> "Activado con código. ¡Gracias por apoyar HemoLearn AI!"
                TipoPlan.PRUEBA -> "Te quedan ${dias(plan.diasRestantes)} de prueba gratis. Después vuelves al plan gratis, sin cobros."
                TipoPlan.GRATIS -> if (plan.pruebaTerminada) "Tu prueba Pro terminó. Sigues con flashcards, quiz (3 al día) y progreso."
                else "Flashcards, quiz (3 al día) y progreso."
            }
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
            if (plan.tipo != TipoPlan.PRO) {
                Button(onClick = alAbrirPro, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Hazte Pro")
                }
            }
        }
    }
}

/** Un logro: con color si ya se obtuvo, gris si está pendiente. */
@Composable
private fun TarjetaLogro(logro: Logro, modifier: Modifier) {
    val color = when {
        !logro.obtenido -> TextoSuave.copy(alpha = 0.5f)
        logro.clase != null -> colorDeCelula(logro.clase)
        else -> Dorado
    }
    Tarjeta(modifier.height(150.dp), color = if (logro.obtenido) Color.White else Fondo) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconoEnCaja(if (logro.obtenido) Iconos.Trofeo else Iconos.Candado, color, 40.dp)
            Text(logro.titulo, style = MaterialTheme.typography.titleSmall,
                color = if (logro.obtenido) TextoPrincipal else TextoSuave)
            Text(logro.descripcion, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}
