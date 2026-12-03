package com.itmsd.aistudysprint.data.remote

import com.google.gson.annotations.SerializedName

data class GeminiGenerateContentRequest(
    @SerializedName("contents")
    val contents: List<GeminiContent>,
    @SerializedName("generationConfig")
    val generationConfig: GeminiGenerationConfig? = null
)

data class GeminiContent(
    @SerializedName("parts")
    val parts: List<GeminiPart>,
    @SerializedName("role")
    val role: String? = null
)

data class GeminiPart(
    @SerializedName("text")
    val text: String? = null,
    @SerializedName("thought")
    val thought: Boolean? = null
)

data class GeminiGenerationConfig(
    @SerializedName("temperature")
    val temperature: Double? = null,
    @SerializedName("responseMimeType")
    val responseMimeType: String? = null
)

data class GeminiGenerateContentResponse(
    @SerializedName("candidates")
    val candidates: List<GeminiCandidate>? = null,
    @SerializedName("error")
    val error: GeminiApiError? = null
)

data class GeminiCandidate(
    @SerializedName("content")
    val content: GeminiContent? = null,
    @SerializedName("finishReason")
    val finishReason: String? = null
)

data class GeminiApiError(
    @SerializedName("code")
    val code: Int? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("status")
    val status: String? = null
)

data class GeminiStudyPlanPayload(
    @SerializedName("summary")
    val summary: String? = null,
    @SerializedName("schedule")
    val schedule: List<GeminiScheduleItemDto>? = null,
    @SerializedName("recommendedActivities")
    val recommendedActivities: List<GeminiActivityDto>? = null,
    @SerializedName("practiceQuestions")
    val practiceQuestions: List<GeminiPracticeQuestionDto>? = null
)

data class GeminiScheduleItemDto(
    @SerializedName("dayLabel")
    val dayLabel: String? = null,
    @SerializedName("focusTopic")
    val focusTopic: String? = null,
    @SerializedName("durationLabel")
    val durationLabel: String? = null,
    @SerializedName("tasks")
    val tasks: String? = null
)

data class GeminiActivityDto(
    @SerializedName("title")
    val title: String? = null,
    @SerializedName("category")
    val category: String? = null,
    @SerializedName("durationMinutes")
    val durationMinutes: Int? = null,
    @SerializedName("description")
    val description: String? = null
)

data class GeminiPracticeQuestionDto(
    @SerializedName("question")
    val question: String? = null,
    @SerializedName("answer")
    val answer: String? = null,
    @SerializedName("explanation")
    val explanation: String? = null
)
