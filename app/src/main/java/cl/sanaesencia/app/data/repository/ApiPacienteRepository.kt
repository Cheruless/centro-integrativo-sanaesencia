package cl.sanaesencia.app.data.repository

import cl.sanaesencia.app.data.remote.api.AuthApi
import cl.sanaesencia.app.data.remote.dto.ActualizarPerfilRequestDto
import cl.sanaesencia.app.data.remote.mapper.aLocalDateOrNull
import cl.sanaesencia.app.data.remote.mapper.toDomain
import cl.sanaesencia.app.data.token.TokenStore
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Paciente
import cl.sanaesencia.app.domain.repository.PacienteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Implementación REST de PacienteRepository contra auth-service.
 * Mantiene un snapshot del perfil en memoria y en TokenStore.
 */
class ApiPacienteRepository(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore
) : PacienteRepository {

    private val _pacienteActual = MutableStateFlow<Paciente?>(null)
    override val pacienteActual: StateFlow<Paciente?> = _pacienteActual

    /** Carga el snapshot inicial desde DataStore (al iniciar la app). */
    override suspend fun cargarSnapshot() {
        val json = tokenStore.obtenerPacienteJson() ?: return
        try {
            _pacienteActual.value = tokenStore.desdeJson(json, Paciente::class.java)
        } catch (_: Exception) {
            _pacienteActual.value = null
        }
    }

    override suspend fun refrescarPerfil(): ApiResultado<Paciente> {
        return try {
            val resp = authApi.verPerfil()
            if (resp.isSuccessful) {
                val dto = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                val paciente = dto.toDomain()
                _pacienteActual.value = paciente
                tokenStore.guardarPacienteJson(tokenStore.aJson(paciente))
                ApiResultado.Exito(paciente)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun actualizarPerfil(paciente: Paciente): ApiResultado<Paciente> {
        return try {
            val body = ActualizarPerfilRequestDto(
                primerNombre = paciente.primerNombre,
                segundoNombre = paciente.segundoNombre,
                apellidoPaterno = paciente.apellidoPaterno,
                apellidoMaterno = paciente.apellidoMaterno,
                email = paciente.email,
                telefono = paciente.telefono,
                fechaNacimiento = paciente.fechaNacimiento.aLocalDateOrNull(),
                direccion = paciente.direccion
            )
            val resp = authApi.actualizarPerfil(body)
            if (resp.isSuccessful) {
                val dto = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                val actualizado = dto.toDomain()
                _pacienteActual.value = actualizado
                tokenStore.guardarPacienteJson(tokenStore.aJson(actualizado))
                ApiResultado.Exito(actualizado)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun subirFoto(bytes: ByteArray, nombreArchivo: String): ApiResultado<String> {
        return try {
            val contentType = if (nombreArchivo.endsWith(".png")) "image/png" else "image/jpeg"
            val requestBody = bytes.toRequestBody(contentType.toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("archivo", nombreArchivo, requestBody)
            val resp = authApi.subirFoto(part)
            if (resp.isSuccessful) {
                val url = resp.body()?.fotoUrl ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                _pacienteActual.value = _pacienteActual.value?.copy(fotoUrl = url)
                _pacienteActual.value?.let { tokenStore.guardarPacienteJson(tokenStore.aJson(it)) }
                ApiResultado.Exito(url)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun eliminarFoto(): ApiResultado<Unit> {
        return try {
            val resp = authApi.eliminarFoto()
            if (resp.isSuccessful) {
                _pacienteActual.value = _pacienteActual.value?.copy(fotoUrl = null)
                _pacienteActual.value?.let { tokenStore.guardarPacienteJson(tokenStore.aJson(it)) }
                ApiResultado.Exito(Unit)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }
}
