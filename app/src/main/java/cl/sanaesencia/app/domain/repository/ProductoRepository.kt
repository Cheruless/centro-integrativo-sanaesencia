package cl.sanaesencia.app.domain.repository

import cl.sanaesencia.app.domain.ApiResultado
import cl.sanaesencia.app.domain.model.Producto

/**
 * Contrato para el acceso al catálogo de productos.
 * Permite buscar productos por id o por categoría.
 */
interface ProductoRepository {
    /** Devuelve todos los productos (o los de una categoría). */
    suspend fun getProductos(categoria: String? = null): ApiResultado<List<Producto>>

    /** Busca un producto por su id. */
    suspend fun getProductoById(id: String): ApiResultado<Producto>

    /** Filtra productos por categoría temática. */
    suspend fun getProductosByCategoria(categoria: String): ApiResultado<List<Producto>>
}
