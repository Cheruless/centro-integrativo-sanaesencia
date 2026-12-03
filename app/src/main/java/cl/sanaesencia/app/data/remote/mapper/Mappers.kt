package cl.sanaesencia.app.data.remote.mapper

import cl.sanaesencia.app.data.local.CitaEntity
import cl.sanaesencia.app.data.remote.EspecialidadCatalogo
import cl.sanaesencia.app.data.remote.dto.BloqueDto
import cl.sanaesencia.app.data.remote.dto.CitaDto
import cl.sanaesencia.app.data.remote.dto.EspecialistaDto
import cl.sanaesencia.app.data.remote.dto.ItemCarritoDto
import cl.sanaesencia.app.data.remote.dto.PacienteDto
import cl.sanaesencia.app.data.remote.dto.ProductoDto
import cl.sanaesencia.app.domain.model.BloqueDisponible
import cl.sanaesencia.app.domain.model.Cita
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.Especialista
import cl.sanaesencia.app.domain.model.EstadoCita
import cl.sanaesencia.app.domain.model.ItemCarrito
import cl.sanaesencia.app.domain.model.Paciente
import cl.sanaesencia.app.domain.model.Producto
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Convierte el DTO del paciente al modelo de dominio. */
fun PacienteDto.toDomain(): Paciente = Paciente(
    id = id,
    run = runNumero.toString(),
    runDv = runDv,
    primerNombre = primerNombre,
    segundoNombre = segundoNombre,
    apellidoPaterno = apellidoPaterno,
    apellidoMaterno = apellidoMaterno,
    email = email,
    telefono = telefono,
    fechaNacimiento = fechaNacimiento?.toString(),
    direccion = direccion,
    fotoUrl = fotoUrl
)

/** Convierte el DTO del especialista al modelo de dominio. */
fun EspecialistaDto.toDomain(): Especialista = Especialista(
    id = id,
    nombreCompleto = nombreCompleto,
    especialidades = especialidades.mapNotNull { e ->
        Especialidad.entries.firstOrNull { it.name == e.codigo }
    },
    diasAtencion = diasAtencion.map { DayOfWeek.of(it) }.toSet(),
    descripcion = descripcion.orEmpty(),
    email = email.orEmpty(),
    telefono = telefono.orEmpty(),
    imagenUrl = imagenUrl
)

/**
 * Convierte el DTO de la cita al modelo de dominio.
 * Resuelve la especialidad por id usando el catálogo.
 */
fun CitaDto.toDomain(catalogo: EspecialidadCatalogo): Cita = Cita(
    id = id,
    fecha = fecha,
    hora = LocalTime.parse(hora),
    especialidad = catalogo.deId(especialidadId) ?: Especialidad.AROMATERAPIA,
    precio = precio,
    notas = notas,
    especialistaId = especialistaId,
    especialistaNombre = especialistaNombre.orEmpty(),
    estado = runCatching { EstadoCita.valueOf(estado) }.getOrDefault(EstadoCita.PENDIENTE),
    horaFin = LocalTime.parse(horaFin),
    duracionMinutos = duracionMinutos
)

/** Convierte el modelo de dominio a la entidad Room (caché offline). */
fun Cita.toEntity(): CitaEntity = CitaEntity(
    id = id,
    fecha = fecha,
    hora = hora,
    horaFin = horaFin,
    duracionMinutos = duracionMinutos,
    especialidad = especialidad,
    especialistaId = especialistaId,
    especialistaNombre = especialistaNombre,
    precio = precio,
    notas = notas,
    estado = estado
)

/** Convierte la entidad Room al modelo de dominio. */
fun CitaEntity.toDomain(): Cita = Cita(
    id = id,
    fecha = fecha,
    hora = hora,
    especialidad = especialidad,
    precio = precio,
    notas = notas,
    especialistaId = especialistaId,
    especialistaNombre = especialistaNombre,
    estado = estado,
    horaFin = horaFin,
    duracionMinutos = duracionMinutos
)

/** Convierte el DTO del producto al modelo de dominio. */
fun ProductoDto.toDomain(): Producto = Producto(
    id = id,
    nombre = nombre,
    descripcion = descripcion,
    precio = precio,
    categoriaEspecialidad = categoriaEspecialidad,
    stock = stock,
    imagenUrl = imagenUrl
)

/** Convierte el DTO del ítem de carrito al modelo de dominio. */
fun ItemCarritoDto.toDomain(imagenUrl: String? = null): ItemCarrito = ItemCarrito(
    id = id,
    productoId = productoId,
    nombreProducto = nombre,
    precioUnitario = precioUnitario,
    cantidad = cantidad,
    imagenUrl = imagenUrl
)

/** Convierte el DTO del bloque al modelo de dominio. */
fun BloqueDto.toDomain(): BloqueDisponible = BloqueDisponible(
    horaInicio = LocalTime.parse(horaInicio),
    horaFin = LocalTime.parse(horaFin),
    disponible = disponible
)

/** Convierte un run String a Long para los request del backend. */
fun String.runALong(): Long = this.filter { it.isDigit() }.toLongOrNull() ?: 0L

/** Convierte una fecha ISO String? a LocalDate?. */
fun String?.aLocalDateOrNull(): LocalDate? =
    this?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
