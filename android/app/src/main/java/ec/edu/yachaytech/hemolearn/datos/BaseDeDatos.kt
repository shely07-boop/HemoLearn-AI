// Base de datos local (Room) donde se guarda el progreso: puntajes de los quizzes y errores.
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
import kotlinx.coroutines.flow.Flow

/** Tabla "resultados": un quiz terminado, con cuántas preguntas acertó. */
@Entity(tableName = "resultados")
data class ResultadoQuiz(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,          // milisegundos desde 1970 (System.currentTimeMillis())
    val aciertos: Int,
    val total: Int,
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

/** Consultas a la base de datos. Las funciones "suspend" se llaman desde una corrutina. */
@Dao
interface ProgresoDao {
    @Insert
    suspend fun guardarResultado(resultado: ResultadoQuiz)

    @Insert
    suspend fun guardarError(error: RespuestaIncorrecta)

    /** Borra los errores guardados de una imagen (cuando el estudiante ya la acierta). */
    @Query("DELETE FROM errores WHERE rutaImagen = :ruta")
    suspend fun borrarErroresDeImagen(ruta: String)

    /** Lista de resultados, del más reciente al más antiguo. Se actualiza sola (Flow). */
    @Query("SELECT * FROM resultados ORDER BY fecha DESC")
    fun resultados(): Flow<List<ResultadoQuiz>>

    /** Lista de errores pendientes de repasar, del más reciente al más antiguo. */
    @Query("SELECT * FROM errores ORDER BY fecha DESC")
    fun errores(): Flow<List<RespuestaIncorrecta>>
}

/** La base de datos de la app (archivo "hemolearn.db" dentro del teléfono). */
@Database(entities = [ResultadoQuiz::class, RespuestaIncorrecta::class], version = 1, exportSchema = false)
abstract class BaseDeDatos : RoomDatabase() {
    abstract fun progresoDao(): ProgresoDao

    companion object {
        @Volatile
        private var instancia: BaseDeDatos? = null

        /** Devuelve siempre la misma base de datos (se crea la primera vez). */
        fun obtener(context: Context): BaseDeDatos =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, BaseDeDatos::class.java, "hemolearn.db")
                    .build()
                    .also { instancia = it }
            }
    }
}
