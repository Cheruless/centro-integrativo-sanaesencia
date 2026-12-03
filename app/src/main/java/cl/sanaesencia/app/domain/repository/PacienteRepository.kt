package cl.sanaesencia.app.domain.repository

import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Paciente
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato para la gestión del perfil del paciente.
 * El perfil se consulta y actualiza contra auth-service.
 */
interface PacienteRepository {
    /** Snapshot local del paciente (para UI offline básica). */
    val pacienteActual: StateFlow<Paciente?>

    /** Carga el snapshot local del paciente tras el login. */
    suspend fun cargarSnapshot()

    /** Descarga el perfil desde el backend. */
    suspend fun refrescarPerfil(): ApiResultado<Paciente>

    /** Actualiza los datos editables del perfil. */
    suspend fun actualizarPerfil(paciente: Paciente): ApiResultado<Paciente>

    /** Sube la foto de perfil y devuelve la URL pública. */
    suspend fun subirFoto(bytes: ByteArray, nombreArchivo: String): ApiResultado<String>

    /** Elimina la foto de perfil del backend. */
    suspend fun eliminarFoto(): ApiResultado<Unit>
}
