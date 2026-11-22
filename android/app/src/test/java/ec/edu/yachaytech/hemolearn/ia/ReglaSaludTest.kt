// Los mismos 7 casos de prueba de regla_salud del notebook (sección 10).
package ec.edu.yachaytech.hemolearn.ia

import ec.edu.yachaytech.hemolearn.ia.Alerta.CONTEO_INSUFICIENTE
import ec.edu.yachaytech.hemolearn.ia.Alerta.LINFOPENIA_RELATIVA
import ec.edu.yachaytech.hemolearn.ia.Alerta.NEUTROFILIA_RELATIVA
import org.junit.Assert.assertEquals
import org.junit.Test

class ReglaSaludTest {
    private val clases = listOf("basophil", "eosinophil", "lymphocyte", "monocyte", "neutrophil")

    private fun conteo(neu: Int, lin: Int, mon: Int, eos: Int, bas: Int) =
        mapOf("neutrophil" to neu, "lymphocyte" to lin, "monocyte" to mon, "eosinophil" to eos, "basophil" to bas)

    private fun comprobar(conteos: Map<String, Int>, esperado: List<Alerta>) =
        assertEquals(esperado, reglaSalud(conteos, clases).alertas)

    @Test fun menosDe100Celulas() = comprobar(conteo(30, 15, 3, 1, 1), listOf(CONTEO_INSUFICIENTE))
    @Test fun noventaYNueveCelulas() = comprobar(conteo(60, 30, 6, 2, 1), listOf(CONTEO_INSUFICIENTE))
    @Test fun frotisNormal() = comprobar(conteo(60, 30, 6, 3, 1), emptyList())
    @Test fun neutrofiliaYLinfopenia() = comprobar(conteo(80, 12, 5, 2, 1), listOf(NEUTROFILIA_RELATIVA, LINFOPENIA_RELATIVA))
    @Test fun soloLinfopenia() = comprobar(conteo(70, 15, 10, 4, 1), listOf(LINFOPENIA_RELATIVA))
    @Test fun limitesExactos() = comprobar(conteo(150, 40, 6, 3, 1), emptyList())
    @Test fun justoPorEncimaDe75() = comprobar(conteo(151, 40, 5, 3, 1), listOf(NEUTROFILIA_RELATIVA))
}
