package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ChatMessage(
    val sender: String, // "user" or "ai"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class GrammarQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class VocabularyWord(
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val meaning: String,
    val collocations: String,
    val synonym: String,
    val antonym: String,
    val exampleSentence: String
)

@JsonClass(generateAdapter = true)
data class ReadingQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class ListeningRecommendation(
    val title: String,
    val duration: String,
    val url: String,
    val objective: String
)

@JsonClass(generateAdapter = true)
data class LessonPayload(
    val topic: String,
    val grammarExplanation: String,
    val grammarMistakes: String,
    val grammarQuiz: List<GrammarQuestion>,
    val vocabulary: List<VocabularyWord>,
    val readingPassage: String,
    val readingQuestions: List<ReadingQuestion>,
    val listeningRecommendation: ListeningRecommendation,
    val shadowingSentences: List<String>,
    val writingPrompt: String,
    val speakingRoleplayPrompt: String
)

@JsonClass(generateAdapter = true)
data class MistakeEvaluation(
    val incorrectText: String,
    val correctedText: String,
    val explanation: String,
    val category: String // "Grammar", "Vocabulary", "Naturalness"
)

@JsonClass(generateAdapter = true)
data class WritingEvaluation(
    val correctedText: String,
    val grammarScore: Int,
    val vocabularyScore: Int,
    val naturalnessScore: Int,
    val detailedFeedback: String,
    val mistakes: List<MistakeEvaluation> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SpeakingTurnResponse(
    val reply: String,
    val correctedText: String,
    val mistakeFound: Boolean,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class InterviewScorecard(
    val grammarScore: Int,
    val vocabularyScore: Int,
    val confidenceScore: Int,
    val fluencyScore: Int,
    val pronunciationTips: String,
    val cefrEstimate: String,
    val feedback: String,
    val followUpQuestion: String? = null
)
