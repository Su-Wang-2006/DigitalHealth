package cn.andrew.digitalhealth.domain.usecase.metric

import cn.andrew.digitalhealth.domain.repository.MetricRepository
import javax.inject.Inject

class GetMetricPreferencesUseCase @Inject constructor(private val repository: MetricRepository) {
    suspend operator fun invoke() = repository.getMetricPreferences()
}

class SaveMetricPreferencesUseCase @Inject constructor(private val repository: MetricRepository) {
    suspend operator fun invoke(categories: List<cn.andrew.digitalhealth.domain.entity.MetricPreferenceCategory>) {
        repository.saveMetricPreferences(categories)
    }
}

class ObserveMemberMetricsUseCase @Inject constructor(private val repository: MetricRepository) {
    operator fun invoke(memberId: Long) = repository.observeMemberMetrics(memberId)
}

class FetchMemberMetricsUseCase @Inject constructor(private val repository: MetricRepository) {
    suspend operator fun invoke(memberId: Long, limit: Int) = repository.fetchMemberMetrics(memberId, limit)
}

class AddManualMetricUseCase @Inject constructor(private val repository: MetricRepository) {
    suspend operator fun invoke(
        memberId: Long,
        metricName: String,
        metricValue: String,
        metricUnit: String?
    ) = repository.addManualMetric(memberId, metricName, metricValue, metricUnit)
}

class AddManualBloodPressureUseCase @Inject constructor(private val repository: MetricRepository) {
    suspend operator fun invoke(
        memberId: Long,
        systolicValue: String,
        diastolicValue: String
    ) = repository.addManualBloodPressure(memberId, systolicValue, diastolicValue)
}


