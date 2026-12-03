package cl.sanaesencia.app.domain.repository

import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.ItemCarrito
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato para el carrito de compras. El carrito vive en el backend
 * (asociado al paciente autenticado) y se expone como flujo local.
 */
interface CarritoRepository {
    /** Items del carrito actual (se refresca con cada operación). */
    val carrito: StateFlow<List<ItemCarrito>>

    /** Asocia una imagen de producto para mostrarla en el carrito. */
    fun registrarImagen(productoId: String, imagenUrl: String?)

    /** Vuelve a pedir el carrito al backend. */
    suspend fun refrescarCarrito(): ApiResultado<Unit>

    /** Agrega un producto con la cantidad indicada. Si ya existe, suma. */
    suspend fun agregarOIncrementar(productoId: String, cantidad: Int = 1): ApiResultado<Unit>

    /** Cambia la cantidad de un ítem (0 lo elimina). */
    suspend fun cambiarCantidad(itemId: String, cantidad: Int): ApiResultado<Unit>

    /** Elimina un ítem del carrito. */
    suspend fun eliminarPorId(itemId: String): ApiResultado<Unit>

    /** Vacía todo el carrito. */
    suspend fun vaciarCarrito(): ApiResultado<Unit>

    /** Compra: crea la orden, paga (simulado) y vacía el carrito. */
    suspend fun comprarProductos(): ApiResultado<Unit>
}
