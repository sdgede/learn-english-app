# English AI Coach — System Architecture & Design Specification

## 1. System Architecture
The English AI Coach is designed as an **offline-first, client-driven intelligent agent application** running on Android. The architecture balances real-time generative capabilities with structured local progress tracking:

```
[ User UI (Compose) ] <---> [ ViewModels (StateFlow) ]
                                   ^
                                   | (Observer Pattern)
                                   v
                        [ Repository Layer ]
                           /            \
                          v              v
               [ Local Room DB ]    [ Gemini API (Retrofit) ]
               (Offline-First Cache,   (On-demand content generation,
                Progress & Spaced      writing correction, chat,
                Repetition engine)     mock interview evaluation)
```

- **Presentation Layer**: Built completely in Jetpack Compose following Material 3 guidelines combined with Apple-inspired minimalist aesthetic.
- **Business Logic Layer**: ViewModel architecture using Kotlin Coroutines and StateFlow to maintain UI states.
- **Data Layer (Repository Pattern)**:
  - **Local Source**: SQLite database managed by Room DB. This holds user levels, streaks, vocabulary reviews (SRS), daily lessons cache, mistake tracks, exam grades, and completed evaluations.
  - **Remote Source**: Directly contacts the Google Gemini API (`gemini-3.5-flash` model as default, utilizing `gemini-3.1-pro-preview` for complex mock interviews and evaluations) to fetch interactive dialogues, grade essay writing, and generate personalized lessons.

---

## 2. Feature List
The platform includes the following major functional modules:

1. **User Dashboard (Home)**: Displays CEFR Level (B1 to C1 scale), current Day (1-90), streaks, XP, coin counter, activity checklists, and visual progress charts.
2. **Daily Lesson Generator**: Fetches a dynamic 30-minute structured lesson containing:
   - *Grammar*: Theory, typical pitfalls, examples, and a 15-question interactive quiz.
   - *Vocabulary*: 20 contextual words (meaning, IPA, POS, collocations, synonym/antonym, example sentence) and a vocabulary test.
   - *Reading & Listening*: 250-500 words tech/academy passage + questions; recommended podcast with learning objectives.
   - *Shadowing & Writing*: 10 sentences for pronunciation/speaking, and a 150-word essay writing widget with instant, multi-dimensional AI corrections.
   - *Reflection*: Interactive journaling and automated list of mistakes.
3. **AI Conversation Mode (Speaking)**: Continuous chat with an AI native speaker who actively listens, responds, corrects grammar, suggests idiomatic vocabulary, rewrites sentences naturally, and explains mistakes.
4. **Apple Developer Academy Interview Mode**: A dedicated mock simulator targeting leadership, tech stack (Swift, Flutter, UIKit), behavioral questions (STAR technique), and teamwork. Generates a multi-axis Apple-style scorecard (Grammar, Vocabulary, Confidence, Fluency, CEFR, and personalized action items).
5. **Weekly & Monthly Assessments**: Comprehensive evaluations to update CEFR estimation, highlight structural weaknesses, and adapt study schedules.
6. **Admin Dashboard (Teacher Mode)**: High-level dashboard to toggle prompt templates, audit generated JSON responses, view simulated analytics, and reset state.

---

## 3. Database ERD (SQLite/Room Adaptation)
To support offline operation and spaced repetition, the MySQL database design is mapped to Room entities:

### Entities:
1. `user_profile`:
   - `id: Int` (Primary Key, default = 1)
   - `name: String`
   - `current_cefr: String` ("B1", "B2", "C1")
   - `day_progress: Int` (1-90)
   - `xp: Int`
   - `coins: Int`
   - `streak: Int`
   - `last_active_timestamp: Long`

