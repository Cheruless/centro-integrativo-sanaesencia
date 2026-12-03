# AGENTS.md

Aplicación Android (Kotlin + Jetpack Compose) — Sanaesencia. Clínica integrativa con agendamiento, productos, carrito y perfil de paciente.

## Build

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./gradlew :app:compileDebugKotlin
./gradlew :app:assembleDebug
```

- **JVM target 11** — configurado en `kotlinOptions`. No cambiar.
- **KSP, no kapt** — Room 2.7.2 usa KSP. Si se agrega kapt, rompe con Kotlin 2.2.10.
- Si Gradle falla con "Unable to download toolchain JDK 25", exportar `JAVA_HOME` como arriba.

## Arquitectura

```
domain/             → Modelos, ApiResultado y contratos (repositorios).
data/remote/        → Retrofit, DTOs, mappers, TokenStore (JWT), EspecialidadCatalogo.
data/local/         → Room SOLO para la caché offline de citas (CitaEntity, CitaDao).
data/repository/    → Api*Repository (implementan los contratos contra el backend).
data/ServiceLocator.kt → Inyección de dependencias (singleton, sin Hilt).
ui/*                → Pantallas Compose + ViewModels.
```

La app es **API-first**: los datos viven en los microservicios (`sanaesencia-backend-java`).
Solo las citas se guardan en Room para verlas sin conexión.
**No usar Hilt/Koin.** Todo se inyecta vía `ServiceLocator`.

## Room — detalles críticos

- **Solo `CitaEntity`** (caché de citas, denormalizada, sin foreign keys).
- **`Converters.kt`** es obligatorio para `LocalDate`, `LocalTime`, `Especialidad`, `EstadoCita`.
- Se usa `fallbackToDestructiveMigration()`: los datos de demo viven en el backend, no localmente.
- `exportSchema = false`. Si cambia el schema, subir la versión de la BD.

## Modelo Paciente — RUT

- El RUT se guarda como **`run: String`** (solo dígitos, sin puntos) + **`runDv: String`** (1 carácter: dígito o K).
- NO usar un campo `rut` unificado. Helpers en `Paciente.formatearRut()` / `Paciente.parseRut()`.
- La contraseña NUNCA se guarda localmente: el login va contra `auth-service` (BCrypt + JWT).

## Red

- URLs de los servicios en `local.properties` (`AUTH_URL`, `CLINICA_URL`, `TIENDA_URL`) → `BuildConfig`.
- **Teléfono físico en la misma red WiFi (demo actual):** IP privada (LAN) de la PC, ej. `http://192.168.1.91:8081/`. Ver `ip -4 addr` (puede cambiar con DHCP).
- PC (curl/tests): `http://localhost:8081/`. Emulador Android: `http://10.0.2.2:8081/` (alias del host).
- Tokens JWT en `TokenStore` (DataStore). `AuthInterceptor` agrega el Bearer; `TokenAuthenticator` refresca en 401.

## Formato UI

- **Idioma**: todo en español (textos, KDocs, comentarios).
- **Horas**: formato 24h (`09:00`, `15:30`). Jornada 09:00–18:00.
- **KDocs**: máx 6 líneas por bloque. Obligatorios en modelos y repositorios del dominio. No eliminarlos.
- **Teléfonos**: formato chileno `+56 9XXXXXXXX` (prefijo fijo + 9 dígitos).

## Git / flujo

- **No hacer push directo a `main` ni `dev`.** Usar ramas `feature/*`.
- **Todo cambio se sube mediante Pull Request a `dev`** y debe ser **aprobado por el Scrum Master** antes de mergear.
- Commits organizados por categoría (deps, domain, data, ui) con mensajes en español.