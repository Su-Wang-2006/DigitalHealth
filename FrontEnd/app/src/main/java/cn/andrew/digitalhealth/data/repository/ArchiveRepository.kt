package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.ArchiveLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ArchiveRemoteDataSource
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.data.mapper.toLocalEntity
import cn.andrew.digitalhealth.domain.entity.Archive
import cn.andrew.digitalhealth.domain.repository.ArchiveRepository as ArchiveRepositoryContract
import cn.andrew.digitalhealth.domain.request.FilePayload
import cn.andrew.digitalhealth.domain.request.UploadArchiveCommand
import cn.andrew.digitalhealth.domain.result.UploadArchiveResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class ArchiveRepository @Inject constructor(
    private val remoteDataSource: ArchiveRemoteDataSource,
    private val localDataSource: ArchiveLocalDataSource
) : ArchiveRepositoryContract {

    override fun observeMemberArchives(memberId: Long): Flow<List<Archive>> {
        return localDataSource.observeByMember(memberId).map { items -> items.map { it.toDomain() } }
    }

    override suspend fun uploadArchive(command: UploadArchiveCommand): UploadArchiveResult {
        val response = remoteDataSource.uploadArchive(
            memberId = command.memberId.toString().asPlainText(),
            reportType = command.reportType.asPlainText(),
            reportDate = command.reportDate.asPlainText(),
            files = command.files.map { it.toMultipart() }
        )

        return UploadArchiveResult(
            code = response.code,
            msg = response.msg,
            reportId = response.data?.reportId,
            status = response.data?.status,
            imageCount = response.data?.imageCount
        )
    }

    override suspend fun fetchArchives(memberId: Long): List<Archive> {
        return try {
            val response = remoteDataSource.getArchiveList(memberId)
            if (response.code == 200) {
                val archives = response.data.orEmpty().map { it.toDomain() }
                localDataSource.clearByMember(memberId)
                if (archives.isNotEmpty()) {
                    localDataSource.upsertAll(archives.map { it.toLocalEntity() })
                }
                archives
            } else {
                localDataSource.getByMember(memberId).map { it.toDomain() }
            }
        } catch (_: Exception) {
            localDataSource.getByMember(memberId).map { it.toDomain() }
        }
    }

    override suspend fun fetchReportDetail(reportId: Long): Archive? {
        return try {
            val response = remoteDataSource.getReportDetail(reportId)
            val item = response.data
            if (response.code == 200 && item != null) {
                localDataSource.upsert(item.toDomain().toLocalEntity())
                item.toDomain()
            } else {
                localDataSource.getById(reportId)?.toDomain()
            }
        } catch (_: Exception) {
            localDataSource.getById(reportId)?.toDomain()
        }
    }
}

private fun String.asPlainText() = toRequestBody("text/plain".toMediaTypeOrNull())

private fun FilePayload.toMultipart(): MultipartBody.Part {
    val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull(), 0, bytes.size)
    return MultipartBody.Part.createFormData(partName, fileName, requestBody)
}
