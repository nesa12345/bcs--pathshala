package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RecentEditEntry
import com.example.data.RecentItemType
import com.example.data.StudyLibrarySnapshot
import com.example.data.formatStudyDateTime
import com.example.ui.components.SerialBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageBackupScreen(
    library: StudyLibrarySnapshot,
    recentEdits: List<RecentEditEntry>,
    onMessage: (String) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit,
    onReloadStarterPack: () -> Unit,
    onQuickAddSubject: () -> Unit,
    onQuickAddTopic: () -> Unit,
    onQuickAddSlide: () -> Unit,
    onQuickAddTable: () -> Unit,
    onQuickAddSource: () -> Unit,
    onQuickAddFlashcard: () -> Unit,
    onOpenRecentEntry: (RecentEditEntry) -> Unit,
) {
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
                onMessage("Backup JSON exported successfully!")
            }.onFailure {
                onMessage("Could not save backup file.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    onImportJson(content)
                } else {
                    onMessage("Selected file is empty.")
                }
            }.onFailure {
                onMessage("Could not read JSON backup file.")
            }
        }
    }

    val hasSubjectsAndTopics = library.subjects.isNotEmpty() && library.topics.isNotEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Modify & Backup", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Edit inside the app or via JSON backend files",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            )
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
                // Quick Create Grid
                item {
                    Text("Quick Add Content", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickAddTile("Subject", Icons.Rounded.Book, Color(0xFF4F46E5), true, onQuickAddSubject, Modifier.weight(1f).testTag("quick_add_subject"))
                            QuickAddTile("Topic", Icons.Rounded.Folder, Color(0xFF0D9488), library.subjects.isNotEmpty(), onQuickAddTopic, Modifier.weight(1f).testTag("quick_add_topic"))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickAddTile("Slide", Icons.Rounded.Slideshow, Color(0xFFF43F5E), hasSubjectsAndTopics, onQuickAddSlide, Modifier.weight(1f).testTag("quick_add_slide"))
                            QuickAddTile("Table", Icons.Rounded.TableChart, Color(0xFFD97706), hasSubjectsAndTopics, onQuickAddTable, Modifier.weight(1f).testTag("quick_add_table"))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickAddTile("Note / Link", Icons.Rounded.Description, Color(0xFF0284C7), hasSubjectsAndTopics, onQuickAddSource, Modifier.weight(1f).testTag("quick_add_source"))
                            QuickAddTile("Flashcard", Icons.Rounded.Style, Color(0xFF7C3AED), hasSubjectsAndTopics, onQuickAddFlashcard, Modifier.weight(1f).testTag("quick_add_flashcard"))
                        }
                    }
                }

                // Cloud & JSON Backup Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Backend Data Sync & JSON Backup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Export all subjects, slides, tables, video links, and flashcards to edit externally on a computer, then re-import right back into the cloud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { exportLauncher.launch("bcs_pathshala_backup.json") },
                                    modifier = Modifier.weight(1f).testTag("export_json_button"),
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export JSON")
                                }
                                OutlinedButton(
                                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                                    modifier = Modifier.weight(1f).testTag("import_json_button"),
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import JSON")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("BCS Pathshala Backup", onExportJson()))
                                        onMessage("Copied full JSON backup to clipboard!")
                                    },
                                    modifier = Modifier.weight(1f).testTag("copy_json_button"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy JSON", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = onReloadStarterPack,
                                    modifier = Modifier.weight(1f).testTag("reload_starter_button"),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("BCS Pack", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Recent Modifications by Date
                item {
                    Text(
                        text = "Recent Updates (By Date)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                items(recentEdits.take(15), key = { "${it.type.name}_${it.id}" }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRecentEntry(entry) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SerialBadge(
                                text = entry.type.label.uppercase(),
                                color = when (entry.type) {
                                    RecentItemType.SUBJECT -> Color(0xFF4F46E5)
                                    RecentItemType.TOPIC -> Color(0xFF0D9488)
                                    RecentItemType.SLIDE -> Color(0xFFF43F5E)
                                    RecentItemType.TABLE -> Color(0xFFD97706)
                                    RecentItemType.SOURCE -> Color(0xFF0284C7)
                                    RecentItemType.FLASHCARD -> Color(0xFF7C3AED)
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${entry.subtitle} • ${formatStudyDateTime(entry.updatedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddTile(
    label: String,
    icon: ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, if (enabled) color.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (enabled) color else MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text = "+ $label",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
