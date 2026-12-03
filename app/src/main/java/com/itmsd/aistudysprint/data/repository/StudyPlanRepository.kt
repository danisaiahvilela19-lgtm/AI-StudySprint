package com.itmsd.aistudysprint.data.repository

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.itmsd.aistudysprint.data.local.StudyPlanDao
import com.itmsd.aistudysprint.data.local.StudyPlanEntity
import com.itmsd.aistudysprint.data.local.toEntity
import com.itmsd.aistudysprint.data.local.toGeneratedStudyPlan
import com.itmsd.aistudysprint.data.model.GeneratedStudyPlan
import com.itmsd.aistudysprint.data.model.PracticeQuestion
import com.itmsd.aistudysprint.data.model.RecommendedActivity
import com.itmsd.aistudysprint.data.model.StudyScheduleItem
import com.itmsd.aistudysprint.data.remote.GeminiApiService
import com.itmsd.aistudysprint.data.remote.GeminiStudyPlanPayload
import com.itmsd.aistudysprint.ui.screen.DifficultyLevel
import com.itmsd.aistudysprint.ui.screen.StudySprintFormInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/**
 * Coordinates Gemini study plan generation, response parsing, and local Room persistence.
 */
class StudyPlanRepository(
    private val apiService: GeminiApiService = GeminiApiService(),
    private val studyPlanDao: StudyPlanDao? = null,
    private val gson: Gson = Gson()
) {

    data class GenerationOutcome(
        val studyPlan: GeneratedStudyPlan,
        val localSaveError: String? = null
    )

    suspend fun generateAndSaveStudyPlan(input: StudySprintFormInput): Result<GenerationOutcome> {
        return try {
            val examDate = Instant.ofEpochMilli(input.examDateMillis)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
            val examDateLabel = examDate.format(
                DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault())
            )
            val daysUntilExam = ChronoUnit.DAYS.between(LocalDate.now(), examDate).coerceAtLeast(1L)
            val difficultyLabel = when (input.difficultyLevel) {
                DifficultyLevel.EASY -> "Easy"
                DifficultyLevel.MEDIUM -> "Medium"
                DifficultyLevel.HARD -> "Hard"
            }

            val prompt = buildStudyPlanPrompt(
                input = input,
                examDateLabel = examDateLabel,
                daysUntilExam = daysUntilExam,
                difficultyLabel = difficultyLabel
            )

            val rawJson = apiService.generateJsonContent(prompt)
            val parsedPlan = parseStudyPlanResponse(
                rawJson = rawJson,
                input = input,
                examDateLabel = examDateLabel,
                difficultyLabel = difficultyLabel
            )

            var finalPlan = parsedPlan
            var saveError: String? = null

            if (studyPlanDao != null) {
                try {
                    val insertedId = studyPlanDao.insertPlan(parsedPlan.toEntity())
                    finalPlan = parsedPlan.copy(id = insertedId)
                } catch (dbEx: CancellationException) {
                    throw dbEx
                } catch (dbEx: Exception) {
                    saveError = dbEx.message?.takeIf { it.isNotBlank() }
                        ?: "Generated plan could not be saved locally."
                }
            }

            Result.success(
                GenerationOutcome(
                    studyPlan = finalPlan,
                    localSaveError = saveError
                )
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateStudyPlan(input: StudySprintFormInput): Result<GeneratedStudyPlan> {
        return generateAndSaveStudyPlan(input).map { it.studyPlan }
    }

    fun observeSavedPlans(): Flow<List<StudyPlanEntity>> {
        return studyPlanDao?.observeAllPlans() ?: flowOf(emptyList())
    }

    suspend fun getAllSavedPlans(): Result<List<StudyPlanEntity>> {
        return try {
            val dao = studyPlanDao ?: return Result.success(emptyList())
            Result.success(dao.getAllPlans())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSavedPlanById(planId: Long): Result<GeneratedStudyPlan> {
        return try {
            val dao = studyPlanDao
                ?: return Result.failure(IllegalStateException("Local database is unavailable."))
            val entity = dao.getPlanById(planId)
                ?: return Result.failure(NoSuchElementException("Saved study plan was not found."))
            Result.success(entity.toGeneratedStudyPlan())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSavedPlan(planId: Long): Result<Unit> {
        return try {
            val dao = studyPlanDao
                ?: return Result.failure(IllegalStateException("Local database is unavailable."))
            dao.deletePlanById(planId)
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildStudyPlanPrompt(
        input: StudySprintFormInput,
        examDateLabel: String,
        daysUntilExam: Long,
        difficultyLabel: String
    ): String {
        val scheduleDaysCount = daysUntilExam.coerceAtMost(14L)
        return """
            You are an expert academic coach helping a college student prepare for an upcoming exam.
            Create a realistic, personalized study plan based strictly on the student's details below.

            Student Input:
            - Subject Name: ${input.subjectName}
            - Exam Date: $examDateLabel ($daysUntilExam days remaining from today)
            - Topics to Review: ${input.topicsToReview}
            - Available Study Time: ${input.availableHoursPerDay} hours per day
            - Perceived Difficulty Level: $difficultyLabel

            Respond ONLY with valid JSON matching this exact schema:
            {
              "summary": "2-3 sentence overview tailored to the subject, timeline, and difficulty.",
              "schedule": [
                {
                  "dayLabel": "Day 1 (or Date range if >14 days)",
                  "focusTopic": "Specific topic(s) from the user's list",
                  "durationLabel": "e.g., ${input.availableHoursPerDay} hrs",
                  "tasks": "Concrete study actions for this session"
                }
              ],
              "recommendedActivities": [
                {
                  "title": "Specific study technique/activity",
                  "category": "e.g., Active Recall, Problem Solving, Concept Mapping, Timed Review",
                  "durationMinutes": 45,
                  "description": "How to apply this activity specifically to the subject and topics."
                }
              ],
              "practiceQuestions": [
                {
                  "question": "College-level exam practice question directly covering the user's topics",
                  "answer": "Clear, concise correct answer",
                  "explanation": "Brief explanation reinforcing the concept"
                }
              ]
            }

            Requirements:
            - Provide $scheduleDaysCount schedule entries covering all listed topics up to the exam date (group into multi-day phases only if more than 14 days remain).
            - Provide 3 to 5 recommendedActivities tailored to $difficultyLabel difficulty and ${input.availableHoursPerDay} hours/day.
            - Provide EXACTLY 5 practiceQuestions relevant to "${input.subjectName}" and the topics listed.
            - Do not include markdown fences or extra commentary outside the JSON object.
        """.trimIndent()
    }

    private fun parseStudyPlanResponse(
        rawJson: String,
        input: StudySprintFormInput,
        examDateLabel: String,
        difficultyLabel: String
    ): GeneratedStudyPlan {
        val cleanedJson = stripCodeFences(rawJson)
        val payload = try {
            gson.fromJson(cleanedJson, GeminiStudyPlanPayload::class.java)
        } catch (e: JsonSyntaxException) {
            throw IllegalStateException("Could not parse the study plan returned by Gemini.", e)
        } ?: throw IllegalStateException("Gemini returned an empty study plan payload.")

        val schedule = payload.schedule.orEmpty()
            .filter { !it.dayLabel.isNullOrBlank() && !it.focusTopic.isNullOrBlank() }
            .map { dto ->
                StudyScheduleItem(
                    dayLabel = dto.dayLabel!!.trim(),
                    focusTopic = dto.focusTopic!!.trim(),
                    durationLabel = dto.durationLabel?.takeIf { it.isNotBlank() }?.trim()
                        ?: "${input.availableHoursPerDay} hrs",
                    tasks = dto.tasks?.takeIf { it.isNotBlank() }?.trim()
                        ?: dto.focusTopic.trim()
                )
            }

        val activities = payload.recommendedActivities.orEmpty()
            .filter { !it.title.isNullOrBlank() && !it.description.isNullOrBlank() }
            .map { dto ->
                RecommendedActivity(
                    title = dto.title!!.trim(),
                    category = dto.category?.takeIf { it.isNotBlank() }?.trim() ?: "Study Activity",
                    durationMinutes = (dto.durationMinutes ?: 30).coerceIn(5, 240),
                    description = dto.description!!.trim()
                )
            }

        val questions = payload.practiceQuestions.orEmpty()
            .filter { !it.question.isNullOrBlank() && !it.answer.isNullOrBlank() }
            .take(5)
            .mapIndexed { index, dto ->
                PracticeQuestion(
                    number = index + 1,
                    question = dto.question!!.trim(),
                    answer = dto.answer!!.trim(),
                    explanation = dto.explanation?.trim().orEmpty()
                )
            }

        if (schedule.isEmpty() || activities.isEmpty() || questions.size < 5) {
            throw IllegalStateException(
                "The generated response was incomplete. Please retry generating your study plan."
            )
        }

        return GeneratedStudyPlan(
            subjectName = input.subjectName,
            examDateMillis = input.examDateMillis,
            examDateLabel = examDateLabel,
            topics = input.topicsToReview,
            difficultyLabel = difficultyLabel,
            hoursPerDay = input.availableHoursPerDay,
            summary = payload.summary?.takeIf { it.isNotBlank() }?.trim()
                ?: "Personalized study sprint for ${input.subjectName}.",
            schedule = schedule,
            recommendedActivities = activities,
            practiceQuestions = questions,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    private fun stripCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewLine = trimmed.indexOf('\n')
        val lastFence = trimmed.lastIndexOf("```")
        return if (firstNewLine != -1 && lastFence > firstNewLine) {
            trimmed.substring(firstNewLine + 1, lastFence).trim()
        } else {
            trimmed.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        }
    }
}
