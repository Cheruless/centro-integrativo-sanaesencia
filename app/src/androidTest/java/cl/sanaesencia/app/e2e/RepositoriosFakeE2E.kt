package cl.sanaesencia.app.e2e

import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.BloqueDisponible
import cl.sanaesencia.app.domain.model.Cita
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.Especialista
import cl.sanaesencia.app.domain.model.EstadoCita
import cl.sanaesencia.app.domain.model.Horario
import cl.sanaesencia.app.domain.model.ItemCarrito
import cl.sanaesencia.app.domain.model.Paciente
import cl.sanaesencia.app.domain.model.Producto
import cl.sanaesencia.app.domain.repository.AuthRepository
import cl.sanaesencia.app.domain.repository.CarritoRepository
import cl.sanaesencia.app.domain.repository.CitaRepository
import cl.sanaesencia.app.domain.repository.EspecialistaRepository
import cl.sanaesencia.app.domain.repository.PacienteRepository
import cl.sanaesencia.app.domain.repository.ProductoRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Datos y repositorios falsos para los tests E2E.
 * Permiten recorrer la UI completa sin backend (patrón Test Double).
 */
object DatosE2E {
    const val RUN = "20781681"
    const val DV = "7"
    const val PASSWORD = "test1234"

    val paciente = Paciente(
        id = "pac-e2e-1",
        run = RUN,
        runDv = DV,
        primerNombre = "Exequiel",
        segundoNombre = null,
        apellidoPaterno = "Pulgar",
        apellidoMaterno = "Cerda",
        email = "exequiel@sanaesencia.cl",
        telefono = "+56 9 1234 5678",
        fechaNacimiento = "1998-04-12",
        direccion = "Av. Providencia 1234, Santiago"
    )

    val especialista = Especialista(
        id = "esp-e2e-1",
        nombreCompleto = "Dra. Ana Pérez",
        especialidades = listOf(Especialidad.PSICOLOGIA, Especialidad.TERAPIA_FLORAL),
        diasAtencion = DayOfWeek.entries.toSet(),
        descripcion = "Especialista de prueba E2E",
        email = "ana@sanaesencia.cl",
        telefono = "+56 9 8765 4321"
    )

    val producto = Producto(
        id = "prod-e2e-1",
        nombre = "Aceite esencial de lavanda",
        descripcion = "Aceite relajante para aromaterapia.",
        precio = 12_990L,
        categoriaEspecialidad = "Aromaterapia",
        stock = 10,
        imagenUrl = null
    )
}

/** Auth falsa: acepta el usuario de [DatosE2E] y rechaza el resto. */
class FakeAuthRepository(
    private val pacienteRepository: FakePacienteRepository
) : AuthRepository {
    private val _haySesion = MutableStateFlow(false)
    override val haySesion: StateFlow<Boolean> = _haySesion.asStateFlow()

    private val _sesionExpirada = MutableSharedFlow<Unit>()
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    override suspend fun login(run: String, runDv: String, password: String): ApiResultado<Unit> {
        val valido = run == DatosE2E.RUN && runDv.equals(DatosE2E.DV, ignoreCase = true) &&
            password == DatosE2E.PASSWORD
        if (!valido) return ApiResultado.ErrorApi("CREDENCIALES", "RUT o contraseña incorrectos")
        pacienteRepository.publicar(DatosE2E.paciente)
        _haySesion.value = true
        return ApiResultado.Exito(Unit)
    }

    override suspend fun registrar(
        run: String, runDv: String, email: String, password: String,
        primerNombre: String, segundoNombre: String?, apellidoPaterno: String,
        apellidoMaterno: String, telefono: String, fechaNacimiento: String?, direccion: String?
    ): ApiResultado<Unit> {
        val nuevo = DatosE2E.paciente.copy(
            id = "pac-e2e-registro", run = run, runDv = runDv, email = email,
            primerNombre = primerNombre, segundoNombre = segundoNombre,
            apellidoPaterno = apellidoPaterno, apellidoMaterno = apellidoMaterno,
            telefono = telefono, fechaNacimiento = fechaNacimiento, direccion = direccion
        )
        pacienteRepository.publicar(nuevo)
        _haySesion.value = true
        return ApiResultado.Exito(Unit)
    }

    override suspend fun logout() {
        _haySesion.value = false
        pacienteRepository.publicar(null)
    }
}

