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
    val version: Int? = null
)