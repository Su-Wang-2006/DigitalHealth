package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.ArchiveDao
import cn.andrew.digitalhealth.data.local.entity.ArchiveEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ArchiveLocalDataSource @Inject constructor(
    private val archiveDao: ArchiveDao
) {
    fun observeByMember(memberId: Long): Flow<List<ArchiveEntity>> = archiveDao.observeByMember(memberId)
    suspend fun getByMember(memberId: Long): List<ArchiveEntity> = archiveDao.getByMember(memberId)
    suspend fun getById(reportId: Long): ArchiveEntity? = archiveDao.getById(reportId)
    suspend fun clearByMember(memberId: Long) = archiveDao.clearByMember(memberId)
    suspend fun upsert(item: ArchiveEntity) = archiveDao.upsert(item)
    suspend fun upsertAll(items: List<ArchiveEntity>) = archiveDao.upsertAll(items)
}
