package cl.sanaesencia.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Base de datos local. Solo conserva la caché de citas para
 * poder consultarlas sin conexión. Los demás datos viven en el backend.
 */
@Database(
    entities = [CitaEntity::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SanaesenciaDatabase : RoomDatabase() {

    abstract val citaDao: CitaDao

    companion object {
        /** Crea la instancia de la base (destructiva: los datos demo ya no aplican). */
        fun crear(context: Context): SanaesenciaDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SanaesenciaDatabase::class.java,
                "sanaesencia.db"
            )
                .fallbackToDestructiveMigration()
                .build()
    }
}
