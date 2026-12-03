package cl.sanaesencia.app.util

/**
 * Formatea un monto en pesos chilenos enteros como texto para la UI.
 * Ej: 45000L → "$45.000"
 */
fun Long.aCLP(): String = "$" + "%,d".format(this).replace(',', '.')
