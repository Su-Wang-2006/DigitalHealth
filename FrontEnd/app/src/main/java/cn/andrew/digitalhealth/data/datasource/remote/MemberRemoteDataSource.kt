package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberListResponse
import cn.andrew.digitalhealth.data.model.PrimaryMemberResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import javax.inject.Inject

class MemberRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getPrimaryMember(): PrimaryMemberResponse = apiService.getPrimaryMember()
    suspend fun getMemberList(): MemberListResponse = apiService.getMemberList()

    suspend fun createMember(
        name: RequestBody,
        birthday: RequestBody,
        gender: RequestBody,
        avatar: MultipartBody.Part?
    ): CreateMemberResponse {
        return apiService.createMember(name, birthday, gender, avatar)
    }
}
