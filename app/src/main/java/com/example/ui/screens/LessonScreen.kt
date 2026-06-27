package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.CoachViewModel
import com.example.ui.viewmodel.UiState
import com.squareup.moshi.Moshi
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(
    dayNumber: Int,
    viewModel: CoachViewModel,
    onNavigateBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val lessonState by viewModel.lessonState.collectAsState()
    val activeStep by viewModel.currentLessonStep.collectAsState()

    // Load lesson on entry
    LaunchedEffect(dayNumber) {
        viewModel.loadDailyLesson(dayNumber)
        viewModel.setLessonStep(0)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Day $dayNumber Training", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = lessonState) {
                is UiState.Idle, is UiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Generating Day $dayNumber Personalized Coach Lesson...",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Curating grammar pitfalls, 15 practice items, 20 collocations, specialized reading article, and essay prompt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val lesson = state.data
                    val parser = viewModel.repository.allLessons // reference to repository
                    val moshi = remember { com.example.data.remote.RetrofitClient.moshi }

                    val grammarQuiz = remember(lesson) {
                        try {
                            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, GrammarQuestion::class.java)
                            moshi.adapter<List<GrammarQuestion>>(type).fromJson(lesson.grammarQuizJson) ?: emptyList()
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }

                    val vocabList = remember(lesson) {
                        try {
                            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, VocabularyWord::class.java)
                            moshi.adapter<List<VocabularyWord>>(type).fromJson(lesson.vocabularyJson) ?: emptyList()
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }

                    val readingQuestions = remember(lesson) {
                        try {
                            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, ReadingQuestion::class.java)
                            moshi.adapter<List<ReadingQuestion>>(type).fromJson(lesson.readingQuestionsJson) ?: emptyList()
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }

                    val listeningRec = remember(lesson) {
                        try {
                            moshi.adapter(ListeningRecommendation::class.java).fromJson(lesson.listeningJson)
                        } catch (e: Exception) {
                            null
                        }
                    }

                    val shadowingSentences = remember(lesson) {
                        try {
                            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
                            moshi.adapter<List<String>>(type).fromJson(lesson.shadowingSentencesJson) ?: emptyList()
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        // 1. Progress Step Dots
                        StepIndicator(currentStep = activeStep, totalSteps = 10)

                        // 2. Active Step Content
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (activeStep) {
                                0 -> StepGrammarExplanation(lesson.grammarExplanation)
                                1 -> StepGrammarQuiz(grammarQuiz)
                                2 -> StepVocabularyIntro(vocabList)
                                3 -> StepVocabularyFlashcards(vocabList)
                                4 -> StepReadingPassage(lesson.readingPassage, readingQuestions)
                                5 -> StepListeningRecommendation(listeningRec)
                                6 -> StepShadowingPractice(shadowingSentences)
                                7 -> StepSpeakingRoleplay(lesson.speakingRoleplayPrompt, viewModel)
                                8 -> StepWritingSubmission(lesson.writingPrompt, viewModel)
                                9 -> StepLessonReflection(
                                    day = dayNumber,
                                    vocabCount = vocabList.size,
                                    onComplete = {
                                        viewModel.completeDailyLesson(dayNumber)
                                        onNavigateBack()
                                    }
                                )
                            }
                        }

                        // 3. Bottom Actions Panel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { viewModel.setLessonStep(activeStep - 1) },
                                enabled = activeStep > 0
                            ) {
                                Text("Back")
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${activeStep + 1} / 10",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            }

                            Button(
                                onClick = { viewModel.setLessonStep(activeStep + 1) },
                                enabled = activeStep < 9,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Next")
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = AppleOrangeDark, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = "An Error Occurred", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = state.message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { viewModel.loadDailyLesson(dayNumber) }) {
                            Text("Retry Generation")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StepIndicator(currentStep: Int, totalSteps: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(totalSteps) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            index == currentStep -> MaterialTheme.colorScheme.primary
                            index < currentStep -> AppleGreenDark
                            else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)
                        }
                    )
            )
        }
    }
}

// --- Steps Subcompositions ---

