package com.example.studenthelper3.data

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

// Модели данных для JSON
data class CohereRequest(
    val message: String,
    val chat_history: List<ChatMessage>? = null,
    val preamble: String? = null
)

data class ChatMessage(
    val role: String, // "USER" или "CHATBOT"
    val message: String
)

data class CohereResponse(
    val text: String
)

// Интерфейс API
interface CohereApi {
    @POST("v1/chat")
    suspend fun chat(
        @Header("Authorization") token: String,
        @Body request: CohereRequest
    ): CohereResponse
}