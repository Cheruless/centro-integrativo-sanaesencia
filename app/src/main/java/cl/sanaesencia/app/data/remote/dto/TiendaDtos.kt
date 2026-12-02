package cl.sanaesencia.app.data.remote.dto

/** Producto del catálogo de la tienda. */
data class ProductoDto(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val precio: Long,
    val categoriaEspecialidad: String,
    val stock: Int = 0,
    val imagenUrl: String? = null
)

/** Ítem del carrito tal como lo devuelve el backend. */
data class ItemCarritoDto(
    val id: String,
    val productoId: String,
    val nombre: String,
    val precioUnitario: Long,
    val cantidad: Int,
    val subtotal: Long
)

/** Carrito completo con sus items y total. */
data class CarritoDto(
    val items: List<ItemCarritoDto> = emptyList(),
    val total: Long = 0
)

/** Cuerpo para agregar un producto al carrito. */
data class AgregarItemRequestDto(
    val productoId: String,
    val cantidad: Int
)

/** Cuerpo para cambiar la cantidad de un ítem. */
data class CambiarCantidadRequestDto(val cantidad: Int)

/** Ítem de una orden (historial). */
data class OrdenItemDto(
    val productoId: String,
    val productoNombre: String,
    val cantidad: Int,
    val precioUnitario: Long
)

/** Orden de compra. */
data class OrdenDto(
    val id: String,
    val estado: String,
    val total: Long,
    val pasarela: String? = null,
    val pasarelaRef: String? = null,
    val items: List<OrdenItemDto> = emptyList()
)
