// Regla de alertas del Modo Laboratorio. Es la misma lógica que regla_salud (sección 10 del notebook),
// con sus 7 casos de prueba en app/src/test. Solo para práctica: no es un resultado clínico.
package ec.edu.yachaytech.hemolearn.ia

enum class Alerta { CONTEO_INSUFICIENTE, NEUTROFILIA_RELATIVA, LINFOPENIA_RELATIVA }

/** Resultado de la regla: total de células, porcentaje de cada clase y alertas. */
data class ResultadoSalud(val total: Int, val porcentajes: Map<String, Double>, val alertas: List<Alerta>)

const val MINIMO_CELULAS = 100

/** @param conteos células de cada clase, por ejemplo {"neutrophil": 60, "lymphocyte": 30, ...} */
fun reglaSalud(conteos: Map<String, Int>, clases: List<String>): ResultadoSalud {
    val total = conteos.values.sum()
    val porcentajes = clases.associateWith { if (total == 0) 0.0 else 100.0 * (conteos[it] ?: 0) / total }

    // Con menos de 100 células el diferencial no es confiable
    if (total < MINIMO_CELULAS) return ResultadoSalud(total, porcentajes, listOf(Alerta.CONTEO_INSUFICIENTE))

    val alertas = mutableListOf<Alerta>()
    if (porcentajes.getValue("neutrophil") > 75) alertas.add(Alerta.NEUTROFILIA_RELATIVA)
    if (porcentajes.getValue("lymphocyte") < 20) alertas.add(Alerta.LINFOPENIA_RELATIVA)
    return ResultadoSalud(total, porcentajes, alertas)
}
