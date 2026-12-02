package cl.sanaesencia.app.data.remote.dto

import java.time.LocalDate

/** Perfil del paciente tal como lo devuelve el backend. */
data class PacienteDto(
    val id: String,
    val runNumero: Long,
    val runDv: String,
    val email: String,
    val primerNombre: String,
    val segundoNombre: String? = null,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val telefono: String,
    val fechaNacimiento: LocalDate? = null,
    val direccion: String? = null,
    val fotoUrl: String? = null
)

/** Respuesta de login/registro/refresh: tokens + perfil. */
data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val paciente: PacienteDto
)

/** Cuerpo de login: RUT (número + DV) y contraseña. */
data class LoginRequestDto(
    val runNumero: Long,
    val runDv: String,
    val password: String
)

/** Cuerpo de registro con todos los datos del paciente. */
data class RegistroRequestDto(
    val runNumero: Long,
    val runDv: String,
    val email: String,
    val password: String,
    val primerNombre: String,
    val segundoNombre: String? = null,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val telefono: String,
    val fechaNacimiento: LocalDate? = null,
    val direccion: String? = null
)

/** Cuerpo de refresh y logout. */
data class RefreshRequestDto(val refreshToken: String)

/** Datos editables del perfil. */
data class ActualizarPerfilRequestDto(
    val primerNombre: String? = null,
    val segundoNombre: String? = null,
    val apellidoPaterno: String? = null,
    val apellidoMaterno: String? = null,
    val email: String? = null,
    val telefono: String? = null,
    val fechaNacimiento: LocalDate? = null,
    val direccion: String? = null
)

/** Respuesta tras subir la foto de perfil. */
data class FotoResponseDto(val fotoUrl: String)

/** Respuesta reducida de /interno/pacientes/{id}. */
data class PacienteInternoDto(
    val id: String,
    val nombreCompleto: String,
    val email: String
)
