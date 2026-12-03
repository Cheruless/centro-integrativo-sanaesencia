package cl.sanaesencia.app.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.sanaesencia.app.MainActivity
import cl.sanaesencia.app.data.ServiceLocator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

/**
 * Tests E2E de Sanaesencia. Recorren la app real (MainActivity + Compose)
 * con repositorios falsos, sin depender del backend. Cubren login,
 * navegación, agendamiento de cita, carrito y perfil.
 */
@RunWith(AndroidJUnit4::class)
class FlujoCompletoE2ETest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var fakeAuth: FakeAuthRepository
    private lateinit var fakePaciente: FakePacienteRepository
    private lateinit var fakeCita: FakeCitaRepository
    private lateinit var fakeCarrito: FakeCarritoRepository

    @Before
    fun preparar() {
        fakePaciente = FakePacienteRepository()
        fakeAuth = FakeAuthRepository(fakePaciente)
        fakeCita = FakeCitaRepository()
        fakeCarrito = FakeCarritoRepository()
        ServiceLocator.instalarRepositoriosDePrueba(
            auth = fakeAuth,
            paciente = fakePaciente,
            especialista = FakeEspecialistaRepository(),
            cita = fakeCita,
            producto = FakeProductoRepository(),
            carrito = fakeCarrito
        )
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()
    }

    @After
    fun limpiar() {
        if (this::scenario.isInitialized) scenario.close()
        ServiceLocator.limpiarRepositoriosDePrueba()
    }

    // --- Utilidades ---

    private fun escribirLogin() {
        composeRule.onNodeWithText("RUT").performTextInput(DatosE2E.RUN)
        composeRule.onNodeWithText("DV").performTextInput(DatosE2E.DV)
        composeRule.onNodeWithText("Contraseña").performTextInput(DatosE2E.PASSWORD)
    }

    private fun ingresar() {
        escribirLogin()
        composeRule.onNodeWithText("Ingresar").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Bienvenido a tu espacio de bienestar")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Abre el drawer y pulsa un destino. Los items del drawer son Role.Tab. */
    private fun irPorDrawer(destino: String) {
        composeRule.onNodeWithContentDescription("Menú").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasTextExacto(destino) and esItemDrawer()).performClick()
        composeRule.waitForIdle()
    }

    /** Matcher de item del drawer (NavigationDrawerItem expone Role.Tab). */
    private fun esItemDrawer() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    /** Matcher de texto exacto (evita cards del Home con el mismo label). */
    private fun hasTextExacto(texto: String) = hasText(texto, substring = false, ignoreCase = false)

    private fun fechaAgendableDelMes(): LocalDate {
        val hoy = LocalDate.now()
        val finMes = YearMonth.now().atEndOfMonth()
        val candidata = hoy.plusDays(2)
        return if (!candidata.isAfter(finMes)) candidata else hoy
    }

    private fun esperarTexto(texto: String, substring: Boolean = false) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(texto, substring = substring)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Click en el FAB "Continuar" (texto dentro de un contenedor mergeado). */
    private fun clickContinuarFab() {
        composeRule.onNode(hasTextExacto("Continuar"), useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
    }

    // --- Autenticación ---

    @Test
    fun login_con_campos_vacios_muestra_error() {
        composeRule.onNodeWithText("Ingresar").performClick()
        composeRule.onNodeWithText("Ingresa tu RUT").assertIsDisplayed()
    }

    @Test
    fun login_con_password_incorrecta_muestra_error() {
        composeRule.onNodeWithText("RUT").performTextInput(DatosE2E.RUN)
        composeRule.onNodeWithText("DV").performTextInput(DatosE2E.DV)
        composeRule.onNodeWithText("Contraseña").performTextInput("clave-mala")
        composeRule.onNodeWithText("Ingresar").performClick()
        esperarTexto("RUT o contraseña incorrectos")
        composeRule.onNodeWithText("RUT o contraseña incorrectos").assertIsDisplayed()
    }

    @Test
    fun login_valido_llega_a_home_con_saludo_del_paciente() {
        ingresar()
        composeRule.onNodeWithText("Hola, Exequiel", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Accesos Rápidos").assertIsDisplayed()
    }

    @Test
    fun paquete_de_la_app_es_el_esperado() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("cl.sanaesencia.app", contexto.packageName)
    }

    // --- Agendamiento de cita (wizard 3 pasos) ---

    @Test
    fun flujo_agendar_cita_completo_crea_cita_pendiente() {
        ingresar()

        composeRule.onNode(hasTextExacto("Agendar"), useUnmergedTree = true).performClick()
        esperarTexto("Seleccionar Especialidad")

        // Paso 1: especialidad
        composeRule.onNodeWithText("Psicología").performScrollTo().performClick()
        composeRule.waitForIdle()
        clickContinuarFab()

        // Paso 2: especialista + día + hora
        esperarTexto("Resultados")
        composeRule.onNodeWithText(DatosE2E.especialista.nombreCompleto).performClick()
        val fecha = fechaAgendableDelMes()
        composeRule.onNodeWithTag("calendario_dia_$fecha").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("09:00 hrs").performScrollTo().performClick()
        composeRule.waitForIdle()
        clickContinuarFab()

        // Paso 3: confirmar sin pago
        esperarTexto("Confirmar Cita")
        composeRule.onNodeWithText("Confirmar", substring = false).performClick()

        // Vuelve a Mis Citas con la cita agendada
        esperarTexto("Psicología")
        composeRule.onNodeWithText("Psicología").assertIsDisplayed()
        assertEquals(1, fakeCita.citasEnMemoria().size)
        assertEquals("PENDIENTE", fakeCita.citasEnMemoria().first().estado.name)
    }

    // --- Perfil ---

    @Test
    fun perfil_muestra_datos_del_paciente() {
        ingresar()
        irPorDrawer("Mi Perfil")
        esperarTexto("exequiel@sanaesencia.cl")
        // Puede aparecer también en el header del drawer: basta con que esté visible.
        composeRule.onAllNodesWithText("exequiel@sanaesencia.cl").onFirst()
            .assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 8_000L
    }
}
