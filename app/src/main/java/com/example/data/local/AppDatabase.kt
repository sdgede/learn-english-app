package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        UserProfile::class,
        DailyLesson::class,
        VocabularyReview::class,
        MistakeTrack::class,
        SpeakingSession::class,
        WritingFeedback::class,
        Assessment::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun dailyLessonDao(): DailyLessonDao
    abstract fun vocabularyReviewDao(): VocabularyReviewDao
    abstract fun mistakesDao(): MistakesDao
    abstract fun speakingSessionDao(): SpeakingSessionDao
    abstract fun writingFeedbackDao(): WritingFeedbackDao
    abstract fun assessmentDao(): AssessmentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "english_ai_coach_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
