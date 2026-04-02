package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.MemberLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MemberRemoteDataSource
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.data.mapper.toLocalEntity
import cn.andrew.digitalhealth.domain.entity.Member
import cn.andrew.digitalhealth.domain.repository.MemberRepository as MemberRepositoryContract
import cn.andrew.digitalhealth.domain.request.CreateMemberCommand
import cn.andrew.digitalhealth.domain.request.FilePayload
import cn.andrew.digitalhealth.domain.result.MemberCreationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class MemberRepository @Inject constructor(
    private val remoteDataSource: MemberRemoteDataSource,
    private val localDataSource: MemberLocalDataSource
) : MemberRepositoryContract {

    override fun observeMembers(): Flow<List<Member>> {
        return localDataSource.observeAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun fetchPrimaryMember(): Member? {
        return try {
            val response = remoteDataSource.getPrimaryMember()
            val member = response.data
            if (response.code == 200 && member != null) {
                localDataSource.upsert(member.toDomain().toLocalEntity())
                member.toDomain()
            } else {
                localDataSource.getAll().firstOrNull()?.toDomain()
            }
        } catch (_: Exception) {
            localDataSource.getAll().firstOrNull()?.toDomain()
        }
    }

    override suspend fun fetchMemberList(): List<Member> {
        return try {
            val response = remoteDataSource.getMemberList()
            if (response.code == 200) {
                val members = response.data.orEmpty().map { it.toDomain() }
                if (members.isNotEmpty()) {
                    localDataSource.upsertAll(members.map { it.toLocalEntity() })
                }
                members
            } else {
                localDataSource.getAll().map { it.toDomain() }
            }
        } catch (_: Exception) {
            localDataSource.getAll().map { it.toDomain() }
        }
    }

    override suspend fun createMember(command: CreateMemberCommand): MemberCreationResult {
        val response = remoteDataSource.createMember(
            name = command.name.asPlainText(),
            birthday = command.birthday.asPlainText(),
            gender = command.gender.asPlainText(),
            avatar = command.avatar?.toMultipart()
        )

        if (response.code == 200 && response.data != null) {
            localDataSource.upsert(response.data.toDomain().toLocalEntity())
        }

        return MemberCreationResult(
            code = response.code,
            msg = response.msg,
            member = response.data?.toDomain()
        )
    }
}

private fun String.asPlainText() = toRequestBody("text/plain".toMediaTypeOrNull())

private fun FilePayload.toMultipart(): MultipartBody.Part {
    val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull(), 0, bytes.size)
    return MultipartBody.Part.createFormData(partName, fileName, requestBody)
}
