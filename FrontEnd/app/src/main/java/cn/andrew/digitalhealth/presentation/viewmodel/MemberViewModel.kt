package cn.andrew.digitalhealth.presentation.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.di.AppGraph
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberItem
import cn.andrew.digitalhealth.presentation.view.component.calculateAge
import kotlinx.coroutines.launch

private const val TAG = "MemberViewModel"

class MemberViewModel : ViewModel() {

    private val fetchPrimaryMemberUseCase = AppGraph.fetchPrimaryMemberUseCase
    private val fetchMemberListUseCase = AppGraph.fetchMemberListUseCase
    private val createMemberUseCase = AppGraph.createMemberUseCase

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
        Log.d(TAG, "褰撳墠閫変腑鎴愬憳濮撳悕: $name")
        Log.d(TAG, "褰撳墠閫変腑鎴愬憳鎬у埆: $gender")
    }

    fun fetchPrimaryMember() {
        Log.d(TAG, "寮€濮嬭幏鍙栦富鎴愬憳...")
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null

                primaryMember = fetchPrimaryMemberUseCase()

                if (primaryMember != null) {
                    Log.d(TAG, "鑾峰彇涓绘垚鍛樻垚鍔? $primaryMember")
                    if (selectedMemberName.isEmpty()) {
                        selectedMemberName = primaryMember!!.name
                    }
                } else {
                    errorMessage = "鑾峰彇涓绘垚鍛樺け璐?"
                }
            } catch (e: Exception) {
                errorMessage = "缃戠粶閿欒: ${e.localizedMessage}"
                Log.e(TAG, "鑾峰彇涓绘垚鍛樺紓甯?", e)
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchMemberList() {
        Log.d(TAG, "寮€濮嬭幏鍙栨垚鍛樺垪琛?..")
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null

                memberList = fetchMemberListUseCase()

                if (memberList.isNotEmpty()) {
                    Log.d(TAG, "鑾峰彇鎴愬憳鍒楄〃鎴愬姛: ${memberList.size} 涓垚鍛?")
                } else {
                    errorMessage = "鑾峰彇鎴愬憳鍒楄〃澶辫触"
                }
            } catch (e: Exception) {
                errorMessage = "缃戠粶閿欒: ${e.localizedMessage}"
                Log.e(TAG, "鑾峰彇鎴愬憳鍒楄〃寮傚父", e)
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
            errorMessage = "濮撳悕涓嶈兘涓虹┖"
            return
        }

        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null

                val response = createMemberUseCase(context, name, birthday, gender, avatarUri)

                if (response.code == 200) {
                    createSuccess = true
                    onSuccess(response)
                    fetchMemberList()
                } else {
                    errorMessage = response.msg
                }
            } catch (e: Exception) {
                errorMessage = "缃戠粶閿欒: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    fun clearError() = run { errorMessage = null }

    fun resetState() = run {
        createSuccess = false
        errorMessage = null
        isLoading = false
    }
}
