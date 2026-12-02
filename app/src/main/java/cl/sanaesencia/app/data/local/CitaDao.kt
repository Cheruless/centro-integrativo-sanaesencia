package cl.sanaesencia.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * Acceso a la caché local de citas (tabla `citas`).
 */
@Dao
interface CitaDao {

    @Query("SELECT * FROM citas ORDER BY fecha, hora")
    suspend fun getAll(): List<CitaEntity>

    @Query("SELECT * FROM citas WHERE id = :id")
    suspend fun getById(id: String): CitaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(citas: List<CitaEntity>)

    @Query("DELETE FROM citas")
    suspend fun borrarTodo()

    @Transaction
    suspend fun reemplazarTodo(citas: List<CitaEntity>) {
        borrarTodo()
        insertAll(citas)
    }

    @Query("DELETE FROM citas WHERE id = :id")
    suspend fun deleteById(id: String)
}
