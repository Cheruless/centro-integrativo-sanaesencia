package cl.sanaesencia.app.domain.model

/**
 * Item dentro del carrito de compras. Cada fila representa
 * un producto con su cantidad. Un carrito tiene múltiples items.
 */
data class ItemCarrito(
    val id: String = "",
    val productoId: String,
    val nombreProducto: String,
    val precioUnitario: Long,
    val cantidad: Int,
    val imagenUrl: String? = null
) {
    /** Subtotal del ítem: precio unitario × cantidad. */
    val subtotal: Long
        get() = precioUnitario * cantidad
}
