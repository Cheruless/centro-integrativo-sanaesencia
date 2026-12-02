package cl.sanaesencia.app.ui.carrito

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.sanaesencia.app.R
import cl.sanaesencia.app.data.ServiceLocator
import cl.sanaesencia.app.domain.ApiResultado
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Pantalla de pago del carrito contra el backend. Llama a
 * comprarProductos() y muestra éxito (animación Lottie) o el
 * error devuelto. Al confirmar, navega fuera con onPagoCompletado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcesandoPagoCarritoScreen(
    onPagoCompletado: () -> Unit = {}
) {
    var estado by remember { mutableStateOf("procesando") } // procesando, exito, error
    var mensajeError by remember { mutableStateOf("") }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    BackHandler(enabled = estado == "procesando") { /* no-op */ }

    LaunchedEffect(Unit) {
        val resultado = withContext(Dispatchers.IO) {
            ServiceLocator.carritoRepository.comprarProductos()
        }
        when (resultado) {
            is ApiResultado.Exito -> {
                estado = "exito"
                delay(1_500)
                onPagoCompletado()
            }
            is ApiResultado.ErrorApi -> {
                mensajeError = if (resultado.code == "STOCK_INSUFICIENTE") {
                    "No hay stock suficiente para completar la compra."
                } else {
                    val detalles = resultado.details
                    if (detalles.isNullOrBlank()) resultado.message
                    else "${resultado.message}. $detalles"
                }
                estado = "error"
            }
            is ApiResultado.ErrorRed -> {
                mensajeError = "Sin conexión. Revisa tu red."
                estado = "error"
            }
            ApiResultado.SesionExpirada -> {
                mensajeError = "Tu sesión expiró. Inicia sesión nuevamente."
                estado = "error"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Procesando pago") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            when (estado) {
                "procesando" -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(64.dp),
                            strokeWidth = 5.dp
                        )
                        Text(
                            text = "Procesando pago...",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Descontando stock y confirmando tu compra",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                "exito" -> {
                    val composicion by rememberLottieComposition(
                        LottieCompositionSpec.RawRes(R.raw.success_check)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        LottieAnimation(
                            composition = composicion,
                            iterations = LottieConstants.IterateForever,
                            modifier = Modifier.size(120.dp)
                        )
                        Text(
                            text = "¡Compra realizada con éxito!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Los productos fueron descontados del stock",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                "error" -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Text(
                            text = "Error en la compra",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = mensajeError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { backDispatcher?.onBackPressed() }) {
                            Text("Volver al carrito")
                        }
                    }
                }
            }
        }
    }
}