@Composable
fun StepGrammarExplanation(explanation: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = AppleBlueDark)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "1. Advanced Grammar Concept", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = explanation,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun StepGrammarQuiz(questions: List<GrammarQuestion>) {
    var activeIdx by remember { mutableStateOf(0) }
    var selectedAnswers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var score by remember { mutableStateOf(0) }

    if (questions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No grammar questions found.")
        }
        return
    }

    val currentQ = questions.getOrNull(activeIdx) ?: questions.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Grammar Exercise (Item ${activeIdx + 1} of ${questions.size})",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Score: $score / ${questions.size}",
                fontWeight = FontWeight.Bold,
                color = AppleGreenDark,
                style = MaterialTheme.typography.titleMedium
            )
        }

        LinearProgressIndicator(
            progress = { (activeIdx + 1).toFloat() / questions.size },
            modifier = Modifier.fillMaxWidth()
        )

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = currentQ.question,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(16.dp))

                currentQ.options.forEachIndexed { index, option ->
                    val isSelected = selectedAnswers[activeIdx] == index
                    val hasAnswered = selectedAnswers.containsKey(activeIdx)
                    val isCorrectChoice = index == currentQ.correctAnswerIndex

                    val itemColor = when {
                        hasAnswered && isCorrectChoice -> AppleGreenDark.copy(alpha = 0.15f)
                        isSelected && !isCorrectChoice -> AppleOrangeDark.copy(alpha = 0.15f)
                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.background
                    }

                    val borderColor = when {
                        hasAnswered && isCorrectChoice -> AppleGreenDark
                        isSelected && !isCorrectChoice -> AppleOrangeDark
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(itemColor)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable(enabled = !hasAnswered) {
                                selectedAnswers = selectedAnswers + (activeIdx to index)
                                if (index == currentQ.correctAnswerIndex) {
                                    score += 1
                                }
                            }
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ('A' + index).toString(),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = option, fontSize = 14.sp)
                        }
                    }
                }

                if (selectedAnswers.containsKey(activeIdx)) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Explanation:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentQ.explanation,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = { activeIdx -= 1 },
                enabled = activeIdx > 0,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Prev Item")
            }

            Button(
                onClick = { activeIdx += 1 },
                enabled = activeIdx < questions.size - 1,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Next Item")
            }
        }
    }
}

@Composable
fun StepVocabularyIntro(vocabList: List<VocabularyWord>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "3. Target Vocabulary Words",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(vocabList) { item ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = item.word, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = item.ipa, style = MaterialTheme.typography.bodySmall, color = AppleSecondaryTextLight)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(text = item.partOfSpeech, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = item.meaning, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Collocations: ${item.collocations}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppleOrangeDark
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StepVocabularyFlashcards(vocabList: List<VocabularyWord>) {
    if (vocabList.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { vocabList.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "4. Active Recall Quiz Deck",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        ) { page ->
            val item = vocabList[page]
            var showDetail by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showDetail = !showDetail }
                    .border(
                        1.dp,
                        if (showDetail) AppleBlueDark else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!showDetail) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = item.word, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Tap to flip card", style = MaterialTheme.typography.bodySmall, color = AppleSecondaryTextLight)
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = item.word, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text(text = "IPA: ${item.ipa} • ${item.partOfSpeech}", style = MaterialTheme.typography.bodySmall, color = AppleSecondaryTextLight)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(text = "Definition:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppleOrangeDark)
                            Text(text = item.meaning, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Example Sentence:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppleOrangeDark)
                            Text(text = "\"${item.exampleSentence}\"", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Synonym:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = AppleSecondaryTextLight)
                                    Text(text = item.synonym, fontSize = 12.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Antonym:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = AppleSecondaryTextLight)
                                    Text(text = item.antonym, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Card ${pagerState.currentPage + 1} of ${vocabList.size} • Swipe horizontally to navigate",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun StepReadingPassage(passage: String, questions: List<ReadingQuestion>) {
    var score by remember { mutableStateOf(0) }
    var selectedAnswers by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "5. Tech Reading & Comprehension",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = passage,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                )
            }
        }

        Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))

        Text(
            text = "Practice Comprehension Questions",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )

        questions.forEachIndexed { qIdx, item ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "${qIdx + 1}. ${item.question}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    item.options.forEachIndexed { oIdx, option ->
                        val isSelected = selectedAnswers[qIdx] == oIdx
                        val hasAnswered = selectedAnswers.containsKey(qIdx)
                        val isCorrect = oIdx == item.correctAnswerIndex

                        val itemColor = when {
                            hasAnswered && isCorrect -> AppleGreenDark.copy(alpha = 0.12f)
                            isSelected && !isCorrect -> AppleOrangeDark.copy(alpha = 0.12f)
                            else -> MaterialTheme.colorScheme.background
                        }

                        val borderColor = when {
                            hasAnswered && isCorrect -> AppleGreenDark
                            isSelected && !isCorrect -> AppleOrangeDark
                            else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(itemColor)
                                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                .clickable(enabled = !hasAnswered) {
                                    selectedAnswers = selectedAnswers + (qIdx to oIdx)
                                    if (oIdx == item.correctAnswerIndex) {
                                        score += 1
                                    }
                                }
                                .padding(12.dp)
                        ) {
                            Text(text = option, fontSize = 13.sp)
                        }
                    }

                    if (selectedAnswers.containsKey(qIdx)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Explanation: ${item.explanation}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StepListeningRecommendation(rec: ListeningRecommendation?) {
    if (rec == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No listening recommendation curations for this day.")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "6. Listening & Contextualizing",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AppleOrangeDark.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.MusicVideo, contentDescription = null, tint = AppleOrangeDark, modifier = Modifier.size(32.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = rec.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Target Duration: ${rec.duration} • CEFR B2 Difficulty", style = MaterialTheme.typography.bodySmall, color = AppleSecondaryTextLight)

                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "Learning Objective:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppleBlueDark)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = rec.objective, textAlign = TextAlign.Center, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { /* Simulated link click */ },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open Curated Link")
                }
            }
        }
    }
}

