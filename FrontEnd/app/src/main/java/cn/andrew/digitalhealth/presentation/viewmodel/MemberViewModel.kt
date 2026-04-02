package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.data.mapper.toDataModel
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.domain.usecase.member.CreateMemberUseCase
import cn.andrew.digitalhealth.domain.usecase.member.FetchMemberListUseCase
import cn.andrew.digitalhealth.domain.usecase.member.FetchPrimaryMemberUseCase
import cn.andrew.digitalhealth.presentation.view.component.calculateAge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "MemberViewModel"

@HiltViewModel
class MemberViewModel @Inject constructor(
    private val fetchPrimaryMemberUseCase: FetchPrimaryMemberUseCase,
    private val fetchMemberListUseCase: FetchMemberListUseCase,
    private val createMemberUseCase: CreateMemberUseCase
) : ViewModel() {

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var createSuccess by mutableStateOf(false)
        private set

    var primaryMember by mutableStateOf<MemberItem?>(null)
        private set

    var memberList by mutableStateOf<List<MemberItem>>(emptyList())
        private set

    var selectedMemberName by mutableStateOf("")
        private set

    var selectedMemberGender by mutableStateOf("")
        private set

    var selectedMemberAge by mutableStateOf<Int?>(null)
        private set

    fun selectMember(name: String, gender: String, birthday: String) {
        selectedMemberName = name
        selectedMemberGender = gender
        selectedMemberAge = calculateAge(birthday)
        Log.d(TAG, "Selected member: $name / $gender")
    }

    fun fetchPrimaryMember() {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                primaryMember = fetchPrimaryMemberUseCase()?.toDataModel()
                if (primaryMember != null && selectedMemberName.isEmpty()) {
                    selectedMemberName = primaryMember!!.name
                }
                if (primaryMember == null) {
                    errorMessage = "获取主成员失败"
                }
            } catch (e: Exception) {
                errorMessage = "网络错误: ${e.localizedMessage}"
                Log.e(TAG, "fetchPrimaryMember failed", e)
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchMemberList() {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                memberList = fetchMemberListUseCase().map { it.toDataModel() }
                if (memberList.isEmpty()) {
                    errorMessage = "获取成员列表失败"
                }
            } catch (e: Exception) {
                errorMessage = "网络错误: ${e.localizedMessage}"
                Log.e(TAG, "fetchMemberList failed", e)
            } finally {
                isLoading = false
            }
        }
    }

    fun refreshAll() {
        fetchPrimaryMember()
        fetchMemberList()
    }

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
                val result = createMemberUseCase(context, name, birthday, gender, avatarUri)
                val response = CreateMemberResponse(
                    code = result.code,
                    msg = result.msg,
                    data = result.member?.toDataModel()
                )
                if (response.code == 200) {
                    createSuccess = true
                    onSuccess(response)
                    fetchMemberList()
                } else {
                    errorMessage = response.msg
                }
            } catch (e: Exception) {
                errorMessage = "网络错误: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    fun clearError() {
        errorMessage = null
    }

    fun resetState() {
        createSuccess = false
        errorMessage = null
        isLoading = false
    }
}
