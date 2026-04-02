package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.OrganPortraitDao
import cn.andrew.digitalhealth.data.local.entity.OrganPortraitEntity
import javax.inject.Inject

class OrganLocalDataSource @Inject constructor(
    private val organPortraitDao: OrganPortraitDao
) {
    suspend fun getByMemberId(memberId: Long): OrganPortraitEntity? = organPortraitDao.getByMemberId(memberId)
    suspend fun upsert(item: OrganPortraitEntity) = organPortraitDao.upsert(item)
}
