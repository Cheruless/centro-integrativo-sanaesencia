package cl.sanaesencia.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.EstadoCita
import java.time.LocalDate
import java.time.LocalTime

/**
 * Entidad Room para la caché offline de citas. Guarda los datos
 * denormalizados (sin foreign keys) para poder mostrarlas sin red.
 */
@Entity(tableName = "citas")
data class CitaEntity(
    @PrimaryKey val id: String,
    val fecha: LocalDate,
    val hora: LocalTime,
    val horaFin: LocalTime,
    val duracionMinutos: Int,
    val especialidad: Especialidad,
    val especialistaId: String,
    val especialistaNombre: String,
    val precio: Long,
    val notas: String? = null,
    val estado: EstadoCita = EstadoCita.PENDIENTE
)
