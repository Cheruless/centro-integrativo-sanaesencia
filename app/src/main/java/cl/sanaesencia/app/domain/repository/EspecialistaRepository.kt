package cl.sanaesencia.app.domain.repository

import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.Especialista
import java.time.DayOfWeek

/**
 * Contrato para el acceso al catálogo de especialistas.
 * Permite buscar profesionales por id o por especialidad.
 */
interface EspecialistaRepository {
    /** Lista especialistas, con filtros opcionales por especialidad y día. */
    suspend fun getEspecialistas(
        especialidad: Especialidad? = null,
        dia: DayOfWeek? = null
    ): ApiResultado<List<Especialista>>

    /** Busca un especialista por su id. */
    suspend fun getEspecialistaById(id: String): ApiResultado<Especialista>

    /** Filtra especialistas que ejercen la especialidad dada. */
    suspend fun getEspecialistasByEspecialidad(e: Especialidad): ApiResultado<List<Especialista>>
}
