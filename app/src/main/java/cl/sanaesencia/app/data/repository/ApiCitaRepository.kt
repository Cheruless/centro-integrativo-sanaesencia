package cl.sanaesencia.app.data.repository

import cl.sanaesencia.app.data.local.CitaDao
import cl.sanaesencia.app.data.remote.EspecialidadCatalogo
import cl.sanaesencia.app.data.remote.api.ClinicaApi
import cl.sanaesencia.app.data.remote.dto.CrearCitaRequestDto
import cl.sanaesencia.app.data.remote.mapper.toDomain
import cl.sanaesencia.app.data.remote.mapper.toEntity
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.BloqueDisponible
import cl.sanaesencia.app.domain.model.Cita
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.EstadoCita
import cl.sanaesencia.app.domain.repository.CitaRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Implementación REST de CitaRepository contra clinica-service.
 * Cada cita descargada se guarda en Room para verla sin conexión.
 */
class ApiCitaRepository(
    private val clinicaApi: ClinicaApi,
    private val citaDao: CitaDao,
    private val catalogo: EspecialidadCatalogo
) : CitaRepository {

    override suspend fun getDisponibilidad(
        especialistaId: String,
        fecha: LocalDate,
        especialidad: Especialidad
    ): ApiResultado<List<BloqueDisponible>> {
        return try {
            val resp = clinicaApi.verDisponibilidad(
                especialistaId = especialistaId,
                fecha = fecha.format(DateTimeFormatter.ISO_LOCAL_DATE),
                especialidadId = catalogo.idDe(especialidad)
            )
            if (resp.isSuccessful) {
                ApiResultado.Exito(resp.body()?.bloques.orEmpty().map { it.toDomain() })
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun getCitas(estado: EstadoCita?): ApiResultado<List<Cita>> {
        return try {
            val resp = clinicaApi.listarCitas(estado?.name)
            if (resp.isSuccessful) {
                val citas = resp.body().orEmpty().map { it.toDomain(catalogo) }
                citaDao.reemplazarTodo(citas.map { it.toEntity() })
                ApiResultado.Exito(citas)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun getCitasOffline(): List<Cita> =
        citaDao.getAll().map { it.toDomain() }

    override suspend fun agendarCita(
        especialistaId: String,
        especialidad: Especialidad,
        fecha: LocalDate,
        hora: LocalTime,
        notas: String?
    ): ApiResultado<Cita> {
        return try {
            val body = CrearCitaRequestDto(
                especialistaId = especialistaId,
                especialidadId = catalogo.idDe(especialidad),
                fecha = fecha,
                hora = hora.format(DateTimeFormatter.ofPattern("HH:mm")),
                notas = notas
            )
            val resp = clinicaApi.crearCita(body)
            if (resp.isSuccessful) {
                val dto = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                val cita = dto.toDomain(catalogo)
                citaDao.insertAll(listOf(cita.toEntity()))
                ApiResultado.Exito(cita)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun cancelarCita(id: String): ApiResultado<Cita> =
        transicion(id) { clinicaApi.cancelarCita(id) }

    override suspend fun pagarCita(id: String): ApiResultado<Cita> =
        transicion(id) { clinicaApi.confirmarPago(id) }

    private suspend fun transicion(
        id: String,
        llamada: suspend () -> retrofit2.Response<cl.sanaesencia.app.data.remote.dto.CitaDto>
    ): ApiResultado<Cita> {
        return try {
            val resp = llamada()
            if (resp.isSuccessful) {
                val dto = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                val cita = dto.toDomain(catalogo)
                citaDao.insertAll(listOf(cita.toEntity()))
                ApiResultado.Exito(cita)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }
}
