package cl.sanaesencia.app.data.remote.dto

/**
 * Cuerpo de error estándar del backend: { code, message, details }.
 */
data class ErrorResponseDto(
    val code: String? = null,
    val message: String? = null,
    val details: String? = null
)
