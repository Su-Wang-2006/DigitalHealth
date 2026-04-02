package cn.andrew.digitalhealth.domain.usecase.metric

import cn.andrew.digitalhealth.domain.repository.MetricRepository

class ObserveMemberMetricsUseCase(private val repository: MetricRepository) {
    operator fun invoke(memberId: Long) = repository.observeMemberMetrics(memberId)
}

class FetchMemberMetricsUseCase(private val repository: MetricRepository) {
    suspend operator fun invoke(memberId: Long, limit: Int) = repository.fetchMemberMetrics(memberId, limit)
}


