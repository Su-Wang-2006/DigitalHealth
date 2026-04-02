package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.MetricLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MetricRemoteDataSource
import cn.andrew.digitalhealth.data.local.mapper.toEntities
import cn.andrew.digitalhealth.data.local.mapper.toMetricItemDtos
import cn.andrew.digitalhealth.domain.repository.MetricRepository as MetricRepositoryContract
import cn.andrew.digitalhealth.presentation.view.metric.MetricItemDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MetricRepository(
    private val remoteDataSource: MetricRemoteDataSource,
    private val localDataSource: MetricLocalDataSource
) : MetricRepositoryContract {

    override fun observeMemberMetrics(memberId: Long): Flow<List<MetricItemDto>> {
        return localDataSource.observeByMember(memberId).map { records -> records.toMetricItemDtos() }
    }

    override suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<MetricItemDto> {
        return try {
            val response = remoteDataSource.getMemberMetrics(memberId, limit)
            if (response.code == 200) {
                val items = response.data?.items.orEmpty()
                localDataSource.clearByMember(memberId)
                val entities = items.toEntities(memberId)
                if (entities.isNotEmpty()) {
                    localDataSource.insertAll(entities)
                }
                items
            } else {
                localDataSource.getByMember(memberId).toMetricItemDtos()
            }
        } catch (_: Exception) {
            localDataSource.getByMember(memberId).toMetricItemDtos()
        }
    }
}

