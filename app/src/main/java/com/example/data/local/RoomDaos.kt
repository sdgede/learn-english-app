package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileDirect(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)
}

@Dao
interface DailyLessonDao {
    @Query("SELECT * FROM daily_lessons ORDER BY id ASC")
    fun getAllLessonsFlow(): Flow<List<DailyLesson>>

    @Query("SELECT * FROM daily_lessons WHERE id = :id LIMIT 1")
    fun getLessonByIdFlow(id: Int): Flow<DailyLesson?>

    @Query("SELECT * FROM daily_lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonByIdDirect(id: Int): DailyLesson?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: DailyLesson)

    @Query("UPDATE daily_lessons SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun markLessonCompleted(id: Int, isCompleted: Boolean)
}

@Dao
interface VocabularyReviewDao {
    @Query("SELECT * FROM vocabulary_reviews ORDER BY nextReviewTimestamp ASC")
    fun getAllVocabularyFlow(): Flow<List<VocabularyReview>>

    @Query("SELECT * FROM vocabulary_reviews WHERE nextReviewTimestamp <= :now ORDER BY nextReviewTimestamp ASC")
    fun getWordsToReviewFlow(now: Long): Flow<List<VocabularyReview>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(word: VocabularyReview)

    @Update
    suspend fun updateWord(word: VocabularyReview)

    @Query("DELETE FROM vocabulary_reviews WHERE word = :word")
    suspend fun deleteWordByText(word: String)
}

@Dao
interface MistakesDao {
    @Query("SELECT * FROM mistakes_tracker ORDER BY timestamp DESC")
    fun getAllMistakesFlow(): Flow<List<MistakeTrack>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMistake(mistake: MistakeTrack)

    @Query("DELETE FROM mistakes_tracker WHERE id = :id")
    suspend fun deleteMistakeById(id: Int)
}

@Dao
interface SpeakingSessionDao {
    @Query("SELECT * FROM speaking_sessions ORDER BY timestamp DESC")
    fun getAllSessionsFlow(): Flow<List<SpeakingSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SpeakingSession)
}

@Dao
interface WritingFeedbackDao {
    @Query("SELECT * FROM writing_feedbacks ORDER BY timestamp DESC")
    fun getAllWritingFeedbackFlow(): Flow<List<WritingFeedback>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: WritingFeedback)
}

@Dao
interface AssessmentDao {
    @Query("SELECT * FROM assessments ORDER BY timestamp DESC")
    fun getAllAssessmentsFlow(): Flow<List<Assessment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessment(assessment: Assessment)
}
