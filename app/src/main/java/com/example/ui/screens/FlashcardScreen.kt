package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardColorKey
import com.example.data.Flashcard
import com.example.data.MasteryStatus
import com.example.data.ReaderPreferences
import com.example.data.StudyLibrarySnapshot
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.readingFontFamily
import com.example.ui.theme.RecallAgain
import com.example.ui.theme.RecallGood
import com.example.ui.theme.RecallHard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    library: StudyLibrarySnapshot,
    readerPrefs: ReaderPreferences,
    initialSubjectId: String? = null,
    initialTopicId: String? = null,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onOpenFontControls: () -> Unit,
    onAddFlashcard: () -> Unit,
    onRateCard: (Flashcard, MasteryStatus) -> Unit,
    onJumpToTopic: (subjectId: String, topicId: String) -> Unit,
) {
    var selectedSubjectId by remember(initialSubjectId) { mutableStateOf(initialSubjectId) }
    var selectedMasteryFilter by remember { mutableStateOf<MasteryStatus?>(null) }
    var isShuffled by remember { mutableStateOf(false) }
    var sessionSeed by remember { mutableIntStateOf(0) }

    val baseDeck = remember(
        library.flashcards,
        selectedSubjectId,
        initialTopicId,
        selectedMasteryFilter,
        isShuffled,
        sessionSeed,
    ) {
        val filtered = library.flashcards.filter { card ->
            (initialTopicId == null || card.topicId == initialTopicId) &&
                (selectedSubjectId == null || card.subjectId == selectedSubjectId) &&
                (selectedMasteryFilter == null || MasteryStatus.fromKey(card.mastery) == selectedMasteryFilter)
        }
        if (isShuffled) filtered.shuffled() else filtered
    }

    var currentIndex by remember(baseDeck.map { it.id }, sessionSeed) { mutableIntStateOf(0) }
    var isFlipped by remember(currentIndex, sessionSeed) { mutableStateOf(false) }
    var showHint by remember(currentIndex, sessionSeed) { mutableStateOf(false) }
    var dragOffsetX by remember(currentIndex, sessionSeed) { mutableFloatStateOf(0f) }

    var sessionGotIt by remember(sessionSeed, selectedSubjectId, initialTopicId, selectedMasteryFilter) { mutableIntStateOf(0) }
    var sessionStreak by remember(sessionSeed, selectedSubjectId, initialTopicId, selectedMasteryFilter) { mutableIntStateOf(0) }
    val missedCardIds = remember(sessionSeed, selectedSubjectId, initialTopicId, selectedMasteryFilter) { mutableStateListOf<String>() }

    // Keep track of card count metrics across whole filtered subject/topic
    val metricPool = remember(library.flashcards, selectedSubjectId, initialTopicId) {
        library.flashcards.filter {
            (initialTopicId == null || it.topicId == initialTopicId) &&
                (selectedSubjectId == null || it.subjectId == selectedSubjectId)
        }
    }
    val masteredCount = metricPool.count { MasteryStatus.fromKey(it.mastery) == MasteryStatus.MASTERED }
    val learningCount = metricPool.count { MasteryStatus.fromKey(it.mastery) == MasteryStatus.LEARNING || MasteryStatus.fromKey(it.mastery) == MasteryStatus.HARD }
    val newCount = metricPool.count { MasteryStatus.fromKey(it.mastery) == MasteryStatus.NEW }

    val density = LocalDensity.current.density
    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "flashcard_flip",
    )

    val handleRate: (Flashcard, MasteryStatus) -> Unit = { card, status ->
        onRateCard(card, status)
        when (status) {
            MasteryStatus.MASTERED -> {
                sessionGotIt++
                sessionStreak++
            }
            MasteryStatus.HARD -> {
                missedCardIds.add(card.id)
            }
            else -> {
                sessionStreak = 0
                missedCardIds.add(card.id)
            }
        }
        dragOffsetX = 0f
        isFlipped = false
        showHint = false
        currentIndex++
    }

    LaunchedEffect(dragOffsetX) {
        // Guard threshold animation reset only when idle
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("flashcard_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Recall Decks", fontWeight = FontWeight.Bold)
                        if (sessionStreak > 0) {
                            Surface(
                                color = SaffronGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = SaffronGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "$sessionStreak",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = SaffronGold,
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            isShuffled = !isShuffled
                            sessionSeed++
                        },
                        modifier = Modifier.testTag("flashcard_shuffle_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle deck",
                            tint = if (isShuffled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenFontControls, modifier = Modifier.testTag("flashcard_font_button")) {
                        Icon(Icons.Default.FormatSize, contentDescription = "Resize flashcard font")
                    }
                    IconButton(onClick = onAddFlashcard, modifier = Modifier.testTag("flashcard_add_button")) {
                        Icon(Icons.Default.Add, contentDescription = "Create flashcard")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Colorful mini stats strip (BCS Delta Force vibe!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeckStatusPill("NEW", newCount, Color(0xFF6366F1), selectedMasteryFilter == MasteryStatus.NEW, Modifier.weight(1f)) {
                        selectedMasteryFilter = if (selectedMasteryFilter == MasteryStatus.NEW) null else MasteryStatus.NEW
                    }
                    DeckStatusPill("REVIEW", learningCount, RecallHard, selectedMasteryFilter == MasteryStatus.LEARNING, Modifier.weight(1f)) {
                        selectedMasteryFilter = if (selectedMasteryFilter == MasteryStatus.LEARNING) null else MasteryStatus.LEARNING
                    }
                    DeckStatusPill("MASTERED", masteredCount, RecallGood, selectedMasteryFilter == MasteryStatus.MASTERED, Modifier.weight(1f)) {
                        selectedMasteryFilter = if (selectedMasteryFilter == MasteryStatus.MASTERED) null else MasteryStatus.MASTERED
                    }
                }

                // Subject filter chips
                if (initialTopicId == null && library.subjects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null; sessionSeed++ },
                            label = { Text("All (${library.flashcards.size})") },
                            modifier = Modifier.testTag("deck_filter_all"),
                        )
                        library.subjects.forEach { subj ->
                            val c = library.flashcards.count { it.subjectId == subj.id }
                            FilterChip(
                                selected = selectedSubjectId == subj.id,
                                onClick = { selectedSubjectId = subj.id; sessionSeed++ },
                                label = { Text("${subj.code} ($c)") },
                                modifier = Modifier.testTag("deck_filter_${subj.code.lowercase()}"),
                            )
                        }
                    }
                }

                // Deck Progress Bar
                if (baseDeck.isNotEmpty()) {
                    val progress = (currentIndex.toFloat() / baseDeck.size.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Card ${minOf(currentIndex + 1, baseDeck.size)} of ${baseDeck.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Got it: $sessionGotIt",
                                style = MaterialTheme.typography.labelMedium,
                                color = RecallGood,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    }
                }

                // Main Interactive Card Stage
                if (baseDeck.isEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    EmptyStudyState(
                        title = "No flashcards in this filter",
                        subtitle = "Create colorful recall cards or clear the filter to keep practicing.",
                        actionLabel = if (selectedMasteryFilter != null) "Show All Cards" else "Add Flashcard",
                        onAction = {
                            if (selectedMasteryFilter != null) selectedMasteryFilter = null
                            else onAddFlashcard()
                        },
                    )
                } else if (currentIndex >= baseDeck.size) {
                    // Completion Celebration Card
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 12.dp),
                        shadowElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF065F46), Color(0xFF0D9488), Color(0xFF0284C7))
                                    )
                                )
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = SaffronGold,
                                    modifier = Modifier.size(42.dp),
                                )
                            }
                            Text(
                                text = "দারুণ! Session Complete!",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "You remembered $sessionGotIt of ${baseDeck.size} cards.",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    currentIndex = 0
                                    isFlipped = false
                                    showHint = false
                                    sessionSeed++
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SaffronGold,
                                    contentColor = Color(0xFF1F1400),
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("restart_deck_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Practice Deck Again", fontWeight = FontWeight.Bold)
                            }
                            if (missedCardIds.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        selectedMasteryFilter = MasteryStatus.LEARNING
                                        sessionSeed++
                                    },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("Review Missed Cards (${missedCardIds.distinct().size})", color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    val activeCard = baseDeck[currentIndex]
                    val nextCard = baseDeck.getOrNull(currentIndex + 1)
                    val thirdCard = baseDeck.getOrNull(currentIndex + 2)
                    val activePalette = CardColorKey.fromKey(activeCard.colorKey)
                    val fontFamily = readingFontFamily(readerPrefs.preferSerifBengali)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Depth card 3
                        if (thirdCard != null) {
                            val p3 = CardColorKey.fromKey(thirdCard.colorKey)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .height(340.dp)
                                    .offset(y = 26.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Brush.linearGradient(listOf(p3.startColor, p3.endColor)))
                                    .alpha(0.55f)
                            )
                        }
                        // Depth card 2
                        if (nextCard != null) {
                            val p2 = CardColorKey.fromKey(nextCard.colorKey)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.93f)
                                    .height(355.dp)
                                    .offset(y = 14.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Brush.linearGradient(listOf(p2.startColor, p2.endColor)))
                                    .alpha(0.78f)
                            )
                        }

                        // Active 3D-Flip + Swipeable Flashcard
                        val showBack = rotationY > 90f
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(390.dp)
                                .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                                .graphicsLayer {
                                    this.rotationY = rotationY
                                    this.rotationZ = (dragOffsetX / 35f).coerceIn(-12f, 12f)
                                    cameraDistance = 14f * density
                                }
                                .pointerInput(activeCard.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            when {
                                                dragOffsetX > 220f -> handleRate(activeCard, MasteryStatus.MASTERED)
                                                dragOffsetX < -220f -> handleRate(activeCard, MasteryStatus.LEARNING)
                                                else -> dragOffsetX = 0f
                                            }
                                        },
                                        onDragCancel = { dragOffsetX = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            dragOffsetX += dragAmount
                                        }
                                    )
                                }
                                .clickable { isFlipped = !isFlipped }
                                .testTag("active_flashcard"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (!showBack) {
                                            Brush.linearGradient(
                                                listOf(activePalette.startColor, activePalette.endColor)
                                            )
                                        } else {
                                            Brush.linearGradient(
                                                listOf(Color(0xFF0F172A), Color(0xFF1E293B))
                                            )
                                        }
                                    )
                                    .graphicsLayer {
                                        // Mirror back face so text reads left-to-right cleanly!
                                        if (showBack) this.rotationY = 180f
                                    }
                                    .padding(22.dp),
                            ) {
                                // Subtle decorative circle watermark
                                Box(
                                    modifier = Modifier
                                        .size(180.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 55.dp, y = (-55).dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                )

                                // Swipe feedback stamps
                                if (abs(dragOffsetX) > 40f) {
                                    val isRight = dragOffsetX > 0
                                    Surface(
                                        color = if (isRight) RecallGood else RecallAgain,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .align(if (isRight) Alignment.TopStart else Alignment.TopEnd)
                                            .padding(top = 42.dp),
                                    ) {
                                        Text(
                                            text = if (isRight) "মনে আছে ✓" else "আবার পড়ি ↺",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    // Top badge row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            color = Color.White.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text(
                                                text = activeCard.badge,
                                                color = Color.White,
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                        Surface(
                                            color = if (showBack) RecallGood.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(999.dp),
                                        ) {
                                            Text(
                                                text = if (showBack) "ANSWER" else "QUESTION",
                                                color = Color.White,
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    // Center scrollable content (scales nicely with Aa!)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .padding(vertical = 12.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = if (!showBack) activeCard.front else activeCard.back,
                                            fontFamily = fontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (20f * readerPrefs.fontScale).sp,
                                            lineHeight = (30f * readerPrefs.fontScale).sp,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                        )

                                        if (!showBack && !activeCard.hint.isNullOrBlank()) {
                                            Spacer(Modifier.height(14.dp))
                                            AnimatedVisibility(visible = showHint) {
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.24f),
                                                    shape = RoundedCornerShape(12.dp),
                                                ) {
                                                    Text(
                                                        text = "💡 ${activeCard.hint}",
                                                        fontFamily = fontFamily,
                                                        fontSize = (13.5f * readerPrefs.fontScale.coerceAtMost(1.3f)).sp,
                                                        color = Color.White.copy(alpha = 0.95f),
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    )
                                                }
                                            }
                                            if (!showHint) {
                                                Surface(
                                                    color = Color.White.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { showHint = true }
                                                        .testTag("show_hint_button"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    ) {
                                                        Icon(Icons.Rounded.Lightbulb, null, tint = SaffronGold, modifier = Modifier.size(16.dp))
                                                        Text("Show Hint", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }

                                        if (showBack) {
                                            Spacer(Modifier.height(14.dp))
                                            Surface(
                                                color = Color.White.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { onJumpToTopic(activeCard.subjectId, activeCard.topicId) },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Icon(Icons.Rounded.AutoStories, null, tint = SaffronGold, modifier = Modifier.size(15.dp))
                                                    Text("Open Source Topic", color = Color.White, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }

                                    // Bottom tap cue
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.TouchApp,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (showBack) "Tap to see question • Rate below" else "Tap to flip • Swipe left/right",
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 11.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom 3-Button Recall Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RecallButton(
                            label = "ভুলে গেছি",
                            sublabel = "Again",
                            color = RecallAgain,
                            icon = Icons.Rounded.Replay,
                            onClick = { handleRate(activeCard, MasteryStatus.LEARNING) },
                            modifier = Modifier.weight(1f).testTag("rate_again_button"),
                        )
                        RecallButton(
                            label = "কঠিন",
                            sublabel = "Hard",
                            color = RecallHard,
                            icon = Icons.Rounded.Warning,
                            onClick = { handleRate(activeCard, MasteryStatus.HARD) },
                            modifier = Modifier.weight(1f).testTag("rate_hard_button"),
                        )
                        RecallButton(
                            label = "মনে আছে!",
                            sublabel = "Got It",
                            color = RecallGood,
                            icon = Icons.Rounded.CheckCircle,
                            onClick = { handleRate(activeCard, MasteryStatus.MASTERED) },
                            modifier = Modifier.weight(1f).testTag("rate_good_button"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckStatusPill(
    label: String,
    count: Int,
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) color else color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (selected) color else color.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$count",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (selected) Color.White else color,
            )
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                color = if (selected) Color.White.copy(alpha = 0.9f) else color,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RecallButton(
    label: String,
    sublabel: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sublabel,
                color = color.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontFamily = SpaceGroteskFamily,
            )
        }
    }
}
