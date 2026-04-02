package cn.andrew.digitalhealth.domain.usecase.archive

import cn.andrew.digitalhealth.domain.repository.ArchiveRepository
import cn.andrew.digitalhealth.domain.request.UploadArchiveCommand
import javax.inject.Inject

class ObserveMemberArchivesUseCase @Inject constructor(private val repository: ArchiveRepository) {
    operator fun invoke(memberId: Long) = repository.observeMemberArchives(memberId)
}

class UploadArchiveUseCase @Inject constructor(private val repository: ArchiveRepository) {
    suspend operator fun invoke(command: UploadArchiveCommand) = repository.uploadArchive(command)
}

class FetchArchivesUseCase @Inject constructor(private val repository: ArchiveRepository) {
    suspend operator fun invoke(memberId: Long) = repository.fetchArchives(memberId)
}

class FetchReportDetailUseCase @Inject constructor(private val repository: ArchiveRepository) {
    suspend operator fun invoke(reportId: Long) = repository.fetchReportDetail(reportId)
}
