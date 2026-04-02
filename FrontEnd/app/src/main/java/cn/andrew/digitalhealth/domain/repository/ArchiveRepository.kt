package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.data.model.OcrResponse
import cn.andrew.digitalhealth.domain.entity.Archive
import kotlinx.coroutines.flow.Flow
import okhttp3.MultipartBody
import okhttp3.RequestBody

interface ArchiveRepository {
    fun observeMemberArchives(memberId: Long): Flow<List<Archive>>
    suspend fun uploadArchive(
        memberId: RequestBody,
        reportType: RequestBody,
        reportDate: RequestBody,
        files: List<MultipartBody.Part>
    ): OcrResponse
    suspend fun fetchArchives(memberId: Long): List<Archive>
    suspend fun fetchReportDetail(reportId: Long): Archive?
}