/** Perfil de paciente falso con snapshot mutable. */
class FakePacienteRepository : PacienteRepository {
    private val _paciente = MutableStateFlow<Paciente?>(null)
    override val pacienteActual: StateFlow<Paciente?> = _paciente.asStateFlow()

    fun publicar(paciente: Paciente?) {
        _paciente.value = paciente
    }

    override suspend fun cargarSnapshot() = Unit

    override suspend fun refrescarPerfil(): ApiResultado<Paciente> {
        val actual = _paciente.value ?: return ApiResultado.ErrorApi("SIN_SESION", "Sin paciente")
        return ApiResultado.Exito(actual)
    }

    override suspend fun actualizarPerfil(paciente: Paciente): ApiResultado<Paciente> {
        _paciente.value = paciente
        return ApiResultado.Exito(paciente)
    }

    override suspend fun subirFoto(bytes: ByteArray, nombreArchivo: String): ApiResultado<String> =
        ApiResultado.Exito("https://cdn.sanaesencia.cl/fotos/$nombreArchivo")

    override suspend fun eliminarFoto(): ApiResultado<Unit> {
        _paciente.value = _paciente.value?.copy(fotoUrl = null)
        return ApiResultado.Exito(Unit)
    }
}

/** Catálogo de especialistas falso. */
class FakeEspecialistaRepository : EspecialistaRepository {
    private val especialistas = listOf(DatosE2E.especialista)

    override suspend fun getEspecialistas(
        especialidad: Especialidad?, dia: DayOfWeek?
    ): ApiResultado<List<Especialista>> = ApiResultado.Exito(
        especialistas.filter { esp ->
            (especialidad == null || especialidad in esp.especialidades) &&
                (dia == null || esp.atiendeEn(dia))
        }
    )

    override suspend fun getEspecialistaById(id: String): ApiResultado<Especialista> =
        especialistas.find { it.id == id }
            ?.let { ApiResultado.Exito(it) }
            ?: ApiResultado.ErrorApi("NO_ENCONTRADO", "Especialista no encontrado")

    override suspend fun getEspecialistasByEspecialidad(e: Especialidad): ApiResultado<List<Especialista>> =
        getEspecialistas(especialidad = e)
}

/**
 * Citas falsas: disponibilidad completa en jornada y agenda en memoria.
 * Así el wizard de 3 pasos se puede recorrer entero sin red.
 */
class FakeCitaRepository : CitaRepository {
    private val citas = mutableListOf<Cita>()
    private var secuencia = 0

    override suspend fun getDisponibilidad(
        especialistaId: String, fecha: LocalDate, especialidad: Especialidad
    ): ApiResultado<List<BloqueDisponible>> {
        val validas = Horario.horasValidasParaSesion(especialidad.bloquesPorSesion)
        return ApiResultado.Exito(
            validas.map { h ->
                BloqueDisponible(
                    horaInicio = h.inicio,
                    horaFin = LocalTime.of(18, 0),
                    disponible = true
                )
            }
        )
    }

    override suspend fun getCitas(estado: EstadoCita?): ApiResultado<List<Cita>> =
        ApiResultado.Exito(citas.filter { estado == null || it.estado == estado }.toList())

    override suspend fun getCitasOffline(): List<Cita> = citas.toList()

    /** Acceso síncrono para las aserciones del test E2E. */
    fun citasEnMemoria(): List<Cita> = citas.toList()

    override suspend fun agendarCita(
        especialistaId: String, especialidad: Especialidad,
        fecha: LocalDate, hora: LocalTime, notas: String?
    ): ApiResultado<Cita> {
        val cita = Cita(
            id = "cita-e2e-${++secuencia}",
            fecha = fecha,
            hora = hora,
            especialidad = especialidad,
            precio = especialidad.precioBase,
            notas = notas,
            especialistaId = especialistaId,
            especialistaNombre = DatosE2E.especialista.nombreCompleto,
            estado = EstadoCita.PENDIENTE
        )
        citas += cita
        return ApiResultado.Exito(cita)
    }

