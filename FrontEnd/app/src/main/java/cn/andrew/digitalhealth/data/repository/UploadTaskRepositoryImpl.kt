package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.UploadTaskLocalDataSource
import cn.andrew.digitalhealth.data.local.entity.UploadTaskEntity
import cn.andrew.digitalhealth.domain.entity.UploadTask
import cn.andrew.digitalhealth.domain.repository.UploadTaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UploadTaskRepositoryImpl @Inject constructor(
    private val localDataSource: UploadTaskLocalDataSource
) : UploadTaskRepository {

    override fun observeUploadTasks(): Flow<List<UploadTask>> {
        return localDataSource.observeAll().map { tasks ->
            tasks.sortedByDescending { it.createdAt }.map { it.toDomain() }
        }
    }

    override suspend fun saveUploadTask(task: UploadTask) {
        localDataSource.upsert(task.toEntity())
    }

    override suspend fun removeUploadTask(taskId: String) {
        localDataSource.deleteById(taskId)
    }
}

private fun UploadTaskEntity.toDomain(): UploadTask = UploadTask(
    id = id,
    memberName = memberName,
    isUploading = isUploading,
    isError = isError,
    errorMsg = errorMsg,
    createdAt = createdAt
)

private fun UploadTask.toEntity(): UploadTaskEntity = UploadTaskEntity(
    id = id,
    memberName = memberName,
    isUploading = isUploading,
    isError = isError,
    errorMsg = errorMsg,
    createdAt = createdAt
)
