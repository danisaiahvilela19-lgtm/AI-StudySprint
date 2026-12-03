package com.itmsd.aistudysprint.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for persisted AI StudySprint plans.
 */
@Dao
interface StudyPlanDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: StudyPlanEntity): Long

    @Query("SELECT * FROM study_plans ORDER BY created_at_millis DESC")
    fun observeAllPlans(): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plans ORDER BY created_at_millis DESC")
    suspend fun getAllPlans(): List<StudyPlanEntity>

    @Query("SELECT * FROM study_plans WHERE id = :planId LIMIT 1")
    suspend fun getPlanById(planId: Long): StudyPlanEntity?

    @Query("DELETE FROM study_plans WHERE id = :planId")
    suspend fun deletePlanById(planId: Long): Int

    @Delete
    suspend fun deletePlan(plan: StudyPlanEntity): Int
}
