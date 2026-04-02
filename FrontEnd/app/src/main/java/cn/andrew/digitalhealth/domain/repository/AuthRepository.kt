package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.data.model.LoginResponse
import cn.andrew.digitalhealth.data.model.RegisterResponse

interface AuthRepository {
    suspend fun login(phone: String, password: String): LoginResponse
    suspend fun register(phone: String, password: String): RegisterResponse
}


