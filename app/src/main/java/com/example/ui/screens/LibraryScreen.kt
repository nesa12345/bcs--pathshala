package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CardColorKey
import com.example.data.MasteryStatus
import com.example.data.StudyLibrarySnapshot
import com.example.data.Subject
import com.example.ui.components.DateStampRow
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.jewelBrush
import com.example.ui.components.subjectIconVector
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    library: StudyLibrarySnapshot,
    searchQuery: String,
    userDisplayName: String?,
    onSearchChange: (String) -> Unit,
    onOpenFontControls: () -> Unit,
    onOpenSubject: (String) -> Unit,
    onOpenTopic: (String, String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (Subject) -> Unit,
    onDeleteSubject: (Subject) -> Unit,
) {
    val masteredCount = remember(library.flashcards) {
        library.flashcards.count { MasteryStatus.fromKey(it.mastery) == MasteryStatus.MASTERED }
    }
    val filteredSubjects = remember(library.subjects, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) library.subjects
        else library.subjects.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle.orEmpty().contains(q, ignoreCase = true) ||
                it.code.contains(q, ignoreCase = true)
        }
    }
    val matchingTopics = remember(library.topics, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else library.topics.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.summary.orEmpty().contains(q, ignoreCase = true) ||
                it.badge.contains(q, ignoreCase = true)
        }
    }
    val matchingSlides = remember(library.slides, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else library.slides.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.body.contains(q, ignoreCase = true) ||
                it.badge.contains(q, ignoreCase = true)
        }.take(6)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_study_banner)
    } else null

    var subjectPendingDelete by remember { mutableStateOf<Subject?>(null) }

    if (subjectPendingDelete != null) {
        val target = subjectPendingDelete!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { subjectPendingDelete = null },
            title = { Text("Delete Subject?") },
            text = { Text("Remove \"${target.title}\" and all its topics, slides, tables, sources, and flashcards?") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        onDeleteSubject(target)
                        subjectPendingDelete = null
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { subjectPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            text = "BCS Pathshala",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = userDisplayName?.takeIf { it.isNotBlank() }?.let { "Welcome back, $it" }
                                ?: "Your digital study desk",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenFontControls,
                        modifier = Modifier.testTag("library_font_button"),
                    ) {
                        Icon(Icons.Default.FormatSize, contentDescription = "Adjust reading font size")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddSubject,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_subject_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add new subject")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero Study Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 8.5f),
                        ) {
                            AsyncImage(
                                model = R.drawable.img_study_banner,
                                contentDescription = "Digital study desk illustration",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xE60B1628),
                                                Color(0xAA0F243D),
                                                Color(0x220F243D),
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    color = SaffronGold.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = SaffronGold,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "$masteredCount / ${library.flashcards.size} MASTERED",
                                            color = Color.White,
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Read. Organize.\nRecall Faster.",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 21.sp,
                                        lineHeight = 25.sp,
                                    )
                                    Button(
                                        onClick = onOpenFlashcards,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SaffronGold,
                                            contentColor = Color(0xFF1F1400),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("hero_practice_flashcards_button"),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Practice Cards", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Stats Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniCard(Icons.Rounded.Slideshow, library.slides.size.toString(), "Slides", Color(0xFFF43F5E), Modifier.weight(1f))
                        StatMiniCard(Icons.Rounded.TableChart, library.tables.size.toString(), "Tables", Color(0xFFF59E0B), Modifier.weight(1f))
                        StatMiniCard(Icons.Rounded.Style, library.flashcards.size.toString(), "Cards", Color(0xFF0D9488), Modifier.weight(1f))
                    }
                }

                // Global Live Search
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search subjects, রবীন্দ্রনাথ, slides, vocab…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_search_input"),
                    )
                }

                // Topic / Slide quick search matches
                if (matchingTopics.isNotEmpty() || matchingSlides.isNotEmpty()) {
                    item {
                        Text(
                            text = "Quick Matches",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(matchingTopics, key = { "match_t_${it.id}" }) { topic ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTopic(topic.subjectId, topic.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(topic.badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    Text(topic.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open topic")
                            }
                        }
                    }
                    items(matchingSlides, key = { "match_s_${it.id}" }) { slide ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTopic(slide.subjectId, slide.topicId) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${slide.badge} • SLIDE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(slide.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open slide")
                            }
                        }
                    }
                }

                // Subjects Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Subjects (${filteredSubjects.size})",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Tap to open topics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (filteredSubjects.isEmpty()) {
                    item {
                        EmptyStudyState(
                            title = if (searchQuery.isBlank()) "No subjects yet" else "No matching subjects",
                            subtitle = "Create a subject like বাংলা সাহিত্য, Constitution, or English to organize slides, tables, and flashcards.",
                            actionLabel = "Add Subject",
                            onAction = onAddSubject,
                        )
                    }
                } else {
                    items(filteredSubjects, key = { it.id }) { subject ->
                        val topicCount = library.topics.count { it.subjectId == subject.id }
                        val slideCount = library.slides.count { it.subjectId == subject.id }
                        val tableCount = library.tables.count { it.subjectId == subject.id }
                        val cards = library.flashcards.filter { it.subjectId == subject.id }
                        val mastered = cards.count { MasteryStatus.fromKey(it.mastery) == MasteryStatus.MASTERED }
                        val progress = if (cards.isEmpty()) 0f else mastered.toFloat() / cards.size.toFloat()

                        SubjectJewelCard(
                            subject = subject,
                            topicCount = topicCount,
                            slideCount = slideCount,
                            tableCount = tableCount,
                            cardCount = cards.size,
                            progress = progress,
                            onClick = { onOpenSubject(subject.id) },
                            onEdit = { onEditSubject(subject) },
                            onDelete = { subjectPendingDelete = subject },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = value,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SubjectJewelCard(
    subject: Subject,
    topicCount: Int,
    slideCount: Int,
    tableCount: Int,
    cardCount: Int,
    progress: Float,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = CardColorKey.fromKey(subject.colorKey)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("subject_card_${subject.id}"),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(jewelBrush(subject.colorKey))
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = subjectIconVector(subject.iconKey),
                                contentDescription = subject.title,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = subject.code,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subject.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subject.subtitle.isNullOrBlank()) {
                                Text(
                                    text = subject.subtitle,
                                    color = Color.White.copy(alpha = 0.84f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_subject_${subject.id}")) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit subject", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_subject_${subject.id}")) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete subject", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(19.dp))
                        }
                    }
                }

                // Counts row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CountPill("$topicCount Topics")
                    CountPill("$slideCount Slides")
                    CountPill("$tableCount Tables")
                    CountPill("$cardCount Cards")
                }

                // Progress bar + date
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DateStampRow(
                            updatedAt = subject.updatedAt ?: subject.createdAt,
                            tint = Color.White.copy(alpha = 0.82f),
                        )
                        Text(
                            text = "${(progress * 100).toInt()}% recall",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color.White,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
            }
        }
    }
    // Suppress unused variable warning cleanly
    palette.displayName
}

@Composable
private fun CountPill(label: String) {
    Surface(
        color = Color.Black.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
