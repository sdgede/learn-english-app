package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.*
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.util.Calendar

class CoachRepository(private val db: AppDatabase) {

    private val userProfileDao = db.userProfileDao()
    private val dailyLessonDao = db.dailyLessonDao()
    private val vocabularyReviewDao = db.vocabularyReviewDao()
    private val mistakesDao = db.mistakesDao()
    private val speakingSessionDao = db.speakingSessionDao()
    private val writingFeedbackDao = db.writingFeedbackDao()
    private val assessmentDao = db.assessmentDao()

    private val moshi: Moshi = RetrofitClient.moshi

    // --- Flow Expositions ---
    val userProfile: Flow<UserProfile?> = userProfileDao.getUserProfileFlow()
    val allLessons: Flow<List<DailyLesson>> = dailyLessonDao.getAllLessonsFlow()
    val allVocabulary: Flow<List<VocabularyReview>> = vocabularyReviewDao.getAllVocabularyFlow()
    val allMistakes: Flow<List<MistakeTrack>> = mistakesDao.getAllMistakesFlow()
    val allWritingFeedback: Flow<List<WritingFeedback>> = writingFeedbackDao.getAllWritingFeedbackFlow()
    val allSpeakingSessions: Flow<List<SpeakingSession>> = speakingSessionDao.getAllSessionsFlow()
    val allAssessments: Flow<List<Assessment>> = assessmentDao.getAllAssessmentsFlow()

    fun getLessonById(id: Int): Flow<DailyLesson?> = dailyLessonDao.getLessonByIdFlow(id)
    fun getWordsToReview(now: Long): Flow<List<VocabularyReview>> = vocabularyReviewDao.getWordsToReviewFlow(now)

