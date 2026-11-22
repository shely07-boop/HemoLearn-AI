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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.Config
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.EstadoPlan
import ec.edu.yachaytech.hemolearn.datos.Estadisticas
import ec.edu.yachaytech.hemolearn.datos.Logro
import ec.edu.yachaytech.hemolearn.datos.Perfil
import ec.edu.yachaytech.hemolearn.datos.TipoLogro
import ec.edu.yachaytech.hemolearn.datos.TipoPlan

@Composable
fun PantallaPerfil(
    perfil: Perfil,
    contenido: ContenidoEducativo,
    plan: EstadoPlan,
    estadisticas: Estadisticas,
    alGuardar: (Perfil) -> Unit,
    alAbrirPro: () -> Unit,
    alVolver: () -> Unit,
) {
    var editando by remember { mutableStateOf(false) }

    PantallaBase(
        titulo = stringResource(if (editando) R.string.perfil_editar else R.string.perfil_titulo),
        alVolver = if (editando) ({ editando = false }) else alVolver,
        acciones = {
            if (!editando) IconButton(onClick = { editando = true }) { Icon(Iconos.Editar, contentDescription = stringResource(R.string.perfil_editar)) }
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
                FormularioPerfil(inicial = perfil, textoBoton = stringResource(R.string.guardar_cambios)) {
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
                        if (perfil.semestre.isBlank()) "" else stringResource(R.string.semestre_n, perfil.semestre))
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
                        Text(stringResource(R.string.perfil_racha, dias(estadisticas.racha)), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.perfil_racha_detalle, dias(estadisticas.mejorRacha)), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                    }
                }
            }

            // Logros, en dos columnas
            val obtenidos = estadisticas.logros.count { it.obtenido }
            Text(stringResource(R.string.perfil_logros, obtenidos, estadisticas.logros.size), style = MaterialTheme.typography.titleMedium)
            for (fila in estadisticas.logros.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (logro in fila) TarjetaLogro(logro, contenido, Modifier.weight(1f))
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
                    Text(stringResource(R.string.plan_actual), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                    Text(stringResource(nombrePlan(plan)), style = MaterialTheme.typography.titleLarge)
                }
            }
            val detalle = when (plan.tipo) {
                TipoPlan.PRO -> stringResource(R.string.plan_pro_detalle)
                TipoPlan.PRUEBA -> stringResource(R.string.plan_prueba_detalle, dias(plan.diasRestantes))
                TipoPlan.GRATIS -> if (plan.pruebaTerminada) stringResource(R.string.plan_prueba_terminada, Config.QUIZZES_GRATIS_POR_DIA)
                else stringResource(R.string.plan_gratis_detalle, Config.QUIZZES_GRATIS_POR_DIA)
            }
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
            if (plan.tipo != TipoPlan.PRO) {
                Button(onClick = alAbrirPro, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(R.string.pro_titulo))
                }
            }
        }
    }
}

/** Un logro: con color si ya se obtuvo, gris si está pendiente. */
@Composable
private fun TarjetaLogro(logro: Logro, contenido: ContenidoEducativo, modifier: Modifier) {
    val color = when {
        !logro.obtenido -> TextoSuave.copy(alpha = 0.5f)
        logro.clase != null -> colorDeCelula(logro.clase)
        else -> Dorado
    }
    Tarjeta(modifier.height(150.dp), color = if (logro.obtenido) Color.White else Fondo) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconoEnCaja(if (logro.obtenido) Iconos.Trofeo else Iconos.Candado, color, 40.dp)
            Text(tituloLogro(logro, contenido), style = MaterialTheme.typography.titleSmall,
                color = if (logro.obtenido) TextoPrincipal else TextoSuave)
            Text(descripcionLogro(logro), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
    }
}

/** Nombre del plan (id del texto en strings.xml). */
fun nombrePlan(plan: EstadoPlan): Int = when (plan.tipo) {
    TipoPlan.GRATIS -> R.string.plan_gratis
    TipoPlan.PRUEBA -> R.string.plan_prueba
    TipoPlan.PRO -> R.string.plan_pro
}

/** Título de un logro (los de dominio llevan el nombre de la célula). */
@Composable
private fun tituloLogro(logro: Logro, contenido: ContenidoEducativo): String = when (logro.tipo) {
    TipoLogro.PRIMER_QUIZ -> stringResource(R.string.logro_primer_quiz)
    TipoLogro.PERFECTO -> stringResource(R.string.logro_perfecto)
    TipoLogro.RACHA_7_DIAS -> stringResource(R.string.logro_racha)
    TipoLogro.DOMINIO_CELULA -> stringResource(R.string.logro_dominio, contenido.celula(logro.clase!!).nombre)
}

/** Descripción de un logro. */
@Composable
private fun descripcionLogro(logro: Logro): String = stringResource(
    when (logro.tipo) {
        TipoLogro.PRIMER_QUIZ -> R.string.logro_primer_quiz_desc
        TipoLogro.PERFECTO -> R.string.logro_perfecto_desc
        TipoLogro.RACHA_7_DIAS -> R.string.logro_racha_desc
        TipoLogro.DOMINIO_CELULA -> R.string.logro_dominio_desc
    }
)