2. `daily_lessons`:
   - `id: Int` (Primary Key, corresponding to Day 1-90)
   - `topic: String`
   - `grammar_explanation: String`
   - `grammar_quiz_json: String` (serialized list of question objects)
   - `vocabulary_json: String` (serialized list of vocabulary objects)
   - `reading_passage: String`
   - `reading_questions_json: String`
   - `listening_json: String`
   - `shadowing_sentences_json: String`
   - `writing_prompt: String`
   - `speaking_roleplay_prompt: String`
   - `is_completed: Boolean`

3. `vocabulary_reviews` (Spaced Repetition System / Anki-style):
   - `id: Int` (Primary Key, Auto-Increment)
   - `word: String` (Unique)
   - `ipa: String`
   - `meaning: String`
   - `example_sentence: String`
   - `collocations: String`
   - `ease_factor: Double` (SM-2 algorithm)
   - `interval_days: Int`
   - `next_review_timestamp: Long`

4. `mistakes_tracker`:
   - `id: Int` (Primary Key, Auto-Increment)
   - `incorrect_text: String`
   - `corrected_text: String`
   - `explanation: String`
   - `rule_category: String` ("Grammar", "Vocabulary", "Naturalness")
   - `timestamp: Long`

5. `speaking_sessions`:
   - `id: Int` (Primary Key, Auto-Increment)
   - `session_type: String` ("General", "Interview")
   - `chat_history_json: String` (serialized message log)
   - `timestamp: Long`

6. `writing_feedbacks`:
   - `id: Int` (Primary Key, Auto-Increment)
   - `prompt: String`
   - `user_essay: String`
   - `corrected_text: String`
   - `grammar_score: Int`
   - `vocabulary_score: Int`
   - `naturalness_score: Int`
   - `detailed_feedback_json: String`
   - `timestamp: Long`

7. `assessments`:
   - `id: Int` (Primary Key, Auto-Increment)
   - `type: String` ("WEEKLY", "MONTHLY")
   - `day_number: Int`
   - `estimated_cefr: String`
   - `scores_json: String` (Grammar, Vocab, Reading, Listening, Speaking, Writing)
   - `weaknesses: String`
   - `recommendations: String`
   - `timestamp: Long`

---

## 4. API Design (Direct Gemini REST Integration)
The app uses Retrofit to send JSON requests directly to the Gemini API (`gemini-3.5-flash` or `gemini-3.1-pro-preview` based on complexity):

- **Endpoint**: `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={GEMINI_API_KEY}`
- **Headers**: `Content-Type: application/json`
- **Request Payload Structure**:
  ```json
  {
    "contents": [
      { "parts": [{ "text": "Prompt content" }] }
    ],
    "generationConfig": {
      "responseMimeType": "application/json",
      "temperature": 0.4
    },
    "systemInstruction": {
      "parts": [{ "text": "You are a professional CEFR English coach..." }]
    }
  }
  ```

---

## 5. Prompt Engineering
The system utilizes robust structured prompt models:
1. **System Persona Constancy**: Injected as `systemInstruction` to freeze the LLM as an expert, patient IELTS/CEFR English Teacher and Tech Recruitment Coordinator.
2. **Strict JSON Schema Enforcement**: Prompts contain clear directives requiring standard keys and structures. Double curly braces are escaped or managed to prevent JSON parsing errors.
3. **Zero-Shot Dynamic Contextualization**: When initiating a lesson, we inject the user's current day, weak categories, and desired interview focus (Apple Developer Academy).

---

## 6. Folder Structure
The Kotlin code structure within the Android package:
```
com.example/
│
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt
│   │   ├── UserProfileDao.kt
│   │   ├── DailyLessonDao.kt
│   │   ├── VocabularyReviewDao.kt
│   │   ├── MistakesDao.kt
│   │   ├── SpeakingSessionDao.kt
│   │   ├── WritingFeedbackDao.kt
│   │   └── AssessmentDao.kt
│   │
│   ├── model/
│   │   ├── DatabaseEntities.kt
│   │   └── NetworkModels.kt
│   │
│   ├── remote/
│   │   ├── GeminiApiService.kt
│   │   └── RetrofitClient.kt
│   │
│   └── repository/
│       └── CoachRepository.kt
│
├── ui/
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   │
│   ├── viewmodel/
│   │   └── CoachViewModel.kt
│   │
│   └── screens/
│       ├── HomeScreen.kt
│       ├── LessonScreen.kt
│       ├── SpeakingCoachScreen.kt
│       ├── InterviewPrepScreen.kt
│       ├── SpacedRepetitionScreen.kt
│       └── AdminPanelScreen.kt
│
└── MainActivity.kt
```

