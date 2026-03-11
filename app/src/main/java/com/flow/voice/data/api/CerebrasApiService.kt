package com.flow.voice.data.api

import com.flow.voice.data.model.CerebrasRequest
import com.flow.voice.data.model.CerebrasResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Cerebras API interface
 */
interface CerebrasApiService {
    
    @POST("chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: CerebrasRequest
    ): Response<CerebrasResponse>
}
