package cn.andrew.digitalhealth.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.data.network.RetrofitClient
import cn.andrew.digitalhealth.ui.screen.component.calculateAge
import cn.andrew.digitalhealth.util.FileUploadHelper
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

private const val TAG = "MemberViewModel"

class MemberViewModel : ViewModel() {

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var createSuccess by mutableStateOf(false)
        private set

    // 【修改】类型改为 MemberItem?
    var primaryMember by mutableStateOf<MemberItem?>(null)
        private set

    // 【修改】类型改为 List<MemberItem>
    var memberList by mutableStateOf<List<MemberItem>>(emptyList())
        private set

    var selectedMemberName by mutableStateOf("")
        private set

    var selectedMemberGender by mutableStateOf("")
        private set

    var selectedMemberAge by mutableStateOf<Int?>(null)
        private set

    fun selectMember(name: String, gender: String, birthday: String) {
        this.selectedMemberName = name
        this.selectedMemberGender = gender
        this.selectedMemberAge = calculateAge(birthday)
        Log.d(TAG, "当前选中成员姓名: $name")
        Log.d(TAG, "当前选中成员性别: $gender")
    }

    /**
     * 获取当前用户的主成员
     */
    fun fetchPrimaryMember() {
        Log.d(TAG, "开始获取主成员...")
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                val response = RetrofitClient.apiService.getPrimaryMember()

                if (response.code == 200) {
                    // response.data 现在是 MemberItem 类型
                    primaryMember = response.data
                    Log.d(TAG, "获取主成员成功: $primaryMember")
                    // 如果还没有选中成员，默认选中主成员
                    if (selectedMemberName.isEmpty() && primaryMember != null) {
                        selectedMemberName = primaryMember!!.name
                    }
                } else {
                    errorMessage = response.msg ?: "获取主成员失败"
                }
            } catch (e: Exception) {
                errorMessage = "网络错误: ${e.localizedMessage}"
                Log.e(TAG, "获取主成员异常", e)
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * 获取所有成员列表
     */
    fun fetchMemberList() {
        Log.d(TAG, "开始获取成员列表...")
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                val response = RetrofitClient.apiService.getMemberList()

                if (response.code == 200) {
                    // response.data 现在是 List<MemberItem> 类型
                    memberList = response.data ?: emptyList()
                    Log.d(TAG, "获取成员列表成功: ${memberList.size} 个成员")
                } else {
                    errorMessage = response.msg ?: "获取成员列表失败"
                }
            } catch (e: Exception) {
                errorMessage = "网络错误: ${e.localizedMessage}"
                Log.e(TAG, "获取成员列表异常", e)
            } finally {
                isLoading = false
            }
        }
    }

    fun refreshAll() {
        fetchPrimaryMember()
        fetchMemberList()
    }

    /**
     * 创建新成员
     */
    fun createMember(
        context: Context,
        name: String,
        birthday: String,
        gender: String,
        avatarUri: String?,
        onSuccess: (CreateMemberResponse) -> Unit = {}
    ) {
        if (name.isBlank()) {
            errorMessage = "姓名不能为空"
            return
        }

        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null

                val namePart = name.toRequestBody("text/plain".toMediaTypeOrNull())
                val birthdayPart = birthday.toRequestBody("text/plain".toMediaTypeOrNull())
                val genderPart = gender.toRequestBody("text/plain".toMediaTypeOrNull())

                val avatarPart: MultipartBody.Part? = if (!avatarUri.isNullOrEmpty()) {
                    FileUploadHelper.uriToMultipartPart(context, Uri.parse(avatarUri), "avatar")
                } else null

                val response = RetrofitClient.apiService.createMember(
                    name = namePart,
                    birthday = birthdayPart,
                    gender = genderPart,
                    avatar = avatarPart
                )

                if (response.code == 200) {
                    createSuccess = true
                    onSuccess(response)
                    fetchMemberList() // 创建成功后自动刷新列表
                } else {
                    errorMessage = response.msg ?: "创建成员失败"
                }
            } catch (e: Exception) {
                errorMessage = "网络错误: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    fun clearError() = run { errorMessage = null }
    fun resetState() = run { createSuccess = false; errorMessage = null; isLoading = false }
}