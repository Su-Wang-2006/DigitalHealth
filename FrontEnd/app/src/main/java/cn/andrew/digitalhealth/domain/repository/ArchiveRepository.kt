package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.Archive
import cn.andrew.digitalhealth.domain.request.UploadArchiveCommand
import cn.andrew.digitalhealth.domain.result.UploadArchiveResult
import kotlinx.coroutines.flow.Flow

interface ArchiveRepository {
    fun observeMemberArchives(memberId: Long): Flow<List<Archive>>
    suspend fun uploadArchive(command: UploadArchiveCommand): UploadArchiveResult
    suspend fun fetchArchives(memberId: Long): List<Archive>
    suspend fun fetchReportDetail(reportId: Long): Archive?
}
