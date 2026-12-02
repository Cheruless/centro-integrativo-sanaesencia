package cl.sanaesencia.app.data.repository

import cl.sanaesencia.app.data.remote.dto.LoginRequestDto
import cl.sanaesencia.app.data.remote.dto.RefreshRequestDto
import cl.sanaesencia.app.data.remote.dto.RegistroRequestDto
import cl.sanaesencia.app.data.remote.api.AuthApi
import cl.sanaesencia.app.data.remote.mapper.aLocalDateOrNull
import cl.sanaesencia.app.data.remote.mapper.runALong
import cl.sanaesencia.app.data.token.TokenStore
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Implementación REST de AuthRepository contra auth-service.
 * Guarda tokens y perfil en TokenStore tras cada login exitoso.
 */
class ApiAuthRepository(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
    private val onSesionIniciada: suspend () -> Unit = {}
) : AuthRepository {

    private val _sesionExpirada = MutableSharedFlow<Unit>()
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada

    override val haySesion: Flow<Boolean> = tokenStore.haySesionFlow

    override suspend fun login(run: String, runDv: String, password: String): ApiResultado<Unit> {
        return try {
            val resp = authApi.login(LoginRequestDto(run.runALong(), runDv, password))
            if (resp.isSuccessful) {
                val body = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía del servidor")
                tokenStore.guardar(body.accessToken, body.refreshToken, tokenStore.aJson(body.paciente))
                onSesionIniciada()
                ApiResultado.Exito(Unit)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun registrar(
        run: String, runDv: String, email: String, password: String,
        primerNombre: String, segundoNombre: String?, apellidoPaterno: String,
        apellidoMaterno: String, telefono: String, fechaNacimiento: String?, direccion: String?
    ): ApiResultado<Unit> {
        return try {
            val body = RegistroRequestDto(
                runNumero = run.runALong(),
                runDv = runDv,
                email = email,
                password = password,
                primerNombre = primerNombre,
                segundoNombre = segundoNombre,
                apellidoPaterno = apellidoPaterno,
                apellidoMaterno = apellidoMaterno,
                telefono = telefono,
                fechaNacimiento = fechaNacimiento.aLocalDateOrNull(),
                direccion = direccion
            )
            val resp = authApi.registrar(body)
            if (resp.isSuccessful) {
                val auth = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía del servidor")
                tokenStore.guardar(auth.accessToken, auth.refreshToken, tokenStore.aJson(auth.paciente))
                onSesionIniciada()
                ApiResultado.Exito(Unit)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun logout() {
        try {
            val refresh = tokenStore.obtenerRefresh()
            if (!refresh.isNullOrBlank()) {
                authApi.logout(RefreshRequestDto(refresh))
            }
        } catch (_: Exception) {
            // Aunque falle el servidor, se limpia la sesión local.
        }
        tokenStore.limpiar()
    }

    /** Marca la sesión como expirada (usa el TokenAuthenticator). */
    suspend fun notificarSesionExpirada() {
        _sesionExpirada.emit(Unit)
    }
}

/** Traduce una respuesta HTTP de error al resultado de dominio. */
internal fun parsearError(httpCode: Int, errorBody: String?): ApiResultado.ErrorApi {
    val (code, message, details) = try {
        val gson = com.google.gson.Gson()
        val dto = gson.fromJson(errorBody, cl.sanaesencia.app.data.remote.dto.ErrorResponseDto::class.java)
        Triple(dto.code ?: "ERROR", dto.message ?: "Error del servidor", dto.details)
    } catch (_: Exception) {
        Triple("ERROR_HTTP_$httpCode", "Error del servidor (HTTP $httpCode)", null)
    }
    return ApiResultado.ErrorApi(code, message, details)
}
