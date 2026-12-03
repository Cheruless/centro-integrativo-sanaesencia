# Sanaesencia 🌿

**Sanaesencia** es una aplicación móvil nativa para Android desarrollada en Kotlin con Jetpack Compose y Clean Architecture. Está diseñada para un centro de salud integrativo y permite a los pacientes explorar especialidades, agendar citas médicas/terapéuticas, comprar productos naturales, gestionar su carrito y administrar su perfil personal.

**Asignatura:** Desarrollo de Aplicaciones Móviles — Duoc UC (2° año)  
**Stack Principal:** Kotlin 2.2.10 | Jetpack Compose | Material 3 | Retrofit | Room (caché) | Navigation Compose

La app es **API-first**: los datos viven en los microservicios
[`sanaesencia-backend-java`](../sanaesencia-backend-java)
(auth · clínica · tienda). Room solo conserva una **caché offline de citas**.

---

## 🚀 Funcionalidades Principales

### 🔐 Autenticación y Registro de Pacientes (`ui/auth`)
- **Inicio de sesión y registro** contra `auth-service` (BCrypt + JWT).
- **RUT Chileno:** formateo dinámico (`RutVisualTransformation`) con validación de dígito verificador (RUN y DV).
- **Teléfono Chileno:** formateo visual automático (`TelefonoVisualTransformation` → `+56 9 XXXXXXXX`).
- **Sesión persistente:** access token + refresh token en `TokenStore` (DataStore).
  `AuthInterceptor` agrega el Bearer y `TokenAuthenticator` renueva el token en un 401.
- **La contraseña nunca se guarda localmente.**

### 🏠 Pantalla de Inicio (`ui/home`)
- Saludo personalizado con la foto/avatar e iniciales del paciente.
- Resumen interactivo del estado de citas médicas (*confirmadas* y *pendientes*).
- Accesos rápidos hacia *Agendar Cita*, *Catálogo de Especialistas* y *Productos*.

### 📅 Flujo de Agendamiento de Citas (`ui/citas`)
Agendamiento guiado en **3 pasos**:
1. **Paso 1 — Selección de Especialidad (`AgendarPaso1Screen`):** catálogo de especialidades clínicas (Psicología, Quiropraxia, Masoterapia, Fonoaudiología, etc.) con precio base y duración (30 o 60 min).
2. **Paso 2 — Especialista y Calendario (`AgendarPaso2Screen`):** selección de profesional filtrado por especialidad, calendario mensual interactivo (`MonthCalendar.kt`) y bloque horario de 30 minutos (jornada 09:00–18:00).
3. **Paso 3 — Confirmación (`AgendarPaso3Screen`):** resumen de la cita con dos opciones:
    - *Confirmar sin pagar:* la cita queda en estado `PENDIENTE`.
    - *Confirmar y Pagar:* redirige a la pasarela de pago.
4. **Procesando Pago (`ProcesandoPagoScreen`):** simulación visual interactiva (3 s con animación Lottie / check de éxito). Al completarse, la cita cambia a `CONFIRMADA`.
5. **Mis Citas (`CitasScreen`):**
    - Lista interactiva de citas.
    - Filtros por estado (`Todas`, `Confirmadas`, `Pendientes`).
    - Pago directo de citas pendientes.
    - Cancelación de citas activas con diálogo de confirmación.

> Las citas se consultan al backend y se **cachearn en Room** para poder verlas sin conexión.

### 🛍️ Catálogo de Productos y Carrito (`ui/productos` & `ui/carrito`)
- **Catálogo de Insumos (`ProductosScreen`):** productos naturales por categorías integrativas (Aromaterapia, Masoterapia, Florales, Kinesiología).
- **Detalle del Producto (`ProductoDetalleScreen`):** imagen, descripción, precio y selector de cantidad.
- **Carrito de Compras (`CarritoScreen`):**
    - Agregar, modificar cantidad o eliminar ítems (`ItemCarrito`).
    - Subtotales y total en CLP calculados por el servidor.
    - Pasarela de pago simulada (`ProcesandoPagoCarritoScreen`) que genera la orden y vacía el carrito.

