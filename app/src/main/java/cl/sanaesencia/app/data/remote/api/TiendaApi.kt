package cl.sanaesencia.app.data.remote.api

import cl.sanaesencia.app.data.remote.dto.AgregarItemRequestDto
import cl.sanaesencia.app.data.remote.dto.CambiarCantidadRequestDto
import cl.sanaesencia.app.data.remote.dto.CarritoDto
import cl.sanaesencia.app.data.remote.dto.OrdenDto
import cl.sanaesencia.app.data.remote.dto.ProductoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de tienda-service (puerto 8083): productos,
 * carrito de compras y órdenes con pago simulado.
 */
interface TiendaApi {

    @GET("productos")
    suspend fun listarProductos(
        @Query("categoria") categoria: String? = null
    ): Response<List<ProductoDto>>

    @GET("productos/{id}")
    suspend fun verProducto(@Path("id") id: String): Response<ProductoDto>

    @GET("carrito")
    suspend fun verCarrito(): Response<CarritoDto>

    @POST("carrito/items")
    suspend fun agregarItem(@Body body: AgregarItemRequestDto): Response<CarritoDto>

    @PATCH("carrito/items/{id}")
    suspend fun cambiarCantidad(
        @Path("id") id: String,
        @Body body: CambiarCantidadRequestDto
    ): Response<CarritoDto>

    @DELETE("carrito/items/{id}")
    suspend fun eliminarItem(@Path("id") id: String): Response<CarritoDto>

    @POST("checkout")
    suspend fun checkout(): Response<OrdenDto>

    @POST("ordenes/{id}/pagar")
    suspend fun pagarOrden(@Path("id") id: String): Response<OrdenDto>

    @GET("ordenes")
    suspend fun listarOrdenes(): Response<List<OrdenDto>>

    @GET("ordenes/{id}")
    suspend fun verOrden(@Path("id") id: String): Response<OrdenDto>
}
