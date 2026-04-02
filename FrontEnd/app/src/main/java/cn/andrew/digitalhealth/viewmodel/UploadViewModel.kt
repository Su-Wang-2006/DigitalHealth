package cn.andrew.digitalhealth.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.data.network.RetrofitClient
import cn.andrew.digitalhealth.ui.screen.common.ArchiveFile
import cn.andrew.digitalhealth.data.model.ArchiveItem
import cn.andrew.digitalhealth.data.model.UploadTask
import cn.andrew.digitalhealth.util.FileUploadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

private const val TAG = "UploadViewModel"

class UploadViewModel : ViewModel() {
    var errorMessage by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(false)

    var archiveList by mutableStateOf<List<ArchiveItem>>(emptyList())
        private set

    var selectedArchiveItem by mutableStateOf<ArchiveItem?>(null)
    var aiResult by mutableStateOf<String?>(null)
    var isAnalyzing by mutableStateOf(false)

    // 新增：格式化后的结构化数据
    var structuredDataFormatted by mutableStateOf<String?>(null)
        private set

    // 关键新增：上传任务队列
    private val _uploadTasks = MutableStateFlow<List<UploadTask>>(emptyList())
    val uploadTasks: StateFlow<List<UploadTask>> = _uploadTasks

    /**
     * 重构后的上传档案：非阻塞式后台上传
     * @param memberName 传入成员姓名用于卡片显示
     */
    fun uploadArchives(
        context: Context,
        memberId: Long,
        memberName: String,
        reportType: String,
        reportDate: String,
        files: List<ArchiveFile>,
        onFinishRoute: () -> Unit
    ) {
        if (files.isEmpty()) {
            errorMessage = "请先添加档案图片"
            return
        }

        // 1. 创建任务并加入队列
        val taskId = UUID.randomUUID().toString()
        val newTask = UploadTask(id = taskId, memberName = memberName)
        _uploadTasks.value = _uploadTasks.value + newTask

        // 2. 立即通知 UI 返回主页
        onFinishRoute()

        // 3. 在后台启动协程处理上传
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 准备参数
                val memberIdPart = memberId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val reportTypePart = reportType.toRequestBody("text/plain".toMediaTypeOrNull())
                val reportDatePart = reportDate.toRequestBody("text/plain".toMediaTypeOrNull())
                val fileParts = files.mapNotNull { archiveFile ->
                    FileUploadHelper.uriToMultipartPart(context, archiveFile.uri, "files")
                }

                if (fileParts.isEmpty()) throw Exception("图片处理失败")

                // 发起请求
                val response = RetrofitClient.apiService.uploadArchive(
                    memberId = memberIdPart,
                    reportType = reportTypePart,
                    reportDate = reportDatePart,
                    files = fileParts
                )

                if (response.code == 200) {
                    Log.d(TAG, "后台上传成功: taskId=$taskId")
                    // 上传成功后，从队列中移除任务
                    _uploadTasks.value = _uploadTasks.value.filter { it.id != taskId }

                    // 可选：上传成功后刷新列表
                    fetchArchives(memberId)
                } else {
                    throw Exception(response.msg ?: "服务器响应异常")
                }
            } catch (e: Exception) {
                Log.e(TAG, "后台上传失败", e)
                // 更新队列中的任务状态为错误，方便用户重试或知情
                _uploadTasks.value = _uploadTasks.value.map {
                    if (it.id == taskId) it.copy(isUploading = false, isError = true, errorMsg = e.message)
                    else it
                }
            }
        }
    }

    // 移除失败的任务
    fun removeTask(taskId: String) {
        _uploadTasks.value = _uploadTasks.value.filter { it.id != taskId }
    }

    /**
     * 获取成员的报告列表
     * @param memberId 成员ID
     */
    fun fetchArchives(memberId: Long) {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null

                val response = RetrofitClient.apiService.getArchiveList(memberId)

                Log.d("UploadVM", "==== 接口返回原始数据 ====")
                Log.d("UploadVM", "状态码: ${response.code}")
                Log.d("UploadVM", "消息内容: ${response.msg}")

                if (response.code == 200) {
                    archiveList = response.data ?: emptyList()
                    Log.d(TAG, "获取档案列表成功，数量: ${archiveList.size}")
                } else {
                    errorMessage = response.msg
                    archiveList = emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "获取列表异常", e)
                archiveList = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * 获取报告详情，包含 ai_summary 和 structured_data
     * @param reportId 报告ID
     */
    fun fetchReportDetail(reportId: Long) {
        viewModelScope.launch {
            isAnalyzing = true
            errorMessage = null
            try {
                Log.d(TAG, "获取报告详情: reportId=$reportId")
                val response = RetrofitClient.apiService.getReportDetail(reportId)

                if (response.code == 200) {
                    response.data?.let { item ->
                        selectedArchiveItem = item
                        aiResult = item.aiSummary
                        structuredDataFormatted = formatStructuredData(item.structuredData)
                        Log.d(TAG, "获取详情成功: aiSummary=${item.aiSummary?.take(50)}...")
                    }
                } else {
                    errorMessage = response.msg ?: "获取详情失败"
                }
            } catch (e: Exception) {
                Log.e(TAG, "获取详情异常", e)
                errorMessage = "获取详情失败: ${e.message}"
            } finally {
                isAnalyzing = false
            }
        }
    }

    /**
     * 格式化结构化数据
     */
    private fun formatStructuredData(jsonString: String?): String {
        if (jsonString.isNullOrEmpty()) return "暂无结构化数据"
        return try {
            val json = JSONObject(jsonString)
            json.toString(2)
        } catch (e: Exception) {
            jsonString
        }
    }

    private fun prepareRequest() {
        isLoading = true
        errorMessage = null
    }

    private fun handleException(e: Exception) {
        errorMessage = "网络请求错误: ${e.localizedMessage}"
        Log.e(TAG, "请求异常", e)
    }

    fun clearError() {
        errorMessage = null
    }
}
