package cl.sanaesencia.app.data.remote.dto

import java.time.LocalDate

/** Especialidad del catálogo clínico. */
data class EspecialidadDto(
    val id: Long,
    val codigo: String,
    val nombre: String,
    val descripcion: String,
    val precioBase: Long,
    val bloquesPorSesion: Int,
    val duracionBloqueMin: Int
)

/** Profesional del centro con sus especialidades y días de atención. */
data class EspecialistaDto(
    val id: String,
    val nombreCompleto: String,
    val descripcion: String? = null,
    val email: String? = null,
    val telefono: String? = null,
    val imagenUrl: String? = null,
    val diasAtencion: Set<Int> = emptySet(),
    val especialidades: List<EspecialidadDto> = emptyList()
)

/** Cita tal como la devuelve clinica-service. */
data class CitaDto(
    val id: String,
    val especialistaId: String,
    val especialistaNombre: String? = null,
    val especialidadId: Long,
    val especialidadNombre: String? = null,
    val fecha: LocalDate,
    val hora: String,
    val horaFin: String,
    val duracionMinutos: Int,
    val precio: Long,
    val notas: String? = null,
    val estado: String
)

/** Cuerpo para crear una cita. */
data class CrearCitaRequestDto(
    val especialistaId: String,
    val especialidadId: Long,
    val fecha: LocalDate,
    val hora: String,
    val notas: String? = null
)

/** Bloque horario de 30 minutos con su disponibilidad. */
data class BloqueDto(
    val horaInicio: String,
    val horaFin: String,
    val disponible: Boolean
)

/** Respuesta de disponibilidad de un especialista en una fecha. */
data class DisponibilidadDto(
    val especialistaId: String,
    val fecha: LocalDate,
    val especialidadId: Long,
    val bloques: List<BloqueDto> = emptyList()
)
