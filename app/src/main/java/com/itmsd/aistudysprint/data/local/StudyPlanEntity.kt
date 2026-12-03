package com.itmsd.aistudysprint.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.itmsd.aistudysprint.data.model.GeneratedStudyPlan
import com.itmsd.aistudysprint.data.model.PracticeQuestion
import com.itmsd.aistudysprint.data.model.RecommendedActivity
import com.itmsd.aistudysprint.data.model.StudyScheduleItem
import com.itmsd.aistudysprint.ui.screen.StudyPlanSummary
import java.util.Locale

/**
 * Room entity storing a generated AI StudySprint plan locally.
 */
@Entity(tableName = "study_plans")
data class StudyPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "subject")
    val subject: String,
    @ColumnInfo(name = "exam_date_millis")
    val examDateMillis: Long,
    @ColumnInfo(name = "exam_date_label")
    val examDateLabel: String,
    @ColumnInfo(name = "topics")
    val topics: String,
    @ColumnInfo(name = "available_study_hours")
    val availableStudyHours: Double,
    @ColumnInfo(name = "difficulty")
    val difficulty: String,
    @ColumnInfo(name = "summary")
    val summary: String,
    @ColumnInfo(name = "generated_schedule")
    val generatedSchedule: List<StudyScheduleItem>,
    @ColumnInfo(name = "recommended_activities")
    val recommendedActivities: List<RecommendedActivity>,
    @ColumnInfo(name = "practice_questions")
    val practiceQuestions: List<PracticeQuestion>,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long = System.currentTimeMillis()
)

fun StudyPlanEntity.toGeneratedStudyPlan(): GeneratedStudyPlan {
    return GeneratedStudyPlan(
        id = id,
        subjectName = subject,
        examDateMillis = examDateMillis,
        examDateLabel = examDateLabel,
        topics = topics,
        difficultyLabel = difficulty,
        hoursPerDay = availableStudyHours,
        summary = summary,
        schedule = generatedSchedule,
        recommendedActivities = recommendedActivities,
        practiceQuestions = practiceQuestions,
        createdAtMillis = createdAtMillis
    )
}

fun StudyPlanEntity.toSummary(): StudyPlanSummary {
    val hoursFormatted = String.format(Locale.getDefault(), "%.1f", availableStudyHours)
        .removeSuffix(".0")
    return StudyPlanSummary(
        id = id,
        title = subject,
        scheduleLabel = "$examDateLabel • $difficulty • $hoursFormatted hrs/day"
    )
}

fun GeneratedStudyPlan.toEntity(): StudyPlanEntity {
    val createdTimestamp = if (createdAtMillis > 0L) createdAtMillis else System.currentTimeMillis()
    return StudyPlanEntity(
        id = id,
        subject = subjectName,
        examDateMillis = examDateMillis,
        examDateLabel = examDateLabel,
        topics = topics,
        availableStudyHours = hoursPerDay,
        difficulty = difficultyLabel,
        summary = summary,
        generatedSchedule = schedule,
        recommendedActivities = recommendedActivities,
        practiceQuestions = practiceQuestions,
        createdAtMillis = createdTimestamp
    )
}
