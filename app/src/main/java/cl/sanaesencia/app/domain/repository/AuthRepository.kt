package cl.sanaesencia.app.domain.repository

import cl.sanaesencia.app.domain.ApiResultado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Contrato de autenticación: login, registro, logout y
 * estado de la sesión (tokens JWT del backend).
 */
interface AuthRepository {
    /** Emite true cuando hay sesión activa (para navegación). */
    val haySesion: Flow<Boolean>

    /** Señal de que la sesión expiró y no se pudo refrescar. */
    val sesionExpirada: SharedFlow<Unit>

    /** Inicia sesión con RUT + contraseña. Guarda tokens y perfil. */
    suspend fun login(run: String, runDv: String, password: String): ApiResultado<Unit>

    /** Registra un paciente nuevo e inicia sesión automáticamente. */
    suspend fun registrar(
        run: String,
        runDv: String,
        email: String,
        password: String,
        primerNombre: String,
        segundoNombre: String?,
        apellidoPaterno: String,
        apellidoMaterno: String,
        telefono: String,
        fechaNacimiento: String?,
        direccion: String?
    ): ApiResultado<Unit>

    /** Cierra sesión: revoca el refresh token y limpia datos locales. */
    suspend fun logout()
}
