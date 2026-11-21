// Cálculos del progreso: promedio, racha de días seguidos, aciertos por célula y logros.
// No se guardan aparte: se calculan con lo que ya está en la base de datos.
package ec.edu.yachaytech.hemolearn.datos

import ec.edu.yachaytech.hemolearn.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Aciertos de un tipo de célula. */
data class AciertosClase(val clase: String, val aciertos: Int, val total: Int) {
    val porcentaje: Int get() = if (total == 0) 0 else 100 * aciertos / total
}

/** Un logro: obtenido o pendiente. [clase] se usa para pintarlo con el color de la célula. */
data class Logro(val titulo: String, val descripcion: String, val obtenido: Boolean, val clase: String? = null)

data class Estadisticas(
    val quizzes: Int,          // quizzes y exámenes terminados (sin contar repasos)
    val porcentaje: Int,       // % de aciertos en esos quizzes
    val quizzesHoy: Int,       // quizzes normales hechos hoy (para el límite del plan gratis)
    val racha: Int,            // días seguidos estudiando, hasta hoy
    val mejorRacha: Int,
    val porClase: List<AciertosClase>,
    val logros: List<Logro>,
)

/** Día (fecha sin hora) en el que pasó algo guardado en milisegundos. */
fun diaDe(milisegundos: Long): LocalDate =
    Instant.ofEpochMilli(milisegundos).atZone(ZoneId.systemDefault()).toLocalDate()

/** Hoy como texto, por ejemplo "2026-11-21". */
fun hoyComoTexto(): String = LocalDate.now().toString()

fun calcularEstadisticas(
    contenido: ContenidoEducativo,
    resultados: List<ResultadoQuiz>,
    respuestas: List<Respuesta>,
    dias: List<DiaEstudio>,
): Estadisticas {
    val hoy = LocalDate.now()

    // Promedio: solo quizzes y exámenes (el repaso de errores no cuenta)
    val evaluados = resultados.filter { it.modo != Modo.REPASO }
    val totalPreguntas = evaluados.sumOf { it.total }
    val porcentaje = if (totalPreguntas == 0) 0 else 100 * evaluados.sumOf { it.aciertos } / totalPreguntas
    val quizzesHoy = resultados.count { it.modo == Modo.QUIZ && diaDe(it.fecha) == hoy }

    // Un día cuenta para la racha si terminó un quiz o vio suficientes flashcards
    val diasEstudiados = (
        resultados.map { diaDe(it.fecha) } +
            dias.filter { it.flashcards >= Config.FLASHCARDS_PARA_RACHA }.map { LocalDate.parse(it.dia) }
        ).toSet()

    // Racha actual: se cuentan los días seguidos hacia atrás desde hoy (o desde ayer si hoy aún no estudió)
    var racha = 0
    var dia = if (hoy in diasEstudiados) hoy else hoy.minusDays(1)
    while (dia in diasEstudiados) {
        racha++
        dia = dia.minusDays(1)
    }

    // Mejor racha de la historia
    var mejorRacha = 0
    var seguidos = 0
    var anterior: LocalDate? = null
    for (d in diasEstudiados.sorted()) {
        seguidos = if (anterior != null && d == anterior.plusDays(1)) seguidos + 1 else 1
        mejorRacha = maxOf(mejorRacha, seguidos)
        anterior = d
    }

    // Aciertos por tipo de célula (de todas las respuestas, incluido el repaso)
    val porClase = contenido.clases.map { clase ->
        val deEstaClase = respuestas.filter { it.clase == clase }
        AciertosClase(clase, deEstaClase.count { it.acerto }, deEstaClase.size)
    }

    val logros = buildList {
        add(Logro("Primer quiz", "Termina tu primer quiz", evaluados.isNotEmpty()))
        add(
            Logro(
                "5 de 5 perfecto", "Acierta todas las preguntas de un quiz",
                resultados.any { it.modo == Modo.QUIZ && it.total == 5 && it.aciertos == 5 },
            )
        )
        add(Logro("Racha de 7 días", "Estudia 7 días seguidos", mejorRacha >= 7))
        for (c in porClase) {
            add(
                Logro(
                    "Dominas: ${contenido.celula(c.clase).nombre}",
                    "10 respuestas o más con 80 % de aciertos",
                    c.total >= 10 && c.porcentaje >= 80,
                    clase = c.clase,
                )
            )
        }
    }

    return Estadisticas(evaluados.size, porcentaje, quizzesHoy, racha, mejorRacha, porClase, logros)
}
