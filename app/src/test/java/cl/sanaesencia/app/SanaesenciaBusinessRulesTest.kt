package cl.sanaesencia.app

import cl.sanaesencia.app.domain.model.Cita
import cl.sanaesencia.app.domain.model.Especialidad
import cl.sanaesencia.app.domain.model.EstadoCita
import cl.sanaesencia.app.domain.model.ItemCarrito
import cl.sanaesencia.app.domain.model.Paciente
import cl.sanaesencia.app.util.aCLP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Pruebas de las reglas de negocio del dominio: RUT, precios CLP,
 * derivados de la cita y cálculo del carrito.
 */
class SanaesenciaBusinessRulesTest {

    @Test
    fun rut_formatearYParsear_esReversible() {
        val formateado = Paciente.formatearRut("20781681", "7")
        assertEquals("20.781.681-7", formateado)

        val (run, dv) = Paciente.parseRut("20.781.681-7")
        assertEquals("20781681", run)
        assertEquals("7", dv)
    }

    @Test
    fun precios_seFormateanEnPesosChilenos() {
        assertEquals("$45.000", 45_000L.aCLP())
        assertEquals("$30.000", 30_000L.aCLP())
        assertEquals("$0", 0L.aCLP())
    }

    @Test
    fun itemCarrito_subtotalEsPrecioPorCantidad() {
        val item = ItemCarrito(
            id = "item-1",
            productoId = "prod-1",
            nombreProducto = "Aceite Esencial",
            precioUnitario = 12_990L,
            cantidad = 2
        )
        assertEquals(25_980L, item.subtotal)
    }

    @Test
    fun especialidad_duracionEsBloquesPorTreintaMinutos() {
        assertEquals(30, Especialidad.AROMATERAPIA.duracionMinutos)
        assertEquals(60, Especialidad.PSICOLOGIA.duracionMinutos)
    }

    @Test
    fun cita_horaFinRespetaLaDuracionDeLaEspecialidad() {
        val cita = Cita(
            id = "cita-1",
            fecha = LocalDate.of(2026, 12, 15),
            hora = LocalTime.of(10, 30),
            especialidad = Especialidad.AROMATERAPIA,
            precio = 30_000L,
            especialistaId = "esp-1",
            especialistaNombre = "Camila Silva",
            estado = EstadoCita.PENDIENTE
        )
        assertEquals(LocalTime.of(11, 0), cita.horaFin)
        assertEquals(30, cita.duracionMinutos)
        assertEquals("Aromaterapia", cita.servicio)
        assertEquals(1, cita.bloques)
    }

    @Test
    fun cita_mensajeAgendadaUsaFechaCorta() {
        val fecha = LocalDate.of(2026, 10, 15)
        val mensaje = Cita.mensajeCitaAgendada(fecha)
        assertTrue(mensaje.contains("15/10"))
        assertFalse(mensaje.contains("2026-10-15"))
    }

    @Test
    fun especialista_atiendeSoloLosDiasDeSuAgenda() {
        val especialista = cl.sanaesencia.app.domain.model.Especialista(
            id = "esp-1",
            nombreCompleto = "Camila Silva",
            especialidades = listOf(Especialidad.AROMATERAPIA),
            diasAtencion = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )
        assertTrue(especialista.atiendeEn(DayOfWeek.MONDAY))
        assertFalse(especialista.atiendeEn(DayOfWeek.SUNDAY))
    }
}
