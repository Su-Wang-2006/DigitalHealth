package cn.andrew.digitalhealth.domain.repository

import android.content.Context
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberItem
import kotlinx.coroutines.flow.Flow

interface MemberRepository {
    fun observeMembers(): Flow<List<MemberItem>>
    suspend fun fetchPrimaryMember(): MemberItem?
    suspend fun fetchMemberList(): List<MemberItem>
    suspend fun createMember(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?
    ): CreateMemberResponse
}


