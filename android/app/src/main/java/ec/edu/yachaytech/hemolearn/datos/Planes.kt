// Plan del estudiante: Gratis, Pro de prueba (7 días) o Pro (activado con un código de canje).
package ec.edu.yachaytech.hemolearn.datos

import ec.edu.yachaytech.hemolearn.Config
import kotlin.math.ceil

const val UN_DIA_MS = 24L * 60 * 60 * 1000
private const val UNA_HORA_MS = 60L * 60 * 1000

enum class TipoPlan { GRATIS, PRUEBA, PRO }

/** El plan actual y, si está en prueba, cuántos días le quedan. */
data class EstadoPlan(val tipo: TipoPlan, val diasRestantes: Int = 0, val pruebaTerminada: Boolean = false) {
    val esPro: Boolean get() = tipo != TipoPlan.GRATIS
    val nombre: String
        get() = when (tipo) {
            TipoPlan.GRATIS -> "Plan Gratis"
            TipoPlan.PRUEBA -> "Pro · prueba gratis"
            TipoPlan.PRO -> "Plan Pro"
        }
}

/** Calcula el plan a partir del perfil guardado. */
fun estadoPlan(perfil: Perfil?, ahora: Long = System.currentTimeMillis()): EstadoPlan = when {
    perfil == null -> EstadoPlan(TipoPlan.GRATIS)
    perfil.proActivo -> EstadoPlan(TipoPlan.PRO)
    perfil.finPrueba > ahora -> {
        val dias = ceil((perfil.finPrueba - ahora).toDouble() / UN_DIA_MS).toInt()
        EstadoPlan(TipoPlan.PRUEBA, diasRestantes = dias)
    }
    else -> EstadoPlan(TipoPlan.GRATIS, pruebaTerminada = perfil.finPrueba > 0)
}

/** Empieza la prueba Pro: termina dentro de DIAS_PRUEBA días. */
fun empezarPrueba(perfil: Perfil, ahora: Long = System.currentTimeMillis()): Perfil =
    perfil.copy(finPrueba = ahora + Config.DIAS_PRUEBA * UN_DIA_MS)

/**
 * Se llama cada vez que se abre la app. Si la fecha del celular es anterior a la última apertura
 * (alguien atrasó el reloj para alargar la prueba), la prueba se da por terminada.
 */
fun registrarApertura(perfil: Perfil, ahora: Long = System.currentTimeMillis()): Perfil {
    val relojAtrasado = ahora < perfil.ultimaApertura - UNA_HORA_MS
    val finPrueba = if (relojAtrasado && perfil.finPrueba > 0) 1L else perfil.finPrueba
    return perfil.copy(finPrueba = finPrueba, ultimaApertura = maxOf(ahora, perfil.ultimaApertura))
}
