package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.model.LoginResponse
import cn.andrew.digitalhealth.data.model.RegisterResponse
import cn.andrew.digitalhealth.data.datasource.remote.AuthRemoteDataSource
import cn.andrew.digitalhealth.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val remoteDataSource: AuthRemoteDataSource
) : AuthRepository {

    override suspend fun login(phone: String, password: String): LoginResponse {
        return remoteDataSource.login(phone, password)
    }

    override suspend fun register(phone: String, password: String): RegisterResponse {
        return remoteDataSource.register(phone, password)
    }
}


