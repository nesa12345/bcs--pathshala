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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardColorKey
import com.example.data.StudyLibrarySnapshot
import com.example.data.Topic
import com.example.ui.components.DateStampRow
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.SerialBadge
import com.example.ui.components.jewelBrush
import com.example.ui.components.subjectIconVector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subjectId: String,
    library: StudyLibrarySnapshot,
    onBack: () -> Unit,
    onOpenFontControls: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onAddTopic: () -> Unit,
    onEditTopic: (Topic) -> Unit,
    onDeleteTopic: (Topic) -> Unit,
) {
    val subject = library.subjects.firstOrNull { it.id == subjectId }
    val topics = remember(library.topics, subjectId) {
        library.topics.filter { it.subjectId == subjectId }.sortedBy { it.orderIndex }
    }
    var topicPendingDelete by remember { mutableStateOf<Topic?>(null) }

    if (topicPendingDelete != null) {
        val target = topicPendingDelete!!
        AlertDialog(
            onDismissRequest = { topicPendingDelete = null },
            title = { Text("Delete Topic?") },
            text = { Text("Delete \"${target.title}\" and all slides, tables, sources, and flashcards inside it?") },
            confirmButton = {
                TextButton(onClick = { onDeleteTopic(target); topicPendingDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { topicPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    val accent = CardColorKey.fromKey(subject?.colorKey).endColor

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subject_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to library")
                    }
                },
                title = {
                    Text(
                        text = subject?.title ?: "Subject",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(onClick = onOpenFontControls) {
                        Icon(Icons.Default.FormatSize, contentDescription = "Adjust font size")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTopic,
                containerColor = accent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_topic_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add topic")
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (subject != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(jewelBrush(subject.colorKey))
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        subjectIconVector(subject.iconKey),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${subject.code} • ${topics.size} Topics",
                                        color = Color.White.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    Text(
                                        text = subject.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                    )
                                    if (!subject.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subject.subtitle,
                                            color = Color.White.copy(alpha = 0.85f),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (topics.isEmpty()) {
                    item {
                        EmptyStudyState(
                            title = "No topics yet",
                            subtitle = "Add a topic (e.g., রবীন্দ্রনাথ ঠাকুর, মৌলিক অধিকার) to store ordered lecture slides, tables, video links, and flashcards.",
                            actionLabel = "Add Topic",
                            onAction = onAddTopic,
                        )
                    }
                } else {
                    items(topics, key = { it.id }) { topic ->
                        val slidesCount = library.slides.count { it.topicId == topic.id }
                        val tablesCount = library.tables.count { it.topicId == topic.id }
                        val sourcesCount = library.sources.count { it.topicId == topic.id }
                        val cardsCount = library.flashcards.count { it.topicId == topic.id }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenTopic(topic.id) }
                                .testTag("topic_card_${topic.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SerialBadge(text = topic.badge, color = accent)
                                    Row {
                                        IconButton(onClick = { onEditTopic(topic) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit topic", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { topicPendingDelete = topic }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete topic", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (!topic.summary.isNullOrBlank()) {
                                    Text(
                                        text = topic.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "$slidesCount slides · $tablesCount tables · $sourcesCount links · $cardsCount cards",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open topic workspace",
                                        tint = accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                DateStampRow(updatedAt = topic.updatedAt ?: topic.createdAt)
                            }
                        }
                    }
                }
            }
        }
    }
}
