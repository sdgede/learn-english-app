package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import com.example.ui.viewmodel.CoachViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: CoachViewModel,
    onNavigateToLesson: (Int) -> Unit,
    onNavigateToSpeaking: () -> Unit,
    onNavigateToInterview: () -> Unit,
    onNavigateToReview: () -> Unit,
    onNavigateToAdmin: () -> Unit
) {
    val profile by viewModel.userProfile.collectAsState()
    val allLessons by viewModel.allLessons.collectAsState()
    val vocabList by viewModel.allVocabulary.collectAsState()
    val mistakesList by viewModel.allMistakes.collectAsState()
    val writingList by viewModel.allWritingFeedback.collectAsState()

    val completedCount = allLessons.count { it.isCompleted }
    val currentProfile = profile ?: UserProfile()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
        ) {
            // 1. Beautiful Custom Minimalist Header (replaces standard TopAppBar and Gradient card)
            item {
                CleanMinimalistHeader(
                    profile = currentProfile,
                    onNavigateToAdmin = onNavigateToAdmin
                )
            }

            // 2. Metrics Quick Bar - Styled as elegant white card boxes from HTML
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricBadge(
                        icon = Icons.Default.Whatshot,
                        value = "${currentProfile.streak} Days",
                        label = "Streak",
                        color = AppleOrangeDark,
                        subtitle = "Keep it up!",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        icon = Icons.Default.MonetizationOn,
                        value = "${currentProfile.coins}",
                        label = "Coins",
                        color = AppleOrangeLight,
                        subtitle = "+5 today",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        icon = Icons.Default.Star,
                        value = "${currentProfile.xp} XP",
                        label = "Experience",
                        color = AppleBlueLight,
                        subtitle = "+150 XP today",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Spaced Repetition SRS deck card
            item {
                val reviewCount = vocabList.count { it.nextReviewTimestamp <= System.currentTimeMillis() }
                SRSReviewCard(
                    reviewCount = reviewCount,
                    vocabCount = vocabList.size,
                    mistakeCount = mistakesList.size,
                    onNavigateToReview = onNavigateToReview
                )
            }

            // 4. Primary Training Section
            item {
                Text(
                    text = "Core Learning Modules",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // Day Lesson Card (Styled exactly like the HTML "Primary Action: Daily Lesson")
            item {
                LessonModuleCard(
                    dayNumber = currentProfile.dayProgress,
                    topic = viewModel.repository.getThemeForDay(currentProfile.dayProgress),
                    cefr = currentProfile.currentCefr,
                    isCompleted = allLessons.any { it.id == currentProfile.dayProgress && it.isCompleted },
                    onStart = { onNavigateToLesson(currentProfile.dayProgress) }
                )
            }

            // 5. Special Speaking & Interview Coach Modes (Styled as beautiful asymmetrical cards)
            item {
                Text(
                    text = "Interactive AI Coaches",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CoachModeCard(
                        title = "AI Conversation",
                        description = "Talk naturally with English coach",
                        icon = Icons.Default.Chat,
                        color = AppleBlueLight,
                        isDarkAccent = false,
                        modifier = Modifier.weight(1.5f),
                        onClick = onNavigateToSpeaking
                    )
                    CoachModeCard(
                        title = "Apple Interview",
                        description = "Prep mock Apple Developer academy focus",
                        icon = Icons.Default.School,
                        color = AppleGreenDark,
                        isDarkAccent = true,
                        modifier = Modifier.weight(1.6f),
                        onClick = onNavigateToInterview
                    )
                }
            }

            // 6. Progress and History Statistics
            item {
                StatsInsightCard(
                    lessonsCompleted = completedCount,
                    vocabularySize = vocabList.size,
                    essaysWritten = writingList.size,
                    mistakesSaved = mistakesList.size
                )
            }
        }
    }
}

@Composable
fun CleanMinimalistHeader(
    profile: UserProfile,
    onNavigateToAdmin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(
                text = "DAY ${profile.dayProgress} OF 90",
                color = AppleSecondaryTextLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "English AI Coach",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onNavigateToAdmin,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF2F2F7))
                    .testTag("admin_panel_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Admin Controls",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2563EB))
            ) {
                Text(
                    text = profile.currentCefr,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
fun MetricBadge(
    icon: ImageVector,
    value: String,
    label: String,
    color: Color,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
        modifier = modifier.height(115.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = AppleSecondaryTextLight
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = color,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column {
                Text(
                    text = value,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (subtitle.startsWith("+") || subtitle.contains("Up")) AppleBlueLight else AppleOrangeDark
                )
            }
        }
    }
}

@Composable
fun SRSReviewCard(
    reviewCount: Int,
    vocabCount: Int,
    mistakeCount: Int,
    onNavigateToReview: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onNavigateToReview)
            .testTag("srs_review_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Book,
                        contentDescription = "Vocab Cards",
                        tint = Color(0xFF2563EB)
                    )
                }
                Column {
                    Text(
                        text = "Active Recall Review Deck",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$reviewCount due • $vocabCount learned • $mistakeCount errors",
                        fontSize = 12.sp,
                        color = AppleSecondaryTextLight
                    )
                }
            }
            IconButton(
                onClick = onNavigateToReview,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEFF6FF))
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "Review Now",
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun LessonModuleCard(
    dayNumber: Int,
    topic: String,
    cefr: String,
    isCompleted: Boolean,
    onStart: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStart)
            .testTag("lesson_module_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFF2563EB)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            Color(0xFFEFF6FF)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isCompleted) "Completed" else "Ready",
                        color = Color(0xFF2563EB),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Daily Lesson",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Day $dayNumber: $topic",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = AppleSecondaryTextLight
            )

            Spacer(modifier = Modifier.height(20.dp))

            val progress = if (isCompleted) 1f else 0.65f
            Column {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = Color(0xFF2563EB),
                    trackColor = Color(0xFFF5F5F7)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconItem(icon = Icons.Default.Quiz, label = "Grammar")
                        IconItem(icon = Icons.Default.Translate, label = "Words")
                        IconItem(icon = Icons.Default.Edit, label = "Writing")
                    }

                    Button(
                        onClick = onStart,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2563EB)
                        ),
                        modifier = Modifier.testTag("start_lesson_button")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Default.Replay else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCompleted) "Review" else "Start",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IconItem(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AppleSecondaryTextLight,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = AppleSecondaryTextLight
        )
    }
}

