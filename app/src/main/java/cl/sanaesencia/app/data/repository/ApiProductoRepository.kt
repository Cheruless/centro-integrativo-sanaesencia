package cl.sanaesencia.app.data.repository

import cl.sanaesencia.app.data.remote.api.TiendaApi
import cl.sanaesencia.app.data.remote.mapper.toDomain
import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Producto
import cl.sanaesencia.app.domain.repository.ProductoRepository

/**
 * Implementación REST de ProductoRepository contra tienda-service.
 */
class ApiProductoRepository(
    private val tiendaApi: TiendaApi
) : ProductoRepository {

    override suspend fun getProductos(categoria: String?): ApiResultado<List<Producto>> {
        return try {
            val resp = tiendaApi.listarProductos(categoria)
            if (resp.isSuccessful) {
                ApiResultado.Exito(resp.body().orEmpty().map { it.toDomain() })
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun getProductoById(id: String): ApiResultado<Producto> {
        return try {
            val resp = tiendaApi.verProducto(id)
            if (resp.isSuccessful) {
                val dto = resp.body() ?: return ApiResultado.ErrorApi("SIN_DATOS", "Respuesta vacía")
                ApiResultado.Exito(dto.toDomain())
            } else {
                parsearError(resp.code(), resp.errorBody()?.string())
            }
        } catch (e: Exception) {
            ApiResultado.ErrorRed(e)
        }
    }

    override suspend fun getProductosByCategoria(categoria: String): ApiResultado<List<Producto>> =
        getProductos(categoria)
}
