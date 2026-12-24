package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.JewelAmberEnd
import com.example.ui.theme.JewelAmberStart
import com.example.ui.theme.JewelCoralEnd
import com.example.ui.theme.JewelCoralStart
import com.example.ui.theme.JewelCyanEnd
import com.example.ui.theme.JewelCyanStart
import com.example.ui.theme.JewelEmeraldEnd
import com.example.ui.theme.JewelEmeraldStart
import com.example.ui.theme.JewelIndigoEnd
import com.example.ui.theme.JewelIndigoStart
import com.example.ui.theme.JewelRoseEnd
import com.example.ui.theme.JewelRoseStart
import com.example.ui.theme.JewelVioletEnd
import com.example.ui.theme.JewelVioletStart
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Locale

enum class CardColorKey(
    val displayName: String,
    val startColor: Color,
    val endColor: Color,
) {
    INDIGO("Indigo", JewelIndigoStart, JewelIndigoEnd),
    EMERALD("Emerald", JewelEmeraldStart, JewelEmeraldEnd),
    CORAL("Coral", JewelCoralStart, JewelCoralEnd),
    AMBER("Amber", JewelAmberStart, JewelAmberEnd),
    CYAN("Cyan", JewelCyanStart, JewelCyanEnd),
    VIOLET("Violet", JewelVioletStart, JewelVioletEnd),
    ROSE("Rose", JewelRoseStart, JewelRoseEnd);

    companion object {
        fun fromKey(raw: String?): CardColorKey =
            entries.firstOrNull { it.name == raw } ?: INDIGO
    }
}

enum class SubjectIconKey(val label: String) {
    BOOK("Literature"),
    GAVEL("Constitution"),
    TRANSLATE("English"),
    SCIENCE("Science"),
    GLOBE("Bangladesh"),
    HISTORY("History"),
    LIGHTBULB("Mental Ability");

    companion object {
        fun fromKey(raw: String?): SubjectIconKey =
            entries.firstOrNull { it.name == raw } ?: BOOK
    }
}

enum class SourceKind(val label: String) {
    NOTE("Study Note"),
    VIDEO("Video Link"),
    PDF_LINK("PDF / Slide Link"),
    ARTICLE("Article Link");

    companion object {
        fun fromKey(raw: String?): SourceKind =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class MasteryStatus(val label: String) {
    NEW("New"),
    LEARNING("Learning"),
    HARD("Hard"),
    MASTERED("Mastered");

    companion object {
        fun fromKey(raw: String?): MasteryStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val starterSeeded: Boolean = false,
    val fontScale: Double = 1.0,
    val preferSerifBengali: Boolean = false,
    val streakCount: Long = 0L,
    val dailyGoal: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val code: String = "SUB",
    val colorKey: String = CardColorKey.INDIGO.name,
    val iconKey: String = SubjectIconKey.BOOK.name,
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Topic(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val title: String = "",
    val badge: String = "TOPIC 01",
    val summary: String? = null,
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudySlide(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val topicId: String = "",
    val badge: String = "SLIDE 01",
    val orderIndex: Long = 0L,
    val title: String = "",
    val body: String = "",
    val highlight: String? = null,
    val colorKey: String = CardColorKey.INDIGO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TableRowData(
    val cells: List<String> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class StudyTable(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val topicId: String = "",
    val title: String = "",
    val description: String? = null,
    val columns: List<String> = emptyList(),
    val rows: List<TableRowData> = emptyList(),
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudySource(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val topicId: String = "",
    val title: String = "",
    val kind: String = SourceKind.NOTE.name,
    val url: String? = null,
    val noteText: String? = null,
    val duration: String? = null,
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val topicId: String = "",
    val front: String = "",
    val back: String = "",
    val hint: String? = null,
    val badge: String = "BCS",
    val colorKey: String = CardColorKey.EMERALD.name,
    val mastery: String = MasteryStatus.NEW.name,
    val reviewCount: Long = 0L,
    val correctCount: Long = 0L,
    val streakCount: Long = 0L,
    @ServerTimestamp val lastReviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class RecentItemType(val label: String) {
    SUBJECT("Subject"),
    TOPIC("Topic"),
    SLIDE("Slide"),
    TABLE("Table"),
    SOURCE("Source"),
    FLASHCARD("Flashcard"),
}

data class RecentEditEntry(
    val id: String,
    val type: RecentItemType,
    val title: String,
    val subtitle: String,
    val subjectId: String,
    val topicId: String?,
    val updatedAt: Timestamp?,
)

data class StudyLibrarySnapshot(
    val profile: UserProfile? = null,
    val subjects: List<Subject> = emptyList(),
    val topics: List<Topic> = emptyList(),
    val slides: List<StudySlide> = emptyList(),
    val tables: List<StudyTable> = emptyList(),
    val sources: List<StudySource> = emptyList(),
    val flashcards: List<Flashcard> = emptyList(),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatStudyDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}

fun formatStudyDateTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Syncing…"
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}
