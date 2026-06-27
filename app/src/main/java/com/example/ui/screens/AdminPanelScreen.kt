package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import com.example.ui.viewmodel.CoachViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: CoachViewModel,
    onNavigateBack: () -> Unit
) {
    val profile by viewModel.userProfile.collectAsState()
    val allLessons by viewModel.allLessons.collectAsState()
    val vocabList by viewModel.allVocabulary.collectAsState()
    val writingFeedbacks by viewModel.allWritingFeedback.collectAsState()
    val currentProfile = profile ?: UserProfile()

    // Prompt Inspection expansion states
    var isGeneratorExpanded by remember { mutableStateOf(false) }
    var isInterviewerExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Teacher Admin Hub", fontWeight = FontWeight.Bold) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // 1. Database Row Statistics
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Equalizer, contentDescription = null, tint = AppleBlueDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "System Database Statistics", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        StatRow(label = "Cached Lessons count:", value = "${allLessons.size}")
                        StatRow(label = "Vocabulary Review index (SM-2):", value = "${vocabList.size}")
                        StatRow(label = "Completed Lessons count:", value = "${allLessons.count { it.isCompleted }}")
                        StatRow(label = "Writing Correction logs:", value = "${writingFeedbacks.size}")
                    }
                }
            }

            // 2. Simulator Quick Actions
            item {
                Text(
                    text = "Sandbox Progress Simulator",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ButtonRow(
                            icon = Icons.Default.SkipNext,
                            label = "Advance Day (+1 Day)",
                            color = AppleGreenDark,
                            onClick = { viewModel.advanceDaySimulated() }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.updateCefrSimulated("B2") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cefr_b2_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = AppleBlueDark.copy(alpha = 0.15f), contentColor = AppleBlueDark)
                            ) {
                                Text("Set Level B2", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.updateCefrSimulated("C1") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cefr_c1_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = AppleGreenDark.copy(alpha = 0.15f), contentColor = AppleGreenDark)
                            ) {
                                Text("Set Level C1", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))

                        ButtonRow(
                            icon = Icons.Default.SettingsBackupRestore,
                            label = "Reset Profile Progress",
                            color = AppleOrangeDark,
                            onClick = { viewModel.resetProgressSimulated() }
                        )
                    }
                }
            }

            // 3. AI Prompt Engineering Inspector
            item {
                Text(
                    text = "Gemini Prompt Template Audit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            item {
                PromptAccordionCard(
                    title = "Daily Curriculum Prompt Template",
                    isExpanded = isGeneratorExpanded,
                    onToggle = { isGeneratorExpanded = !isGeneratorExpanded },
                    promptText = """
                        You are an expert English Language Professor, IELTS examiner, and Technical Interview Coach.
                        Generate a complete Day {day} lesson to take a busy developer candidate from CEFR B1 to C1 in 90 days.
                        Output STRICTLY JSON schemas:
                        {
                          "topic": "Title describing the theme",
                          "grammarExplanation": "Detailed explanation of a grammatical point relevant to intermediate/advanced speaking (CEFR B2-C1)",
                          "grammarMistakes": "3 common mistakes and corrections",
                          "grammarQuiz": [ ... ],
                          "vocabulary": [ ... ],
                          "readingPassage": "...",
                          "readingQuestions": [ ... ],
                          "listeningRecommendation": { ... },
                          "shadowingSentences": [ ... ],
                          "writingPrompt": "...",
                          "speakingRoleplayPrompt": "..."
                        }
                    """.trimIndent()
                )
            }

            item {
                PromptAccordionCard(
                    title = "Mock Interview Coach Prompt Template",
                    isExpanded = isInterviewerExpanded,
                    onToggle = { isInterviewerExpanded = !isInterviewerExpanded },
                    promptText = """
                        You are a Lead Coordinator interviewing for the Apple Developer Academy.
                        Grade candidate on Grammar, Vocabulary, Confidence, Fluency (out of 100), estimate CEFR, provide pronunciation tips, and ask the next question.
                        Return STRICTLY JSON schemas:
                        {
                          "grammarScore": 75,
                          "vocabularyScore": 80,
                          "confidenceScore": 85,
                          "fluencyScore": 70,
                          "pronunciationTips": "...",
                          "cefrEstimate": "B2",
                          "feedback": "...",
                          "followUpQuestion": "..."
                        }
                    """.trimIndent()
                )
            }
        }
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun ButtonRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.12f), contentColor = color),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_${label.replace(" ", "_").lowercase()}")
    ) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun PromptAccordionCard(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    promptText: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = AppleOrangeDark)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = promptText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}
