package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "Learner",
    val currentCefr: String = "B1",
    val dayProgress: Int = 1,
    val xp: Int = 0,
    val coins: Int = 0,
    val streak: Int = 0,
    val lastActiveTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_lessons")
data class DailyLesson(
    @PrimaryKey val id: Int, // Represents Day 1-90
    val topic: String,
    val grammarExplanation: String,
    val grammarQuizJson: String, // List of GrammarQuestion serialized
    val vocabularyJson: String,  // List of VocabularyWord serialized
    val readingPassage: String,
    val readingQuestionsJson: String, // List of ReadingQuestion serialized
    val listeningJson: String,  // ListeningRecommendation serialized
    val shadowingSentencesJson: String, // List of String serialized
    val writingPrompt: String,
    val speakingRoleplayPrompt: String,
    val isCompleted: Boolean = false
)

@Entity(tableName = "vocabulary_reviews")
data class VocabularyReview(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val meaning: String,
    val exampleSentence: String,
    val collocations: String,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1,
    val nextReviewTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "mistakes_tracker")
data class MistakeTrack(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val incorrectText: String,
    val correctedText: String,
    val explanation: String,
    val ruleCategory: String, // "Grammar", "Vocabulary", "Naturalness"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "speaking_sessions")
data class SpeakingSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sessionType: String, // "General", "Interview"
    val chatHistoryJson: String, // List of ChatMessage serialized
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "writing_feedbacks")
data class WritingFeedback(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prompt: String,
    val userEssay: String,
    val correctedText: String,
    val grammarScore: Int,
    val vocabularyScore: Int,
    val naturalnessScore: Int,
    val detailedFeedbackJson: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "assessments")
data class Assessment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "WEEKLY", "MONTHLY"
    val dayNumber: Int,
    val estimatedCefr: String,
    val scoresJson: String, // Map<String, Int> serialized
    val weaknesses: String,
    val recommendations: String,
    val timestamp: Long = System.currentTimeMillis()
)
