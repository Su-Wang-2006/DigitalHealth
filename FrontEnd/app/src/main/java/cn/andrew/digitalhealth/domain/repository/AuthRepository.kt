package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.result.LoginResult
import cn.andrew.digitalhealth.domain.result.RegisterResult

interface AuthRepository {
    suspend fun login(phone: String, password: String): LoginResult
    suspend fun register(phone: String, password: String): RegisterResult
    suspend fun persistSession(token: String, userPhone: String)
}
