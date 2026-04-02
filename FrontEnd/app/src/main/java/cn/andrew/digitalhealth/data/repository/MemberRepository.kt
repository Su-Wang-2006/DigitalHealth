package cn.andrew.digitalhealth.data.repository

import android.content.Context
import android.net.Uri
import cn.andrew.digitalhealth.data.local.dao.MemberDao
import cn.andrew.digitalhealth.data.local.mapper.toEntity
import cn.andrew.digitalhealth.data.local.mapper.toModel
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.data.network.ApiService
import cn.andrew.digitalhealth.util.FileUploadHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class MemberRepository(
    private val apiService: ApiService,
    private val memberDao: MemberDao
) {

    fun observeMembers(): Flow<List<MemberItem>> {
        return memberDao.observeAll().map { list -> list.map { it.toModel() } }
    }

    suspend fun fetchPrimaryMember(): MemberItem? {
        return try {
            val response = apiService.getPrimaryMember()
            val member = response.data
            if (response.code == 200 && member != null) {
                memberDao.upsert(member.toEntity())
                member
            } else {
                memberDao.getAll().firstOrNull()?.toModel()
            }
        } catch (_: Exception) {
            memberDao.getAll().firstOrNull()?.toModel()
        }
    }

    suspend fun fetchMemberList(): List<MemberItem> {
        return try {
            val response = apiService.getMemberList()
            if (response.code == 200) {
                val members = response.data.orEmpty()
                if (members.isNotEmpty()) {
                    memberDao.upsertAll(members.map { it.toEntity() })
                }
                members
            } else {
                memberDao.getAll().map { it.toModel() }
            }
        } catch (_: Exception) {
            memberDao.getAll().map { it.toModel() }
        }
    }

    suspend fun createMember(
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

        val response = apiService.createMember(
            name = namePart,
            birthday = birthdayPart,
            gender = genderPart,
            avatar = avatarPart
        )

        if (response.code == 200 && response.data != null) {
            memberDao.upsert(response.data.toEntity())
        }

        return response
    }
}
