package cl.sanaesencia.app.ui.perfil

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import cl.sanaesencia.app.data.ServiceLocator
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Paciente
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

/** Comprime un bitmap a JPEG (máx ~1024 px, calidad 80) para subirlo al backend. */
private fun comprimirBitmap(bitmap: Bitmap, maxLado: Int = 1024, calidad: Int = 80): ByteArray {
    val escala = minOf(1f, maxLado.toFloat() / maxOf(bitmap.width, bitmap.height))
    val listo = if (escala < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * escala).toInt(),
            (bitmap.height * escala).toInt(),
            true
        )
    } else {
        bitmap
    }
    val salida = ByteArrayOutputStream()
    listo.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
    return salida.toByteArray()
}

/** Decodifica una Uri de contenido a bitmap. Devuelve null si no se puede leer. */
private fun cargarBitmapDesdeUri(context: Context, uri: Uri): Bitmap? = try {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    ImageDecoder.decodeBitmap(source)
} catch (e: Exception) {
    null
}

/** Traduce un ApiResultado fallido a un mensaje breve en español. */
private fun mensajeDeError(resultado: ApiResultado<*>): String = when (resultado) {
    is ApiResultado.ErrorApi -> resultado.details ?: resultado.message
    is ApiResultado.ErrorRed -> "Sin conexión. Revisa tu red."
    ApiResultado.SesionExpirada -> "Tu sesión expiró. Inicia sesión nuevamente."
    is ApiResultado.Exito -> ""
}

/**
 * Perfil del paciente. Carga y edita los datos con PacienteRepository
 * y sube/elimina la foto de perfil (comprimida a JPEG) contra el backend.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    onMenuClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val paciente by ServiceLocator.pacienteRepository.pacienteActual.collectAsState()
    var nombre by remember { mutableStateOf("") }
    var run by remember { mutableStateOf("") }
    var runDv by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf("") }
    var bitmapPreview by remember { mutableStateOf<Bitmap?>(null) }
    var subiendoFoto by remember { mutableStateOf(false) }
    var mensajeExito by remember { mutableStateOf<String?>(null) }
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var isLocating by remember { mutableStateOf(false) }

    fun rellenarFormulario(p: Paciente) {
        nombre = p.nombreCompleto
        run = p.run
        runDv = p.runDv
        correo = p.email
        telefono = p.telefono
        direccion = p.direccion ?: ""
    }

    suspend fun subirNuevaFoto(bitmap: Bitmap) {
        bitmapPreview = bitmap
        subiendoFoto = true
        mensajeExito = null
        mensajeError = null
        val bytes = withContext(Dispatchers.IO) { comprimirBitmap(bitmap) }
        val idPaciente = ServiceLocator.pacienteRepository.pacienteActual.value?.id.orEmpty()
        val resultado = ServiceLocator.pacienteRepository.subirFoto(bytes, "$idPaciente.jpg")
        subiendoFoto = false
        bitmapPreview = null
        if (resultado is ApiResultado.Exito) {
            mensajeExito = "Foto de perfil actualizada"
        } else {
            mensajeError = mensajeDeError(resultado)
        }
    }

    val fetchLocation = {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            isLocating = true
            try {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val provider = when {
                    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
                val location = provider?.let { locationManager.getLastKnownLocation(it) }
                if (location != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val geocoder = Geocoder(context, Locale.getDefault())
                            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                            val resolvedAddress = addresses?.firstOrNull()?.getAddressLine(0) ?: "Ubicación actual"
                            withContext(Dispatchers.Main) {
                                direccion = resolvedAddress
                                isLocating = false
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                isLocating = false
                            }
                        }
                    }
                } else {
                    isLocating = false
                }
            } catch (e: Exception) {
                isLocating = false
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            fetchLocation()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) { cargarBitmapDesdeUri(context, sourceUri) }
                if (bitmap != null) {
                    subirNuevaFoto(bitmap)
                } else {
                    mensajeError = "No se pudo leer la imagen seleccionada."
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let { capturedBitmap ->
            coroutineScope.launch { subirNuevaFoto(capturedBitmap) }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        }
    }

    LaunchedEffect(Unit) {
        ServiceLocator.pacienteRepository.pacienteActual.value?.let { rellenarFormulario(it) }
        when (val resultado = ServiceLocator.pacienteRepository.refrescarPerfil()) {
            is ApiResultado.Exito -> rellenarFormulario(resultado.datos)
            else -> mensajeError = mensajeDeError(resultado)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Perfil del Paciente") },
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(imageVector = Icons.Default.Menu, contentDescription = "Menú")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                val fotoUrl = paciente?.fotoUrl
                when {
                    bitmapPreview != null -> {
                        Image(
                            bitmap = bitmapPreview!!.asImageBitmap(),
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    fotoUrl != null -> {
                        AsyncImage(
                            model = fotoUrl,
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (subiendoFoto) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    FloatingActionButton(
                        onClick = {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasPermission) {
                                cameraLauncher.launch(null)
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Tomar foto",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    enabled = !subiendoFoto
                ) {
                    Text("Seleccionar desde la galería")
                }
                if (paciente?.fotoUrl != null || bitmapPreview != null) {
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                val resultado = ServiceLocator.pacienteRepository.eliminarFoto()
                                if (resultado is ApiResultado.Exito) {
                                    bitmapPreview = null
                                    mensajeExito = "Foto de perfil eliminada"
                                    mensajeError = null
                                } else {
                                    mensajeError = mensajeDeError(resultado)
                                }
                            }
                        },
                        enabled = !subiendoFoto
                    ) {
                        Text("Eliminar foto", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (mensajeExito != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = mensajeExito!!,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (mensajeError != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = mensajeError!!,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre completo") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = Paciente.formatearRut(run, runDv),
                onValueChange = {},
                readOnly = true,
                label = { Text("RUT") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = correo,
                onValueChange = { correo = it },
                label = { Text("Correo electrónico") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it },
                label = { Text("Teléfono") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it },
                label = { Text("Dirección") },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                fetchLocation()
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                        }
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Obtener ubicación GPS",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    coroutineScope.launch {
                        val base = ServiceLocator.pacienteRepository.pacienteActual.value
                        if (base == null) {
                            mensajeError = "No se pudo cargar el perfil. Intenta nuevamente."
                            return@launch
                        }
                        val partes = nombre.trim().split("\\s+".toRegex())
                        val primerNombre = partes.getOrNull(0) ?: ""
                        val segundoNombre = if (partes.size > 3) partes.getOrNull(1) else null
                        val apellidoPaterno = if (partes.size > 3) partes.getOrNull(2).orEmpty() else partes.getOrNull(1).orEmpty()
                        val apellidoMaterno = if (partes.size > 3) partes.getOrNull(3).orEmpty() else partes.getOrNull(2).orEmpty()

                        val actualizado = base.copy(
                            primerNombre = primerNombre,
                            segundoNombre = segundoNombre,
                            apellidoPaterno = apellidoPaterno,
                            apellidoMaterno = apellidoMaterno,
                            email = correo,
                            telefono = telefono,
                            direccion = direccion
                        )
                        val resultado = ServiceLocator.pacienteRepository.actualizarPerfil(actualizado)
                        if (resultado is ApiResultado.Exito) {
                            mensajeExito = "Cambios guardados exitosamente"
                            mensajeError = null
                        } else {
                            mensajeError = mensajeDeError(resultado)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar Cambios")
            }
        }
    }
}
