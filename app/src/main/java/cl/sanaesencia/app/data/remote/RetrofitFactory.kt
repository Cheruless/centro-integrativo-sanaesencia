package cl.sanaesencia.app.data.remote

import cl.sanaesencia.app.BuildConfig
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Crea los clientes Retrofit para los tres microservicios.
 * Comparten un OkHttpClient con auth y logging.
 */
object RetrofitFactory {

    /** Gson con soporte para LocalDate y LocalDateTime del backend. */
    val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
        .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
        .create()

    /** OkHttpClient compartido: logging + Authorization Bearer + refresh en 401. */
    fun crearOkHttp(interceptor: AuthInterceptor, authenticator: TokenAuthenticator): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor(interceptor)
            .authenticator(authenticator)
            .build()
    }

    /** Retrofit apuntando a la URL base indicada (con barra final). */
    fun crearRetrofit(urlBase: String, okHttp: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
}

/** Convierte "2026-12-15" (JSON) a LocalDate. */
class LocalDateAdapter : com.google.gson.JsonDeserializer<LocalDate>, com.google.gson.JsonSerializer<LocalDate> {
    override fun deserialize(
        json: com.google.gson.JsonElement,
        type: java.lang.reflect.Type,
        context: com.google.gson.JsonDeserializationContext
    ): LocalDate = LocalDate.parse(json.asString)

    override fun serialize(
        src: LocalDate,
        type: java.lang.reflect.Type,
        context: com.google.gson.JsonSerializationContext
    ): com.google.gson.JsonElement = com.google.gson.JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE))
}

/** Convierte "2026-12-15T10:30:00" (JSON) a LocalDateTime. */
class LocalDateTimeAdapter : com.google.gson.JsonDeserializer<LocalDateTime>, com.google.gson.JsonSerializer<LocalDateTime> {
    override fun deserialize(
        json: com.google.gson.JsonElement,
        type: java.lang.reflect.Type,
        context: com.google.gson.JsonDeserializationContext
    ): LocalDateTime = LocalDateTime.parse(json.asString)

    override fun serialize(
        src: LocalDateTime,
        type: java.lang.reflect.Type,
        context: com.google.gson.JsonSerializationContext
    ): com.google.gson.JsonElement =
        com.google.gson.JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
}
