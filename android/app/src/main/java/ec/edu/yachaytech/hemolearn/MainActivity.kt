// Punto de entrada de la app: carga el contenido, las imágenes y la base de datos,
// y decide qué pantalla mostrar.
package ec.edu.yachaytech.hemolearn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ec.edu.yachaytech.hemolearn.datos.BancoImagenes
import ec.edu.yachaytech.hemolearn.datos.BaseDeDatos
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.ImagenCelula
import ec.edu.yachaytech.hemolearn.datos.Pregunta
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.ui.PantallaCreditos
import ec.edu.yachaytech.hemolearn.ui.PantallaFlashcards
import ec.edu.yachaytech.hemolearn.ui.PantallaInicio
import ec.edu.yachaytech.hemolearn.ui.PantallaProgreso
import ec.edu.yachaytech.hemolearn.ui.PantallaQuiz
import ec.edu.yachaytech.hemolearn.ui.TemaHemoLearn

/** Las pantallas de la app. */
enum class Pantalla { INICIO, FLASHCARDS, QUIZ, PROGRESO, CREDITOS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Todo está dentro de la app: no se necesita internet
        val contenido = ContenidoEducativo.cargar(this)
        val imagenes = BancoImagenes.cargarTodas(this, contenido.clases)
        val progresoDao = BaseDeDatos.obtener(this).progresoDao()

        setContent {
            TemaHemoLearn {
                AppHemoLearn(contenido, imagenes, progresoDao)
            }
        }
    }
}

/** Guarda qué pantalla se está viendo y cambia entre ellas. */
@Composable
fun AppHemoLearn(contenido: ContenidoEducativo, imagenes: List<ImagenCelula>, progresoDao: ProgresoDao) {
    var pantalla by remember { mutableStateOf(Pantalla.INICIO) }
    var preguntas by remember { mutableStateOf(emptyList<Pregunta>()) }   // preguntas del quiz actual
    var esRepaso by remember { mutableStateOf(false) }

    val irAlInicio = { pantalla = Pantalla.INICIO }

    /** Prepara un quiz nuevo de 5 preguntas al azar y lo abre. */
    fun empezarQuiz() {
        preguntas = BancoImagenes.crearQuiz(imagenes, contenido.clases)
        esRepaso = false
        pantalla = Pantalla.QUIZ
    }

    // El botón "atrás" del teléfono vuelve al inicio (y en el inicio, cierra la app)
    BackHandler(enabled = pantalla != Pantalla.INICIO) { irAlInicio() }

    when (pantalla) {
        Pantalla.INICIO -> PantallaInicio(
            contenido = contenido,
            alAbrirFlashcards = { pantalla = Pantalla.FLASHCARDS },
            alEmpezarQuiz = { empezarQuiz() },
            alAbrirProgreso = { pantalla = Pantalla.PROGRESO },
            alAbrirCreditos = { pantalla = Pantalla.CREDITOS },
        )

        Pantalla.FLASHCARDS -> PantallaFlashcards(contenido, imagenes, alVolver = irAlInicio)

        // key(preguntas): si cambian las preguntas, el quiz empieza de cero
        Pantalla.QUIZ -> key(preguntas) {
            PantallaQuiz(
                preguntas = preguntas,
                contenido = contenido,
                progresoDao = progresoDao,
                esRepaso = esRepaso,
                alRepetir = if (esRepaso) null else ({ empezarQuiz() }),
                alVolver = irAlInicio,
            )
        }

        Pantalla.PROGRESO -> PantallaProgreso(
            contenido = contenido,
            progresoDao = progresoDao,
            alRepasarErrores = { errores ->
                preguntas = BancoImagenes.crearRepaso(errores, contenido.clases)
                esRepaso = true
                pantalla = Pantalla.QUIZ
            },
            alVolver = irAlInicio,
        )

        Pantalla.CREDITOS -> PantallaCreditos(contenido, alVolver = irAlInicio)
    }
}
