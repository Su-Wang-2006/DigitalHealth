package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.OrganResponse
import javax.inject.Inject

class OrganRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getHealthPortrait(memberId: Long): OrganResponse {
        return apiService.getHealthPortrait(memberId)
    }
}
