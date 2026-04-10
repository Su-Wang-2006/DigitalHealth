package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.ManualMetricRequest
import cn.andrew.digitalhealth.data.model.ManualMetricResponse
import cn.andrew.digitalhealth.data.model.MetricsResponse
import javax.inject.Inject

class MetricRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getMemberMetrics(memberId: Long, limit: Int): MetricsResponse {
        return apiService.getMemberMetrics(memberId, limit)
    }

    suspend fun addManualMetric(request: ManualMetricRequest): ManualMetricResponse {
        return apiService.addManualMetric(request)
    }
}