    override suspend fun cancelarCita(id: String): ApiResultado<Cita> {
        val idx = citas.indexOfFirst { it.id == id }
        if (idx < 0) return ApiResultado.ErrorApi("NO_ENCONTRADO", "Cita no encontrada")
        val cancelada = citas[idx].copy(estado = EstadoCita.CANCELADA)
        citas[idx] = cancelada
        return ApiResultado.Exito(cancelada)
    }

    override suspend fun pagarCita(id: String): ApiResultado<Cita> {
        val idx = citas.indexOfFirst { it.id == id }
        if (idx < 0) return ApiResultado.ErrorApi("NO_ENCONTRADO", "Cita no encontrada")
        val confirmada = citas[idx].copy(estado = EstadoCita.CONFIRMADA)
        citas[idx] = confirmada
        return ApiResultado.Exito(confirmada)
    }
}

/** Catálogo de productos falso. */
class FakeProductoRepository : ProductoRepository {
    private val productos = listOf(DatosE2E.producto)

    override suspend fun getProductos(categoria: String?): ApiResultado<List<Producto>> =
        ApiResultado.Exito(
            if (categoria == null) productos
            else productos.filter { it.categoriaEspecialidad.equals(categoria, true) }
        )

    override suspend fun getProductoById(id: String): ApiResultado<Producto> =
        productos.find { it.id == id }
            ?.let { ApiResultado.Exito(it) }
            ?: ApiResultado.ErrorApi("NO_ENCONTRADO", "Producto no encontrado")

    override suspend fun getProductosByCategoria(categoria: String): ApiResultado<List<Producto>> =
        getProductos(categoria)
}

/** Carrito falso en memoria (agregar, cantidades y compra simulada). */
class FakeCarritoRepository : CarritoRepository {
    private val _carrito = MutableStateFlow<List<ItemCarrito>>(emptyList())
    override val carrito: StateFlow<List<ItemCarrito>> = _carrito.asStateFlow()

    private val imagenes = mutableMapOf<String, String>()
    private var secuencia = 0

    override fun registrarImagen(productoId: String, imagenUrl: String?) {
        if (imagenUrl != null) imagenes[productoId] = imagenUrl
    }

    override suspend fun refrescarCarrito(): ApiResultado<Unit> = ApiResultado.Exito(Unit)

    override suspend fun agregarOIncrementar(productoId: String, cantidad: Int): ApiResultado<Unit> {
        val producto = DatosE2E.producto.takeIf { it.id == productoId }
            ?: return ApiResultado.ErrorApi("NO_ENCONTRADO", "Producto no encontrado")
        val actual = _carrito.value.toMutableList()
        val idx = actual.indexOfFirst { it.productoId == productoId }
        if (idx >= 0) {
            actual[idx] = actual[idx].copy(cantidad = actual[idx].cantidad + cantidad)
        } else {
            actual += ItemCarrito(
                id = "item-e2e-${++secuencia}",
                productoId = producto.id,
                nombreProducto = producto.nombre,
                precioUnitario = producto.precio,
                cantidad = cantidad,
                imagenUrl = imagenes[producto.id] ?: producto.imagenUrl
            )
        }
        _carrito.value = actual
        return ApiResultado.Exito(Unit)
    }

    override suspend fun cambiarCantidad(itemId: String, cantidad: Int): ApiResultado<Unit> {
        val actual = _carrito.value.toMutableList()
        val idx = actual.indexOfFirst { it.id == itemId }
        if (idx < 0) return ApiResultado.ErrorApi("NO_ENCONTRADO", "Ítem no encontrado")
        if (cantidad <= 0) actual.removeAt(idx)
        else actual[idx] = actual[idx].copy(cantidad = cantidad)
        _carrito.value = actual
        return ApiResultado.Exito(Unit)
    }

    override suspend fun eliminarPorId(itemId: String): ApiResultado<Unit> {
        _carrito.value = _carrito.value.filterNot { it.id == itemId }
        return ApiResultado.Exito(Unit)
    }

    override suspend fun vaciarCarrito(): ApiResultado<Unit> {
        _carrito.value = emptyList()
        return ApiResultado.Exito(Unit)
    }

    override suspend fun comprarProductos(): ApiResultado<Unit> {
        if (_carrito.value.isEmpty()) {
            return ApiResultado.ErrorApi("CARRITO_VACIO", "El carrito está vacío")
        }
        _carrito.value = emptyList()
        return ApiResultado.Exito(Unit)
    }
}
