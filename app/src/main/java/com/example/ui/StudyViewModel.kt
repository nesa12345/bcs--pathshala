package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Flashcard
import com.example.data.MasteryStatus
import com.example.data.PreferencesRepository
import com.example.data.ReaderPreferences
import com.example.data.RecentEditEntry
import com.example.data.RecentItemType
import com.example.data.StudyLibrarySnapshot
import com.example.data.StudyRepository
import com.example.data.StudySlide
import com.example.data.StudySource
import com.example.data.StudyTable
import com.example.data.Subject
import com.example.data.Topic
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreMessage
import com.example.ui.theme.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyViewModel(
    private val repository: StudyRepository,
    private val preferencesRepository: PreferencesRepository,
    val currentUserId: String,
    val userDisplayName: String?,
    val userEmail: String?,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val readerPrefs: StateFlow<ReaderPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ReaderPreferences()
        )

    private val baseLibraryFlow = combine(
        repository.observeProfile(currentUserId),
        repository.observeSubjects(currentUserId),
        repository.observeTopics(currentUserId),
    ) { profile, subjects, topics ->
        Triple(profile, subjects, topics)
    }

    private val contentLibraryFlow = combine(
        repository.observeSlides(currentUserId),
        repository.observeTables(currentUserId),
        repository.observeSources(currentUserId),
        repository.observeFlashcards(currentUserId),
    ) { slides, tables, sources, cards ->
        Quad(slides, tables, sources, cards)
    }

    val libraryState: StateFlow<UiState<StudyLibrarySnapshot>> = combine(
        baseLibraryFlow,
        contentLibraryFlow,
    ) { (profile, subjects, topics), (slides, tables, sources, cards) ->
        StudyLibrarySnapshot(
            profile = profile,
            subjects = subjects,
            topics = topics,
            slides = slides,
            tables = tables,
            sources = sources,
            flashcards = cards,
        )
    }
        .map<StudyLibrarySnapshot, UiState<StudyLibrarySnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing study library", rootError)
            emit(UiState.Error(friendlyFirestoreMessage(rootError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileAndSeedIfNeeded(userDisplayName)
            result.onSuccess { seeded ->
                if (seeded) {
                    _events.tryEmit("BCS starter library ready with Rabindranath tables & colorful flashcards!")
                }
            }.onFailure { err ->
                Log.w(TAG, "Initial profile seed failed", err)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Reader Preferences (Font Scale, Bengali Serif, Theme Mode) ---
    fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.8f, 1.8f)
        viewModelScope.launch {
            preferencesRepository.setFontScale(clamped)
            repository.updateProfilePreferences(fontScale = clamped)
        }
    }

    fun stepFontScale(delta: Float) {
        setFontScale(readerPrefs.value.fontScale + delta)
    }

    fun setPreferSerifBengali(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPreferSerifBengali(enabled)
            repository.updateProfilePreferences(preferSerifBengali = enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun updateDailyGoal(goal: Long) {
        viewModelScope.launch {
            repository.updateProfilePreferences(dailyGoal = goal.coerceIn(5L, 200L))
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    // --- Subjects ---
    fun saveSubject(subject: Subject, onSaved: ((String) -> Unit)? = null) {
        runMutation("Subject saved") {
            val res = repository.saveSubject(subject)
            res.onSuccess { id -> onSaved?.invoke(id) }
            res.map { Unit }
        }
    }

    fun deleteSubject(subjectId: String, onDeleted: (() -> Unit)? = null) {
        val snapshot = (libraryState.value as? UiState.Success)?.data ?: return
        runMutation("Subject deleted") {
            repository.deleteSubjectCascade(subjectId, snapshot).also {
                if (it.isSuccess) onDeleted?.invoke()
            }
        }
    }

    // --- Topics ---
    fun saveTopic(topic: Topic, onSaved: ((String) -> Unit)? = null) {
        runMutation("Topic saved") {
            val res = repository.saveTopic(topic)
            res.onSuccess { id -> onSaved?.invoke(id) }
            res.map { Unit }
        }
    }

    fun deleteTopic(topicId: String, onDeleted: (() -> Unit)? = null) {
        val snapshot = (libraryState.value as? UiState.Success)?.data ?: return
        runMutation("Topic deleted") {
            repository.deleteTopicCascade(topicId, snapshot).also {
                if (it.isSuccess) onDeleted?.invoke()
            }
        }
    }

    // --- Slides ---
    fun saveSlide(slide: StudySlide, onSaved: (() -> Unit)? = null) {
        runMutation("Slide saved") {
            repository.saveSlide(slide).map { Unit }.also {
                if (it.isSuccess) onSaved?.invoke()
            }
        }
    }

    fun moveSlideUp(topicSlides: List<StudySlide>, index: Int) {
        if (index <= 0 || index >= topicSlides.size) return
        val current = topicSlides[index]
        val previous = topicSlides[index - 1]
        viewModelScope.launch {
            repository.swapSlideOrder(previous, current)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun moveSlideDown(topicSlides: List<StudySlide>, index: Int) {
        if (index < 0 || index >= topicSlides.lastIndex) return
        val current = topicSlides[index]
        val next = topicSlides[index + 1]
        viewModelScope.launch {
            repository.swapSlideOrder(current, next)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteSlide(slideId: String) {
        runMutation("Slide deleted") { repository.deleteSlide(slideId) }
    }

    // --- Tables ---
    fun saveTable(table: StudyTable, onSaved: (() -> Unit)? = null) {
        runMutation("Table saved") {
            repository.saveTable(table).map { Unit }.also {
                if (it.isSuccess) onSaved?.invoke()
            }
        }
    }

    fun deleteTable(tableId: String) {
        runMutation("Table deleted") { repository.deleteTable(tableId) }
    }

    // --- Sources (Notes & Links) ---
    fun saveSource(source: StudySource, onSaved: (() -> Unit)? = null) {
        runMutation("Source saved") {
            repository.saveSource(source).map { Unit }.also {
                if (it.isSuccess) onSaved?.invoke()
            }
        }
    }

    fun deleteSource(sourceId: String) {
        runMutation("Source deleted") { repository.deleteSource(sourceId) }
    }

    // --- Flashcards ---
    fun saveFlashcard(card: Flashcard, onSaved: (() -> Unit)? = null) {
        runMutation("Flashcard saved") {
            repository.saveFlashcard(card).map { Unit }.also {
                if (it.isSuccess) onSaved?.invoke()
            }
        }
    }

    fun rateFlashcard(card: Flashcard, mastery: MasteryStatus) {
        viewModelScope.launch {
            repository.rateFlashcard(card, mastery)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteFlashcard(cardId: String) {
        runMutation("Flashcard deleted") { repository.deleteFlashcard(cardId) }
    }

    // --- Backend Data Backup / Restore ---
    fun exportJson(snapshot: StudyLibrarySnapshot): String =
        repository.exportLibraryToJson(snapshot)

    fun importJson(rawJson: String) {
        runMutation(successMessage = null) {
            repository.importLibraryFromJson(rawJson).map { count ->
                _events.tryEmit("Imported $count study items to cloud!")
            }
        }
    }

    fun reloadStarterPack() {
        runMutation("BCS starter pack synced!") {
            repository.reloadStarterPack()
        }
    }

    fun buildRecentEdits(snapshot: StudyLibrarySnapshot): List<RecentEditEntry> {
        val entries = mutableListOf<RecentEditEntry>()
        snapshot.subjects.forEach {
            entries.add(RecentEditEntry(it.id, RecentItemType.SUBJECT, it.title, it.code, it.id, null, it.updatedAt ?: it.createdAt))
        }
        snapshot.topics.forEach {
            entries.add(RecentEditEntry(it.id, RecentItemType.TOPIC, it.title, it.badge, it.subjectId, it.id, it.updatedAt ?: it.createdAt))
        }
        snapshot.slides.forEach {
            entries.add(RecentEditEntry(it.id, RecentItemType.SLIDE, it.title, it.badge, it.subjectId, it.topicId, it.updatedAt ?: it.createdAt))
        }
        snapshot.tables.forEach {
            entries.add(RecentEditEntry(it.id, RecentItemType.TABLE, it.title, "${it.rows.size} rows", it.subjectId, it.topicId, it.updatedAt ?: it.createdAt))
        }
        snapshot.sources.forEach {
            entries.add(RecentEditEntry(it.id, RecentItemType.SOURCE, it.title, it.kind, it.subjectId, it.topicId, it.updatedAt ?: it.createdAt))
        }
        snapshot.flashcards.forEach {
            entries.add(RecentEditEntry(it.id, RecentItemType.FLASHCARD, it.front.lines().firstOrNull().orEmpty(), it.badge, it.subjectId, it.topicId, it.updatedAt ?: it.createdAt))
        }
        return entries.sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
    }

    private fun runMutation(successMessage: String?, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.onSuccess {
                    if (!successMessage.isNullOrBlank()) _events.tryEmit(successMessage)
                }.onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err))
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private companion object {
        const val TAG = "StudyViewModel"
    }
}
