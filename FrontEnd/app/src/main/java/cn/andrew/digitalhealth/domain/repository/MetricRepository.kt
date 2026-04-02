package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.presentation.view.metric.MetricItemDto
import kotlinx.coroutines.flow.Flow

interface MetricRepository {
    fun observeMemberMetrics(memberId: Long): Flow<List<MetricItemDto>>
    suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<MetricItemDto>
}


