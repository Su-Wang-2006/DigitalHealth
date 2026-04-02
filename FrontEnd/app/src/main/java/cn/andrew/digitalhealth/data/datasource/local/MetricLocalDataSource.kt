package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.MetricRecordDao
import cn.andrew.digitalhealth.data.local.entity.MetricRecordEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MetricLocalDataSource @Inject constructor(
    private val metricRecordDao: MetricRecordDao
) {
    fun observeByMember(memberId: Long): Flow<List<MetricRecordEntity>> = metricRecordDao.observeByMember(memberId)
    suspend fun getByMember(memberId: Long): List<MetricRecordEntity> = metricRecordDao.getByMember(memberId)
    suspend fun clearByMember(memberId: Long) = metricRecordDao.clearByMember(memberId)
    suspend fun insertAll(items: List<MetricRecordEntity>) = metricRecordDao.insertAll(items)
}