@Composable
fun StepShadowingPractice(sentences: List<String>) {
    var activeSentenceIdx by remember { mutableStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var scoreResult by remember { mutableStateOf<Int?>(null) }

    if (sentences.isEmpty()) return
    val text = sentences[activeSentenceIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "7. Shadowing & Accent Calibration",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Text(
            text = "Sentence ${activeSentenceIdx + 1} of ${sentences.size}",
            style = MaterialTheme.typography.bodySmall,
            color = AppleSecondaryTextLight
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\"$text\"",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Waveform / Score simulation
        AnimatedVisibility(visible = isRecording) {
            Row(
                modifier = Modifier.padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(8) { index ->
                    val heights = listOf(24.dp, 12.dp, 36.dp, 18.dp, 44.dp, 14.dp, 28.dp, 10.dp)
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(heights[index])
                            .clip(CircleShape)
                            .background(AppleBlueDark)
                    )
                }
            }
        }

        scoreResult?.let { score ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppleGreenDark.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Pronunciation Alignment: $score% (Excellent!)",
                    fontWeight = FontWeight.Bold,
                    color = AppleGreenDark,
                    fontSize = 13.sp
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Listen
            IconButton(
                onClick = { /* Simulates TTS speaking */ },
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) {
                Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Listen to Model", tint = MaterialTheme.colorScheme.primary)
            }

            // Record button
            IconButton(
                onClick = {
                    if (isRecording) {
                        isRecording = false
                        scoreResult = (85..98).random()
                    } else {
                        isRecording = true
                        scoreResult = null
                    }
                },
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) AppleOrangeDark else AppleGreenDark)
                    .testTag("mic_shadowing_button")
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isRecording) "Stop" else "Record",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // Next sentence
            IconButton(
                onClick = {
                    activeSentenceIdx = (activeSentenceIdx + 1) % sentences.size
                    scoreResult = null
                },
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
            ) {
                Icon(imageVector = Icons.Default.SkipNext, contentDescription = "Next Sentence")
            }
        }
    }
}

