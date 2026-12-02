package cl.sanaesencia.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sanaesencia.app.data.ServiceLocator
import cl.sanaesencia.app.domain.ApiResultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla de autenticación: carga, error y
 * señal de navegación a Home tras un login o registro exitoso.
 */
data class AuthUiState(
    val cargando: Boolean = false,
    val mensajeError: String? = null,
    val navegadoAHome: Boolean = false
)

/**
 * ViewModel de login y registro contra auth-service.
 * Valida entradas locales y traduce ApiResultado a mensajes en español.
 */
class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /** Inicia sesión con run + dígito verificador y contraseña. */
    fun login(run: String, runDv: String, password: String) {
        if (password.length < MIN_PASSWORD) {
            _uiState.value = AuthUiState(mensajeError = "La contraseña debe tener al menos $MIN_PASSWORD caracteres")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(cargando = true)
            val resultado = ServiceLocator.authRepository.login(run, runDv, password)
            _uiState.value = estadoTras(resultado)
        }
    }

    /** Registra un paciente nuevo e inicia sesión automáticamente. */
    fun registrar(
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
    ) {
        if (password.length < MIN_PASSWORD) {
            _uiState.value = AuthUiState(mensajeError = "La contraseña debe tener al menos $MIN_PASSWORD caracteres")
            return
        }
        if (!TELEFONO_REGEX.matches(telefono)) {
            _uiState.value = AuthUiState(mensajeError = "El teléfono debe tener el formato +56 9 1234 5678")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(cargando = true)
            val resultado = ServiceLocator.authRepository.registrar(
                run, runDv, email, password, primerNombre, segundoNombre,
                apellidoPaterno, apellidoMaterno, telefono, fechaNacimiento, direccion
            )
            _uiState.value = estadoTras(resultado)
        }
    }

    /** Marca la navegación a Home como realizada. */
    fun navegacionCompletada() {
        _uiState.value = _uiState.value.copy(navegadoAHome = false)
    }

    /** Limpia el mensaje de error mostrado en pantalla. */
    fun limpiarError() {
        _uiState.value = _uiState.value.copy(mensajeError = null)
    }

    /** Convierte el resultado del repositorio en el estado de la UI. */
    private fun estadoTras(resultado: ApiResultado<Unit>): AuthUiState =
        when (resultado) {
            is ApiResultado.Exito -> AuthUiState(navegadoAHome = true)
            is ApiResultado.ErrorApi -> AuthUiState(
                mensajeError = if (resultado.details.isNullOrBlank()) {
                    resultado.message
                } else {
                    "${resultado.message} (${resultado.details})"
                }
            )
            is ApiResultado.ErrorRed -> AuthUiState(mensajeError = "Sin conexión. Revisa tu red.")
            is ApiResultado.SesionExpirada -> AuthUiState(
                mensajeError = "Tu sesión expiró. Inicia sesión nuevamente."
            )
        }

    private companion object {
        const val MIN_PASSWORD = 4
        val TELEFONO_REGEX = Regex("""^\+56 9 \d{4} \d{4}$""")
    }
}
