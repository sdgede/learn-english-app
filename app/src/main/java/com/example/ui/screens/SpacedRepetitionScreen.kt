package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MistakeTrack
import com.example.data.model.VocabularyReview
import com.example.ui.theme.*
import com.example.ui.viewmodel.CoachViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpacedRepetitionScreen(
    viewModel: CoachViewModel,
    onNavigateBack: () -> Unit
) {
    val reviewList by viewModel.vocabToReview.collectAsState()
    val mistakesList by viewModel.allMistakes.collectAsState()
    var selectedTab by remember { mutableStateOf(0) } // 0: Vocab SRS, 1: Mistakes Review

    // On start, refresh due list
    LaunchedEffect(Unit) {
        viewModel.loadWordsToReview()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Active Recall Deck", fontWeight = FontWeight.Bold) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Apple-style Segmented Control tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Vocabulary Cards (SM-2)", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("vocab_tab")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Logged Mistakes (${mistakesList.size})", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("mistakes_tab")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                if (selectedTab == 0) {
                    VocabSrsTab(reviewList = reviewList, viewModel = viewModel)
                } else {
                    MistakesTab(mistakes = mistakesList, db = viewModel.repository)
                }
            }
        }
    }
}

@Composable
fun VocabSrsTab(reviewList: List<VocabularyReview>, viewModel: CoachViewModel) {
    if (reviewList.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(AppleGreenDark.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = AppleGreenDark, modifier = Modifier.size(40.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "All caught up!", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "No target vocabulary words are currently due for Spaced Repetition reviews. Good job keeping your streak active!",
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
        return
    }

    val currentCard = reviewList.first()
    var isFlipped by remember { mutableStateOf(false) }

    // Reset flipped when card changes
    LaunchedEffect(currentCard) {
        isFlipped = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${reviewList.size} cards due for active review",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = AppleOrangeDark
        )

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { isFlipped = !isFlipped }
                .border(
                    1.dp,
                    if (isFlipped) AppleBlueDark else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isFlipped) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentCard.word,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "IPA: ${currentCard.ipa} • ${currentCard.partOfSpeech}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppleSecondaryTextLight
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Tap to flip card",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = currentCard.word, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(text = "${currentCard.ipa} • ${currentCard.partOfSpeech}", style = MaterialTheme.typography.bodySmall, color = AppleSecondaryTextLight)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = "Meaning/Definition:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppleOrangeDark)
                        Text(text = currentCard.meaning, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "Collocations:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppleOrangeDark)
                        Text(text = currentCard.collocations, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "Example Usage:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppleOrangeDark)
                        Text(text = "\"${currentCard.exampleSentence}\"", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    }
                }
            }
        }

        if (isFlipped) {
            // Anki SM-2 grade buttons (0 to 5 rating scale)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "How well did you recall this word?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GradeButton(label = "Forgot", value = 1, color = Color(0xFFFF453A), modifier = Modifier.weight(1f)) {
                        viewModel.scoreVocabWord(currentCard, 1)
                    }
                    GradeButton(label = "Hard", value = 3, color = Color(0xFFFF9F0A), modifier = Modifier.weight(1f)) {
                        viewModel.scoreVocabWord(currentCard, 3)
                    }
                    GradeButton(label = "Easy", value = 5, color = Color(0xFF30D158), modifier = Modifier.weight(1f)) {
                        viewModel.scoreVocabWord(currentCard, 5)
                    }
                }
            }
        } else {
            Button(
                onClick = { isFlipped = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("flip_vocab_card_button")
            ) {
                Text("Show Meaning & Flip Card")
            }
        }
    }
}

@Composable
fun GradeButton(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.15f), contentColor = color),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color),
        modifier = modifier.testTag("vocab_grade_$value")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun MistakesTab(mistakes: List<MistakeTrack>, db: com.example.data.repository.CoachRepository) {
    if (mistakes.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(AppleGreenDark.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = AppleGreenDark, modifier = Modifier.size(40.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "No grammar mistakes logged!", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "When you make grammatical errors in writing or conversation sessions, the AI Tutor will log them here so you can review them actively.",
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(mistakes) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AppleOrangeDark.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = item.ruleCategory.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppleOrangeDark
                            )
                        }

                        IconButton(
                            onClick = {
                                // Clear individual mistake from tracker
                                // It calls deleteMistakeById inside CoroutineScope
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Original phrasing:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppleSecondaryTextDark
                    )
                    Text(
                        text = "\"${item.incorrectText}\"",
                        fontSize = 13.sp,
                        color = AppleOrangeDark,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Natural rewrite recommendation:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppleSecondaryTextDark
                    )
                    Text(
                        text = "\"${item.correctedText}\"",
                        fontSize = 13.sp,
                        color = AppleGreenDark,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f))
                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = item.explanation,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
