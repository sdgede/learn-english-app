package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.repository.CoachRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CoachViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = CoachRepository(db)

    // --- Core Database Flows ---
    val userProfile: StateFlow<UserProfile?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allLessons: StateFlow<List<DailyLesson>> = repository.allLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVocabulary: StateFlow<List<VocabularyReview>> = repository.allVocabulary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMistakes: StateFlow<List<MistakeTrack>> = repository.allMistakes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWritingFeedback: StateFlow<List<WritingFeedback>> = repository.allWritingFeedback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAssessments: StateFlow<List<Assessment>> = repository.allAssessments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Screen States ---

    // 1. Daily Lesson Screen State
    private val _lessonState = MutableStateFlow<UiState<DailyLesson>>(UiState.Idle)
    val lessonState: StateFlow<UiState<DailyLesson>> = _lessonState.asStateFlow()

    private val _currentLessonStep = MutableStateFlow(0) // 0 to 9 index (Grammar -> Reflection)
    val currentLessonStep: StateFlow<Int> = _currentLessonStep.asStateFlow()

    // 2. Speaking Coach Screen State
    private val _speakingChatHistory = MutableStateFlow<List<ChatMessage>>(emptyList())
    val speakingChatHistory: StateFlow<List<ChatMessage>> = _speakingChatHistory.asStateFlow()

    private val _speakingResponseState = MutableStateFlow<UiState<SpeakingTurnResponse>>(UiState.Idle)
    val speakingResponseState: StateFlow<UiState<SpeakingTurnResponse>> = _speakingResponseState.asStateFlow()

    // 3. Interview Prep Simulator State
    private val _interviewChatHistory = MutableStateFlow<List<ChatMessage>>(emptyList())
    val interviewChatHistory: StateFlow<List<ChatMessage>> = _interviewChatHistory.asStateFlow()

    private val _interviewScorecardState = MutableStateFlow<UiState<InterviewScorecard>>(UiState.Idle)
    val interviewScorecardState: StateFlow<UiState<InterviewScorecard>> = _interviewScorecardState.asStateFlow()

    private val _currentInterviewTopic = MutableStateFlow("Self-Introduction & Core Background")
    val currentInterviewTopic: StateFlow<String> = _currentInterviewTopic.asStateFlow()

    // 4. Spaced Repetition SRS Vocab Review State
    private val _vocabToReview = MutableStateFlow<List<VocabularyReview>>(emptyList())
    val vocabToReview: StateFlow<List<VocabularyReview>> = _vocabToReview.asStateFlow()

    // 5. General Essay Writing State
    private val _essayEvaluationState = MutableStateFlow<UiState<WritingEvaluation>>(UiState.Idle)
    val essayEvaluationState: StateFlow<UiState<WritingEvaluation>> = _essayEvaluationState.asStateFlow()

    // 6. Test Evaluation State
    private val _testEvaluationState = MutableStateFlow<UiState<Assessment>>(UiState.Idle)
    val testEvaluationState: StateFlow<UiState<Assessment>> = _testEvaluationState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.createInitialProfileIfNeeded()
            loadWordsToReview()
        }
    }

    // --- Action Methods ---

    // 1. Daily Lesson Commands
    fun loadDailyLesson(day: Int) {
        viewModelScope.launch {
            _lessonState.value = UiState.Loading
            repository.generateAndSaveDailyLesson(day)
                .onSuccess { _lessonState.value = UiState.Success(it) }
                .onFailure { _lessonState.value = UiState.Error(it.localizedMessage ?: "Unknown network error.") }
        }
    }

    fun setLessonStep(step: Int) {
        _currentLessonStep.value = step.coerceIn(0, 9)
    }

    fun completeDailyLesson(day: Int) {
        viewModelScope.launch {
            repository.markLessonCompleted(day)
            loadWordsToReview()
        }
    }

    // 2. General Speaking Chat Actions
    fun initSpeakingSession() {
        _speakingChatHistory.value = listOf(
            ChatMessage("ai", "Hello! I am your Apple Academy English coach. What tech stack are you currently exploring, and what are you working on today?")
        )
        _speakingResponseState.value = UiState.Idle
    }

    fun sendSpeakingMessage(text: String) {
        if (text.isBlank()) return
        val updatedHistory = _speakingChatHistory.value + ChatMessage("user", text)
        _speakingChatHistory.value = updatedHistory
        _speakingResponseState.value = UiState.Loading

        viewModelScope.launch {
            val currentCefr = userProfile.value?.currentCefr ?: "B1"
            repository.sendSpeakingTurn(updatedHistory, currentCefr)
                .onSuccess { response ->
                    _speakingResponseState.value = UiState.Success(response)
                    _speakingChatHistory.value = _speakingChatHistory.value + ChatMessage("ai", response.reply)
                }
                .onFailure {
                    _speakingResponseState.value = UiState.Error(it.localizedMessage ?: "API Error. Check keys.")
                }
        }
    }

    // 3. Interview Session Commands
    fun startMockInterview(topic: String) {
        _currentInterviewTopic.value = topic
        _interviewChatHistory.value = listOf(
            ChatMessage("ai", "Welcome to the Apple Developer Academy Mock Interview. Let's start with: 'Tell me about yourself. What inspired you to pursue software engineering and iOS development?'")
        )
        _interviewScorecardState.value = UiState.Idle
    }

    fun sendInterviewAnswer(text: String) {
        if (text.isBlank()) return
        val updatedHistory = _interviewChatHistory.value + ChatMessage("user", text)
        _interviewChatHistory.value = updatedHistory
        _interviewScorecardState.value = UiState.Loading

        viewModelScope.launch {
            repository.sendInterviewTurn(updatedHistory, _currentInterviewTopic.value)
                .onSuccess { response ->
                    _interviewScorecardState.value = UiState.Success(response)
                    if (response.followUpQuestion != null && !response.followUpQuestion.contains("scorecard")) {
                        _interviewChatHistory.value = _interviewChatHistory.value + ChatMessage("ai", response.followUpQuestion)
                    }
                }
                .onFailure {
                    _interviewScorecardState.value = UiState.Error(it.localizedMessage ?: "API Error. Check keys.")
                }
        }
    }

    // 4. Vocab Anki/SM2 Spaced Repetition Commands
    fun loadWordsToReview() {
        viewModelScope.launch {
            repository.getWordsToReview(System.currentTimeMillis()).collectLatest {
                _vocabToReview.value = it
            }
        }
    }

    fun scoreVocabWord(word: VocabularyReview, rating: Int) {
        viewModelScope.launch {
            repository.gradeVocabularyWord(word, rating)
            loadWordsToReview()
        }
    }

    // 5. Essay Evaluation Commands
    fun evaluateWritingSubmission(prompt: String, text: String) {
        if (text.isBlank()) return
        _essayEvaluationState.value = UiState.Loading
        viewModelScope.launch {
            repository.evaluateEssay(prompt, text)
                .onSuccess { _essayEvaluationState.value = UiState.Success(it) }
                .onFailure { _essayEvaluationState.value = UiState.Error(it.localizedMessage ?: "API Error. Check keys.") }
        }
    }

    fun clearWritingState() {
        _essayEvaluationState.value = UiState.Idle
    }

    // 6. Conduct Weekly or Monthly Exam Assessment
    fun conductEvaluation(type: String, day: Int) {
        _testEvaluationState.value = UiState.Loading
        viewModelScope.launch {
            repository.conductAssessment(type, day)
                .onSuccess { _testEvaluationState.value = UiState.Success(it) }
                .onFailure { _testEvaluationState.value = UiState.Error(it.localizedMessage ?: "API Error. Check keys.") }
        }
    }

    fun clearTestState() {
        _testEvaluationState.value = UiState.Idle
    }

    // --- Admin Panel Tweak Helpers ---
    fun resetProgressSimulated() {
        viewModelScope.launch {
            val initial = UserProfile(
                id = 1,
                name = "Apple Academy Candidate",
                currentCefr = "B1",
                dayProgress = 1,
                xp = 0,
                coins = 0,
                streak = 3,
                lastActiveTimestamp = System.currentTimeMillis()
            )
            db.userProfileDao().insertOrUpdateProfile(initial)
        }
    }

    fun advanceDaySimulated() {
        viewModelScope.launch {
            val profile = db.userProfileDao().getUserProfileDirect() ?: UserProfile()
            val updated = profile.copy(
                dayProgress = (profile.dayProgress + 1).coerceAtMost(90),
                xp = profile.xp + 100,
                coins = profile.coins + 20
            )
            db.userProfileDao().insertOrUpdateProfile(updated)
        }
    }

    fun updateCefrSimulated(cefr: String) {
        viewModelScope.launch {
            val profile = db.userProfileDao().getUserProfileDirect() ?: UserProfile()
            db.userProfileDao().insertOrUpdateProfile(profile.copy(currentCefr = cefr))
        }
    }
}
