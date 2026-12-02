package cl.sanaesencia.app.ui.especialistas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sanaesencia.app.data.ServiceLocator
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.Especialista
import cl.sanaesencia.app.domain.repository.EspecialistaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado del catálogo de especialistas: lista, búsqueda por nombre y filtro por especialidad.
 * @author Exequiel
 */
data class EspecialistasUiState(
    val especialistas: List<Especialista> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val especialidadFiltro: Especialidad? = null,
    val mensajeError: String? = null
)

/**
 * Gestiona el catálogo de especialistas con búsqueda por nombre
 * y filtro por especialidad.
 * @author Exequiel
 */
class EspecialistaViewModel(
    private val especialistaRepository: EspecialistaRepository = ServiceLocator.especialistaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EspecialistasUiState())
    val uiState: StateFlow<EspecialistasUiState> = _uiState.asStateFlow()

    private var todosLosEspecialistas: List<Especialista> = emptyList()

    init {
        cargarEspecialistas()
    }

    /** Carga el catálogo completo de especialistas desde el repositorio. */
    fun cargarEspecialistas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val r = especialistaRepository.getEspecialistas()) {
                is ApiResultado.Exito -> {
                    todosLosEspecialistas = r.datos
                    _uiState.update {
                        recalcularVisibles(it.copy(isLoading = false, mensajeError = null))
                    }
                }
                is ApiResultado.ErrorApi -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        especialistas = emptyList(),
                        mensajeError = r.message
                    )
                }
                is ApiResultado.ErrorRed -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        especialistas = emptyList(),
                        mensajeError = "Sin conexión. Revisa tu red."
                    )
                }
                ApiResultado.SesionExpirada -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        especialistas = emptyList(),
                        mensajeError = "Tu sesión expiró. Inicia sesión nuevamente."
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { prev ->
            recalcularVisibles(prev.copy(searchQuery = query))
        }
    }

    fun onEspecialidadFiltroChange(filtro: Especialidad?) {
        _uiState.update { prev ->
            recalcularVisibles(prev.copy(especialidadFiltro = filtro))
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeError = null) }
    }

    private fun recalcularVisibles(prev: EspecialistasUiState): EspecialistasUiState {
        val visibles = todosLosEspecialistas.filter { esp ->
            (prev.searchQuery.isBlank() ||
                esp.nombreCompleto.contains(prev.searchQuery, ignoreCase = true)) &&
                (prev.especialidadFiltro == null || prev.especialidadFiltro in esp.especialidades)
        }
        return prev.copy(especialistas = visibles)
    }
}
