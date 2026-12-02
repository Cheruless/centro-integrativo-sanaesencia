package cl.sanaesencia.app.domain.model

/**
 * Paciente registrado en Sanaesencia. Contiene datos personales
 * y de contacto. El RUT se guarda como run (sin puntos) + dígito verificador.
 */
data class Paciente(
    val id: String = "",
    val run: String,
    val runDv: String,
    val primerNombre: String,
    val segundoNombre: String? = null,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val email: String,
    val telefono: String,
    val fechaNacimiento: String? = null,
    val direccion: String? = null,
    val fotoUrl: String? = null
) {
    /** Nombre completo del paciente. */
    val nombreCompleto: String
        get() = listOfNotNull(primerNombre, segundoNombre, apellidoPaterno, apellidoMaterno)
            .filter { it.isNotBlank() }
            .joinToString(" ")

    /** Nombre corto para UI: "Exequiel Pulgar Cerda". */
    val nombreCorto: String
        get() = "$primerNombre $apellidoPaterno $apellidoMaterno"

    /** RUT formateado para mostrar: "20.781.681-7". */
    val rutFormateado: String
        get() = formatearRut(run, runDv)

    companion object {
        /** Formatea run+dv a "12.345.678-K". */
        fun formatearRut(run: String, dv: String): String {
            val reversed = run.reversed()
            val formatted = reversed.chunked(3).joinToString(".").reversed()
            return "$formatted-$dv"
        }

        /** Quita puntos y guión: "20.781.681-7" → run="20781681", dv="7". */
        fun parseRut(rutCompleto: String): Pair<String, String> {
            val limpio = rutCompleto.replace(".", "").replace("-", "").trim()
            val run = limpio.dropLast(1)
            val dv = limpio.last().toString().uppercase()
            return run to dv
        }
    }
}
