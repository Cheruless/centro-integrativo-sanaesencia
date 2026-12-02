package cl.sanaesencia.app.ui.citas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sanaesencia.app.data.ServiceLocator
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.BloqueDisponible
import cl.sanaesencia.app.domain.model.Cita
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.Especialista
import cl.sanaesencia.app.domain.model.EstadoCita
import cl.sanaesencia.app.domain.model.Horario
import cl.sanaesencia.app.domain.repository.CitaRepository
import cl.sanaesencia.app.domain.repository.EspecialistaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * Estado del listado de citas: datos, carga, mensajes y filtro por estado.
 */
data class CitasUiState(
    val citas: List<Cita> = emptyList(),
    val isLoading: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val filtroEstado: EstadoCita? = null
)

/**
 * Estado del formulario de agendamiento. Incluye la selección del usuario
 * y los listados derivados que se recalculan en cada mutador.
 */
data class AgendarCitaFormState(
    val especialidad: Especialidad? = null,
    val especialistaSeleccionado: Especialista? = null,
    val fecha: LocalDate? = null,
    val hora: LocalTime? = null,
    val notas: String = "",
    val searchQuery: String = "",
    val mesVisible: YearMonth = YearMonth.now(),
    val especialidadesVisibles: List<Especialidad> = Especialidad.entries,
    val especialistasFiltrados: List<Especialista> = emptyList(),
    val especialistasBusqueda: List<Especialista> = emptyList(),
    val bloquesDisponibles: List<Horario> = emptyList(),
    val diasConDisponibilidad: Set<LocalDate> = emptySet(),
    val precio: Long? = null,
    val duracionMinutos: Int? = null,
    val especialistaPreseleccionadoId: String? = null,
    val isSubmitting: Boolean = false,
    val formError: String? = null,
    val isAgendadoExitoso: Boolean = false
)

/** Estados del mock de pago. */
enum class EstadoPago { INACTIVO, PROCESANDO, EXITOSO }

/** Estado de la pantalla de procesamiento de pago. */
data class PagoUiState(
    val citaId: String? = null,
    val estado: EstadoPago = EstadoPago.INACTIVO
)

/**
 * ViewModel principal de citas. Gestiona el listado, el formulario
 * de agendamiento en 3 pasos, la disponibilidad vía API y el pago mock.
 */