### 👤 Perfil del Paciente (`ui/perfil`)
- **Edición de datos:** nombre completo, correo, teléfono y dirección (contra `auth-service`).
- **Geolocalización GPS:** ubicación actual + geocodificación inversa (`Geocoder`) para autocompletar la dirección.
- **Foto de perfil:**
    - Captura desde cámara o selección desde galería.
    - Subida a **Supabase Storage** vía `auth-service` (`POST /pacientes/me/foto`).
    - Renderizado con **Coil** (`AsyncImage`) y fallback con avatar de iniciales (`PacienteAvatar.kt`).

### 🧭 Navegación y Menú Lateral (`ui/navigation`)
- **Navigation Drawer (`ModalNavigationDrawer`):** menú lateral con cabecera del paciente (avatar, nombre y correo) sincronizada en tiempo real.
- **Navegación Segura (`NavExtensions` / `navigateSafe`):** protección del ciclo de vida (`Lifecycle.State.RESUMED`) para evitar navegación doble.
- **Cierre Limpio (`BackHandler`):** en *Inicio (Home)*, el botón «atrás» cierra la app en lugar de volver en el historial.

---

## 🏗️ Arquitectura

```
ui/*                → Pantallas Compose + ViewModels (MVVM)
domain/             → Modelos, ApiResultado y contratos (repositorios)
data/remote/        → Retrofit, DTOs, mappers, TokenStore (JWT), EspecialidadCatalogo
data/local/         → Room SOLO para la caché offline de citas (CitaEntity, CitaDao)
data/repository/    → Api*Repository (implementan los contratos contra el backend)
data/ServiceLocator → Inyección de dependencias (singleton, sin Hilt/Koin)
```

```
app Android ──▶ auth-service   :8081   (login/JWT, perfil, foto)
            ──▶ clinica-service:8082   (especialidades, especialistas, citas)
            ──▶ tienda-service :8083   (productos, carrito, órdenes)
```

---

## 🛠️ Tecnologías y Librerías

| Componente | Tecnología / Librería | Descripción |
|------------|-----------------------|-------------|
| **Lenguaje** | Kotlin 2.2.10 | Target JVM 11 |
| **UI** | Jetpack Compose | Interfaz declarativa con Material 3 |
| **Navegación** | Navigation Compose | Rutas, argumentos y backstack |
| **Arquitectura** | MVVM + Clean Architecture | ViewModel, StateFlow y repository pattern |
| **Red** | Retrofit 2.11 + OkHttp + Gson | Clientes `AuthApi`, `ClinicaApi`, `TiendaApi` |
| **Autenticación** | JWT (HS256) + DataStore | Bearer automático y refresh en 401 |
| **Caché local** | Room 2.7.2 (KSP) | Solo `CitaEntity` para consulta offline |
| **Inyección de Deps** | `ServiceLocator` | Singleton liviano, sin Hilt/Koin |
| **Carga de Imágenes** | Coil Compose | Fotos locales y URLs del backend |
| **Animaciones** | Lottie Compose | Feedback visual en pasarelas de pago |
| **Ubicación** | Android Location + Geocoder | GPS y geocodificación inversa |

---

## 📐 Estructura del Proyecto

