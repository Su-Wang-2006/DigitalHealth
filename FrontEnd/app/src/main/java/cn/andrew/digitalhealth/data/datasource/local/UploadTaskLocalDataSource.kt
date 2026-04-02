package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.UploadTaskDao
import cn.andrew.digitalhealth.data.local.entity.UploadTaskEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class UploadTaskLocalDataSource @Inject constructor(
    private val uploadTaskDao: UploadTaskDao
) {
    fun observeAll(): Flow<List<UploadTaskEntity>> = uploadTaskDao.observeAll()
    suspend fun upsert(item: UploadTaskEntity) = uploadTaskDao.upsert(item)
    suspend fun deleteById(taskId: String) = uploadTaskDao.deleteById(taskId)
}
