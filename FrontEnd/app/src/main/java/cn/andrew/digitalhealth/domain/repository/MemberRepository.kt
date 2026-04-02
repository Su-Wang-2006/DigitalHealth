package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.Member
import cn.andrew.digitalhealth.domain.request.CreateMemberCommand
import cn.andrew.digitalhealth.domain.result.MemberCreationResult
import kotlinx.coroutines.flow.Flow

interface MemberRepository {
    fun observeMembers(): Flow<List<Member>>
    suspend fun fetchPrimaryMember(): Member?
    suspend fun fetchMemberList(): List<Member>
    suspend fun createMember(command: CreateMemberCommand): MemberCreationResult
}
