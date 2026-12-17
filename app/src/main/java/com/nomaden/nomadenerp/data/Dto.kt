
package com.nomaden.nomadenerp.data

data class LoginRequest(
    val username: String,
    val password: String
)

data class UserDto(
    val id: Int,
    val username: String,
    val fullName: String,
    val role: String
)

data class LoginResponse(
    val accessToken: String,
    val user: UserDto
)

data class RegisterRequest(
    val username: String,
    val password: String,
    val fullName: String,
    val inviteCode: String
)

data class RegisterResponse(
    val id: Int,
    val username: String
)

// ACCOUNT

data class AccountDto(
    val id: Int,
    val account: String,
    val serverCode: Int,
    val dbValues: List<Double>,
    val qs: Int,
    val currentVg: Double,
    val tbbc: Double,
    val vgNextUpdate: Double,
    val devId: String,
    val email: String,
    val keterangan: String = "",
    val version: Int
)

data class AccountRequest(
    val account: String,
    val serverCode: Int,
    val dbValues: List<Double>,
    val currentVg: Double,
    val vgNextUpdate: Double,
    val devId: String,
    val email: String,
    val keterangan: String = "",
    val version: Int? = null
)

// PRODUCT

data class ProductDto(
    val id: Int,
    val code: String,
    val name: String,
    val bbcQty: Int,
    val price: Int,
    val isActive: Boolean
)

data class ProductRequest(
    val code: String,
    val name: String,
    val bbcQty: Int,
    val price: Int,
    val isActive: Boolean = true
)

data class ProductMini(
    val code: String,
    val name: String,
    val bbcQty: Int? = null
)

// ORDER

data class OrderLineDto(
    val productId: Int,
    val qty: Int,
    val unitPrice: Int,
    val subtotal: Int,
    val product: ProductMini?
)

data class OrderDto(
    val id: Int,
    val orderNo: String,
    val customerName: String,
    val city: String,
    val paymentMethod: String,
    val status: String,
    val total: Int,
    val items: List<OrderLineDto>,
    val gameId: String? = null
)

data class OrderLineRequest(
    val productId: Int,
    val qty: Int
)

data class OrderUpdateRequest(
    val customerName: String,
    val city: String,
    val paymentMethod: String,
    val status: String,
    val items: List<OrderLineRequest>,
    val gameId: String = ""
)

data class OrderCreateRequest(
    val customerName: String,
    val city: String,
    val paymentMethod: String,
    val items: List<OrderLineRequest>,
    val gameId: String = ""
)

data class ParseRequest(
    val text: String
)

data class ParsedItem(
    val productId: Int,
    val qty: Int
)

data class ParseResponse(
    val customerName: String,
    val city: String,
    val paymentMethod: String,
    val items: List<ParsedItem>,
    val notes: String,
    val warnings: List<String>,
    val gameId: String? = null
)

// REKAP SALES

data class SalesOrderDto(
    val orderNo: String,
    val customerName: String,
    val gameId: String,
    val paymentMethod: String,
    val bbc: Int,
    val total: Int,
    val completedAt: String
)

data class SalesBucketDto(
    val label: String,
    val orders: Int,
    val revenue: Int,
    val bbc: Int,
    val items: List<SalesOrderDto> = emptyList()
)

data class SalesTotalsDto(
    val orders: Int,
    val revenue: Int,
    val bbc: Int
)

data class SalesSummaryDto(
    val period: String,
    val from: String,
    val to: String,
    val buckets: List<SalesBucketDto>,
    val totals: SalesTotalsDto
)

// INVITATION MANAGEMENT

data class CreateInviteRequest(
    val label: String
)

data class InviteDto(
    val code: String,
    val label: String,
    val usedBy: String? = null,
    val usedAt: String? = null
)

data class UserDto(
    val id: Int,
    val username: String,
    val fullName: String,
    val role: String,
    val createdAt: String? = null,
    val inviteCode: String? = null,
    val lastLoginAt: String? = null
)

data class LoginLogDto(
    val id: Int,
    val username: String,
    val success: Boolean,
    val ip: String = "",
    val createdAt: String? = null
)

data class DeletedUserDto(
    val id: Int,
    val username: String
)
