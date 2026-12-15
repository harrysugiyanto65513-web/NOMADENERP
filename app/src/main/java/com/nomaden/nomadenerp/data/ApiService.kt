
package com.nomaden.nomadenerp.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/login")
    suspend fun login(
        @Body body: LoginRequest
    ): Response<LoginResponse>

    @POST("auth/register")
    suspend fun register(
        @Body body: RegisterRequest
    ): Response<RegisterResponse>

    // INVITATION MANAGEMENT
    @POST("auth/invites")
    suspend fun createInvite(
        @Body body: CreateInviteRequest
    ): Response<InviteDto>

    @GET("auth/invites")
    suspend fun listInvites(): Response<List<InviteDto>>

    // USER MANAGEMENT (admin)
    @GET("auth/users")
    suspend fun listUsers(): Response<List<AdminUserDto>>

    @GET("auth/logins")
    suspend fun listLogins(
        @Query("limit") limit: Int = 100
    ): Response<List<LoginLogDto>>

    @DELETE("auth/users/{id}")
    suspend fun deleteUser(
        @Path("id") id: Int
    ): Response<DeletedUserDto>

    @GET("accounts")
    suspend fun listAccounts(
        @Query("server") server: Int? = null
    ): Response<List<AccountDto>>

    @POST("accounts")
    suspend fun createAccount(
        @Body body: AccountRequest
    ): Response<AccountDto>

    @PUT("accounts/{id}")
    suspend fun updateAccount(
        @Path("id") id: Int,
        @Body body: AccountRequest
    ): Response<AccountDto>

    @DELETE("accounts/{id}")
    suspend fun deleteAccount(
        @Path("id") id: Int
    ): Response<Unit>

    @GET("products")
    suspend fun listProducts(): Response<List<ProductDto>>

    @POST("products")
    suspend fun createProduct(
        @Body body: ProductRequest
    ): Response<ProductDto>

    @PUT("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: Int,
        @Body body: ProductRequest
    ): Response<ProductDto>

    @DELETE("products/{id}")
    suspend fun deleteProduct(
        @Path("id") id: Int
    ): Response<Unit>

    @GET("orders")
    suspend fun listOrders(
        @Query("status") status: String? = null
    ): Response<List<OrderDto>>

    @POST("orders")
    suspend fun createOrder(
        @Body body: OrderCreateRequest
    ): Response<OrderDto>

    @POST("orders/parse")
    suspend fun parseOrder(
        @Body body: ParseRequest
    ): Response<ParseResponse>

    @PUT("orders/{id}")
    suspend fun updateOrder(
        @Path("id") id: Int,
        @Body body: OrderUpdateRequest
    ): Response<OrderDto>

    @DELETE("orders/{id}")
    suspend fun deleteOrder(
        @Path("id") id: Int
    ): Response<Unit>

    @GET("orders/sales")
    suspend fun salesSummary(
        @Query("period") period: String,
        @Query("from") from: String,
        @Query("to") to: String
    ): Response<SalesSummaryDto>
}
