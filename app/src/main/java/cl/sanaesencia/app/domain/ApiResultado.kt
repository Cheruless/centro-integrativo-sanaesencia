package cl.sanaesencia.app.domain

/**
 * Resultado uniforme de una llamada a la API o a la red.
 * Evita try/catch disperso en repositorios y pantallas.
 */
sealed class ApiResultado<out T> {
    /** La operación terminó bien con los datos esperados. */
    data class Exito<T>(val datos: T) : ApiResultado<T>()

    /** El servidor respondió con un error de negocio (código y mensaje). */
    data class ErrorApi(
        val code: String,
        val message: String,
        val details: String? = null
    ) : ApiResultado<Nothing>()

    /** No hubo conexión o la red falló antes de obtener respuesta. */
    data class ErrorRed(val causa: Throwable) : ApiResultado<Nothing>()

    /** La sesión expiró y no se pudo refrescar el token. */
    data object SesionExpirada : ApiResultado<Nothing>()

    /** Devuelve los datos si es Exito, o null en cualquier error. */
    fun datosONull(): T? = (this as? Exito)?.datos

    /** Indica si la operación fue exitosa. */
    val esExito: Boolean get() = this is Exito
}
