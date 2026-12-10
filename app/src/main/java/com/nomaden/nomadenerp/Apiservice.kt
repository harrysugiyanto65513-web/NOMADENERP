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
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<RegisterResponse>

    @GET("accounts")
    suspend fun listAccounts(@Query("server") server: Int? = null): Response<List<AccountDto>>

    @POST("accounts")
    suspend fun createAccount(@Body body: AccountRequest): Response<AccountDto>

    @PUT("accounts/{id}")
    suspend fun updateAccount(@Path("id") id: Int, @Body body: AccountRequest): Response<AccountDto>

    @DELETE("accounts/{id}")
    suspend fun deleteAccount(@Path("id") id: Int): Response<Unit>
}