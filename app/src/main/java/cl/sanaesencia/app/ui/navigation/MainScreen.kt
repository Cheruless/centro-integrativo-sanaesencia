package cl.sanaesencia.app.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.sanaesencia.app.data.ServiceLocator
import cl.sanaesencia.app.ui.components.PacienteAvatar
import cl.sanaesencia.app.ui.auth.AuthScreen
import cl.sanaesencia.app.ui.carrito.CarritoScreen
import cl.sanaesencia.app.ui.carrito.ProcesandoPagoCarritoScreen
import cl.sanaesencia.app.ui.citas.AgendarPaso1Screen
import cl.sanaesencia.app.ui.citas.AgendarPaso2Screen
import cl.sanaesencia.app.ui.citas.AgendarPaso3Screen
import cl.sanaesencia.app.ui.citas.CitaViewModel
import cl.sanaesencia.app.ui.citas.CitasScreen
import cl.sanaesencia.app.ui.citas.ProcesandoPagoScreen
import cl.sanaesencia.app.ui.especialistas.EspecialistaViewModel
import cl.sanaesencia.app.ui.especialistas.EspecialistasScreen
import cl.sanaesencia.app.ui.home.HomeScreen
import cl.sanaesencia.app.ui.perfil.PerfilScreen
import cl.sanaesencia.app.ui.productos.ProductosScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    navController: NavHostController = rememberNavController(),
    citaViewModel: CitaViewModel = viewModel(),
    especialistaViewModel: EspecialistaViewModel = viewModel()
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    val paciente by ServiceLocator.pacienteRepository.pacienteActual.collectAsState()
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            ServiceLocator.pacienteRepository.refrescarPerfil()
        }
    }

    // Si la sesión termina, vuelve a la pantalla de autenticación.
    // El valor real de la sesión se carga de inmediato para no abrir el menú sin login.
    val haySesion by produceState(initialValue = true) {
        value = ServiceLocator.tokenStore.haySesion()
        ServiceLocator.authRepository.haySesion.collect { value = it }
    }
    val esPantallaAuth = currentRoute == Screen.Auth.route

    // Guard de navegación: sin sesión no se puede estar en rutas protegidas.
    LaunchedEffect(haySesion, currentRoute) {
        if (!haySesion && currentRoute != null && !esPantallaAuth) {
            drawerState.close()
            navController.navigate(Screen.Auth.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }
    LaunchedEffect(Unit) {
        ServiceLocator.authRepository.sesionExpirada.collect {
            navController.navigate(Screen.Auth.route) {
                popUpTo(0) { inclusive = true }
            }
            snackbarHostState.showSnackbar("Tu sesión expiró. Inicia sesión nuevamente.")
        }
    }

    val currentBottomNavItems = when (currentRoute) {
        Screen.Productos.route, Screen.Carrito.route -> listOf(Screen.Home, Screen.Carrito)
        else -> listOf(Screen.Home)
    }

    val showBottomBar = drawerNavItems.any { it.route == currentRoute }

    fun Context.findActivity(): Activity {
        var context = this
        while (context is ContextWrapper) {
            if (context is Activity) return context
            context = context.baseContext
        }
        throw IllegalStateException("No se encontró la Activity")
    }

    if (currentRoute == Screen.Home.route) {
        BackHandler {
            context.findActivity().finish()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // En login no se puede abrir el menú lateral (ni por gesto ni por botón).
        gesturesEnabled = !esPantallaAuth && haySesion,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(24.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PacienteAvatar(
                        paciente = paciente,
                        size = 64.dp
                    )
                    Text(
                        text = paciente?.nombreCompleto ?: "Paciente Sanaesencia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = paciente?.email ?: "contacto@sanaesencia.cl",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                drawerNavItems.forEach { screen ->
                    NavigationDrawerItem(
                        icon = {
                            screen.icon?.let { icon ->
                                Icon(imageVector = icon, contentDescription = screen.title)
                            }
                        },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            if (currentRoute != screen.route) {
                                navController.navigateSafe(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        currentBottomNavItems.forEach { screen ->
                            NavigationBarItem(
                                selected = currentRoute == screen.route,
                                onClick = {
                                    if (currentRoute != screen.route) {
                                        navController.navigateSafe(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    screen.icon?.let { icon ->
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = screen.title
                                        )
                                    }
                                },
                                label = { Text(screen.title) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Auth.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(300)) },
                exitTransition = { fadeOut(animationSpec = tween(300)) }
            ) {
                composable(Screen.Auth.route) {
                    AuthScreen(
                        onLoginSuccess = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Auth.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.Home.route) {
                    HomeScreen(
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onNavigateCitas = { navController.navigateSafe(Screen.Citas.route) },
                        onNavigateEspecialistas = { navController.navigateSafe(Screen.Especialistas.route) },
                        onNavigateProductos = { navController.navigateSafe(Screen.Productos.route) },
                        onNavigateAgendar = { navController.navigateSafe(Screen.AgendarPaso1.createRoute()) }
                    )
                }

                composable(Screen.Citas.route) {
                    CitasScreen(
                        viewModel = citaViewModel,
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onAgendarCitaClick = {
                            navController.navigateSafe(Screen.AgendarPaso1.createRoute())
                        },
                        onConfirmarClick = { cita ->
                            navController.navigateSafe(Screen.ProcesandoPago.createRoute(cita.id))
                        }
                    )
                }

                composable(
                    route = Screen.AgendarPaso1.route,
                    arguments = listOf(
                        navArgument("especialistaId") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val especialistaId = backStackEntry.arguments
                        ?.getString("especialistaId")?.takeIf { it.isNotBlank() }
                    AgendarPaso1Screen(
                        viewModel = citaViewModel,
                        onVolverClick = { navController.popBackStack() },
                        onContinuarClick = {
                            navController.navigateSafe(Screen.AgendarPaso2.route)
                        },
                        especialistaPreseleccionadoId = especialistaId
                    )
                }

                composable(Screen.AgendarPaso2.route) {
                    AgendarPaso2Screen(
                        viewModel = citaViewModel,
                        onVolverClick = { navController.popBackStack() },
                        onContinuarClick = {
                            navController.navigateSafe(Screen.AgendarPaso3.route)
                        }
                    )
                }

                composable(Screen.AgendarPaso3.route) {
                    AgendarPaso3Screen(
                        viewModel = citaViewModel,
                        onCancelarClick = {
                            navController.navigateSafe(Screen.Citas.route) {
                                popUpTo(Screen.Citas.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onConfirmarClick = {
                            navController.navigateSafe(Screen.Citas.route) {
                                popUpTo(Screen.Citas.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onConfirmarYPagarClick = { citaId ->
                            navController.navigateSafe(Screen.ProcesandoPago.createRoute(citaId))
                        }
                    )
                }

                composable(
                    route = Screen.ProcesandoPago.route,
                    arguments = listOf(
                        navArgument("citaId") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val citaId = backStackEntry.arguments?.getString("citaId") ?: return@composable
                    ProcesandoPagoScreen(
                        viewModel = citaViewModel,
                        citaId = citaId,
                        onPagoCompletado = {
                            navController.navigateSafe(Screen.Citas.route) {
                                popUpTo(Screen.Citas.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Especialistas.route) {
                    EspecialistasScreen(
                        viewModel = especialistaViewModel,
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onAgendarCitaClick = { especialistaId ->
                            navController.navigateSafe(Screen.AgendarPaso1.createRoute(especialistaId))
                        }
                    )
                }
                composable(Screen.Productos.route) {
                    ProductosScreen(
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }
                composable(Screen.Carrito.route) {
                    CarritoScreen(
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onProcederPagoClick = {
                            navController.navigateSafe(Screen.ProcesandoPagoCarrito.route)
                        }
                    )
                }
                composable(Screen.ProcesandoPagoCarrito.route) {
                    ProcesandoPagoCarritoScreen(
                        onPagoCompletado = {
                            navController.navigateSafe(Screen.Productos.route) {
                                popUpTo(Screen.Carrito.route) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Screen.Perfil.route) {
                    PerfilScreen(
                        onMenuClick = { coroutineScope.launch { drawerState.open() } }
                    )
                }
            }
        }
    }
}
