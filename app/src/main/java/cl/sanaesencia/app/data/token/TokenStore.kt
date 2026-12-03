package cl.sanaesencia.app.data.token

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sesion")

/**
 * Guarda los tokens de sesión y el perfil del paciente en DataStore.
 * Es la única fuente local de credenciales de la app.
 */
class TokenStore(private val context: Context) {

    private val gson = Gson()
    private val claveAccess = stringPreferencesKey("access_token")
    private val claveRefresh = stringPreferencesKey("refresh_token")
    private val clavePaciente = stringPreferencesKey("paciente_json")

    /** Token de acceso actual (o null si no hay sesión). */
    suspend fun obtenerAccess(): String? = context.dataStore.data.first()[claveAccess]

    /** Token de refresco actual (o null si no hay sesión). */
    suspend fun obtenerRefresh(): String? = context.dataStore.data.first()[claveRefresh]

    /** Guarda los tokens y el JSON del paciente tras un login exitoso. */
    suspend fun guardar(access: String, refresh: String, pacienteJson: String) {
        context.dataStore.edit {
            it[claveAccess] = access
            it[claveRefresh] = refresh
            it[clavePaciente] = pacienteJson
        }
    }

    /** Reemplaza solo los tokens (rotación tras un refresh). */
    suspend fun guardarTokens(access: String, refresh: String) {
        context.dataStore.edit {
            it[claveAccess] = access
            it[claveRefresh] = refresh
        }
    }

    /** Actualiza el snapshot del perfil del paciente. */
    suspend fun guardarPacienteJson(json: String) {
        context.dataStore.edit { it[clavePaciente] = json }
    }

    /** JSON crudo del paciente guardado (para deserializar en el repo). */
    suspend fun obtenerPacienteJson(): String? = context.dataStore.data.first()[clavePaciente]

    /** Indica si hay una sesión guardada (token de acceso presente). */
    suspend fun haySesion(): Boolean = !obtenerAccess().isNullOrBlank()

    /** Flujo que emite true/false según exista sesión (para la UI). */
    val haySesionFlow: Flow<Boolean> = context.dataStore.data.map { !it[claveAccess].isNullOrBlank() }

    /** Borra todos los datos de sesión (logout o expiración). */
    suspend fun limpiar() {
        context.dataStore.edit { it.clear() }
    }

    /** Convierte un objeto a JSON para guardarlo en DataStore. */
    fun aJson(objeto: Any): String = gson.toJson(objeto)

    /** Convierte un JSON de DataStore al objeto indicado. */
    fun <T> desdeJson(json: String, clase: Class<T>): T = gson.fromJson(json, clase)
}
