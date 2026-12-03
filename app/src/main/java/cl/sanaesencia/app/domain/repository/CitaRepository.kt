package cl.sanaesencia.app.domain.repository

import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.BloqueDisponible
import cl.sanaesencia.app.domain.model.Cita
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.EstadoCita
import java.time.LocalDate
import java.time.LocalTime

/**
 * Contrato para el acceso a citas médicas.
 * Las citas se guardan también en Room para verlas sin conexión.
 */
interface CitaRepository {
    /** Bloques de 30 min disponibles de un especialista en una fecha. */
    suspend fun getDisponibilidad(
        especialistaId: String,
        fecha: LocalDate,
        especialidad: Especialidad
    ): ApiResultado<List<BloqueDisponible>>

    /** Lista las citas del paciente (red + caché Room). */
    suspend fun getCitas(estado: EstadoCita? = null): ApiResultado<List<Cita>>

    /** Devuelve las citas guardadas localmente (sin red). */
    suspend fun getCitasOffline(): List<Cita>

    /** Crea una cita en estado PENDIENTE. */
    suspend fun agendarCita(
        especialistaId: String,
        especialidad: Especialidad,
        fecha: LocalDate,
        hora: LocalTime,
        notas: String?
    ): ApiResultado<Cita>

    /** Cambia el estado de la cita a CANCELADA. */
    suspend fun cancelarCita(id: String): ApiResultado<Cita>

    /** Confirma el pago y pasa la cita de PENDIENTE a CONFIRMADA. */
    suspend fun pagarCita(id: String): ApiResultado<Cita>
}
