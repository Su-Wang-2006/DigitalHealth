package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.local.dao.MetricRecordDao
import cn.andrew.digitalhealth.data.local.mapper.toEntities
import cn.andrew.digitalhealth.data.local.mapper.toMetricItemDtos
import cn.andrew.digitalhealth.data.network.ApiService
import cn.andrew.digitalhealth.metric.MetricItemDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MetricRepository(
    private val apiService: ApiService,
    private val metricRecordDao: MetricRecordDao
) {

    fun observeMemberMetrics(memberId: Long): Flow<List<MetricItemDto>> {
        return metricRecordDao.observeByMember(memberId).map { records -> records.toMetricItemDtos() }
    }

    suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<MetricItemDto> {
        return try {
            val response = apiService.getMemberMetrics(memberId, limit)
            if (response.code == 200) {
                val items = response.data?.items.orEmpty()
                metricRecordDao.clearByMember(memberId)
                val entities = items.toEntities(memberId)
                if (entities.isNotEmpty()) {
                    metricRecordDao.insertAll(entities)
                }
                items
            } else {
                metricRecordDao.getByMember(memberId).toMetricItemDtos()
            }
        } catch (_: Exception) {
            metricRecordDao.getByMember(memberId).toMetricItemDtos()
        }
    }
}
