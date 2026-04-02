package cn.andrew.digitalhealth.data.repository

import android.content.Context
import android.net.Uri
import cn.andrew.digitalhealth.data.datasource.local.MemberLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MemberRemoteDataSource
import cn.andrew.digitalhealth.data.local.mapper.toEntity
import cn.andrew.digitalhealth.data.local.mapper.toModel
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.domain.repository.MemberRepository as MemberRepositoryContract
import cn.andrew.digitalhealth.core.util.FileUploadHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class MemberRepository(
    private val remoteDataSource: MemberRemoteDataSource,
    private val localDataSource: MemberLocalDataSource
) : MemberRepositoryContract {

    override fun observeMembers(): Flow<List<MemberItem>> {
        return localDataSource.observeAll().map { list -> list.map { it.toModel() } }
    }

    override suspend fun fetchPrimaryMember(): MemberItem? {
        return try {
            val response = remoteDataSource.getPrimaryMember()
            val member = response.data
            if (response.code == 200 && member != null) {
                localDataSource.upsert(member.toEntity())
                member
            } else {
                localDataSource.getAll().firstOrNull()?.toModel()
            }
        } catch (_: Exception) {
            localDataSource.getAll().firstOrNull()?.toModel()
        }
    }

    override suspend fun fetchMemberList(): List<MemberItem> {
        return try {
            val response = remoteDataSource.getMemberList()
            if (response.code == 200) {
                val members = response.data.orEmpty()
                if (members.isNotEmpty()) {
                    localDataSource.upsertAll(members.map { it.toEntity() })
                }
                members
            } else {
                localDataSource.getAll().map { it.toModel() }
            }
        } catch (_: Exception) {
            localDataSource.getAll().map { it.toModel() }
        }
    }

    override suspend fun createMember(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?
    ): CreateMemberResponse {
        val namePart = name.toRequestBody("text/plain".toMediaTypeOrNull())
        val birthdayPart = birthday.toRequestBody("text/plain".toMediaTypeOrNull())
        val genderPart = gender.toRequestBody("text/plain".toMediaTypeOrNull())

        val avatarPart: MultipartBody.Part? = if (!avatarUri.isNullOrEmpty()) {
            FileUploadHelper.uriToMultipartPart(context, Uri.parse(avatarUri), "avatar")
        } else {
            null
        }

        val response = remoteDataSource.createMember(
            name = namePart,
            birthday = birthdayPart,
            gender = genderPart,
            avatar = avatarPart
        )

        if (response.code == 200 && response.data != null) {
            localDataSource.upsert(response.data.toEntity())
        }

        return response
    }
}


