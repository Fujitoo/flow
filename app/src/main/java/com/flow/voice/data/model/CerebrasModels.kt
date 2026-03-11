package com.flow.voice.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request body for Cerebras API
 */
data class CerebrasRequest(
    @SerializedName("model")
    val model: String = "llama3.1-8b-8192",
    
    @SerializedName("messages")
    val messages: List<Message>,
    
    @SerializedName("max_tokens")
    val maxTokens: Int = 500,
    
    @SerializedName("temperature")
    val temperature: Float = 0.3f,
    
    @SerializedName("stream")
    val stream: Boolean = false,
    
    @SerializedName("top_p")
    val topP: Float = 1.0f
)

/**
 * Message object for chat completion
 */
data class Message(
    @SerializedName("role")
    val role: String,
    
    @SerializedName("content")
    val content: String
)

/**
 * Response from Cerebras API
 */
data class CerebrasResponse(
    @SerializedName("id")
    val id: String,
    
    @SerializedName("choices")
    val choices: List<Choice>,
    
    @SerializedName("usage")
    val usage: Usage,
    
    @SerializedName("created")
    val created: Long,
    
    @SerializedName("model")
    val model: String
)

/**
 * Choice object in response
 */
data class Choice(
    @SerializedName("index")
    val index: Int,
    
    @SerializedName("message")
    val message: Message,
    
    @SerializedName("finish_reason")
    val finishReason: String
)

/**
 * Token usage information
 */
data class Usage(
    @SerializedName("prompt_tokens")
    val promptTokens: Int,
    
    @SerializedName("completion_tokens")
    val completionTokens: Int,
    
    @SerializedName("total_tokens")
    val totalTokens: Int
)
