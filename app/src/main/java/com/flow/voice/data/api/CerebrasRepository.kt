package com.flow.voice.data.api

import com.flow.voice.data.model.CerebrasRequest
import com.flow.voice.data.model.CerebrasResponse
import com.flow.voice.data.model.Message
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Repository for Cerebras API calls
 */
class CerebrasRepository {
    
    companion object {
        private const val BASE_URL = "https://api.cerebras.ai/v1/"
        private const val SYSTEM_PROMPT = """
            Format this text with proper punctuation and grammar. 
            Keep it concise. Do not add explanations or commentary.
            Just return the formatted text.
        """.trimIndent()
    }
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val apiService = retrofit.create(CerebrasApiService::class.java)
    
    /**
     * Format text using Cerebras AI
     * @param apiKey Cerebras API key
     * @param rawText Raw speech-to-text input
     * @return Formatted text or null on error
     */
    suspend fun formatText(apiKey: String, rawText: String): Result<String> {
        return try {
            val request = CerebrasRequest(
                messages = listOf(
                    Message(role = "system", content = SYSTEM_PROMPT),
                    Message(role = "user", content = rawText)
                ),
                maxTokens = 300,
                temperature = 0.3f
            )
            
            val response = apiService.createChatCompletion(
                authorization = "Bearer $apiKey",
                request = request
            )
            
            if (response.isSuccessful && response.body() != null) {
                val formattedText = response.body()!!.choices.firstOrNull()?.message?.content
                if (!formattedText.isNullOrBlank()) {
                    Result.success(formattedText.trim())
                } else {
                    Result.failure(Exception("Empty response from API"))
                }
            } else {
                Result.failure(Exception("API error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
