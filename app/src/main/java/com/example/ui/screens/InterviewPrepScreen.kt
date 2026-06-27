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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.CoachViewModel
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterviewPrepScreen(
    viewModel: CoachViewModel,
    onNavigateBack: () -> Unit
) {
    var isInterviewStarted by remember { mutableStateOf(false) }
    val chatHistory by viewModel.interviewChatHistory.collectAsState()
    val scorecardState by viewModel.interviewScorecardState.collectAsState()
    val activeTopic by viewModel.currentInterviewTopic.collectAsState()
    var userResponseText by remember { mutableStateOf("") }

    val topics = listOf(
        "Self-Introduction & Core Background",
        "Explain Your App Projects & System Design",
        "Teamwork, Leadership & Conflict Resolution (STAR Method)",
        "Why Apple Developer Academy & Academy Culture fit",
        "Technical Competencies (Swift/Flutter/UIKit)"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Apple Academy Interview Mode", fontWeight = FontWeight.Bold) },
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
            if (!isInterviewStarted) {
                // Topic Selector Hub
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "Apple Developer Academy Mock Interview",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Practice behavioral (STAR technique), technical architecture explanations, leadership style, and team coordination scenarios. Receive structured scorecards on submission.",
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Select Interview Theme Focus:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    items(topics) { topic ->
                        val isSelected = activeTopic == topic
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.startMockInterview(topic) }
                                .testTag("select_topic_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = topic,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Prep target scenarios",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                        )
                                    }
                                }

                                RadioButton(
                                    selected = isSelected,
                                    onClick = { viewModel.startMockInterview(topic) }
                                )
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                viewModel.startMockInterview(activeTopic)
                                isInterviewStarted = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("launch_interview_button")
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Launch Mock Interview Session", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Mock Interview FaceTime Simulator Workspace
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Apple FaceTime-like video frame representation
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF1E1E24),
                                        Color(0xFF111115)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideoCall,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Apple Academy Board Coordinator",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Active Call Session • Simulated Face-to-Face Mode",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Active prompt message from AI Coordinator
                    val lastAiMessage = chatHistory.lastOrNull { it.sender == "ai" }?.message ?: ""
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "COORDINATOR QUESTION:",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lastAiMessage,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Scorecard overlay display if finished or Success state
                    when (val state = scorecardState) {
                        is UiState.Success -> {
                            val scorecard = state.data
                            if (scorecard.followUpQuestion == null || scorecard.followUpQuestion.contains("scorecard") || scorecard.followUpQuestion.contains("Congratulations")) {
                                // Full Scorecard View
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    item {
                                        AppleScorecardWidget(scorecard = scorecard, onDone = {
                                            isInterviewStarted = false
                                        })
                                    }
                                }
                            } else {
                                // Mid-interview active state
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = userResponseText,
                                        onValueChange = { userResponseText = it },
                                        placeholder = { Text("Answer the coordinator's question using STAR technique...") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .testTag("interview_text_input"),
                                        shape = RoundedCornerShape(16.dp)
                                    )

                                    Button(
                                        onClick = {
                                            if (userResponseText.isNotBlank()) {
                                                viewModel.sendInterviewAnswer(userResponseText)
                                                userResponseText = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("submit_interview_answer")
                                    ) {
                                        Icon(imageVector = Icons.Default.Send, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Submit Response Answer", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Analyzing phonetic rhythm, grammar vectors, and CEFR indicators...")
                            }
                        }
                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = AppleOrangeDark)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = state.message, color = AppleOrangeDark, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { viewModel.sendInterviewAnswer(userResponseText) }) {
                                    Text("Retry Connection")
                                }
                            }
                        }
                        is UiState.Idle -> {
                            // First answer setup
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = userResponseText,
                                    onValueChange = { userResponseText = it },
                                    placeholder = { Text("Answer the coordinator's question using STAR technique (Situation, Task, Action, Result)...") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .testTag("interview_text_input"),
                                    shape = RoundedCornerShape(16.dp)
                                )

                                Button(
                                    onClick = {
                                        if (userResponseText.isNotBlank()) {
                                            viewModel.sendInterviewAnswer(userResponseText)
                                            userResponseText = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("submit_interview_answer")
                                ) {
                                    Icon(imageVector = Icons.Default.Send, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Submit Response Answer", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppleScorecardWidget(
    scorecard: InterviewScorecard,
    onDone: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            // Header CEFR Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "INTERVIEW RESULTS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(text = "Apple Academy Scorecard", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppleGreenDark)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = scorecard.cefrEstimate,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(16.dp))

            // Progress dials row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricScoreRing(score = scorecard.grammarScore, label = "Grammar", color = AppleBlueDark, modifier = Modifier.weight(1f))
                MetricScoreRing(score = scorecard.vocabularyScore, label = "Vocabulary", color = AppleGreenDark, modifier = Modifier.weight(1f))
                MetricScoreRing(score = scorecard.confidenceScore, label = "Confidence", color = AppleOrangeDark, modifier = Modifier.weight(1f))
                MetricScoreRing(score = scorecard.fluencyScore, label = "Fluency", color = Color(0xFFFFCC00), modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Pronunciation tips
            Text(text = "Coach Pronunciation Tips:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = AppleOrangeDark)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = scorecard.pronunciationTips, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))

            Spacer(modifier = Modifier.height(16.dp))

            // Comprehensive Feedback
            Text(text = "Executive Interview Evaluation:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = scorecard.feedback, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onDone,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("done_scorecard_button")
            ) {
                Text("Close & Back to Menu")
            }
        }
    }
}
