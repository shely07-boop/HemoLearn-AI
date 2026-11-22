// Base de datos local (Room). Todo se guarda solo en este celular: perfil, puntajes, respuestas,
// errores para repasar, días de estudio (racha) y encuestas.
package ec.edu.yachaytech.hemolearn.datos

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Tipos de quiz que se guardan. */
object Modo {
    const val QUIZ = "quiz"       // quiz normal de 5 preguntas
    const val REPASO = "repaso"   // repaso de errores (no cuenta para el límite ni para el promedio)
    const val EXAMEN = "examen"   // modo examen (Pro)
}

/** Tabla "perfil": los datos del estudiante. Solo hay un perfil por celular (id = 1). */
@Entity(tableName = "perfil")
data class Perfil(
    @PrimaryKey val id: Int = 1,
    val nombre: String,
    val correo: String,
    val carrera: String = "",
    val universidad: String = "",
    val semestre: String = "",
    val fechaRegistro: Long = System.currentTimeMillis(),
    val finPrueba: Long = 0,          // cuándo termina la prueba Pro (0 = nunca la pidió)
    val proActivo: Boolean = false,   // true cuando canjeó un código Pro
    val ultimaApertura: Long = 0,     // última vez que abrió la app (para notar si atrasan el reloj)
)

/** Tabla "resultados": un quiz terminado, con cuántas preguntas acertó. */
@Entity(tableName = "resultados")
data class ResultadoQuiz(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,          // milisegundos desde 1970 (System.currentTimeMillis())
    val aciertos: Int,
    val total: Int,
    val modo: String = Modo.QUIZ,
)

/** Tabla "respuestas": cada pregunta respondida (sirve para los aciertos por tipo de célula). */
@Entity(tableName = "respuestas")
data class Respuesta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val clase: String,        // la célula que era en realidad
    val acerto: Boolean,
)

/** Tabla "errores": una pregunta que el estudiante respondió mal, para repasarla después. */
@Entity(tableName = "errores")
data class RespuestaIncorrecta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val rutaImagen: String,     // imagen que se mostró
    val claseCorrecta: String,  // lo que era en realidad
    val claseElegida: String,   // lo que respondió el estudiante
)

/** Tabla "dias_estudio": cuántas flashcards vio cada día (por ejemplo dia = "2026-11-21"). */
@Entity(tableName = "dias_estudio")
data class DiaEstudio(
    @PrimaryKey val dia: String,
    val flashcards: Int,
)

/** Tabla "encuestas": respuestas de la encuesta de satisfacción (no guarda nombre ni correo). */
@Entity(tableName = "encuestas")
data class RespuestaEncuesta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val utilidad: Int,        // 1 a 5
    val facilidad: Int,       // 1 a 5
    val pagaria: String,      // código: "si", "talvez" o "no" (el texto se traduce al mostrarlo)
    val mejoras: String,      // texto libre
)

/** Consultas a la base de datos. Las funciones "suspend" se llaman desde una corrutina. */
@Dao
interface ProgresoDao {
    // ----- Perfil -----
    /** Guarda el perfil (lo crea o lo reemplaza). */
    @Upsert
    suspend fun guardarPerfil(perfil: Perfil)

    /** El perfil, actualizado automáticamente (Flow). null si todavía no se registró. */
    @Query("SELECT * FROM perfil WHERE id = 1")
    fun perfil(): Flow<Perfil?>

    /** Lee el perfil una sola vez. */
    @Query("SELECT * FROM perfil WHERE id = 1")
    suspend fun leerPerfil(): Perfil?

    // ----- Quizzes -----
    @Insert
    suspend fun guardarResultado(resultado: ResultadoQuiz)

    @Insert
    suspend fun guardarRespuesta(respuesta: Respuesta)

    @Insert
    suspend fun guardarError(error: RespuestaIncorrecta)

    /** Borra los errores guardados de una imagen (cuando el estudiante ya la acierta). */
    @Query("DELETE FROM errores WHERE rutaImagen = :ruta")
    suspend fun borrarErroresDeImagen(ruta: String)

    /** Resultados, del más reciente al más antiguo. */
    @Query("SELECT * FROM resultados ORDER BY fecha DESC")
    fun resultados(): Flow<List<ResultadoQuiz>>

    @Query("SELECT * FROM respuestas")
    fun respuestas(): Flow<List<Respuesta>>

    /** Errores pendientes de repasar, del más reciente al más antiguo. */
    @Query("SELECT * FROM errores ORDER BY fecha DESC")
    fun errores(): Flow<List<RespuestaIncorrecta>>

    // ----- Flashcards vistas (para la racha) -----
    /** Crea el día con 0 flashcards si todavía no existe. */
    @Query("INSERT OR IGNORE INTO dias_estudio (dia, flashcards) VALUES (:dia, 0)")
    suspend fun crearDia(dia: String)

    /** Suma una flashcard vista a ese día. */
    @Query("UPDATE dias_estudio SET flashcards = flashcards + 1 WHERE dia = :dia")
    suspend fun sumarFlashcard(dia: String)

    @Query("SELECT * FROM dias_estudio")
    fun diasEstudio(): Flow<List<DiaEstudio>>

    // ----- Encuesta -----
    @Insert
    suspend fun guardarEncuesta(encuesta: RespuestaEncuesta)

    @Query("SELECT * FROM encuestas ORDER BY fecha")
    fun encuestas(): Flow<List<RespuestaEncuesta>>
}

/** La base de datos de la app (archivo "hemolearn.db" dentro del teléfono). */
@Database(
    entities = [
        Perfil::class, ResultadoQuiz::class, Respuesta::class,
        RespuestaIncorrecta::class, DiaEstudio::class, RespuestaEncuesta::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class BaseDeDatos : RoomDatabase() {
    abstract fun progresoDao(): ProgresoDao

    companion object {
        @Volatile
        private var instancia: BaseDeDatos? = null

        /** Devuelve siempre la misma base de datos (se crea la primera vez). */
        fun obtener(context: Context): BaseDeDatos =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, BaseDeDatos::class.java, "hemolearn.db")
                    // Si cambia la versión, se borra la base vieja (solo había datos de prueba de la v0.1)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}
