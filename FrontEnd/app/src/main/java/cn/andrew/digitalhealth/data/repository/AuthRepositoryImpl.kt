package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.remote.AuthRemoteDataSource
import cn.andrew.digitalhealth.domain.repository.AuthRepository
import cn.andrew.digitalhealth.domain.result.LoginResult
import cn.andrew.digitalhealth.domain.result.RegisterResult
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val remoteDataSource: AuthRemoteDataSource
) : AuthRepository {

    override suspend fun login(phone: String, password: String): LoginResult {
        val response = remoteDataSource.login(phone, password)
        return LoginResult(
            code = response.code,
            msg = response.msg,
            token = response.token
        )
    }

    override suspend fun register(phone: String, password: String): RegisterResult {
        val response = remoteDataSource.register(phone, password)
        return RegisterResult(
            code = response.code,
            msg = response.msg,
            userId = response.userId
        )
    }
}
