package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.ArchiveLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ArchiveRemoteDataSource
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.data.mapper.toLocalEntity
import cn.andrew.digitalhealth.data.model.OcrResponse
import cn.andrew.digitalhealth.domain.entity.Archive
import cn.andrew.digitalhealth.domain.repository.ArchiveRepository as ArchiveRepositoryContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MultipartBody
import okhttp3.RequestBody
import javax.inject.Inject

class ArchiveRepository @Inject constructor(
    private val remoteDataSource: ArchiveRemoteDataSource,
    private val localDataSource: ArchiveLocalDataSource
) : ArchiveRepositoryContract {

    override fun observeMemberArchives(memberId: Long): Flow<List<Archive>> {
        return localDataSource.observeByMember(memberId).map { items -> items.map { it.toDomain() } }
    }

    override suspend fun uploadArchive(
        memberId: RequestBody,
        reportType: RequestBody,
        reportDate: RequestBody,
        files: List<MultipartBody.Part>
    ): OcrResponse {
        return remoteDataSource.uploadArchive(memberId, reportType, reportDate, files)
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