```text
app/src/main/java/cl/sanaesencia/app/
├── domain/                  # Capa de Dominio (Pure Kotlin)
│   ├── model/               # Cita, Especialista, Especialidad, Horario, Paciente, Producto, ItemCarrito
│   └── repository/          # Interfaces de repositorios (contratos)
│
├── data/                    # Capa de Datos
│   ├── remote/              # Retrofit, AuthInterceptor, TokenAuthenticator, DTOs, mappers
│   │   └── api/             # AuthApi, ClinicaApi, TiendaApi
│   ├── local/               # Room: SanaesenciaDatabase, CitaEntity, CitaDao, Converters
│   ├── repository/          # Api*Repository (implementan contratos vía red)
│   ├── token/               # TokenStore (DataStore: access + refresh JWT)
│   └── ServiceLocator.kt    # Inyección de dependencias centralizada
│
└── ui/                      # Capa de Presentación (Jetpack Compose)
    ├── auth/                # Login y registro (AuthScreen)
    ├── home/                # Pantalla principal (HomeScreen)
    ├── citas/               # Agendamiento (3 pasos) + Mis Citas + Pago
    ├── especialistas/       # Catálogo de especialistas
    ├── productos/           # Catálogo de productos y detalle
    ├── carrito/             # Carrito de compras y pago
    ├── perfil/              # Perfil del paciente, foto y GPS
    ├── components/          # MonthCalendar, PacienteAvatar, VisualTransformations
    ├── navigation/          # MainScreen, NavHost, Screen, NavExtensions
    └── theme/               # Colores, Tipografía y Tema Material 3
```

---

## 🗄️ Persistencia

| Capa | Responsabilidad |
|------|-----------------|
| **Backend (PostgreSQL)** | Fuente de verdad: pacientes, catálogos, citas, carrito y órdenes |
| **Room (SQLite)** | Caché offline **solo de citas** (`CitaEntity` denormalizada, sin foreign keys) |
| **DataStore** | Tokens JWT de la sesión |
| **Supabase Storage** | Fotos de perfil (las sube `auth-service`) |

- `Converters.kt` convierte `LocalDate`, `LocalTime`, `Especialidad` y `EstadoCita` para Room.
- Se usa `fallbackToDestructiveMigration()`: los datos demo viven en el backend, no localmente.
- El RUT se guarda como `run` (dígitos) + `runDv` (un carácter). Helpers en `Paciente.formatearRut()` / `Paciente.parseRut()`.

---

## ⚙️ Compilación y Ejecución

### Requisitos Previos
- Android Studio Ladybug (o superior).
- JDK 21 / Java 21 configurado en el entorno de desarrollo.
- Dispositivo físico o emulador Android con API 29+ (Android 10 o superior).
- Backend [`sanaesencia-backend-java`](../sanaesencia-backend-java) levantado (auth :8081, clínica :8082, tienda :8083).

### Configuración de red (`local.properties`)

Copia `local.properties.example` a `local.properties` y ajusta las URLs:

```properties
# Teléfono físico en la misma red WiFi (demo): IP LAN de la PC
AUTH_URL=http://192.168.1.91:8081/
CLINICA_URL=http://192.168.1.91:8082/
TIENDA_URL=http://192.168.1.91:8083/

# Emulador Android: http://10.0.2.2:8081/  (alias del host)
# PC (curl/tests):  http://localhost:8081/
```

Estas URLs se inyectan en `BuildConfig` desde `app/build.gradle.kts`.

### Comandos de Compilación
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./gradlew :app:compileDebugKotlin
./gradlew :app:assembleDebug
```

### Comprobación rápida
1. Levanta el backend (`docker compose up --build` o `mvn spring-boot:run` por servicio).
2. Instala la app y registra un paciente (o usa el de prueba del backend).
3. Agenda una cita y verifica que aparezca en *Mis Citas* (también sin conexión).

---

## 🔗 Documentación relacionada

- [`sanaesencia-backend-java/README.md`](../sanaesencia-backend-java/README.md) — arranque de los microservicios
- [`AGENTS.md`](AGENTS.md) — reglas del proyecto (build, arquitectura, estilo, git)

---

## 🌿 Flujo git

- **No hacer push directo a `main` ni `dev`.** Usar ramas `feature/*`.
- Todo cambio se sube mediante **Pull Request a `dev`** y debe ser aprobado por el Scrum Master.
- Commits en español, organizados por categoría (`docs:`, `data:`, `ui:`, `build:`, `test:`).
