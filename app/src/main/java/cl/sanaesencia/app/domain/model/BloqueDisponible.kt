package cl.sanaesencia.app.domain.model

import java.time.LocalTime

/**
 * Bloque horario de 30 minutos con su disponibilidad
 * para agendar una cita.
 */
data class BloqueDisponible(
    val horaInicio: LocalTime,
    val horaFin: LocalTime,
    val disponible: Boolean
)
