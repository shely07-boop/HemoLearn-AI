// Punto de entrada de la app: carga el contenido, las imágenes y la base de datos,
// y decide qué pantalla mostrar.
package ec.edu.yachaytech.hemolearn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import ec.edu.yachaytech.hemolearn.datos.BancoImagenes
import ec.edu.yachaytech.hemolearn.datos.BaseDeDatos
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.datos.ImagenCelula
import ec.edu.yachaytech.hemolearn.datos.Pregunta
import ec.edu.yachaytech.hemolearn.datos.ProgresoDao
import ec.edu.yachaytech.hemolearn.datos.calcularEstadisticas
import ec.edu.yachaytech.hemolearn.datos.empezarPrueba
import ec.edu.yachaytech.hemolearn.datos.estadoPlan
import ec.edu.yachaytech.hemolearn.datos.hoyComoTexto
import ec.edu.yachaytech.hemolearn.datos.registrarApertura
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import ec.edu.yachaytech.hemolearn.ui.Iconos
import ec.edu.yachaytech.hemolearn.ui.PantallaBienvenida
import ec.edu.yachaytech.hemolearn.ui.PantallaCreditos
import ec.edu.yachaytech.hemolearn.ui.PantallaEncuesta
import ec.edu.yachaytech.hemolearn.ui.PantallaExamen
import ec.edu.yachaytech.hemolearn.ui.PantallaFlashcards
import ec.edu.yachaytech.hemolearn.ui.PantallaFoto
import ec.edu.yachaytech.hemolearn.ui.PantallaInicio
import ec.edu.yachaytech.hemolearn.ui.PantallaLaboratorio
import ec.edu.yachaytech.hemolearn.ui.PantallaPerfil
import ec.edu.yachaytech.hemolearn.ui.PantallaPlanes
import ec.edu.yachaytech.hemolearn.ui.PantallaPro
import ec.edu.yachaytech.hemolearn.ui.PantallaProgreso
import ec.edu.yachaytech.hemolearn.ui.PantallaQuiz
import ec.edu.yachaytech.hemolearn.ui.PantallaRegistro
import ec.edu.yachaytech.hemolearn.ui.PantallaVerificarModelo
import ec.edu.yachaytech.hemolearn.ui.TemaHemoLearn
import kotlinx.coroutines.launch

/** Las pantallas de la app. */
enum class Pantalla {
    BIENVENIDA, REGISTRO, PLANES,                       // solo al abrir la app / la primera vez
    INICIO, FLASHCARDS, QUIZ, EXAMEN, PROGRESO, PERFIL, PRO, ENCUESTA, CREDITOS,
    LABORATORIO, FOTO, VERIFICAR_MODELO,                // funciones de IA
}

class MainActivity : ComponentActivity() {
    // El modelo de IA se carga una sola vez, la primera vez que se usa
    private var clasificador: ClasificadorCelulas? = null

    private fun obtenerClasificador(): ClasificadorCelulas =
        clasificador ?: ClasificadorCelulas(this).also { clasificador = it }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Todo está dentro de la app: no se necesita internet
        val contenido = ContenidoEducativo.cargar(this)
        val imagenes = BancoImagenes.cargarTodas(this, contenido.clases)
        val progresoDao = BaseDeDatos.obtener(this).progresoDao()

