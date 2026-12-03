package com.itmsd.aistudysprint.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.itmsd.aistudysprint.data.model.PracticeQuestion
import com.itmsd.aistudysprint.data.model.RecommendedActivity
import com.itmsd.aistudysprint.data.model.StudyScheduleItem

/**
 * Room TypeConverters serializing study plan lists as JSON via Gson.
 */
class StudyPlanConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromScheduleList(items: List<StudyScheduleItem>): String {
        return gson.toJson(items)
    }

    @TypeConverter
    fun toScheduleList(json: String): List<StudyScheduleItem> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<StudyScheduleItem>>() {}.type
        return runCatching { gson.fromJson<List<StudyScheduleItem>>(json, type) }.getOrNull()
            ?: emptyList()
    }

    @TypeConverter
    fun fromActivityList(items: List<RecommendedActivity>): String {
        return gson.toJson(items)
    }

    @TypeConverter
    fun toActivityList(json: String): List<RecommendedActivity> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<RecommendedActivity>>() {}.type
        return runCatching { gson.fromJson<List<RecommendedActivity>>(json, type) }.getOrNull()
            ?: emptyList()
    }

    @TypeConverter
    fun fromQuestionList(items: List<PracticeQuestion>): String {
        return gson.toJson(items)
    }

    @TypeConverter
    fun toQuestionList(json: String): List<PracticeQuestion> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<PracticeQuestion>>() {}.type
        return runCatching { gson.fromJson<List<PracticeQuestion>>(json, type) }.getOrNull()
            ?: emptyList()
    }
}
