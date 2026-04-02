package cn.andrew.digitalhealth.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.data.network.RetrofitClient
import cn.andrew.digitalhealth.data.model.OrganResponse
import com.google.gson.GsonBuilder
import kotlinx.coroutines.launch

private const val TAG = "OrganViewModel"

class OrganViewModel : ViewModel() {

    // 存储后端返回的完整画像数据
    var portraitData by mutableStateOf<OrganResponse?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    /**
     * 获取指定成员的健康画像
     * @param memberId 成员ID
     */
    fun fetchHealthPortrait(memberId: Long) {
        Log.d("666", "6666")
        viewModelScope.launch {
            try {
                isLoading = true
                val response = RetrofitClient.apiService.getHealthPortrait(memberId)

                // ======= 【加强版 Log 打印】 =======
                val gson = GsonBuilder().setPrettyPrinting().create()
                val prettyJson = gson.toJson(response)

                // 1. 使用 Log.e 打印，颜色是红色的，最容易找
                Log.e("DEBUG_PORTRAIT", "------ 开始打印原始数据 (MemberID: $memberId) ------")

                // 2. 针对超长 JSON 进行分段打印，防止被系统拦截
                val maxLogSize = 2000
                for (i in 0..prettyJson.length / maxLogSize) {
                    val start = i * maxLogSize
                    var end = (i + 1) * maxLogSize
                    end = if (end > prettyJson.length) prettyJson.length else end
                    Log.e("DEBUG_PORTRAIT", prettyJson.substring(start, end))
                }

                Log.e("DEBUG_PORTRAIT", "------ 打印结束 ------")
                // ===================================

                portraitData = response

            } catch (e: Exception) {
                // 【重点关注】：如果这里打印了，说明解析崩了
                Log.e("DEBUG_DATA", "发生异常（解析或网络）: ${e.message}")
                e.printStackTrace() // 打印完整的堆栈信息
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * 清除当前画像数据（如切换成员时调用）
     */
    fun clearData() {
        portraitData = null
        errorMessage = null
    }
}