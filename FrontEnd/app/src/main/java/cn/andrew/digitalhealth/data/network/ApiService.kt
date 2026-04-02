package cn.andrew.digitalhealth.data.network

import cn.andrew.digitalhealth.data.model.AiAnalysisResponse
import cn.andrew.digitalhealth.data.model.ArchiveDetailResponse
import cn.andrew.digitalhealth.data.model.ArchiveListResponse
import cn.andrew.digitalhealth.data.model.ChatBaseResponse
import cn.andrew.digitalhealth.data.model.ChatReplyData
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceResponse
import cn.andrew.digitalhealth.data.model.LoginRequest
import cn.andrew.digitalhealth.data.model.LoginResponse
import cn.andrew.digitalhealth.data.model.OcrResponse
import cn.andrew.digitalhealth.data.model.RegisterRequest
import cn.andrew.digitalhealth.data.model.RegisterResponse
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.MemberListResponse
import cn.andrew.digitalhealth.data.model.PrimaryMemberResponse
import cn.andrew.digitalhealth.data.model.OrganResponse
import cn.andrew.digitalhealth.metric.MetricsResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): RegisterResponse

    @Multipart
    @POST("api/upload")
    suspend fun uploadArchive(
        @Part("memberId") memberId: RequestBody,
        @Part("reportType") reportType: RequestBody,
        @Part("reportDate") reportDate: RequestBody,
        @Part files: List<MultipartBody.Part>
    ): OcrResponse

    @GET("api/upload/reports")
    suspend fun getArchiveList(@Query("memberId") memberId: Long): ArchiveListResponse

    @Multipart
    @POST("api/members/create")
    suspend fun createMember(
        @Part("name") name: RequestBody,
        @Part("birthday") birthday: RequestBody,
        @Part("gender") gender: RequestBody,
        @Part avatar: MultipartBody.Part? = null
    ): CreateMemberResponse

    @GET("api/members/primary")
    suspend fun getPrimaryMember(): PrimaryMemberResponse

    @GET("api/members/list")
    suspend fun getMemberList(): MemberListResponse

    @GET("api/archive/analyze")
    suspend fun analyzeArchive(@Query("id") id: Long): Response<AiAnalysisResponse>

    @GET("/api/upload/reports/{reportId}")
    suspend fun getReportDetail(@Path("reportId") reportId: Long): ArchiveDetailResponse

    @GET("api/health/portrait/{memberId}")
    suspend fun getHealthPortrait(@Path("memberId") memberId: Long): OrganResponse

    @POST("/api/chat/text")
    suspend fun sendChatText(@Body request: ChatTextRequest): ChatBaseResponse<ChatReplyData>

    @POST("/api/chat/voice")
    suspend fun sendChatVoice(@Body request: ChatVoiceRequest): ChatBaseResponse<ChatReplyData>

    // 新增：语音文件上传接口
    @Multipart
    @POST("/api/chat/voice/file")
    suspend fun sendChatVoiceFile(
        @Part("sessionId") sessionId: RequestBody,
        @Part file: MultipartBody.Part
    ): ChatVoiceResponse  // 返回转文字结果 + AI 回复

    @Multipart
    @POST("/api/chat/photo")
    suspend fun sendChatPhoto(
        @Part("sessionId") sessionId: RequestBody,
        @Part("reportType") reportType: RequestBody,
        @Part file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData>

    @GET("api/metrics")
    suspend fun getMemberMetrics(
        @Query("memberId") memberId: Long,
        @Query("limit") limit: Int = 30 // 改成 30，保证后端返回足够多的点画折线
    ): MetricsResponse
}
