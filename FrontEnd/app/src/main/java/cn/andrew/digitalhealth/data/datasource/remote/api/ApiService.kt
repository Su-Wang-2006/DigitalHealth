package cn.andrew.digitalhealth.data.datasource.remote.api

import cn.andrew.digitalhealth.data.model.AiAnalysisResponse
import cn.andrew.digitalhealth.data.model.ArchiveDetailResponse
import cn.andrew.digitalhealth.data.model.ArchiveListResponse
import cn.andrew.digitalhealth.data.model.ChatBaseResponse
import cn.andrew.digitalhealth.data.model.ChatMessagesPayload
import cn.andrew.digitalhealth.data.model.ChatReplyData
import cn.andrew.digitalhealth.data.model.ChatSessionsPayload
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceResponse
import cn.andrew.digitalhealth.data.model.CreateMemberResponse
import cn.andrew.digitalhealth.data.model.LoginRequest
import cn.andrew.digitalhealth.data.model.LoginResponse
import cn.andrew.digitalhealth.data.model.MemberListResponse
import cn.andrew.digitalhealth.data.model.ManualMetricRequest
import cn.andrew.digitalhealth.data.model.ManualMetricResponse
import cn.andrew.digitalhealth.data.model.MetricsResponse
import cn.andrew.digitalhealth.data.model.OcrResponse
import cn.andrew.digitalhealth.data.model.OrganResponse
import cn.andrew.digitalhealth.data.model.PrimaryMemberResponse
import cn.andrew.digitalhealth.data.model.RegisterRequest
import cn.andrew.digitalhealth.data.model.RegisterResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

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

    @Multipart
    @POST("/api/chat/voice/file")
    suspend fun sendChatVoiceFile(
        @Part("sessionId") sessionId: RequestBody,
        @Part("duration") duration: RequestBody,
        @Part file: MultipartBody.Part
    ): ChatVoiceResponse

    @Multipart
    @POST("/api/chat/photo")
    suspend fun sendChatPhoto(
        @Part("sessionId") sessionId: RequestBody,
        @Part("reportType") reportType: RequestBody,
        @Part file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData>

    @GET("/api/chat/sessions")
    suspend fun getChatSessions(): ChatBaseResponse<ChatSessionsPayload>

    @GET("/api/chat/sessions/{sessionId}/messages")
    suspend fun getChatMessages(@Path("sessionId") sessionId: String): ChatBaseResponse<ChatMessagesPayload>

    @GET("api/metrics")
    suspend fun getMemberMetrics(
        @Query("memberId") memberId: Long,
        @Query("limit") limit: Int = 30
    ): MetricsResponse

    @POST("api/metrics/manual")
    suspend fun addManualMetric(@Body request: ManualMetricRequest): ManualMetricResponse
}
