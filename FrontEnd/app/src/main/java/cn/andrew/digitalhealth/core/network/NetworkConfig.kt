package cn.andrew.digitalhealth.core.network

import cn.andrew.digitalhealth.BuildConfig

object NetworkConfig {
    val BASE_URL: String = BuildConfig.API_BASE_URL.removeSuffix("/")
    const val CONNECT_TIMEOUT_SECONDS: Long = 30
    const val READ_TIMEOUT_SECONDS: Long = 30
    const val WRITE_TIMEOUT_SECONDS: Long = 30
}
