package cl.sanaesencia.app.data.remote.api

import cl.sanaesencia.app.data.remote.dto.CitaDto
import cl.sanaesencia.app.data.remote.dto.CrearCitaRequestDto
import cl.sanaesencia.app.data.remote.dto.DisponibilidadDto
import cl.sanaesencia.app.data.remote.dto.EspecialidadDto
import cl.sanaesencia.app.data.remote.dto.EspecialistaDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de clinica-service (puerto 8082): catálogo médico,
 * agenda de disponibilidad y ciclo de vida de citas.
 */
interface ClinicaApi {

    @GET("especialidades")
    suspend fun listarEspecialidades(): Response<List<EspecialidadDto>>

    @GET("especialistas")
    suspend fun listarEspecialistas(
        @Query("especialidad") especialidad: String? = null,
        @Query("dia") dia: Int? = null
    ): Response<List<EspecialistaDto>>

    @GET("especialistas/{id}")
    suspend fun verEspecialista(@Path("id") id: String): Response<EspecialistaDto>

    @GET("agenda/disponibilidad")
    suspend fun verDisponibilidad(
        @Query("especialistaId") especialistaId: String,
        @Query("fecha") fecha: String,
        @Query("especialidadId") especialidadId: Long
    ): Response<DisponibilidadDto>

    @POST("citas")
    suspend fun crearCita(@Body body: CrearCitaRequestDto): Response<CitaDto>

    @GET("citas")
    suspend fun listarCitas(
        @Query("estado") estado: String? = null
    ): Response<List<CitaDto>>

    @GET("citas/{id}")
    suspend fun verCita(@Path("id") id: String): Response<CitaDto>

    @POST("citas/{id}/confirmar-pago")
    suspend fun confirmarPago(@Path("id") id: String): Response<CitaDto>

    @POST("citas/{id}/cancelar")
    suspend fun cancelarCita(@Path("id") id: String): Response<CitaDto>

    @POST("citas/{id}/realizar")
    suspend fun realizarCita(@Path("id") id: String): Response<CitaDto>
}
