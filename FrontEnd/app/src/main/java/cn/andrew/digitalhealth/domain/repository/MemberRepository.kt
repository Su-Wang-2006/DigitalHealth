package cn.andrew.digitalhealth.domain.repository

import android.content.Context
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.domain.entity.Member
import kotlinx.coroutines.flow.Flow

interface MemberRepository {
    fun observeMembers(): Flow<List<Member>>
    suspend fun fetchPrimaryMember(): Member?
    suspend fun fetchMemberList(): List<Member>
    suspend fun createMember(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?
    ): MemberCreationResult
}

data class MemberCreationResult(
    val code: Int,
    val msg: String,
    val member: Member?
)


