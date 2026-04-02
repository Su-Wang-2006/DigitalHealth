package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.MemberDao
import cn.andrew.digitalhealth.data.local.entity.MemberEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MemberLocalDataSource @Inject constructor(
    private val memberDao: MemberDao
) {
    fun observeAll(): Flow<List<MemberEntity>> = memberDao.observeAll()
    suspend fun getAll(): List<MemberEntity> = memberDao.getAll()
    suspend fun upsert(member: MemberEntity) = memberDao.upsert(member)
    suspend fun upsertAll(members: List<MemberEntity>) = memberDao.upsertAll(members)
}
