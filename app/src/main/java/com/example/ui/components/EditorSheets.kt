package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CardColorKey
import com.example.data.Flashcard
import com.example.data.SourceKind
import com.example.data.StudySlide
import com.example.data.StudySource
import com.example.data.StudyTable
import com.example.data.Subject
import com.example.data.SubjectIconKey
import com.example.data.TableRowData
import com.example.data.Topic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectEditorSheet(
    initial: Subject?,
    nextOrderIndex: Long,
    onSave: (Subject) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var code by remember { mutableStateOf(initial?.code ?: "NEW") }
    var colorKey by remember { mutableStateOf(initial?.colorKey ?: CardColorKey.INDIGO.name) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: SubjectIconKey.BOOK.name) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorSheetHeader(if (initial == null) "Add New Subject" else "Edit Subject", onDismiss)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Subject Title (বাংলা / English)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("subject_title_input"),
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Subtitle (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.take(8).uppercase() },
                label = { Text("Short Code (e.g., BAN, CON, ENG)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Card Color", style = MaterialTheme.typography.labelLarge)
            ColorKeyPicker(selectedKey = colorKey, onSelect = { colorKey = it })

            Text("Subject Icon", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SubjectIconKey.entries.forEach { key ->
                    FilterChip(
                        selected = iconKey == key.name,
                        onClick = { iconKey = key.name },
                        leadingIcon = {
                            Icon(subjectIconVector(key.name), contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text(key.label) },
                    )
                }
            }

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            Subject(
                                id = initial?.id.orEmpty(),
                                title = title.trim(),
                                subtitle = subtitle.trim().ifBlank { null },
                                code = code.trim().ifBlank { "SUB" },
                                colorKey = colorKey,
                                iconKey = iconKey,
                                orderIndex = initial?.orderIndex ?: nextOrderIndex,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_subject_button"),
            ) {
                Text("Save Subject", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicEditorSheet(
    initial: Topic?,
    defaultSubjectId: String,
    subjects: List<Subject>,
    nextOrderIndex: Long,
    onSave: (Topic) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subjectId by remember { mutableStateOf(initial?.subjectId ?: defaultSubjectId.ifBlank { subjects.firstOrNull()?.id.orEmpty() }) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var badge by remember { mutableStateOf(initial?.badge ?: "TOPIC ${(nextOrderIndex + 1).toString().padStart(2, '0')}") }
    var summary by remember { mutableStateOf(initial?.summary.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorSheetHeader(if (initial == null) "Add New Topic" else "Edit Topic", onDismiss)

            if (subjects.size > 1) {
                Text("Subject", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = subjectId == s.id,
                            onClick = { subjectId = s.id },
                            label = { Text(s.code) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = badge,
                onValueChange = { badge = it.take(28) },
                label = { Text("Serial Badge (e.g., TOPIC 01, CH-02)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Topic Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("topic_title_input"),
            )
            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Short Summary (Optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    if (title.isNotBlank() && subjectId.isNotBlank()) {
                        onSave(
                            Topic(
                                id = initial?.id.orEmpty(),
                                subjectId = subjectId,
                                title = title.trim(),
                                badge = badge.trim().ifBlank { "TOPIC 01" },
                                summary = summary.trim().ifBlank { null },
                                orderIndex = initial?.orderIndex ?: nextOrderIndex,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && subjectId.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_topic_button"),
            ) {
                Text("Save Topic", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlideEditorSheet(
    initial: StudySlide?,
    subjectId: String,
    topicId: String,
    nextOrderIndex: Long,
    onSave: (StudySlide) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var badge by remember { mutableStateOf(initial?.badge ?: "SLIDE ${(nextOrderIndex + 1).toString().padStart(2, '0')}") }
    var orderText by remember { mutableStateOf((initial?.orderIndex ?: nextOrderIndex).toString()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var body by remember { mutableStateOf(initial?.body.orEmpty()) }
    var highlight by remember { mutableStateOf(initial?.highlight.orEmpty()) }
    var colorKey by remember { mutableStateOf(initial?.colorKey ?: CardColorKey.CORAL.name) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorSheetHeader(if (initial == null) "Add Lecture Slide" else "Edit Lecture Slide", onDismiss)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it.take(30) },
                    label = { Text("Text Badge") },
                    placeholder = { Text("SLIDE 01") },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f).testTag("slide_badge_input"),
                )
                OutlinedTextField(
                    value = orderText,
                    onValueChange = { orderText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Serial #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Slide Heading") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("slide_title_input"),
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Slide Points / Notes") },
                minLines = 4,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth().testTag("slide_body_input"),
            )
            OutlinedTextField(
                value = highlight,
                onValueChange = { highlight = it },
                label = { Text("Key Highlight / Exam Tip (Optional)") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Accent Color", style = MaterialTheme.typography.labelLarge)
            ColorKeyPicker(selectedKey = colorKey, onSelect = { colorKey = it })

            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSave(
                            StudySlide(
                                id = initial?.id.orEmpty(),
                                subjectId = initial?.subjectId ?: subjectId,
                                topicId = initial?.topicId ?: topicId,
                                badge = badge.trim().ifBlank { "SLIDE" },
                                orderIndex = orderText.toLongOrNull() ?: nextOrderIndex,
                                title = title.trim(),
                                body = body.trim(),
                                highlight = highlight.trim().ifBlank { null },
                                colorKey = colorKey,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_slide_button"),
            ) {
                Text("Save Slide", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableEditorSheet(
    initial: StudyTable?,
    subjectId: String,
    topicId: String,
    nextOrderIndex: Long,
    onSave: (StudyTable) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var columnsText by remember {
        mutableStateOf(
            initial?.columns?.joinToString(" | ")
                ?: "রচনার নাম | ধরন | প্রকাশকাল | নোট"
        )
    }
    var showBulkPaste by remember { mutableStateOf(false) }
    var bulkText by remember { mutableStateOf("") }

    val parsedColumns = remember(columnsText) {
        columnsText.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
    }

    val rowsState = remember {
        mutableStateListOf<List<String>>().apply {
            if (initial != null && initial.rows.isNotEmpty()) {
                addAll(initial.rows.map { it.cells })
            } else {
                add(listOf("", "", "", ""))
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorSheetHeader(if (initial == null) "Create Study Table" else "Edit Study Table", onDismiss)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Table Title") },
                placeholder = { Text("e.g., রবীন্দ্রনাথ ঠাকুরের সাহিত্যকর্ম") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("table_title_input"),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Subtitle / Description (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = columnsText,
                onValueChange = { columnsText = it },
                label = { Text("Columns (separate with | or comma)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("table_columns_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Rows (${rowsState.size})", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { showBulkPaste = !showBulkPaste }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showBulkPaste) "Hide Paste" else "Bulk Paste Rows")
                }
            }

            if (showBulkPaste) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Paste one row per line, separating columns with | or Tab",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = bulkText,
                            onValueChange = { bulkText = it },
                            placeholder = { Text("গীতাঞ্জলি | কাব্যগ্রন্থ | ১৯১০ | নোবেল") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = {
                                val parsed = bulkText.lines()
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .map { line ->
                                        val delim = if (line.contains("\t")) "\t" else "|"
                                        line.split(delim).map { it.trim() }
                                    }
                                if (parsed.isNotEmpty()) {
                                    rowsState.addAll(parsed)
                                    bulkText = ""
                                    showBulkPaste = false
                                }
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Append Rows")
                        }
                    }
                }
            }

            rowsState.forEachIndexed { rowIdx, row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Row ${rowIdx + 1}", style = MaterialTheme.typography.labelMedium)
                            IconButton(
                                onClick = { if (rowsState.size > 1) rowsState.removeAt(rowIdx) },
                                enabled = rowsState.size > 1,
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove row", modifier = Modifier.size(18.dp))
                            }
                        }
                        parsedColumns.forEachIndexed { colIdx, colLabel ->
                            val currentVal = row.getOrNull(colIdx).orEmpty()
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = { newVal ->
                                    val updated = MutableList(parsedColumns.size) { c ->
                                        if (c == colIdx) newVal else row.getOrNull(c).orEmpty()
                                    }
                                    rowsState[rowIdx] = updated
                                },
                                label = { Text(colLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { rowsState.add(List(parsedColumns.size.coerceAtLeast(1)) { "" }) },
                modifier = Modifier.fillMaxWidth().testTag("table_add_row_field_button"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Row")
            }

            HorizontalDivider()

            Button(
                onClick = {
                    val cols = parsedColumns
                    val nonEmptyRows = rowsState
                        .map { row -> TableRowData(List(cols.size) { c -> row.getOrNull(c)?.trim().orEmpty() }) }
                        .filter { r -> r.cells.any { it.isNotEmpty() } }
                    if (title.isNotBlank() && cols.isNotEmpty()) {
                        onSave(
                            StudyTable(
                                id = initial?.id.orEmpty(),
                                subjectId = initial?.subjectId ?: subjectId,
                                topicId = initial?.topicId ?: topicId,
                                title = title.trim(),
                                description = description.trim().ifBlank { null },
                                columns = cols,
                                rows = nonEmptyRows,
                                orderIndex = initial?.orderIndex ?: nextOrderIndex,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && parsedColumns.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_table_button"),
            ) {
                Text("Save Table", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceEditorSheet(
    initial: StudySource?,
    subjectId: String,
    topicId: String,
    nextOrderIndex: Long,
    onSave: (StudySource) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var kind by remember { mutableStateOf(SourceKind.fromKey(initial?.kind)) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var noteText by remember { mutableStateOf(initial?.noteText.orEmpty()) }
    var duration by remember { mutableStateOf(initial?.duration.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorSheetHeader(if (initial == null) "Add Note or Link" else "Edit Source", onDismiss)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourceKind.entries.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        label = { Text(k.label) },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("source_title_input"),
            )
            if (kind != SourceKind.NOTE) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("source_url_input"),
                )
            }
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(if (kind == SourceKind.NOTE) "Study Note Content" else "Notes / Summary (Optional)") },
                minLines = if (kind == SourceKind.NOTE) 5 else 2,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = duration,
                onValueChange = { duration = it.take(30) },
                label = { Text("Tag / Duration (e.g., 18 min, 3 min read)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            StudySource(
                                id = initial?.id.orEmpty(),
                                subjectId = initial?.subjectId ?: subjectId,
                                topicId = initial?.topicId ?: topicId,
                                title = title.trim(),
                                kind = kind.name,
                                url = url.trim().ifBlank { null },
                                noteText = noteText.trim().ifBlank { null },
                                duration = duration.trim().ifBlank { null },
                                orderIndex = initial?.orderIndex ?: nextOrderIndex,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && (kind == SourceKind.NOTE || url.isNotBlank()),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_source_button"),
            ) {
                Text("Save Source", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardEditorSheet(
    initial: Flashcard?,
    defaultSubjectId: String,
    defaultTopicId: String,
    subjects: List<Subject>,
    topics: List<Topic>,
    onSave: (Flashcard) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subjectId by remember { mutableStateOf(initial?.subjectId ?: defaultSubjectId.ifBlank { subjects.firstOrNull()?.id.orEmpty() }) }
    val matchingTopics = remember(subjectId, topics) { topics.filter { it.subjectId == subjectId } }
    var topicId by remember {
        mutableStateOf(
            initial?.topicId
                ?: defaultTopicId.takeIf { id -> topics.any { it.id == id && it.subjectId == subjectId } }
                ?: matchingTopics.firstOrNull()?.id.orEmpty()
        )
    }
    var front by remember { mutableStateOf(initial?.front.orEmpty()) }
    var back by remember { mutableStateOf(initial?.back.orEmpty()) }
    var hint by remember { mutableStateOf(initial?.hint.orEmpty()) }
    var badge by remember { mutableStateOf(initial?.badge ?: "BCS • RECALL") }
    var colorKey by remember { mutableStateOf(initial?.colorKey ?: CardColorKey.EMERALD.name) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorSheetHeader(if (initial == null) "Create Colorful Flashcard" else "Edit Flashcard", onDismiss)

            if (subjects.size > 1) {
                Text("Subject", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = subjectId == s.id,
                            onClick = {
                                subjectId = s.id
                                topicId = topics.firstOrNull { it.subjectId == s.id }?.id.orEmpty()
                            },
                            label = { Text(s.code) },
                        )
                    }
                }
            }
            if (matchingTopics.size > 1) {
                Text("Topic", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    matchingTopics.forEach { t ->
                        FilterChip(
                            selected = topicId == t.id,
                            onClick = { topicId = t.id },
                            label = { Text(t.badge) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = badge,
                onValueChange = { badge = it.take(36) },
                label = { Text("Badge Label (e.g., বাংলা সাহিত্য • ০১)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = front,
                onValueChange = { front = it },
                label = { Text("Front — Question / Prompt") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("flashcard_front_input"),
            )
            OutlinedTextField(
                value = back,
                onValueChange = { back = it },
                label = { Text("Back — Answer / Explanation") },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("flashcard_back_input"),
            )
            OutlinedTextField(
                value = hint,
                onValueChange = { hint = it },
                label = { Text("Memory Hint / Mnemonic (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Card Gradient Color", style = MaterialTheme.typography.labelLarge)
            ColorKeyPicker(selectedKey = colorKey, onSelect = { colorKey = it })

            Button(
                onClick = {
                    if (front.isNotBlank() && back.isNotBlank() && subjectId.isNotBlank() && topicId.isNotBlank()) {
                        onSave(
                            Flashcard(
                                id = initial?.id.orEmpty(),
                                subjectId = subjectId,
                                topicId = topicId,
                                front = front.trim(),
                                back = back.trim(),
                                hint = hint.trim().ifBlank { null },
                                badge = badge.trim().ifBlank { "BCS" },
                                colorKey = colorKey,
                            )
                        )
                    }
                },
                enabled = front.isNotBlank() && back.isNotBlank() && subjectId.isNotBlank() && topicId.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_flashcard_button"),
            ) {
                Text("Save Flashcard", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EditorSheetHeader(title: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close editor")
        }
    }
}
