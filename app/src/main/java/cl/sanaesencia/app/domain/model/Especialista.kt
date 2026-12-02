package cl.sanaesencia.app.domain.model

import java.time.DayOfWeek

/**
 * Profesional del centro. Puede ejercer una o más especialidades
 * y atiende en un conjunto fijo de días de la semana.
 */
data class Especialista(
    val id: String = "",
    val nombreCompleto: String,
    val especialidades: List<Especialidad> = emptyList(),
    val diasAtencion: Set<DayOfWeek> = emptySet(),
    val descripcion: String = "",
    val email: String = "",
    val telefono: String = "",
    val imagenUrl: String? = null
) {
    /** Nombre corto para UI (alias de nombreCompleto). */
    val nombreCorto: String
        get() = nombreCompleto

    /** Especialidades como texto: "Psicología, Terapia Floral". */
    val especialidadesLabel: String
        get() = especialidades.joinToString(", ") { it.displayName }

    /** Indica si el profesional atiende el día de la semana dado. */
    fun atiendeEn(dia: DayOfWeek): Boolean = dia in diasAtencion
}
