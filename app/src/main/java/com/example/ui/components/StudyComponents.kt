package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardColorKey
import com.example.data.StudyTable
import com.example.data.SubjectIconKey
import com.example.data.formatStudyDate
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.NotoSerifBengaliFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

fun subjectIconVector(key: String?): ImageVector = when (SubjectIconKey.fromKey(key)) {
    SubjectIconKey.BOOK -> Icons.AutoMirrored.Filled.MenuBook
    SubjectIconKey.GAVEL -> Icons.Default.Balance
    SubjectIconKey.TRANSLATE -> Icons.Default.Translate
    SubjectIconKey.SCIENCE -> Icons.Default.Science
    SubjectIconKey.GLOBE -> Icons.Default.Public
    SubjectIconKey.HISTORY -> Icons.Default.HistoryEdu
    SubjectIconKey.LIGHTBULB -> Icons.Default.Lightbulb
}

fun readingFontFamily(preferSerif: Boolean): FontFamily =
    if (preferSerif) NotoSerifBengaliFamily else HindSiliguriFamily

@Composable
fun jewelBrush(colorKey: String?): Brush {
    val palette = CardColorKey.fromKey(colorKey)
    return Brush.linearGradient(listOf(palette.startColor, palette.endColor))
}

@Composable
fun SerialBadge(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = color.copy(alpha = 0.14f),
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun DateStampRow(
    updatedAt: com.google.firebase.Timestamp?,
    prefix: String = "Updated",
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CalendarToday,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = "$prefix ${formatStudyDate(updatedAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ColorKeyPicker(
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CardColorKey.entries.forEach { key ->
            val selected = key.name == selectedKey
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(key.startColor, key.endColor)))
                    .then(
                        if (selected) {
                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                        }
                    )
                    .clickable { onSelect(key.name) }
                    .testTag("color_pick_${key.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStudyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontScaleSheet(
    fontScale: Float,
    preferSerifBengali: Boolean,
    onFontScaleChange: (Float) -> Unit,
    onSerifToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fontFamily = readingFontFamily(preferSerifBengali)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatSize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Reading Font & Size",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close font controls")
                }
            }

            // Live Bengali & English preview card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "গীতাঞ্জলি • রবীন্দ্রনাথ ঠাকুর (১৯১০)",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (15f * fontScale).sp,
                        lineHeight = (22f * fontScale).sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "১৯১৩ সালে এশিয়ার প্রথম নোবেল পুরস্কার। Ephemeral = ক্ষণস্থায়ী।",
                        fontFamily = fontFamily,
                        fontSize = (14f * fontScale).sp,
                        lineHeight = (22f * fontScale).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // A- / Slider / A+
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(
                    onClick = { onFontScaleChange((fontScale - 0.1f).coerceIn(0.8f, 1.8f)) },
                    modifier = Modifier.testTag("font_decrease_button"),
                ) {
                    Text("A−", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Slider(
                        value = fontScale,
                        onValueChange = onFontScaleChange,
                        valueRange = 0.8f..1.8f,
                        steps = 9,
                        modifier = Modifier.testTag("font_size_slider"),
                    )
                    Text(
                        text = "${(fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
                FilledTonalIconButton(
                    onClick = { onFontScaleChange((fontScale + 0.1f).coerceIn(0.8f, 1.8f)) },
                    modifier = Modifier.testTag("font_increase_button"),
                ) {
                    Text("A+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0.9f to "Compact", 1.0f to "Normal", 1.25f to "Large", 1.5f to "XL").forEach { (preset, label) ->
                    FilterChip(
                        selected = kotlin.math.abs(fontScale - preset) < 0.06f,
                        onClick = { onFontScaleChange(preset) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("font_preset_${label.lowercase()}"),
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Classic Bengali Serif",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Use Noto Serif Bengali for literature & tables",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferSerifBengali,
                    onCheckedChange = onSerifToggle,
                    modifier = Modifier.testTag("serif_font_switch"),
                )
            }
        }
    }
}

@Composable
fun StyledStudyTableCard(
    table: StudyTable,
    fontScale: Float,
    preferSerifBengali: Boolean,
    accentColor: Color,
    onEditTable: () -> Unit,
    onDeleteTable: () -> Unit,
    onQuickAddRow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterQuery by remember(table.id) { mutableStateOf("") }
    val fontFamily = readingFontFamily(preferSerifBengali)
    val horizontalScroll = rememberScrollState()

    val filteredRows = remember(table.rows, filterQuery) {
        if (filterQuery.isBlank()) table.rows
        else {
            val q = filterQuery.trim()
            table.rows.filter { row -> row.cells.any { it.contains(q, ignoreCase = true) } }
        }
    }

    val colWidth = remember(fontScale) {
        (132f * fontScale.coerceIn(0.9f, 1.5f)).dp
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SerialBadge(
                            text = "${table.rows.size} ROWS",
                            color = accentColor,
                        )
                        DateStampRow(updatedAt = table.updatedAt ?: table.createdAt)
                    }
                    Text(
                        text = table.title,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (17f * fontScale).sp,
                        lineHeight = (24f * fontScale).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!table.description.isNullOrBlank()) {
                        Text(
                            text = table.description,
                            fontFamily = fontFamily,
                            fontSize = (12.5f * fontScale.coerceAtMost(1.3f)).sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onEditTable,
                        modifier = Modifier.testTag("edit_table_${table.id}"),
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit table",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDeleteTable,
                        modifier = Modifier.testTag("delete_table_${table.id}"),
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete table",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (table.rows.size >= 4) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Search inside table…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear filter", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("table_filter_${table.id}"),
                )
            }

            Spacer(Modifier.height(12.dp))

            // Horizontally scrollable, zebra-striped resizable table
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .horizontalScroll(horizontalScroll),
            ) {
                Column {
                    // Header row
                    Row(
                        modifier = Modifier.background(accentColor.copy(alpha = 0.14f)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        table.columns.forEachIndexed { colIdx, colName ->
                            Box(
                                modifier = Modifier
                                    .widthIn(min = colWidth, max = colWidth * 1.4f)
                                    .width(if (colIdx == table.columns.lastIndex) colWidth * 1.3f else colWidth)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = colName,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (13.5f * fontScale).sp,
                                    lineHeight = (19f * fontScale).sp,
                                    color = accentColor,
                                )
                            }
                        }
                    }

                    // Data rows
                    if (filteredRows.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (filterQuery.isBlank()) "No rows yet. Tap Add Row below." else "No matching rows.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        filteredRows.forEachIndexed { rowIdx, rowData ->
                            val rowBg = if (rowIdx % 2 == 0) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            Row(
                                modifier = Modifier.background(rowBg),
                                verticalAlignment = Alignment.Top,
                            ) {
                                table.columns.indices.forEach { colIdx ->
                                    val cellText = rowData.cells.getOrNull(colIdx).orEmpty()
                                    Box(
                                        modifier = Modifier
                                            .width(if (colIdx == table.columns.lastIndex) colWidth * 1.3f else colWidth)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = cellText,
                                            fontFamily = fontFamily,
                                            fontWeight = if (colIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = (13.5f * fontScale).sp,
                                            lineHeight = (20f * fontScale).sp,
                                            color = if (colIdx == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Swipe horizontally →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onQuickAddRow)
                        .testTag("add_row_${table.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Add / Edit Rows",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = accentColor,
                        )
                    }
                }
            }
        }
    }
}
