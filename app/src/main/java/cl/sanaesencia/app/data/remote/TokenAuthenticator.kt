package cl.sanaesencia.app.data.remote

import cl.sanaesencia.app.data.remote.api.AuthApi
import cl.sanaesencia.app.data.remote.dto.RefreshRequestDto
import cl.sanaesencia.app.data.token.TokenStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Cuando el servidor responde 401, intenta refrescar el access token
 * y reintenta la petición una sola vez. Si el refresh falla, limpia la sesión.
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val authApi: AuthApi
) : Authenticator {

    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Evita bucles: solo reintenta una vez.
        if (responseCount(response) >= 2) return null

        val nuevosTokens = runBlocking {
            mutex.withLock {
                // Otro hilo pudo refrescar ya: si el token cambió, reintentar con él.
                val accessActual = tokenStore.obtenerAccess()
                val headerPrevia = response.request.header("Authorization")?.removePrefix("Bearer ")
                if (accessActual != null && accessActual != headerPrevia) return@withLock accessActual

                val refresh = tokenStore.obtenerRefresh() ?: return@withLock null
                try {
                    val resp = authApi.refrescar(RefreshRequestDto(refresh))
                    if (resp.isSuccessful) {
                        val body = resp.body() ?: return@withLock null
                        tokenStore.guardarTokens(body.accessToken, body.refreshToken)
                        body.accessToken
                    } else {
                        tokenStore.limpiar()
                        null
                    }
                } catch (e: Exception) {
                    tokenStore.limpiar()
                    null
                }
            }
        } ?: return null

        return response.request.newBuilder()
            .header("Authorization", "Bearer $nuevosTokens")
            .build()
    }

    private fun contarRespuestas(response: Response): Int {
        var actual: Response? = response
        var n = 1
        while (actual?.priorResponse != null) {
            n++
            actual = actual.priorResponse
        }
        return n
    }

    private fun responseCount(response: Response): Int = contarRespuestas(response)
}