@Composable
fun StepSpeakingRoleplay(prompt: String, viewModel: CoachViewModel) {
    val chatHistory by viewModel.speakingChatHistory.collectAsState()
    val responseState by viewModel.speakingResponseState.collectAsState()
    var inputMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (chatHistory.isEmpty()) {
            viewModel.initSpeakingSession()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "8. Interactive speaking Roleplay",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AppleBlueDark.copy(alpha = 0.08f))
                .padding(12.dp)
        ) {
            Text(
                text = "Challenge: $prompt",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = AppleBlueDark
            )
        }

        // Chat terminal
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chatHistory) { msg ->
                        val isUser = msg.sender == "user"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 4.dp,
                                            bottomEnd = if (isUser) 4.dp else 16.dp
                                        )
                                    )
                                    .background(
                                        if (isUser) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .widthIn(max = 240.dp)
                            ) {
                                Text(
                                    text = msg.message,
                                    fontSize = 13.sp,
                                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }

                if (responseState is UiState.Loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                // Chat Input box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = inputMessage,
                        onValueChange = { inputMessage = it },
                        placeholder = { Text("Speak first here...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_text_field"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        singleLine = true
                    )

                    IconButton(
                        onClick = {
                            if (inputMessage.isNotBlank()) {
                                viewModel.sendSpeakingMessage(inputMessage)
                                inputMessage = ""
                            }
                        },
                        modifier = Modifier.testTag("send_chat_button")
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun StepWritingSubmission(prompt: String, viewModel: CoachViewModel) {
    var textEssay by remember { mutableStateOf("") }
    val evaluationState by viewModel.essayEvaluationState.collectAsState()

    DisposableEffect(Unit) {
        onDispose { viewModel.clearWritingState() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "9. Guided Essay Writing Practice",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppleOrangeDark.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Writing Objective • 150 Words Required", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AppleOrangeDark)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = prompt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        when (val state = evaluationState) {
            is UiState.Idle -> {
                OutlinedTextField(
                    value = textEssay,
                    onValueChange = { textEssay = it },
                    placeholder = { Text("Type your essay here... AI Coach will correct grammar, vocabulary choice, and idiomatic expression.") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .testTag("essay_text_area"),
                    shape = RoundedCornerShape(16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Words count: ${textEssay.split("\\s+".toRegex()).filter { it.isNotBlank() }.size}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )

                    Button(
                        onClick = { viewModel.evaluateWritingSubmission(prompt, textEssay) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("submit_essay_button")
                    ) {
                        Icon(imageVector = Icons.Default.Spellcheck, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Get Coach Analysis")
                    }
                }
            }
            is UiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Analyzing Writing Grammar, Vocabulary & Style...")
                }
            }
            is UiState.Success -> {
                val eval = state.data
                WritingFeedbackBoard(evaluation = eval, onReset = { viewModel.clearWritingState() })
            }
            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = AppleOrangeDark)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = state.message, color = AppleOrangeDark, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.evaluateWritingSubmission(prompt, textEssay) }) {
                        Text("Retry")
                    }
                }
            }
        }
    }
}

@Composable
fun WritingFeedbackBoard(evaluation: WritingEvaluation, onReset: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricScoreRing(score = evaluation.grammarScore, label = "Grammar", color = AppleBlueDark, modifier = Modifier.weight(1f))
            MetricScoreRing(score = evaluation.vocabularyScore, label = "Vocab", color = AppleGreenDark, modifier = Modifier.weight(1f))
            MetricScoreRing(score = evaluation.naturalnessScore, label = "Style", color = AppleOrangeDark, modifier = Modifier.weight(1f))
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Coached Natural Rewrite:", fontWeight = FontWeight.Bold, color = AppleBlueDark, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = evaluation.correctedText, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }

        if (evaluation.mistakes.isNotEmpty()) {
            Text(text = "Spotted Mistakes Detail:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            evaluation.mistakes.forEach { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AppleOrangeDark.copy(alpha = 0.05f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Spotted phrase: ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppleSecondaryTextLight)
                            Text(text = item.incorrectText, fontSize = 12.sp, style = MaterialTheme.typography.bodyMedium.copy(color = AppleOrangeDark))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(text = "Suggestion: ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppleSecondaryTextLight)
                            Text(text = item.correctedText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppleGreenDark)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = item.explanation, fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    }
                }
            }
        }

        Button(
            onClick = onReset,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Rewrite Essay")
        }
    }
}

@Composable
fun MetricScoreRing(score: Int, label: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                CircularProgressIndicator(
                    progress = { score / 100f },
                    color = color,
                    trackColor = color.copy(alpha = 0.15f),
                    strokeWidth = 4.dp
                )
                Text(text = "$score", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppleSecondaryTextLight)
        }
    }
}

@Composable
fun StepLessonReflection(
    day: Int,
    vocabCount: Int,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(AppleGreenDark.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = AppleGreenDark, modifier = Modifier.size(44.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(text = "10. Self-Reflection & Achievements", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Today you learned $vocabCount vocabulary terms and calibrated intermediate grammar parameters. Reflection anchors learning.",
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Daily checklist anchor:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                ReflectionRow(text = "I completed grammar training exercises")
                ReflectionRow(text = "I practiced shadowing pronunciation models")
                ReflectionRow(text = "I submitted essay for AI teacher correction")
                ReflectionRow(text = "I engaged in interactive coaching speaking turns")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onComplete,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppleGreenDark),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("complete_lesson_button")
        ) {
            Text(text = "Complete Day $day Lesson & Claim 150 XP", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ReflectionRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = AppleGreenDark, modifier = Modifier.size(16.dp))
        Text(text = text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))
    }
}
