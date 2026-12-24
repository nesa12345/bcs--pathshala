package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardColorKey
import com.example.data.Flashcard
import com.example.data.MasteryStatus
import com.example.data.ReaderPreferences
import com.example.data.SourceKind
import com.example.data.StudyLibrarySnapshot
import com.example.data.StudySlide
import com.example.data.StudySource
import com.example.data.StudyTable
import com.example.ui.components.DateStampRow
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.SerialBadge
import com.example.ui.components.StyledStudyTableCard
import com.example.ui.components.jewelBrush
import com.example.ui.components.readingFontFamily
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicWorkspaceScreen(
    subjectId: String,
    topicId: String,
    library: StudyLibrarySnapshot,
    readerPrefs: ReaderPreferences,
    onBack: () -> Unit,
    onOpenFontControls: () -> Unit,
    onPracticeDeck: () -> Unit,
    onAddSlide: (nextOrder: Long) -> Unit,
    onEditSlide: (StudySlide) -> Unit,
    onMoveSlideUp: (List<StudySlide>, Int) -> Unit,
    onMoveSlideDown: (List<StudySlide>, Int) -> Unit,
    onDeleteSlide: (StudySlide) -> Unit,
    onAddTable: (nextOrder: Long) -> Unit,
    onEditTable: (StudyTable) -> Unit,
    onDeleteTable: (StudyTable) -> Unit,
    onAddSource: (nextOrder: Long) -> Unit,
    onEditSource: (StudySource) -> Unit,
    onDeleteSource: (StudySource) -> Unit,
    onAddFlashcard: () -> Unit,
    onEditFlashcard: (Flashcard) -> Unit,
    onDeleteFlashcard: (Flashcard) -> Unit,
) {
    val context = LocalContext.current
    val subject = library.subjects.firstOrNull { it.id == subjectId }
    val topic = library.topics.firstOrNull { it.id == topicId }
    val accent = CardColorKey.fromKey(subject?.colorKey).endColor

    val slides = remember(library.slides, topicId) {
        library.slides.filter { it.topicId == topicId }
            .sortedWith(compareBy<StudySlide> { it.orderIndex }.thenBy { it.badge })
    }
    val tables = remember(library.tables, topicId) {
        library.tables.filter { it.topicId == topicId }.sortedBy { it.orderIndex }
    }
    val sources = remember(library.sources, topicId) {
        library.sources.filter { it.topicId == topicId }.sortedBy { it.orderIndex }
    }
    val cards = remember(library.flashcards, topicId) {
        library.flashcards.filter { it.topicId == topicId }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var slidePagerMode by rememberSaveable { mutableStateOf(false) }

    val tabTitles = listOf(
        "Slides (${slides.size})",
        "Tables (${tables.size})",
        "Sources (${sources.size})",
        "Cards (${cards.size})",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("topic_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to subject")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = topic?.title ?: "Topic Workspace",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (topic != null) {
                            Text(
                                text = "${subject?.code.orEmpty()} • ${topic.badge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenFontControls,
                        modifier = Modifier.testTag("topic_font_button"),
                    ) {
                        Icon(Icons.Default.FormatSize, contentDescription = "Resize reading and table font")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> onAddSlide((slides.maxOfOrNull { it.orderIndex } ?: -1L) + 1L)
                        1 -> onAddTable((tables.maxOfOrNull { it.orderIndex } ?: -1L) + 1L)
                        2 -> onAddSource((sources.maxOfOrNull { it.orderIndex } ?: -1L) + 1L)
                        else -> onAddFlashcard()
                    }
                },
                containerColor = accent,
                contentColor = Color.White,
                modifier = Modifier.testTag("topic_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add item to current tab")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth(),
            ) {
                tabTitles.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier.testTag("topic_tab_$idx"),
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                when (selectedTab) {
                    // --- TAB 0: ORDERED LECTURE SLIDES ---
                    0 -> {
                        if (slides.isEmpty()) {
                            Box(Modifier.padding(16.dp).widthIn(max = 840.dp)) {
                                EmptyStudyState(
                                    title = "No lecture slides yet",
                                    subtitle = "Add slides with serial badges like SLIDE 01, LEC-02 to study in order.",
                                    actionLabel = "Add First Slide",
                                    onAction = { onAddSlide(0L) },
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${(readerPrefs.fontScale * 100).toInt()}% text size",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = !slidePagerMode,
                                            onClick = { slidePagerMode = false },
                                            leadingIcon = { Icon(Icons.Rounded.ViewAgenda, null, Modifier.size(16.dp)) },
                                            label = { Text("List") },
                                        )
                                        FilterChip(
                                            selected = slidePagerMode,
                                            onClick = { slidePagerMode = true },
                                            leadingIcon = { Icon(Icons.Rounded.ViewCarousel, null, Modifier.size(16.dp)) },
                                            label = { Text("Slide Deck") },
                                        )
                                    }
                                }

                                if (slidePagerMode) {
                                    val pagerState = rememberPagerState(pageCount = { slides.size })
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        HorizontalPager(
                                            state = pagerState,
                                            contentPadding = PaddingValues(horizontal = 20.dp),
                                            pageSpacing = 12.dp,
                                            modifier = Modifier.weight(1f),
                                        ) { page ->
                                            val slide = slides[page]
                                            SlideCard(
                                                slide = slide,
                                                fontScale = readerPrefs.fontScale,
                                                preferSerifBengali = readerPrefs.preferSerifBengali,
                                                index = page,
                                                totalCount = slides.size,
                                                isPagerMode = true,
                                                onEdit = { onEditSlide(slide) },
                                                onMoveUp = { onMoveSlideUp(slides, page) },
                                                onMoveDown = { onMoveSlideDown(slides, page) },
                                                onDelete = { onDeleteSlide(slide) },
                                            )
                                        }
                                        Text(
                                            text = "Slide ${pagerState.currentPage + 1} of ${slides.size} • Swipe left/right",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .padding(vertical = 14.dp),
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        itemsIndexed(slides, key = { _, s -> s.id }) { idx, slide ->
                                            SlideCard(
                                                slide = slide,
                                                fontScale = readerPrefs.fontScale,
                                                preferSerifBengali = readerPrefs.preferSerifBengali,
                                                index = idx,
                                                totalCount = slides.size,
                                                isPagerMode = false,
                                                onEdit = { onEditSlide(slide) },
                                                onMoveUp = { onMoveSlideUp(slides, idx) },
                                                onMoveDown = { onMoveSlideDown(slides, idx) },
                                                onDelete = { onDeleteSlide(slide) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- TAB 1: RESIZABLE TABLES (Rabindranath Literature, etc.) ---
                    1 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (tables.isEmpty()) {
                                item {
                                    EmptyStudyState(
                                        title = "No tables yet",
                                        subtitle = "Create a structured table (e.g., রবীন্দ্রনাথের সাহিত্যকর্ম, সংবিধানের অনুচ্ছেদ) and resize font anytime with Aa.",
                                        actionLabel = "Create Table",
                                        onAction = { onAddTable(0L) },
                                    )
                                }
                            } else {
                                items(tables, key = { it.id }) { table ->
                                    StyledStudyTableCard(
                                        table = table,
                                        fontScale = readerPrefs.fontScale,
                                        preferSerifBengali = readerPrefs.preferSerifBengali,
                                        accentColor = accent,
                                        onEditTable = { onEditTable(table) },
                                        onDeleteTable = { onDeleteTable(table) },
                                        onQuickAddRow = { onEditTable(table) },
                                    )
                                }
                            }
                        }
                    }

                    // --- TAB 2: SOURCES (Notes, Video Links, PDFs, Articles) ---
                    2 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (sources.isEmpty()) {
                                item {
                                    EmptyStudyState(
                                        title = "No study notes or links yet",
                                        subtitle = "Keep all your lecture video links, PDF references, and written notes in one place.",
                                        actionLabel = "Add Source",
                                        onAction = { onAddSource(0L) },
                                    )
                                }
                            } else {
                                items(sources, key = { it.id }) { source ->
                                    SourceCard(
                                        source = source,
                                        fontScale = readerPrefs.fontScale,
                                        preferSerifBengali = readerPrefs.preferSerifBengali,
                                        accent = accent,
                                        onOpenLink = { rawUrl ->
                                            runCatching {
                                                val safeUri = Uri.parse(rawUrl)
                                                context.startActivity(Intent(Intent.ACTION_VIEW, safeUri))
                                            }
                                        },
                                        onEdit = { onEditSource(source) },
                                        onDelete = { onDeleteSource(source) },
                                    )
                                }
                            }
                        }
                    }

                    // --- TAB 3: TOPIC FLASHCARDS ---
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (cards.isNotEmpty()) {
                                item {
                                    Button(
                                        onClick = onPracticeDeck,
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("topic_practice_cards_button"),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Study ${cards.size} Flashcards (3D Flip)", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (cards.isEmpty()) {
                                item {
                                    EmptyStudyState(
                                        title = "No flashcards for this topic yet",
                                        subtitle = "Turn key facts from your slides & tables into colorful recall cards.",
                                        actionLabel = "Add Flashcard",
                                        onAction = onAddFlashcard,
                                    )
                                }
                            } else {
                                items(cards, key = { it.id }) { card ->
                                    val mastery = MasteryStatus.fromKey(card.mastery)
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .background(jewelBrush(card.colorKey))
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Surface(
                                                    color = Color.White.copy(alpha = 0.22f),
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = "${card.badge} • ${mastery.label.uppercase()}",
                                                        fontFamily = SpaceGroteskFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                                Row {
                                                    IconButton(onClick = { onEditFlashcard(card) }) {
                                                        Icon(Icons.Default.Edit, contentDescription = "Edit card", tint = Color.White, modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(onClick = { onDeleteFlashcard(card) }) {
                                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete card", tint = Color.White, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = card.front,
                                                fontFamily = readingFontFamily(readerPrefs.preferSerifBengali),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (15f * readerPrefs.fontScale).sp,
                                                lineHeight = (22f * readerPrefs.fontScale).sp,
                                                color = Color.White,
                                            )
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = card.back,
                                                    fontFamily = readingFontFamily(readerPrefs.preferSerifBengali),
                                                    fontSize = (13.5f * readerPrefs.fontScale).sp,
                                                    lineHeight = (20f * readerPrefs.fontScale).sp,
                                                    color = Color.White.copy(alpha = 0.95f),
                                                    modifier = Modifier.padding(10.dp),
                                                )
                                            }
                                        }
                                    }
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
private fun SlideCard(
    slide: StudySlide,
    fontScale: Float,
    preferSerifBengali: Boolean,
    index: Int,
    totalCount: Int,
    isPagerMode: Boolean,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = CardColorKey.fromKey(slide.colorKey)
    val fontFamily = readingFontFamily(preferSerifBengali)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isPagerMode) Modifier.padding(vertical = 8.dp) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.5.dp, palette.endColor.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isPagerMode) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        ) {
            // Top colorful serial header bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(jewelBrush(slide.colorKey))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = slide.badge,
                                color = Color.White,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = "#${index + 1}/$totalCount",
                            color = Color.White.copy(alpha = 0.85f),
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 12.sp,
                        )
                    }
                    Row {
                        IconButton(onClick = onMoveUp, enabled = index > 0) {
                            Icon(
                                Icons.Default.ArrowUpward,
                                contentDescription = "Move slide earlier",
                                tint = Color.White.copy(alpha = if (index > 0) 1f else 0.35f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                            Icon(
                                Icons.Default.ArrowDownward,
                                contentDescription = "Move slide later",
                                tint = Color.White.copy(alpha = if (index < totalCount - 1) 1f else 0.35f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_slide_${slide.id}")) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit slide", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete slide", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = slide.title,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (19f * fontScale).sp,
                    lineHeight = (27f * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = slide.body,
                    fontFamily = fontFamily,
                    fontSize = (15.5f * fontScale).sp,
                    lineHeight = (25f * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                )
                if (!slide.highlight.isNullOrBlank()) {
                    Surface(
                        color = SaffronGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = SaffronGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = slide.highlight,
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (13.5f * fontScale).sp,
                                lineHeight = (20f * fontScale).sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                DateStampRow(updatedAt = slide.updatedAt ?: slide.createdAt)
            }
        }
    }
}

@Composable
private fun SourceCard(
    source: StudySource,
    fontScale: Float,
    preferSerifBengali: Boolean,
    accent: Color,
    onOpenLink: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val kind = SourceKind.fromKey(source.kind)
    val icon = when (kind) {
        SourceKind.VIDEO -> Icons.Rounded.PlayCircle
        SourceKind.PDF_LINK -> Icons.Rounded.PictureAsPdf
        SourceKind.ARTICLE -> Icons.Rounded.Link
        SourceKind.NOTE -> Icons.Rounded.Description
    }
    val kindColor = when (kind) {
        SourceKind.VIDEO -> Color(0xFFE11D48)
        SourceKind.PDF_LINK -> Color(0xFFD97706)
        SourceKind.ARTICLE -> Color(0xFF0284C7)
        SourceKind.NOTE -> accent
    }
    var expanded by remember(source.id) { mutableStateOf(kind == SourceKind.NOTE) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (kind == SourceKind.NOTE) expanded = !expanded
                else source.url?.takeIf { it.isNotBlank() }?.let(onOpenLink)
            },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(kindColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = kind.label, tint = kindColor, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SerialBadge(text = kind.label.uppercase(), color = kindColor)
                        if (!source.duration.isNullOrBlank()) {
                            Text(
                                text = source.duration,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = source.title,
                        fontFamily = readingFontFamily(preferSerifBengali),
                        fontWeight = FontWeight.Bold,
                        fontSize = (15.5f * fontScale).sp,
                        lineHeight = (22f * fontScale).sp,
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit source", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete source", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (!source.noteText.isNullOrBlank() && (expanded || kind != SourceKind.NOTE)) {
                Text(
                    text = source.noteText,
                    fontFamily = readingFontFamily(preferSerifBengali),
                    fontSize = (14.5f * fontScale).sp,
                    lineHeight = (23f * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                )
            }

            if (!source.url.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kindColor.copy(alpha = 0.1f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenLink(source.url) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = kindColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (kind == SourceKind.VIDEO) "Open Video Link" else "Open Resource Link",
                            color = kindColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            DateStampRow(updatedAt = source.updatedAt ?: source.createdAt)
        }
    }
}
