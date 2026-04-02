package cn.andrew.digitalhealth.domain.usecase.archive

import cn.andrew.digitalhealth.domain.repository.ArchiveRepository
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ObserveMemberArchivesUseCase(private val repository: ArchiveRepository) {
    operator fun invoke(memberId: Long) = repository.observeMemberArchives(memberId)
}

class UploadArchiveUseCase(private val repository: ArchiveRepository) {
    suspend operator fun invoke(
        memberId: RequestBody,
        reportType: RequestBody,
        reportDate: RequestBody,
        files: List<MultipartBody.Part>
    ) = repository.uploadArchive(memberId, reportType, reportDate, files)
}

class FetchArchivesUseCase(private val repository: ArchiveRepository) {
    suspend operator fun invoke(memberId: Long) = repository.fetchArchives(memberId)
}

class FetchReportDetailUseCase(private val repository: ArchiveRepository) {
    suspend operator fun invoke(reportId: Long) = repository.fetchReportDetail(reportId)
}