@Composable
fun CoachModeCard(
    title: String,
    description: String,
    icon: ImageVector,
    color: Color,
    isDarkAccent: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkAccent) Color(0xFF1D1D1F) else MaterialTheme.colorScheme.surface
        ),
        border = if (isDarkAccent) null else BorderStroke(1.dp, Color(0xFFF2F2F7)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("coach_card_${title.replace(" ", "_").lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (isDarkAccent) Color.White else MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        fontSize = 11.sp,
                        color = if (isDarkAccent) AppleSecondaryTextLight else AppleSecondaryTextLight,
                        lineHeight = 15.sp,
                        maxLines = 2
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDarkAccent) Color.White.copy(alpha = 0.1f)
                           else color.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isDarkAccent) Color.White else color,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDarkAccent) Color.White else Color(0xFFEFF6FF),
                    contentColor = if (isDarkAccent) Color.Black else Color(0xFF2563EB)
                ),
                contentPadding = PaddingValues(vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isDarkAccent) "Start Voice" else "Open Chat",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun StatsInsightCard(
    lessonsCompleted: Int,
    vocabularySize: Int,
    essaysWritten: Int,
    mistakesSaved: Int
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, Color(0xFFF2F2F7)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Progress Metrics & Achievements",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatItem(value = "$lessonsCompleted/90", label = "Lessons done", modifier = Modifier.weight(1f))
                StatItem(value = "$vocabularySize", label = "Target words", modifier = Modifier.weight(1f))
                StatItem(value = "$essaysWritten", label = "Essays scored", modifier = Modifier.weight(1f))
                StatItem(value = "$mistakesSaved", label = "Saved mistakes", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = Color(0xFFF2F2F7), thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // Badges list
            Text(
                text = "Unlocked Badges",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AppleSecondaryTextLight,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BadgeIcon(icon = Icons.Default.Check, label = "First Step", color = AppleGreenDark, active = lessonsCompleted >= 1)
                BadgeIcon(icon = Icons.Default.Spellcheck, label = "Vocab Master", color = AppleOrangeDark, active = vocabularySize >= 20)
                BadgeIcon(icon = Icons.Default.Chat, label = "Speaker", color = AppleBlueLight, active = lessonsCompleted >= 5)
                BadgeIcon(icon = Icons.Default.School, label = "Interview ready", color = Color(0xFFFFCC00), active = lessonsCompleted >= 7)
            }
        }
    }
}

@Composable
fun StatItem(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Color(0xFF2563EB)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = AppleSecondaryTextLight,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun BadgeIcon(icon: ImageVector, label: String, color: Color, active: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(64.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (active) color.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) color else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            color = if (active) MaterialTheme.colorScheme.onBackground else AppleSecondaryTextLight,
            maxLines = 1
        )
    }
}