        setContent {
            TemaHemoLearn {
                AppHemoLearn(contenido, imagenes, progresoDao) { obtenerClasificador() }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        clasificador?.cerrar()   // liberar la memoria del modelo (si llegó a cargarse)
    }
}

/**
 * Guarda qué pantalla se está viendo y cambia entre ellas.
 * @param clasificador devuelve el modelo de IA (se carga solo cuando se necesita).
 */
@Composable
fun AppHemoLearn(contenido: ContenidoEducativo, imagenes: List<ImagenCelula>, dao: ProgresoDao, clasificador: () -> ClasificadorCelulas) {
    var pantalla by remember { mutableStateOf(Pantalla.BIENVENIDA) }
    var preguntas by remember { mutableStateOf(emptyList<Pregunta>()) }   // preguntas del quiz o examen actual
    var esRepaso by remember { mutableStateOf(false) }
    var mostrarLimite by remember { mutableStateOf(false) }               // aviso de "ya hiciste tus 3 quizzes"
    val corrutinas = rememberCoroutineScope()

    // Datos guardados en Room: la app se actualiza sola cuando cambian
    val perfil by remember { dao.perfil() }.collectAsState(initial = null)
    val resultados by remember { dao.resultados() }.collectAsState(initial = emptyList())
    val respuestas by remember { dao.respuestas() }.collectAsState(initial = emptyList())
    val errores by remember { dao.errores() }.collectAsState(initial = emptyList())
    val dias by remember { dao.diasEstudio() }.collectAsState(initial = emptyList())

    val estadisticas = remember(resultados, respuestas, dias) { calcularEstadisticas(contenido, resultados, respuestas, dias) }
    val plan = estadoPlan(perfil)

    val irAlInicio = { pantalla = Pantalla.INICIO }

    /** Quiz de 5 preguntas. En el plan gratis hay un límite por día. */
    fun empezarQuiz() {
        if (!plan.esPro && estadisticas.quizzesHoy >= Config.QUIZZES_GRATIS_POR_DIA) {
            mostrarLimite = true
            return
        }
        preguntas = BancoImagenes.crearQuiz(imagenes, contenido.clases, Config.PREGUNTAS_QUIZ)
        esRepaso = false
        pantalla = Pantalla.QUIZ
    }

    /** Modo examen (solo Pro). Si no es Pro, se abre la tienda. */
    fun empezarExamen() {
        if (!plan.esPro) {
            pantalla = Pantalla.PRO
            return
        }
        preguntas = BancoImagenes.crearQuiz(imagenes, contenido.clases, Config.PREGUNTAS_EXAMEN)
        pantalla = Pantalla.EXAMEN
    }

    /** Las funciones de IA son Pro: sin Pro se abre la tienda. */
    fun abrirSiEsPro(destino: Pantalla) {
        pantalla = if (plan.esPro) destino else Pantalla.PRO
    }
    val irALaTienda = { pantalla = Pantalla.PRO }

    // El botón "atrás" del teléfono vuelve al inicio (en el inicio y en el registro, cierra la app)
    val pantallasSinAtras = setOf(Pantalla.BIENVENIDA, Pantalla.REGISTRO, Pantalla.PLANES, Pantalla.INICIO)
    BackHandler(enabled = pantalla !in pantallasSinAtras) { irAlInicio() }

    // Crossfade: transición suave al cambiar de pantalla
    Crossfade(targetState = pantalla, animationSpec = tween(250), label = "pantallas") { actual ->
        when (actual) {
            Pantalla.BIENVENIDA -> PantallaBienvenida(alTerminar = {
                corrutinas.launch {
                    val guardado = dao.leerPerfil()
                    if (guardado == null) {
                        pantalla = Pantalla.REGISTRO
                    } else {
                        dao.guardarPerfil(registrarApertura(guardado))
                        pantalla = Pantalla.INICIO
                    }
                }
            })

            Pantalla.REGISTRO -> PantallaRegistro(alGuardar = { nuevo ->
                corrutinas.launch {
                    dao.guardarPerfil(registrarApertura(nuevo))
                    pantalla = Pantalla.PLANES
                }
            })

            Pantalla.PLANES -> PantallaPlanes(
                nombre = perfil?.nombre ?: "",
                alElegirGratis = irAlInicio,
                alElegirPrueba = {
                    corrutinas.launch {
                        dao.leerPerfil()?.let { dao.guardarPerfil(empezarPrueba(it)) }
                        pantalla = Pantalla.INICIO
                    }
                },
            )

            Pantalla.INICIO -> PantallaInicio(
                contenido = contenido,
                nombre = perfil?.nombre ?: "",
                plan = plan,
                estadisticas = estadisticas,
                alAbrirFlashcards = { pantalla = Pantalla.FLASHCARDS },
                alEmpezarQuiz = { empezarQuiz() },
                alEmpezarExamen = { empezarExamen() },
                alAbrirLaboratorio = { abrirSiEsPro(Pantalla.LABORATORIO) },
                alAbrirFoto = { abrirSiEsPro(Pantalla.FOTO) },
                alAbrirProgreso = { pantalla = Pantalla.PROGRESO },
                alAbrirPerfil = { pantalla = Pantalla.PERFIL },
                alAbrirPro = { pantalla = Pantalla.PRO },
                alAbrirEncuesta = { pantalla = Pantalla.ENCUESTA },
                alAbrirCreditos = { pantalla = Pantalla.CREDITOS },
            )

            Pantalla.FLASHCARDS -> PantallaFlashcards(
                contenido = contenido,
                imagenes = imagenes,
                clasificador = clasificador(),
                esPro = plan.esPro,
                alNecesitaPro = irALaTienda,
                // Cada tarjeta vista suma al día de hoy (10 tarjetas = el día cuenta para la racha)
                alVerTarjeta = {
                    corrutinas.launch {
                        val hoy = hoyComoTexto()
                        dao.crearDia(hoy)
                        dao.sumarFlashcard(hoy)
                    }
                },
                alVolver = irAlInicio,
            )

            // key(preguntas): si cambian las preguntas, el quiz empieza de cero
            Pantalla.QUIZ -> key(preguntas) {
                PantallaQuiz(
                    preguntas = preguntas,
                    contenido = contenido,
                    progresoDao = dao,
                    clasificador = clasificador(),
                    esPro = plan.esPro,
                    esRepaso = esRepaso,
                    alRepetir = if (esRepaso) null else ({ empezarQuiz() }),
                    alNecesitaPro = irALaTienda,
                    alVolver = irAlInicio,
                )
            }

            Pantalla.EXAMEN -> key(preguntas) {
                PantallaExamen(preguntas, contenido, dao, alRepetir = { empezarExamen() }, alVolver = irAlInicio)
            }

            Pantalla.PROGRESO -> PantallaProgreso(
                contenido = contenido,
                estadisticas = estadisticas,
                resultados = resultados,
                errores = errores,
                alRepasarErrores = { lista ->
                    preguntas = BancoImagenes.crearRepaso(lista, contenido.clases)
                    esRepaso = true
                    pantalla = Pantalla.QUIZ
                },
                alHacerQuiz = { empezarQuiz() },
                alVolver = irAlInicio,
            )

            Pantalla.PERFIL -> perfil?.let {
                PantallaPerfil(
                    perfil = it,
                    plan = plan,
                    estadisticas = estadisticas,
                    alGuardar = { cambiado -> corrutinas.launch { dao.guardarPerfil(cambiado) } },
                    alAbrirPro = { pantalla = Pantalla.PRO },
                    alVolver = irAlInicio,
                )
            }

            Pantalla.PRO -> perfil?.let { PantallaPro(it, plan, dao, alVolver = irAlInicio) }

            Pantalla.ENCUESTA -> PantallaEncuesta(dao, alVolver = irAlInicio)

            Pantalla.CREDITOS -> PantallaCreditos(contenido, alVerificarModelo = { pantalla = Pantalla.VERIFICAR_MODELO }, alVolver = irAlInicio)

            Pantalla.LABORATORIO -> PantallaLaboratorio(contenido, imagenes, clasificador(), estudiante = perfil?.nombre ?: "", alVolver = irAlInicio)

            Pantalla.FOTO -> PantallaFoto(contenido, clasificador(), alVolver = irAlInicio)

            Pantalla.VERIFICAR_MODELO -> PantallaVerificarModelo(clasificador(), alVolver = { pantalla = Pantalla.CREDITOS })
        }
    }

    // Aviso cuando se acaban los quizzes gratis del día
    if (mostrarLimite) {
        AlertDialog(
            onDismissRequest = { mostrarLimite = false },
            icon = { Icon(Iconos.Candado, contentDescription = null) },
            title = { Text("Ya hiciste tus ${Config.QUIZZES_GRATIS_POR_DIA} quizzes de hoy") },
            text = {
                Text(
                    "En el plan gratis puedes hacer ${Config.QUIZZES_GRATIS_POR_DIA} quizzes al día. Mañana tendrás más. " +
                        "Mientras tanto puedes estudiar con las flashcards o repasar tus errores en Mi progreso. " +
                        "Con Pro, los quizzes son ilimitados."
                )
            },
            confirmButton = {
                TextButton(onClick = { mostrarLimite = false; pantalla = Pantalla.PRO }) { Text("Ver plan Pro") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarLimite = false }) { Text("Entendido") }
            },
        )
    }
}
