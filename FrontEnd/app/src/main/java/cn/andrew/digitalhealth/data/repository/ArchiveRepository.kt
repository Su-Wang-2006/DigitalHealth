package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.ArchiveLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ArchiveRemoteDataSource
import cn.andrew.digitalhealth.data.local.dao.ArchiveDao
import cn.andrew.digitalhealth.data.local.mapper.toEntity
import cn.andrew.digitalhealth.data.local.mapper.toModel
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.OcrResponse
import cn.andrew.digitalhealth.domain.repository.ArchiveRepository as ArchiveRepositoryContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ArchiveRepository(
    private val remoteDataSource: ArchiveRemoteDataSource,
    private val localDataSource: ArchiveLocalDataSource
) : ArchiveRepositoryContract {

    override fun observeMemberArchives(memberId: Long): Flow<List<ArchiveItem>> {
        return localDataSource.observeByMember(memberId).map { items -> items.map { it.toModel() } }
    }

    override suspend fun uploadArchive(
        memberId: RequestBody,
        reportType: RequestBody,
        reportDate: RequestBody,
        files: List<MultipartBody.Part>
    ): OcrResponse {
        return remoteDataSource.uploadArchive(memberId, reportType, reportDate, files)
    }

    override suspend fun fetchArchives(memberId: Long): List<ArchiveItem> {
        return try {
            val response = remoteDataSource.getArchiveList(memberId)
            if (response.code == 200) {
                val archives = response.data.orEmpty()
                localDataSource.clearByMember(memberId)
                if (archives.isNotEmpty()) {
                    localDataSource.upsertAll(archives.map { it.toEntity() })
                }
                archives
            } else {
                localDataSource.getByMember(memberId).map { it.toModel() }
            }
        } catch (_: Exception) {
            localDataSource.getByMember(memberId).map { it.toModel() }
        }
    }

    override suspend fun fetchReportDetail(reportId: Long): ArchiveItem? {
        return try {
            val response = remoteDataSource.getReportDetail(reportId)
            val item = response.data
            if (response.code == 200 && item != null) {
                localDataSource.upsert(item.toEntity())
                item
            } else {
                localDataSource.getById(reportId)?.toModel()
            }
        } catch (_: Exception) {
            localDataSource.getById(reportId)?.toModel()
        }
    }
}


