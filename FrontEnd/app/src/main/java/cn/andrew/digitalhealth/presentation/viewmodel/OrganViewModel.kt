package cn.andrew.digitalhealth.presentation.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.andrew.digitalhealth.core.network.RetrofitClient
import cn.andrew.digitalhealth.data.model.OrganResponse
import com.google.gson.GsonBuilder
import kotlinx.coroutines.launch

private const val TAG = "OrganViewModel"

class OrganViewModel : ViewModel() {

    // 瀛樺偍鍚庣杩斿洖鐨勫畬鏁寸敾鍍忔暟鎹?
    var portraitData by mutableStateOf<OrganResponse?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    /**
     * 鑾峰彇鎸囧畾鎴愬憳鐨勫仴搴风敾鍍?
     * @param memberId 鎴愬憳ID
     */
    fun fetchHealthPortrait(memberId: Long) {
        Log.d("666", "6666")
        viewModelScope.launch {
            try {
                isLoading = true
                val response = RetrofitClient.apiService.getHealthPortrait(memberId)

                // ======= 銆愬姞寮虹増 Log 鎵撳嵃銆?=======
                val gson = GsonBuilder().setPrettyPrinting().create()
                val prettyJson = gson.toJson(response)

                // 1. 浣跨敤 Log.e 鎵撳嵃锛岄鑹叉槸绾㈣壊鐨勶紝鏈€瀹规槗鎵?
                Log.e("DEBUG_PORTRAIT", "------ 寮€濮嬫墦鍗板師濮嬫暟鎹?(MemberID: $memberId) ------")

                // 2. 閽堝瓒呴暱 JSON 杩涜鍒嗘鎵撳嵃锛岄槻姝㈣绯荤粺鎷︽埅
                val maxLogSize = 2000
                for (i in 0..prettyJson.length / maxLogSize) {
                    val start = i * maxLogSize
                    var end = (i + 1) * maxLogSize
                    end = if (end > prettyJson.length) prettyJson.length else end
                    Log.e("DEBUG_PORTRAIT", prettyJson.substring(start, end))
                }

                Log.e("DEBUG_PORTRAIT", "------ 鎵撳嵃缁撴潫 ------")
                // ===================================

                portraitData = response

            } catch (e: Exception) {
                // 銆愰噸鐐瑰叧娉ㄣ€戯細濡傛灉杩欓噷鎵撳嵃浜嗭紝璇存槑瑙ｆ瀽宕╀簡
                Log.e("DEBUG_DATA", "鍙戠敓寮傚父锛堣В鏋愭垨缃戠粶锛? ${e.message}")
                e.printStackTrace() // 鎵撳嵃瀹屾暣鐨勫爢鏍堜俊鎭?
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * 娓呴櫎褰撳墠鐢诲儚鏁版嵁锛堝鍒囨崲鎴愬憳鏃惰皟鐢級
     */
    fun clearData() {
        portraitData = null
        errorMessage = null
    }
}