---

## 7. UI Wireframes
- **Light/Dark Contrast Palette**: High-contrast, clean Apple aesthetic using charcoal slate, space grey, accent blue (`#0A84FF`), and success emerald (`#30D158`).
- **Home Dashboard**: Modern rounded cards with interactive touch ripples, ring chart showing 90-day progress, active streak fire icon, dynamic list of 10-step daily activities, and quick review deck button.
- **Dynamic Lesson Tabbed View**: Smooth scrolling Compose view that takes the user through steps (Grammar -> Vocab Cards -> Quiz -> Text Reading -> Writing Editor -> Chat Roleplay).
- **Mock Interview Simulator**: Dark screen mimicking a real FaceTime call, featuring real-time waveforms, continuous correction overlay cards, and an "End Session" button leading to an exquisite scorecard.

---

## 8. Development Roadmap (B1 to C1 in 90 Days)
- **Phase 1 (Days 1–30: Foundation & Grammar Tuning - Target B2)**: Transitioning passive knowledge into speaking. Eliminating common structural mistakes. Focus on simple personal presentations.
- **Phase 2 (Days 31–60: Technology & Collaboration - Target B2+/C1)**: Introducing professional vocabulary. Structuring speaking using the STAR method. Practicing real-time technical explanations (Flutter, UIKit, system workflows).
- **Phase 3 (Days 61–90: Mock Academy Interviews - Target C1)**: Advanced persuasion techniques, fast-paced behavioral questions, confidence drills, leadership case-studies, and high-level idiomatic naturalness.

---

## 9. Daily Lesson Generator Prompt
To generate the 10-step curriculum dynamically, we prompt:
> "Generate a complete B1 to C1 training lesson for Day {day_number} focusing on theme '{theme}' for Apple Developer Academy preparation. Return a strict JSON response with exact fields: topic, grammar_explanation, grammar_mistakes, grammar_quiz (15 questions with options and answer), vocabulary (20 items with word, ipa, pos, meaning, collocations, synonym, antonym, example_sentence), reading_passage (300 words), reading_questions (5 questions), listening_recommendation (title, duration, url_ref, objective), shadowing_sentences (10 items), writing_prompt, speaking_roleplay_prompt."

---

## 10. AI Prompt Templates
- **Writing Feedback**:
  > "You are an English IELTS/CEFR expert. Evaluate this written essay for the prompt: '{prompt}'. The user wrote: '{essay}'. Analyze and correct for Grammar, Vocabulary, and Naturalness. Provide: 1) corrected_text (full rewrite), 2) scores (grammar, vocab, naturalness out of 100), 3) list of mistakes (incorrect, corrected, explanation, category)."
- **Speaking Mode Response & Feedback**:
  > "You are a native English teacher and senior Apple engineer. Respond to the user's latest statement in a natural conversation. Also, parse their input and identify any grammar, vocabulary, or expression mistakes. Format your response strictly in JSON with fields: 'reply' (conversational response), 'corrected_text' (their sentence corrected naturally), 'mistake_found' (boolean), 'explanation' (why it was wrong and how to fix it)."
- **Apple Developer Academy Interviewer**:
  > "Act as a Lead Coordinator interviewing for the Apple Developer Academy. The interview theme is '{theme}'. Ask a standard behavioral or technical question. When they answer, grade them on Grammar, Vocabulary, Confidence, Fluency (out of 100), estimate their CEFR level, provide actionable pronunciation tips, and ask the next natural follow-up question."
