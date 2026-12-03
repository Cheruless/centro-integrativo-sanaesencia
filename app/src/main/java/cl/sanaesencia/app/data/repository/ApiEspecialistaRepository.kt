package cl.sanaesencia.app.data.repository

import cl.sanaesencia.app.data.remote.api.ClinicaApi
import cl.sanaesencia.app.data.remote.mapper.toDomain
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.Especialista
import cl.sanaesencia.app.domain.repository.EspecialistaRepository
import java.time.DayOfWeek

/**
 * Implementación REST de EspecialistaRepository contra clinica-service.
 */
class ApiEspecialistaRepository(
    private val clinicaApi: ClinicaApi
) : EspecialistaRepository {

    override suspend fun getEspecialistas(
        especialidad: Especialidad?,
        dia: DayOfWeek?
    ): ApiResultado<List<Especialista>> {
        return try {
            val resp = clinicaApi.listarEspecialistas(
                especialidad = especialidad?.name,
                dia = dia?.value
            )
            if (resp.isSuccessful) {
                ApiResultado.Exito(resp.body().orEmpty().map { it.toDomain() })
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun getEspecialistaById(id: String): ApiResultado<Especialista> {
        return try {
            val resp = clinicaApi.verEspecialista(id)
            if (resp.isSuccessful) {
                val dto = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                ApiResultado.Exito(dto.toDomain())
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun getEspecialistasByEspecialidad(e: Especialidad): ApiResultado<List<Especialista>> =
        getEspecialistas(especialidad = e)
}
