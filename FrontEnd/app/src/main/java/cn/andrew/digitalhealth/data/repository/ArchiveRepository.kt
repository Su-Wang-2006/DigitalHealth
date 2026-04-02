package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.local.dao.ArchiveDao
import cn.andrew.digitalhealth.data.local.mapper.toEntity
import cn.andrew.digitalhealth.data.local.mapper.toModel
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.OcrResponse
import cn.andrew.digitalhealth.data.network.ApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ArchiveRepository(
    private val apiService: ApiService,
    private val archiveDao: ArchiveDao
) {

    fun observeMemberArchives(memberId: Long): Flow<List<ArchiveItem>> {
        return archiveDao.observeByMember(memberId).map { items -> items.map { it.toModel() } }
    }

    suspend fun uploadArchive(
        memberId: RequestBody,
        reportType: RequestBody,
        reportDate: RequestBody,
        files: List<MultipartBody.Part>
    ): OcrResponse {
        return apiService.uploadArchive(
            memberId = memberId,
            reportType = reportType,
            reportDate = reportDate,
            files = files
        )
    }

    suspend fun fetchArchives(memberId: Long): List<ArchiveItem> {
        return try {
            val response = apiService.getArchiveList(memberId)
            if (response.code == 200) {
                val archives = response.data.orEmpty()
                archiveDao.clearByMember(memberId)
                if (archives.isNotEmpty()) {
                    archiveDao.upsertAll(archives.map { it.toEntity() })
                }
                archives
            } else {
                archiveDao.getByMember(memberId).map { it.toModel() }
            }
        } catch (_: Exception) {
            archiveDao.getByMember(memberId).map { it.toModel() }
        }
    }

    suspend fun fetchReportDetail(reportId: Long): ArchiveItem? {
        return try {
            val response = apiService.getReportDetail(reportId)
            val item = response.data
            if (response.code == 200 && item != null) {
                archiveDao.upsert(item.toEntity())
                item
            } else {
                archiveDao.getById(reportId)?.toModel()
            }
        } catch (_: Exception) {
            archiveDao.getById(reportId)?.toModel()
        }
    }
}
