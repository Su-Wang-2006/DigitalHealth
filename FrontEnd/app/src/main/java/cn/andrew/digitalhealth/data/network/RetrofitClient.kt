package cn.andrew.digitalhealth.data.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    public const val BASE_URL = "http://192.168.1.2:8080"
    //public const val BASE_URL = "http://10.0.2.2:8080"
    //public const val BASE_URL = "http://localhost:8080"

    // 1. 日志拦截器（你原本就有的）
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // 2. 【新增】身份验证拦截器：自动在 Header 中加入 Token
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()

        // 创建新的请求构建器
        val requestBuilder = originalRequest.newBuilder()

        // 如果 UserSession 里的 token 不为空，就塞进 Header
        if (UserSession.token.isNotEmpty()) {
            // 注意：这里的 "Authorization" 和 "Bearer " 是标准格式
            // 如果你后端定义的 key 叫 "token"，那就改成 requestBuilder.addHeader("token", UserSession.token)
            requestBuilder.addHeader("Authorization", "Bearer ${UserSession.token}")
        }

        val request = requestBuilder.build()
        chain.proceed(request)
    }

    // --- 配置 OkHttp 引擎 ---
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor) // 日志拦截器
        .addInterceptor(authInterceptor)    // 【新增】把身份验证拦截器装上去
        .connectTimeout(3000, TimeUnit.SECONDS)
        .readTimeout(3000, TimeUnit.SECONDS)
        .writeTimeout(3000, TimeUnit.SECONDS)
        .build()

    // --- 创建 Retrofit 实例 ---
    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

// UserSession.kt
object UserSession {
    var token: String = "" // 登录成功后给它赋值
    var userPhone: String = ""
}