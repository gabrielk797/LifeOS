package com.lifeos.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tasks")
data class TaskEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val completed: Boolean = false, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName = "habits")
data class HabitEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val completedDate: String = "")

@Entity(tableName = "subjects")
data class SubjectEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val subject: String, val minutes: Int, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName = "workouts")
data class WorkoutEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val description: String, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName = "reminders")
data class ReminderEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val triggerAt: Long, val enabled: Boolean = true)

@Dao
interface LifeDao {
    @Query("SELECT * FROM tasks ORDER BY completed ASC, createdAt DESC") fun tasks(): Flow<List<TaskEntity>>
    @Insert suspend fun addTask(item: TaskEntity)
    @Update suspend fun updateTask(item: TaskEntity)
    @Query("DELETE FROM tasks WHERE id = :id") suspend fun deleteTask(id: Long)

    @Query("SELECT * FROM habits ORDER BY title") fun habits(): Flow<List<HabitEntity>>
    @Insert suspend fun addHabit(item: HabitEntity)
    @Update suspend fun updateHabit(item: HabitEntity)
    @Query("DELETE FROM habits WHERE id = :id") suspend fun deleteHabit(id: Long)

    @Query("SELECT * FROM subjects ORDER BY name") fun subjects(): Flow<List<SubjectEntity>>
    @Insert suspend fun addSubject(item: SubjectEntity)
    @Query("DELETE FROM subjects WHERE id = :id") suspend fun deleteSubject(id: Long)

    @Query("SELECT * FROM study_sessions ORDER BY createdAt DESC") fun studySessions(): Flow<List<StudySessionEntity>>
    @Insert suspend fun addStudySession(item: StudySessionEntity)

    @Query("SELECT * FROM workouts ORDER BY createdAt DESC") fun workouts(): Flow<List<WorkoutEntity>>
    @Insert suspend fun addWorkout(item: WorkoutEntity)

    @Query("SELECT * FROM reminders WHERE enabled = 1 ORDER BY triggerAt") fun reminders(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM reminders WHERE enabled = 1 AND triggerAt > :now") suspend fun futureReminders(now: Long): List<ReminderEntity>
    @Insert suspend fun addReminder(item: ReminderEntity): Long
    @Query("DELETE FROM reminders WHERE id = :id") suspend fun deleteReminder(id: Long)
    @Query("DELETE FROM reminders WHERE id = :id") suspend fun consumeReminder(id: Long)
}

@Database(entities = [TaskEntity::class, HabitEntity::class, SubjectEntity::class, StudySessionEntity::class, WorkoutEntity::class, ReminderEntity::class], version = 1, exportSchema = false)
abstract class LifeDatabase : RoomDatabase() {
    abstract fun dao(): LifeDao
    companion object {
        @Volatile private var instance: LifeDatabase? = null
        fun get(context: Context): LifeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, LifeDatabase::class.java, "lifeos.db").build().also { instance = it }
        }
    }
}