    // --- Secret Check ---
    fun getApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        return if (key == "MY_GEMINI_API_KEY" || key.isBlank()) "" else key
    }

    // --- Dynamic Themes for Days ---
    fun getThemeForDay(day: Int): String {
        return when (day) {
            1 -> "Self-Introduction & Core Background"
            2 -> "Personal Projects & Dev Architecture"
            3 -> "Explaining Technical Technical Challenges"
            4 -> "Leadership, Teamwork, and Conflicts"
            5 -> "Problem Solving & Analytical Thinking"
            6 -> "Why Apple Developer Academy & Academy Culture"
            7 -> "Week 1 Review & Foundations Test"
            8 -> "Technology Stack & Swift/UIKit/Flutter Basics"
            9 -> "Designing User Experiences & Human Interface Guidelines"
            10 -> "Agile Frameworks & Interactive Prototyping"
            else -> "Technology, System Design, and Professional English"
        }
    }

    // --- Streak & Reward System ---
    suspend fun incrementProgressAndAward(xpEarned: Int, coinsEarned: Int, advanceDay: Boolean = true) = withContext(Dispatchers.IO) {
        val currentProfile = userProfileDao.getUserProfileDirect() ?: UserProfile()
        val today = Calendar.getInstance()
        val lastActive = Calendar.getInstance().apply { timeInMillis = currentProfile.lastActiveTimestamp }

        val isSameDay = today.get(Calendar.YEAR) == lastActive.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == lastActive.get(Calendar.DAY_OF_YEAR)

        val isNextDay = today.get(Calendar.YEAR) == lastActive.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) - lastActive.get(Calendar.DAY_OF_YEAR) == 1

        val newStreak = when {
            isSameDay -> currentProfile.streak
            isNextDay -> currentProfile.streak + 1
            else -> 1 // Streak broken
        }

        val updatedProfile = currentProfile.copy(
            dayProgress = if (advanceDay) (currentProfile.dayProgress + 1).coerceAtMost(90) else currentProfile.dayProgress,
            xp = currentProfile.xp + xpEarned,
            coins = currentProfile.coins + coinsEarned,
            streak = if (isSameDay && currentProfile.streak > 0) currentProfile.streak else newStreak,
            lastActiveTimestamp = System.currentTimeMillis()
        )
        userProfileDao.insertOrUpdateProfile(updatedProfile)
    }

    // --- Space Repetition System (SRS) - SM-2 Algorithm ---
    suspend fun gradeVocabularyWord(word: VocabularyReview, rating: Int) = withContext(Dispatchers.IO) {
        // Rating: 0 = completely forgot, 3 = got it with effort, 5 = perfect recall
        val q = rating.coerceIn(0, 5)
        var ef = word.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))
        if (ef < 1.3) ef = 1.3

        val interval = when {
            q < 3 -> 1
            word.intervalDays == 1 -> 6
            else -> (word.intervalDays * ef).toInt().coerceAtLeast(1)
        }

        val updated = word.copy(
            easeFactor = ef,
            intervalDays = interval,
            nextReviewTimestamp = System.currentTimeMillis() + (interval * 24L * 60 * 60 * 1000)
        )
        vocabularyReviewDao.insertWord(updated)
    }

    suspend fun addVocabularyForReview(words: List<VocabularyWord>) = withContext(Dispatchers.IO) {
        words.forEach {
            vocabularyReviewDao.insertWord(
                VocabularyReview(
                    word = it.word,
                    ipa = it.ipa,
                    partOfSpeech = it.partOfSpeech,
                    meaning = it.meaning,
                    exampleSentence = it.exampleSentence,
                    collocations = it.collocations
                )
            )
        }
    }

    suspend fun addMistake(incorrect: String, correct: String, why: String, category: String) = withContext(Dispatchers.IO) {
        mistakesDao.insertMistake(
            MistakeTrack(
                incorrectText = incorrect,
                correctedText = correct,
                explanation = why,
                ruleCategory = category
            )
        )
    }

    suspend fun markLessonCompleted(day: Int) = withContext(Dispatchers.IO) {
        dailyLessonDao.markLessonCompleted(day, true)
        incrementProgressAndAward(xpEarned = 150, coinsEarned = 25, advanceDay = true)
    }

    // --- Helper for Parsing and Stripping Markdown Wrappers ---
    private fun cleanJson(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substringAfter("```json")
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substringAfter("```")
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substringBeforeLast("```")
        }
        return cleaned.trim()
    }

    // --- Remote Gemini Core Service ---
    private suspend fun executeGeminiQuery(
        prompt: String,
        systemInstruction: String,
        model: String = "gemini-3.5-flash"
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException("API_KEY_EMPTY")
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.4f),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        val response = RetrofitClient.service.generateContent(model, apiKey, request)
        response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("No content returned from Gemini.")
    }

    // --- Feature: Daily Lesson Generator ---
    suspend fun generateAndSaveDailyLesson(day: Int): Result<DailyLesson> = withContext(Dispatchers.IO) {
        val cached = dailyLessonDao.getLessonByIdDirect(day)
        if (cached != null) {
            return@withContext Result.success(cached)
        }

        val theme = getThemeForDay(day)
        val systemPrompt = """
            You are an expert English Language Professor, IELTS examiner, and Technical Interview Coach.
            Your job is to generate a highly comprehensive Day $day lesson to take a busy developer candidate from CEFR B1 to C1 in 90 days.
            You must output your response STRICTLY as a valid JSON object matching this schema:
            {
              "topic": "Title describing the theme",
              "grammarExplanation": "Detailed explanation of a grammatical point relevant to intermediate/advanced speaking (CEFR B2-C1) with clear formatting",
              "grammarMistakes": "3 common mistakes and their structural corrections",
              "grammarQuiz": [
                { "id": 1, "question": "Question text here?", "options": ["Option A", "Option B", "Option C", "Option D"], "correctAnswerIndex": 0, "explanation": "Why Option A is correct" }
              ],
              "vocabulary": [
                { "word": "word", "ipa": "/ipa/", "partOfSpeech": "noun", "meaning": "definition", "collocations": "collocation 1, collocation 2", "synonym": "synonym", "antonym": "antonym", "exampleSentence": "A professional example sentence." }
              ],
              "readingPassage": "A 300-500 word high-quality technical article related to Apple Developer Academy theme",
              "readingQuestions": [
                { "id": 1, "question": "Question about article?", "options": ["Opt A", "Opt B", "Opt C", "Opt D"], "correctAnswerIndex": 1, "explanation": "Why correct" }
              ],
              "listeningRecommendation": { "title": "Podcast or YouTube video title", "duration": "15-20 mins", "url": "https://youtube.com", "objective": "Listen for technical vocabulary usage" },
              "shadowingSentences": ["Sentence 1", "Sentence 2", "Sentence 3", "Sentence 4", "Sentence 5", "Sentence 6", "Sentence 7", "Sentence 8", "Sentence 9", "Sentence 10"],
              "writingPrompt": "Write a 150-word essay about...",
              "speakingRoleplayPrompt": "Let's roleplay as coordinator and developer..."
            }
            
            Strictly construct:
            - Exactly 15 questions in the `grammarQuiz` list.
            - Exactly 20 vocabulary words in the `vocabulary` list (must be highly professional or tech-related).
            - Avoid double-unescaped quotes inside JSON strings. Return valid parsable JSON.
        """.trimIndent()

        val prompt = "Generate Day $day's intensive lesson, themed around: '$theme'."

        try {
            val responseText = executeGeminiQuery(prompt, systemPrompt, "gemini-3.5-flash")
            val cleanedJson = cleanJson(responseText)
            val adapter = moshi.adapter(LessonPayload::class.java)
            val payload = adapter.fromJson(cleanedJson) ?: throw Exception("Failed to deserialize lesson payload.")

            val lesson = DailyLesson(
                id = day,
                topic = payload.topic,
                grammarExplanation = payload.grammarExplanation,
                grammarQuizJson = moshi.adapter(List::class.java).toJson(payload.grammarQuiz),
                vocabularyJson = moshi.adapter(List::class.java).toJson(payload.vocabulary),
                readingPassage = payload.readingPassage,
                readingQuestionsJson = moshi.adapter(List::class.java).toJson(payload.readingQuestions),
                listeningJson = moshi.adapter(ListeningRecommendation::class.java).toJson(payload.listeningRecommendation),
                shadowingSentencesJson = moshi.adapter(List::class.java).toJson(payload.shadowingSentences),
                writingPrompt = payload.writingPrompt,
                speakingRoleplayPrompt = payload.speakingRoleplayPrompt
            )

            // Save in database
            dailyLessonDao.insertLesson(lesson)
            // Save words for Spaced Repetition Review
            addVocabularyForReview(payload.vocabulary)

            Result.success(lesson)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Feature: AI Essay Writing Feedback ---
    suspend fun evaluateEssay(prompt: String, essay: String): Result<WritingEvaluation> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            You are an English IELTS/CEFR evaluation expert. Grade the student's written response to the prompt: "$prompt".
            Provide comprehensive analysis and scores out of 100 for Grammar, Vocabulary, and Naturalness.
            You must return your feedback STRICTLY in a JSON object with this schema:
            {
              "correctedText": "The student's essay completely rewritten with natural, native-level phrasing.",
              "grammarScore": 85,
              "vocabularyScore": 80,
              "naturalnessScore": 75,
              "detailedFeedback": "A helpful analysis of structural styles, praising what they did well and highlighting areas for improvement.",
              "mistakes": [
                { "incorrectText": "incorrect phrase", "correctedText": "corrected phrase", "explanation": "Rule explained simply.", "category": "Grammar" }
              ]
            }
        """.trimIndent()

        val userPrompt = "Here is my essay:\n$essay"

        try {
            val responseText = executeGeminiQuery(userPrompt, systemPrompt, "gemini-3.5-flash")
            val cleanedJson = cleanJson(responseText)
            val adapter = moshi.adapter(WritingEvaluation::class.java)
            val evaluation = adapter.fromJson(cleanedJson) ?: throw Exception("Failed to parse writing feedback.")

            // Log feedback in local database
            val feedbackRecord = WritingFeedback(
                prompt = prompt,
                userEssay = essay,
                correctedText = evaluation.correctedText,
                grammarScore = evaluation.grammarScore,
                vocabularyScore = evaluation.vocabularyScore,
                naturalnessScore = evaluation.naturalnessScore,
                detailedFeedbackJson = moshi.adapter(WritingEvaluation::class.java).toJson(evaluation)
            )
            writingFeedbackDao.insertFeedback(feedbackRecord)

            // Auto-log mistakes into Mistakes Tracker
            evaluation.mistakes.forEach {
                addMistake(it.incorrectText, it.correctedText, it.explanation, it.category)
            }

            incrementProgressAndAward(xpEarned = 100, coinsEarned = 15, advanceDay = false)
            Result.success(evaluation)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Feature: Speaking Coach Mode ---
    suspend fun sendSpeakingTurn(chatHistory: List<ChatMessage>, currentCefr: String): Result<SpeakingTurnResponse> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            You are a native English teacher and senior coordinator at the Apple Developer Academy.
            The candidate's current CEFR level is $currentCefr.
            Respond to the user's latest statement naturally, maintaining an engaging conversation.
            Also, inspect the user's input. If there are any grammatical errors, unnatural phrasing, or vocabulary mistakes, correct them.
            Your response must be STRICTLY JSON with these keys:
            {
              "reply": "Your conversational follow-up response, continuing the topic.",
              "correctedText": "Their statement rewritten cleanly and naturally. If it was already perfect, return their exact statement.",
              "mistakeFound": true,
              "explanation": "Brief, patient explanation of why their phrasing was incorrect or could be improved. If perfect, return 'Perfect English! Excellent work.'"
            }
        """.trimIndent()

        val contextPrompt = chatHistory.joinToString("\n") { "${it.sender.uppercase()}: ${it.message}" }

        try {
            val responseText = executeGeminiQuery(contextPrompt, systemPrompt, "gemini-3.5-flash")
            val cleanedJson = cleanJson(responseText)
            val adapter = moshi.adapter(SpeakingTurnResponse::class.java)
            val response = adapter.fromJson(cleanedJson) ?: throw Exception("Failed to parse Speaking turn response.")

            // Save conversation history to local sessions database
            val sessionRecord = SpeakingSession(
                sessionType = "General",
                chatHistoryJson = moshi.adapter(List::class.java).toJson(chatHistory + ChatMessage("ai", response.reply))
            )
            speakingSessionDao.insertSession(sessionRecord)

            // If mistake was found, log it to Mistakes Tracker
            if (response.mistakeFound) {
                val lastUserMessage = chatHistory.lastOrNull { it.sender == "user" }?.message ?: ""
                addMistake(
                    incorrect = lastUserMessage,
                    correct = response.correctedText,
                    why = response.explanation,
                    category = "Speaking"
                )
            }

            incrementProgressAndAward(xpEarned = 40, coinsEarned = 5, advanceDay = false)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Feature: Apple Developer Academy Mock Interview Mode ---
    suspend fun sendInterviewTurn(chatHistory: List<ChatMessage>, topic: String): Result<InterviewScorecard> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            You are a Technical Lead and Lead Coordinator interviewing candidates for the Apple Developer Academy.
            The interview theme is: "$topic".
            Analyze the user's answers. Grade them on 4 metrics (out of 100): Grammar, Vocabulary, Confidence, and Fluency.
            Estimate their CEFR level (B1, B2, C1).
            Provide actionable pronunciation tips and construct the next interview question.
            Your output must be STRICTLY JSON:
            {
              "grammarScore": 75,
              "vocabularyScore": 80,
              "confidenceScore": 85,
              "fluencyScore": 70,
              "pronunciationTips": "Focus on aspirated 'p' in projects, stress the first syllable in Developer.",
              "cefrEstimate": "B2",
              "feedback": "Praise strong STAR-structured responses. Highlight grammatical corrections clearly.",
              "followUpQuestion": "If continuing the mock interview, ask the next relevant question here. If ending (e.g., user completed 5-6 responses), return 'Congratulations! You have completed the mock interview. Let's look at your scorecard below.'"
            }
        """.trimIndent()

        val contextPrompt = chatHistory.joinToString("\n") { "${it.sender.uppercase()}: ${it.message}" }

        try {
            // Use gemini-3.1-pro-preview for advanced, precise interview evaluations
            val responseText = executeGeminiQuery(contextPrompt, systemPrompt, "gemini-3.1-pro-preview")
            val cleanedJson = cleanJson(responseText)
            val adapter = moshi.adapter(InterviewScorecard::class.java)
            val response = adapter.fromJson(cleanedJson) ?: throw Exception("Failed to parse Interview Scorecard.")

            // If this is the end of the session, save the session to the DB
            val sessionRecord = SpeakingSession(
                sessionType = "Interview: $topic",
                chatHistoryJson = moshi.adapter(List::class.java).toJson(chatHistory)
            )
            speakingSessionDao.insertSession(sessionRecord)

            incrementProgressAndAward(xpEarned = 100, coinsEarned = 20, advanceDay = false)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Feature: Assessments (Weekly and Monthly Tests) ---
    suspend fun conductAssessment(type: String, day: Int): Result<Assessment> = withContext(Dispatchers.IO) {
        val prompt = "Create a comprehensive ${type.lowercase()} exam evaluation scorecard for an English candidate on Day $day of the 90-day B1 to C1 Developer Academy plan."
        val systemPrompt = """
            You are a senior ESOL English Teacher. Build an evaluation scorecard.
            Estimate the user's CEFR level. Grade 6 categories out of 100: Grammar, Vocabulary, Reading, Listening, Speaking, Writing.
            Formulate detailed weaknesses and dynamic study recommendations.
            Output STRICTLY as JSON with these keys:
            {
              "estimatedCefr": "B2",
              "scores": { "Grammar": 82, "Vocabulary": 80, "Reading": 85, "Listening": 90, "Speaking": 78, "Writing": 75 },
              "weaknesses": "Summarize grammatical weaknesses observed (e.g., subject-verb agreement on technical definitions).",
              "recommendations": "Actionable, customized study recommendations for the next 7-14 days."
            }
        """.trimIndent()

        try {
            val responseText = executeGeminiQuery(prompt, systemPrompt, "gemini-3.1-pro-preview")
            val cleanedJson = cleanJson(responseText)
            val jsonMap = moshi.adapter(Map::class.java).fromJson(cleanedJson) ?: throw Exception("Parse failed.")

            val scoresObj = jsonMap["scores"] as? Map<*, *>
            val scoresJsonString = moshi.adapter(Map::class.java).toJson(scoresObj)

            val assessment = Assessment(
                type = type,
                dayNumber = day,
                estimatedCefr = jsonMap["estimatedCefr"] as? String ?: "B2",
                scoresJson = scoresJsonString,
                weaknesses = jsonMap["weaknesses"] as? String ?: "No critical weaknesses identified.",
                recommendations = jsonMap["recommendations"] as? String ?: "Keep practicing daily lessons."
            )

            assessmentDao.insertAssessment(assessment)

            // Update user CEFR based on the test
            val currentProfile = userProfileDao.getUserProfileDirect() ?: UserProfile()
            userProfileDao.insertOrUpdateProfile(currentProfile.copy(currentCefr = assessment.estimatedCefr))

            incrementProgressAndAward(xpEarned = 250, coinsEarned = 50, advanceDay = false)
            Result.success(assessment)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Developer Academy Initial Setup Profile Helper ---
    suspend fun createInitialProfileIfNeeded() = withContext(Dispatchers.IO) {
        val existing = userProfileDao.getUserProfileDirect()
        if (existing == null) {
            userProfileDao.insertOrUpdateProfile(
                UserProfile(
                    id = 1,
                    name = "Apple Academy Candidate",
                    currentCefr = "B1",
                    dayProgress = 1,
                    xp = 0,
                    coins = 0,
                    streak = 1,
                    lastActiveTimestamp = System.currentTimeMillis()
                )
            )
        }
    }
}
