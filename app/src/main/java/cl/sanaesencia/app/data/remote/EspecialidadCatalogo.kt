package cl.sanaesencia.app.data.remote

import cl.sanaesencia.app.data.remote.api.ClinicaApi
import cl.sanaesencia.app.domain.model.Especialidad

/**
 * Mapea el enum Especialidad del cliente con los ids que usa el backend.
 * Se carga una vez desde GET /especialidades y tiene fallback hardcodeado.
 */
class EspecialidadCatalogo(private val clinicaApi: ClinicaApi) {

    /** ids del seed del backend: PSICOLOGIA=1 … AROMATERAPIA=11. */
    private val fallback: Map<Especialidad, Long> = Especialidad.entries
        .mapIndexed { indice, e -> e to (indice + 1).toLong() }
        .toMap()

    private var porCodigo: Map<String, Long> = emptyMap()
    private var porId: Map<Long, Especialidad> = emptyMap()

    /** Descarga el catálogo del backend. Si falla, se usa el fallback. */
    suspend fun cargar() {
        try {
            val resp = clinicaApi.listarEspecialidades()
            if (resp.isSuccessful) {
                val lista = resp.body().orEmpty()
                porCodigo = lista.associate { it.codigo to it.id }
                porId = lista.mapNotNull { dto ->
                    Especialidad.entries.firstOrNull { it.name == dto.codigo }?.let { dto.id to it }
                }.toMap()
            }
        } catch (_: Exception) {
            // Sin red: se mantiene el fallback.
        }
    }

    /** id numérico del backend para una especialidad del enum. */
    fun idDe(especialidad: Especialidad): Long =
        porCodigo[especialidad.name] ?: fallback.getValue(especialidad)

    /** Especialidad del enum a partir del id del backend (null si no se conoce). */
    fun deId(id: Long): Especialidad? =
        porId[id] ?: fallback.entries.firstOrNull { it.value == id }?.key
}
