package cl.sanaesencia.app.data.remote.api

import cl.sanaesencia.app.data.remote.dto.ActualizarPerfilRequestDto
import cl.sanaesencia.app.data.remote.dto.AuthResponseDto
import cl.sanaesencia.app.data.remote.dto.FotoResponseDto
import cl.sanaesencia.app.data.remote.dto.LoginRequestDto
import cl.sanaesencia.app.data.remote.dto.PacienteDto
import cl.sanaesencia.app.data.remote.dto.RefreshRequestDto
import cl.sanaesencia.app.data.remote.dto.RegistroRequestDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part

/**
 * Endpoints de auth-service (puerto 8081): login, registro,
 * tokens y perfil del paciente.
 */
interface AuthApi {

    @POST("auth/register")
    suspend fun registrar(@Body body: RegistroRequestDto): Response<AuthResponseDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): Response<AuthResponseDto>

    @POST("auth/refresh")
    suspend fun refrescar(@Body body: RefreshRequestDto): Response<AuthResponseDto>

    @POST("auth/logout")
    suspend fun logout(@Body body: RefreshRequestDto): Response<Unit>

    @GET("pacientes/me")
    suspend fun verPerfil(): Response<PacienteDto>

    @PUT("pacientes/me")
    suspend fun actualizarPerfil(@Body body: ActualizarPerfilRequestDto): Response<PacienteDto>

    @Multipart
    @POST("pacientes/me/foto")
    suspend fun subirFoto(@Part archivo: MultipartBody.Part): Response<FotoResponseDto>

    @DELETE("pacientes/me/foto")
    suspend fun eliminarFoto(): Response<Unit>
}
