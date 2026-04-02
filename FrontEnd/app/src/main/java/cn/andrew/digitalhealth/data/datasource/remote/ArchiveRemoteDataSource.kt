package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.ArchiveDetailResponse
import cn.andrew.digitalhealth.data.model.ArchiveListResponse
import cn.andrew.digitalhealth.data.model.OcrResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import javax.inject.Inject

class ArchiveRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun uploadArchive(
        memberId: RequestBody,
        reportType: RequestBody,
        reportDate: RequestBody,
        files: List<MultipartBody.Part>
    ): OcrResponse = apiService.uploadArchive(memberId, reportType, reportDate, files)

    suspend fun getArchiveList(memberId: Long): ArchiveListResponse = apiService.getArchiveList(memberId)

    suspend fun getReportDetail(reportId: Long): ArchiveDetailResponse = apiService.getReportDetail(reportId)
}