class CitaViewModel(
    private val citaRepository: CitaRepository = ServiceLocator.citaRepository,
    private val especialistaRepository: EspecialistaRepository = ServiceLocator.especialistaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CitasUiState())
    val uiState: StateFlow<CitasUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(AgendarCitaFormState())
    val formState: StateFlow<AgendarCitaFormState> = _formState.asStateFlow()

    private val _pagoState = MutableStateFlow(PagoUiState())
    val pagoState: StateFlow<PagoUiState> = _pagoState.asStateFlow()

    private var todosLosEspecialistas: List<Especialista> = emptyList()
    private var especialistasJob: Job? = null
    private var disponibilidadJob: Job? = null

    /** Caché en memoria de bloques por (especialista, fecha, especialidad). */
    private val disponibilidadCache =
        mutableMapOf<Triple<String, LocalDate, Especialidad>, List<BloqueDisponible>>()

    init {
        cargarEspecialistas()
        cargarCitas()
    }

    // --- Listado de citas ---

    /** Carga las citas desde el repositorio al estado de UI. */
    fun cargarCitas() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val r = citaRepository.getCitas()
            val lista = if (r is ApiResultado.Exito) r.datos else citaRepository.getCitasOffline()
            _uiState.update { it.copy(citas = lista, isLoading = false) }
        }
    }

    /** Filtra el listado por estado (Todas / Confirmadas / Pendientes). */
    fun setFiltroEstado(estado: EstadoCita?) {
        _uiState.update { it.copy(filtroEstado = estado) }
    }

    /** Cancela una cita y recarga el listado. */
    fun cancelarCita(idCita: String) {
        viewModelScope.launch {
            when (val r = citaRepository.cancelarCita(idCita)) {
                is ApiResultado.Exito -> {
                    _uiState.update { it.copy(mensajeExito = "Cita cancelada con éxito.") }
                    cargarCitas()
                }
                else -> _uiState.update {
                    it.copy(mensajeError = mensajeDeError(r, "No se pudo cancelar la cita."))
                }
            }
        }
    }

    /** Limpia los mensajes de éxito/error del snackbar. */
    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null) }
    }

    // --- Formulario de agendamiento ---

    /**
     * Resetea el formulario. Si se pasa un [especialistaPreseleccionadoId],
     * precarga ese profesional y limita las especialidades visibles a las suyas.
     */
    suspend fun iniciarFormulario(especialistaPreseleccionadoId: String? = null) {
        especialistasJob?.join()
        var state = AgendarCitaFormState()
        if (especialistaPreseleccionadoId != null) {
            val esp = especialistaRepository
                .getEspecialistaById(especialistaPreseleccionadoId)
                .datosONull()
            if (esp != null) {
                state = state.copy(
                    especialistaPreseleccionadoId = especialistaPreseleccionadoId,
                    especialistaSeleccionado = esp
                )
            }
        }
        _formState.value = recalcularDerivados(state)
        cargarDisponibilidad()
    }

    /** Selecciona la especialidad y limpia la hora. */
    fun onEspecialidadChange(nueva: Especialidad?) {
        _formState.update { prev ->
            var next = prev.copy(
                especialidad = nueva,
                precio = nueva?.precioBase,
                duracionMinutos = nueva?.duracionMinutos,
                hora = null,
                formError = null
            )
            val esp = next.especialistaSeleccionado
            if (esp != null && nueva != null && nueva !in esp.especialidades) {
                next = next.copy(especialistaSeleccionado = null)
            }
            recalcularDerivados(next)
        }
        cargarDisponibilidad()
    }

    /**
     * Selecciona un especialista. Si la fecha actual no es compatible
     * con sus días de atención, la limpia junto con la hora.
     */
    fun onEspecialistaSeleccionado(especialista: Especialista) {
        _formState.update { prev ->
            var next = prev.copy(especialistaSeleccionado = especialista, formError = null)
            val fecha = next.fecha
            if (fecha != null && !especialista.atiendeEn(fecha.dayOfWeek)) {
                next = next.copy(fecha = null, hora = null)
            } else {
                next = next.copy(hora = null)
            }
            val actual = next.especialidad
            if (actual != null && actual !in especialista.especialidades) {
                val primera = especialista.especialidades.firstOrNull()
                next = next.copy(
                    especialidad = primera,
                    precio = primera?.precioBase,
                    duracionMinutos = primera?.duracionMinutos
                )
            }
            recalcularDerivados(next)
        }
        cargarDisponibilidad()
    }

    /**
     * Selecciona un día del calendario. Si el especialista elegido
     * no atiende ese día, se deselecciona.
     */
    fun onFechaChange(nuevaFecha: LocalDate?) {
        _formState.update { prev ->
            var next = prev.copy(fecha = nuevaFecha, hora = null, formError = null)
            val esp = next.especialistaSeleccionado
            if (esp != null && nuevaFecha != null && !esp.atiendeEn(nuevaFecha.dayOfWeek)) {
                next = next.copy(especialistaSeleccionado = null)
            }
            recalcularDerivados(next)
        }
        cargarDisponibilidad()
    }

    /** Selecciona un bloque horario disponible. */
    fun onHoraChange(nuevaHora: LocalTime?) {
        _formState.update { prev ->
            recalcularDerivados(prev.copy(hora = nuevaHora, formError = null))
        }
    }

    /** Actualiza las notas opcionales de la cita. */
    fun onNotasChange(nuevasNotas: String) {
        _formState.update { it.copy(notas = nuevasNotas) }
    }

    /** Filtra especialistas por nombre (búsqueda en Paso 1). */
    fun onSearchQueryChange(query: String) {
        _formState.update { prev ->
            val next = prev.copy(searchQuery = query, formError = null)
            val resultados = if (query.isBlank()) emptyList()
            else todosLosEspecialistas.filter {
                it.nombreCompleto.contains(query, ignoreCase = true)
            }
            recalcularDerivados(next.copy(especialistasBusqueda = resultados))
        }
    }

    /** Limpia especialista, fecha y hora. Mantiene la especialidad seleccionada. */
    fun onBorrarSeleccion() {
        _formState.update { prev ->
            recalcularDerivados(
                prev.copy(especialistaSeleccionado = null, fecha = null, hora = null, formError = null)
            )
        }
        cargarDisponibilidad()
    }

    /** Cambia el mes visible del calendario sin perder la fecha seleccionada. */
    fun onMesChange(nueva: YearMonth) {
        _formState.update { prev ->
            recalcularDerivados(prev.copy(mesVisible = nueva))
        }
    }

    // --- Acciones de Paso 3 ---

    /**
     * Crea la cita en estado PENDIENTE y muestra la notificación de agendada.
     * @return id de la cita, o null si la validación falló.
     */
    suspend fun agendarCita(): String? {
        val id = crearCita() ?: return null
        val fecha = _formState.value.fecha
        if (fecha != null) {
            _uiState.update { it.copy(mensajeExito = Cita.mensajeCitaAgendada(fecha)) }
        }
        return id
    }

    /**
     * Crea la cita en PENDIENTE sin notificación de agendada.
     * Se usa con "Confirmar y pagar" — la notificación viene del pago.
     */
    suspend fun agendarParaPago(): String? = crearCita()

    private suspend fun crearCita(): String? {
        val current = _formState.value

        val especialidad = current.especialidad
            ?: return fallar("Selecciona una especialidad o terapia.")
        val especialista = current.especialistaSeleccionado
            ?: return fallar("Selecciona un especialista.")
        val fecha = current.fecha
            ?: return fallar("Selecciona la fecha en el calendario.")
        val hora = current.hora
            ?: return fallar("Selecciona un horario disponible.")

        if (hora !in current.bloquesDisponibles.map { it.inicio }) {
            return fallar("Ese horario ya no está disponible.")
        }

        _formState.update { it.copy(isSubmitting = true) }

        val resultado = citaRepository.agendarCita(
            especialistaId = especialista.id,
            especialidad = especialidad,
            fecha = fecha,
            hora = hora,
            notas = current.notas.ifBlank { null }
        )

        return when (resultado) {
            is ApiResultado.Exito -> {
                cargarCitas()
                _formState.update {
                    it.copy(isSubmitting = false, isAgendadoExitoso = true, formError = null)
                }
                resultado.datos.id
            }
            else -> {
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        formError = mensajeDeError(resultado, "Error al agendar la cita. Inténtalo de nuevo.")
                    )
                }
                null
            }
        }
    }

    private fun fallar(mensaje: String): String? {
        _formState.update { it.copy(formError = mensaje) }
        return null
    }

    // --- Pago mock ---

    /** Inicia el procesamiento de pago para una cita. */
    fun iniciarPago(citaId: String) {
        _pagoState.value = PagoUiState(citaId = citaId, estado = EstadoPago.PROCESANDO)
    }

    /** Completa el pago: cambia la cita a CONFIRMADA y notifica al usuario. */
    fun completarPago() {
        val citaId = _pagoState.value.citaId ?: return
        viewModelScope.launch {
            when (val r = citaRepository.pagarCita(citaId)) {
                is ApiResultado.Exito -> {
                    _pagoState.update { it.copy(estado = EstadoPago.EXITOSO) }
                    _uiState.update { it.copy(mensajeExito = "Se ha confirmado tu cita exitosamente") }
                    cargarCitas()
                }
                else -> {
                    _pagoState.update { it.copy(estado = EstadoPago.EXITOSO) }
                    _uiState.update {
                        it.copy(mensajeError = mensajeDeError(r, "No se pudo procesar el pago."))
                    }
                }
            }
        }
    }

    /** Resetea el estado del pago a INACTIVO. */
    fun limpiarPago() {
        _pagoState.value = PagoUiState()
    }

    // --- Disponibilidad vía API ---

    /** Carga el catálogo de especialistas para los filtros del formulario. */
    private fun cargarEspecialistas() {
        especialistasJob = viewModelScope.launch {
            when (val r = especialistaRepository.getEspecialistas()) {
                is ApiResultado.Exito -> {
                    todosLosEspecialistas = r.datos
                    _formState.update { recalcularDerivados(it) }
                }
                else -> Unit
            }
        }
    }

    /**
     * Pide los bloques disponibles al repositorio cuando cambian
     * especialista, fecha o especialidad. Usa una caché en memoria
     * para no repetir la misma consulta.
     */
    private fun cargarDisponibilidad() {
        disponibilidadJob?.cancel()
        val estado = _formState.value
        val especialista = estado.especialistaSeleccionado
        val fecha = estado.fecha
        val especialidad = estado.especialidad
        if (especialista == null || fecha == null || especialidad == null) {
            _formState.update { it.copy(bloquesDisponibles = emptyList()) }
            return
        }
        val clave = Triple(especialista.id, fecha, especialidad)
        val cacheados = disponibilidadCache[clave]
        if (cacheados != null) {
            _formState.update { it.copy(bloquesDisponibles = aHorariosDisponibles(cacheados)) }
            return
        }
        disponibilidadJob = viewModelScope.launch {
            _formState.update { it.copy(bloquesDisponibles = emptyList()) }
            when (val r = citaRepository.getDisponibilidad(especialista.id, fecha, especialidad)) {
                is ApiResultado.Exito -> {
                    disponibilidadCache[clave] = r.datos
                    _formState.update { it.copy(bloquesDisponibles = aHorariosDisponibles(r.datos)) }
                }
                else -> _formState.update {
                    it.copy(formError = mensajeDeError(r, "No se pudo cargar la disponibilidad."))
                }
            }
        }
    }

    /** Convierte los bloques libres del API en horarios para el picker de hora. */
    private fun aHorariosDisponibles(bloques: List<BloqueDisponible>): List<Horario> =
        bloques.filter { it.disponible }.map { Horario(it.horaInicio) }

    // --- Derivados del formulario ---

    /**
     * Recalcula los listados derivados (especialidades visibles,
     * especialistas filtrados y días de atención del mes) a partir
     * de la selección actual. Los bloques horarios se cargan aparte.
     */
    private fun recalcularDerivados(prev: AgendarCitaFormState): AgendarCitaFormState {
        val especialidad = prev.especialidad
        val especialista = prev.especialistaSeleccionado
        val fecha = prev.fecha

        val especialidadesVisibles =
            if (prev.especialistaPreseleccionadoId != null) {
                prev.especialistaSeleccionado?.especialidades ?: Especialidad.entries.toList()
            } else {
                especialista?.especialidades ?: Especialidad.entries.toList()
            }

        val especialistasFiltrados = todosLosEspecialistas.filter { esp ->
            (especialidad == null || especialidad in esp.especialidades) &&
                (fecha == null || esp.atiendeEn(fecha.dayOfWeek))
        }

        val diasConDisponibilidad =
            diasDeAtencionDelMes(prev.mesVisible, especialista, especialistasFiltrados)

        return prev.copy(
            especialidadesVisibles = especialidadesVisibles,
            especialistasFiltrados = especialistasFiltrados,
            diasConDisponibilidad = diasConDisponibilidad
        )
    }

    /**
     * Marca los días del mes en que hay atención, usando los días
     * de atención del especialista (o de los filtrados si no hay uno
     * seleccionado). No consulta la red.
     */
    private fun diasDeAtencionDelMes(
        mes: YearMonth,
        especialista: Especialista?,
        especialistasFiltrados: List<Especialista>
    ): Set<LocalDate> {
        val hoy = LocalDate.now()
        val diasAtencion = especialista?.diasAtencion
            ?: especialistasFiltrados.flatMapTo(mutableSetOf()) { it.diasAtencion }
        return (1..mes.lengthOfMonth())
            .map { mes.atDay(it) }
            .filterTo(mutableSetOf()) { !it.isBefore(hoy) && it.dayOfWeek in diasAtencion }
    }

    /** Traduce un [ApiResultado] de error a un mensaje en español. */
    private fun mensajeDeError(resultado: ApiResultado<*>, porDefecto: String): String =
        when (resultado) {
            is ApiResultado.ErrorApi -> resultado.message
            is ApiResultado.ErrorRed -> "Sin conexión. Revisa tu red."
            ApiResultado.SesionExpirada -> "Tu sesión expiró. Inicia sesión nuevamente."
            else -> porDefecto
        }
}
