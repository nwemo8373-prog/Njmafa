package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Streaming

@JsonClass(generateAdapter = true)
data class StemUploadResponse(
    val job_id: String,
    val status: String,
)

@JsonClass(generateAdapter = true)
data class StemJobStatusResponse(
    val job_id: String,
    val status: String,
    val progress: Float,
    val message: String? = null,
    val available_stems: List<String> = emptyList(),
)

interface StemCloudApi {
    @Multipart
    @POST("api/v1/stems/separate")
    suspend fun uploadForSeparation(
        @Part audio: MultipartBody.Part,
        @Part("quality") quality: RequestBody,
    ): Response<StemUploadResponse>

    @GET("api/v1/stems/status/{jobId}")
    suspend fun getJobStatus(
        @Path("jobId") jobId: String,
    ): Response<StemJobStatusResponse>

    @Streaming
    @GET("api/v1/stems/download/{jobId}/{stem}")
    suspend fun downloadStem(
        @Path("jobId") jobId: String,
        @Path("stem") stem: String,
    ): Response<ResponseBody>
}
