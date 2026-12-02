package cl.sanaesencia.app.data

import android.content.Context
import cl.sanaesencia.app.BuildConfig
import cl.sanaesencia.app.data.local.SanaesenciaDatabase
import cl.sanaesencia.app.data.remote.AuthInterceptor
import cl.sanaesencia.app.data.remote.EspecialidadCatalogo
import cl.sanaesencia.app.data.remote.RetrofitFactory
import cl.sanaesencia.app.data.remote.TokenAuthenticator
import cl.sanaesencia.app.data.remote.api.AuthApi
import cl.sanaesencia.app.data.remote.api.ClinicaApi
import cl.sanaesencia.app.data.remote.api.TiendaApi
import cl.sanaesencia.app.data.repository.ApiAuthRepository
import cl.sanaesencia.app.data.repository.ApiCarritoRepository
import cl.sanaesencia.app.data.repository.ApiCitaRepository
import cl.sanaesencia.app.data.repository.ApiEspecialistaRepository
import cl.sanaesencia.app.data.repository.ApiPacienteRepository
import cl.sanaesencia.app.data.repository.ApiProductoRepository
import cl.sanaesencia.app.data.token.TokenStore
import cl.sanaesencia.app.domain.repository.AuthRepository
import cl.sanaesencia.app.domain.repository.CitaRepository
import cl.sanaesencia.app.domain.repository.EspecialistaRepository
import cl.sanaesencia.app.domain.repository.ProductoRepository
import okhttp3.OkHttpClient

/**
 * Inyección de dependencias centralizada (patrón singleton, sin Hilt).
 * Crea la base local, el stack de red y los repositorios API.
 */
object ServiceLocator {

    private lateinit var database: SanaesenciaDatabase

    lateinit var tokenStore: TokenStore
        private set

    /** Se llama desde MainActivity.onCreate. */
    fun init(context: Context) {
        if (::database.isInitialized) return
        val appContext = context.applicationContext
        database = SanaesenciaDatabase.crear(appContext)
        tokenStore = TokenStore(appContext)
    }

    // --- Cliente para el refresh (público, sin authenticator) ---

    private val okHttpSolo: OkHttpClient by lazy {
        OkHttpClient.Builder().build()
    }

    /** AuthApi usado únicamente por TokenAuthenticator para refrescar tokens. */
    private val authApiRefresh: AuthApi by lazy {
        RetrofitFactory.crearRetrofit(BuildConfig.AUTH_URL, okHttpSolo)
            .create(AuthApi::class.java)
    }

    // --- Cliente principal (Bearer + refresh automático) ---

    private val okHttp: OkHttpClient by lazy {
        val interceptor = AuthInterceptor(tokenStore)
        val authenticator = TokenAuthenticator(tokenStore, authApiRefresh)
        RetrofitFactory.crearOkHttp(interceptor, authenticator)
    }

    private val authApi: AuthApi by lazy {
        RetrofitFactory.crearRetrofit(BuildConfig.AUTH_URL, okHttp).create(AuthApi::class.java)
    }

    private val clinicaApi: ClinicaApi by lazy {
        RetrofitFactory.crearRetrofit(BuildConfig.CLINICA_URL, okHttp).create(ClinicaApi::class.java)
    }

    private val tiendaApi: TiendaApi by lazy {
        RetrofitFactory.crearRetrofit(BuildConfig.TIENDA_URL, okHttp).create(TiendaApi::class.java)
    }

    // --- Repositorios ---

    val especialidadCatalogo: EspecialidadCatalogo by lazy {
        EspecialidadCatalogo(clinicaApi)
    }

    val authRepository: AuthRepository by lazy {
        ApiAuthRepository(authApi, tokenStore) {
            pacienteRepository.cargarSnapshot()
            especialidadCatalogo.cargar()
        }
    }

    val pacienteRepository: ApiPacienteRepository by lazy {
        ApiPacienteRepository(authApi, tokenStore)
    }

    val especialistaRepository: EspecialistaRepository by lazy {
        ApiEspecialistaRepository(clinicaApi)
    }

    val citaRepository: CitaRepository by lazy {
        ApiCitaRepository(clinicaApi, database.citaDao, especialidadCatalogo)
    }

    val productoRepository: ProductoRepository by lazy {
        ApiProductoRepository(tiendaApi)
    }

    val carritoRepository: ApiCarritoRepository by lazy {
        ApiCarritoRepository(tiendaApi)
    }
}
