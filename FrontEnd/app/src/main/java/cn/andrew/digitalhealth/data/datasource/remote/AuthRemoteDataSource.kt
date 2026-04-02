package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.LoginRequest
import cn.andrew.digitalhealth.data.model.LoginResponse
import cn.andrew.digitalhealth.data.model.RegisterRequest
import cn.andrew.digitalhealth.data.model.RegisterResponse
import javax.inject.Inject

class AuthRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun login(phone: String, password: String): LoginResponse {
        return apiService.login(LoginRequest(phone, password))
    }

    suspend fun register(phone: String, password: String): RegisterResponse {
        return apiService.register(RegisterRequest(phone, password))
    }
}
