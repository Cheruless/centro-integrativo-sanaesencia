package cl.sanaesencia.app.data.local

import androidx.room.TypeConverter
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.EstadoCita
import java.time.LocalDate
import java.time.LocalTime

/**
 * Conversores de tipos complejos para Room.
 * Obligatorio si se agrega un tipo nuevo a una entidad.
 */
class Converters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it) }

    @TypeConverter
    fun fromEspecialidad(value: Especialidad?): String? = value?.name

    @TypeConverter
    fun toEspecialidad(value: String?): Especialidad? = value?.let { Especialidad.valueOf(it) }

    @TypeConverter
    fun fromEstadoCita(value: EstadoCita?): String? = value?.name

    @TypeConverter
    fun toEstadoCita(value: String?): EstadoCita? = value?.let { EstadoCita.valueOf(it) }
}
