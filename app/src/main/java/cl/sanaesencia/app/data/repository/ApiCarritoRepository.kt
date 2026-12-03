package cl.sanaesencia.app.data.repository

import cl.sanaesencia.app.data.remote.api.TiendaApi
import cl.sanaesencia.app.data.remote.dto.AgregarItemRequestDto
import cl.sanaesencia.app.data.remote.dto.CambiarCantidadRequestDto
import cl.sanaesencia.app.data.remote.dto.CarritoDto
import cl.sanaesencia.app.data.remote.mapper.toDomain
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.ItemCarrito
import cl.sanaesencia.app.domain.repository.CarritoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Implementación REST de CarritoRepository contra tienda-service.
 * El carrito vive en el servidor; aquí se expone como StateFlow local.
 */
class ApiCarritoRepository(
    private val tiendaApi: TiendaApi
) : CarritoRepository {

    private val _carrito = MutableStateFlow<List<ItemCarrito>>(emptyList())
    override val carrito: StateFlow<List<ItemCarrito>> = _carrito

    /** Mapa productoId → imagenUrl para mostrar las imágenes en el carrito. */
    private val imagenes = mutableMapOf<String, String>()

    /** Registra la URL de imagen de un producto al listar el catálogo. */
    override fun registrarImagen(productoId: String, imagenUrl: String?) {
        if (imagenUrl != null) imagenes[productoId] = imagenUrl
    }

    override suspend fun refrescarCarrito(): ApiResultado<Unit> {
        return try {
            val resp = tiendaApi.verCarrito()
            if (resp.isSuccessful) {
                actualizarLocal(resp.body())
                ApiResultado.Exito(Unit)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun agregarOIncrementar(productoId: String, cantidad: Int): ApiResultado<Unit> {
        return procesar { tiendaApi.agregarItem(AgregarItemRequestDto(productoId, cantidad)) }
    }

    override suspend fun cambiarCantidad(itemId: String, cantidad: Int): ApiResultado<Unit> {
        if (cantidad <= 0) return eliminarPorId(itemId)
        return procesar { tiendaApi.cambiarCantidad(itemId, CambiarCantidadRequestDto(cantidad)) }
    }

    override suspend fun eliminarPorId(itemId: String): ApiResultado<Unit> =
        procesar { tiendaApi.eliminarItem(itemId) }

    override suspend fun vaciarCarrito(): ApiResultado<Unit> {
        val items = _carrito.value
        for (item in items) {
            val resultado = eliminarPorId(item.id)
            if (resultado is ApiResultado.ErrorRed || resultado is ApiResultado.SesionExpirada) return resultado
        }
        return ApiResultado.Exito(Unit)
    }

    override suspend fun comprarProductos(): ApiResultado<Unit> {
        return try {
            val orden = tiendaApi.checkout()
            if (!orden.isSuccessful) {
                return parsearError(orden.code(), orden.errorBody()?.string())
            }
            val ordenId = orden.body()?.id ?: return ApiResultado.ErrorApi("SIN_DATOS", "Orden sin id")
            val pago = tiendaApi.pagarOrden(ordenId)
            if (pago.isSuccessful) {
                _carrito.value = emptyList()
                ApiResultado.Exito(Unit)
            } else {
                parsearError(pago.code(), pago.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    private suspend fun procesar(
        llamada: suspend () -> retrofit2.Response<CarritoDto>
    ): ApiResultado<Unit> {
        return try {
            val resp = llamada()
            if (resp.isSuccessful) {
                actualizarLocal(resp.body())
                ApiResultado.Exito(Unit)
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    private fun actualizarLocal(dto: CarritoDto?) {
        _carrito.value = dto?.items.orEmpty().map { it.toDomain(imagenes[it.productoId]) }
    }
}
