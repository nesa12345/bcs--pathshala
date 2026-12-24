package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing study data.")

    private fun sanitizeId(raw: String?): String {
        val cleaned = raw.orEmpty().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        if (cleaned.isNotBlank() && cleaned.length <= 120) return cleaned
        return "id_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun subjectsCol(uid: String) = userDoc(uid).collection("subjects")
    private fun topicsCol(uid: String) = userDoc(uid).collection("topics")
    private fun slidesCol(uid: String) = userDoc(uid).collection("slides")
    private fun tablesCol(uid: String) = userDoc(uid).collection("tables")
    private fun sourcesCol(uid: String) = userDoc(uid).collection("sources")
    private fun flashcardsCol(uid: String) = userDoc(uid).collection("flashcards")

    // --- Real-Time Observations ---
    fun observeProfile(userId: String): Flow<UserProfile?> =
        userDoc(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAndRethrow(userId, OperationType.GET, "users/$userId")

    fun observeSubjects(userId: String): Flow<List<Subject>> =
        subjectsCol(userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(userId, OperationType.LIST, "users/$userId/subjects")

    fun observeTopics(userId: String): Flow<List<Topic>> =
        topicsCol(userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Topic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(userId, OperationType.LIST, "users/$userId/topics")

    fun observeSlides(userId: String): Flow<List<StudySlide>> =
        slidesCol(userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudySlide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<StudySlide> { it.orderIndex }.thenBy { it.badge })
            }
            .logAndRethrow(userId, OperationType.LIST, "users/$userId/slides")

    fun observeTables(userId: String): Flow<List<StudyTable>> =
        tablesCol(userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc -> parseTableDocument(doc) }
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(userId, OperationType.LIST, "users/$userId/tables")

    fun observeSources(userId: String): Flow<List<StudySource>> =
        sourcesCol(userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(StudySource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(userId, OperationType.LIST, "users/$userId/sources")

    fun observeFlashcards(userId: String): Flow<List<Flashcard>> =
        flashcardsCol(userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Flashcard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(userId, OperationType.LIST, "users/$userId/flashcards")

    private fun parseTableDocument(doc: DocumentSnapshot): StudyTable? {
        val data = doc.data ?: return null
        val columns = (data["columns"] as? List<*>)?.map { it?.toString().orEmpty() } ?: emptyList()
        val rawRows = (data["rows"] as? List<*>) ?: emptyList<Any>()
        val rows = rawRows.mapNotNull { rowItem ->
            val rowMap = rowItem as? Map<*, *> ?: return@mapNotNull null
            val cells = (rowMap["cells"] as? List<*>)?.map { it?.toString().orEmpty() } ?: emptyList()
            TableRowData(cells = cells)
        }
        return StudyTable(
            id = doc.id,
            subjectId = data["subjectId"] as? String ?: "",
            topicId = data["topicId"] as? String ?: "",
            title = data["title"] as? String ?: "",
            description = data["description"] as? String,
            columns = columns,
            rows = rows,
            orderIndex = (data["orderIndex"] as? Number)?.toLong() ?: 0L,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
    }

    private fun <T> Flow<T>.logAndRethrow(
        expectedUid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Profile & Starter Seeding ---
    suspend fun ensureProfileAndSeedIfNeeded(displayName: String?): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val profilePath = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            val alreadySeeded = snap.exists() && (snap.getBoolean("starterSeeded") == true)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName?.take(100),
                    "starterSeeded" to false,
                    "fontScale" to 1.0,
                    "preferSerifBengali" to false,
                    "streakCount" to 1L,
                    "dailyGoal" to 20L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                userDoc(uid).set(payload).await()
            }
            if (!alreadySeeded) {
                seedStarterPackInternal(uid)
                userDoc(uid).update(
                    mapOf(
                        "starterSeeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(true)
            } else {
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    suspend fun reloadStarterPack(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            seedStarterPackInternal(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun seedStarterPackInternal(uid: String) {
        val batch = db.batch()
        StarterStudyPack.subjects.forEach { s ->
            batch.set(
                subjectsCol(uid).document(s.id),
                mapOf(
                    "title" to s.title,
                    "subtitle" to s.subtitle,
                    "code" to s.code,
                    "colorKey" to s.colorKey.name,
                    "iconKey" to s.iconKey.name,
                    "orderIndex" to s.orderIndex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        StarterStudyPack.topics.forEach { t ->
            batch.set(
                topicsCol(uid).document(t.id),
                mapOf(
                    "subjectId" to t.subjectId,
                    "title" to t.title,
                    "badge" to t.badge,
                    "summary" to t.summary,
                    "orderIndex" to t.orderIndex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        StarterStudyPack.slides.forEach { s ->
            val data = mapOf(
                "subjectId" to s.subjectId,
                "topicId" to s.topicId,
                "badge" to s.badge,
                "orderIndex" to s.orderIndex,
                "title" to s.title,
                "body" to s.body,
                "highlight" to s.highlight,
                "colorKey" to s.colorKey.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(slidesCol(uid).document(s.id), data)
        }
        StarterStudyPack.tables.forEach { tbl ->
            val rowMaps = tbl.rows.map { mapOf("cells" to it) }
            batch.set(
                tablesCol(uid).document(tbl.id),
                mapOf(
                    "subjectId" to tbl.subjectId,
                    "topicId" to tbl.topicId,
                    "title" to tbl.title,
                    "description" to tbl.description,
                    "columns" to tbl.columns,
                    "rows" to rowMaps,
                    "orderIndex" to tbl.orderIndex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        StarterStudyPack.sources.forEach { src ->
            val data = mapOf(
                "subjectId" to src.subjectId,
                "topicId" to src.topicId,
                "title" to src.title,
                "kind" to src.kind.name,
                "url" to src.url,
                "noteText" to src.noteText,
                "duration" to src.duration,
                "orderIndex" to src.orderIndex,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(sourcesCol(uid).document(src.id), data)
        }
        StarterStudyPack.flashcards.forEach { fc ->
            val data = mapOf(
                "subjectId" to fc.subjectId,
                "topicId" to fc.topicId,
                "front" to fc.front,
                "back" to fc.back,
                "hint" to fc.hint,
                "badge" to fc.badge,
                "colorKey" to fc.colorKey.name,
                "mastery" to MasteryStatus.NEW.name,
                "reviewCount" to 0L,
                "correctCount" to 0L,
                "streakCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(flashcardsCol(uid).document(fc.id), data)
        }
        batch.commit().await()
    }

    suspend fun updateProfilePreferences(
        fontScale: Float? = null,
        preferSerifBengali: Boolean? = null,
        dailyGoal: Long? = null,
        streakCount: Long? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            fontScale?.let { updates["fontScale"] = it.toDouble().coerceIn(0.8, 1.8) }
            preferSerifBengali?.let { updates["preferSerifBengali"] = it }
            dailyGoal?.let { updates["dailyGoal"] = it.coerceIn(1L, 500L) }
            streakCount?.let { updates["streakCount"] = it.coerceIn(0L, 100000L) }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Subjects CRUD ---
    suspend fun saveSubject(subject: Subject): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/subjects"
        return try {
            val uid = requireUserId()
            require(subject.title.isNotBlank()) { "Subject title cannot be empty." }
            require(subject.title.length <= 120) { "Subject title is too long (max 120)." }
            val code = subject.code.trim().uppercase().take(12).ifBlank { "SUB" }
            val isNew = subject.id.isBlank()
            val docRef = if (isNew) subjectsCol(uid).document() else subjectsCol(uid).document(subject.id)
            path = docRef.path
            if (isNew) {
                val payload = mapOf(
                    "title" to subject.title.trim(),
                    "subtitle" to subject.subtitle?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                    "code" to code,
                    "colorKey" to CardColorKey.fromKey(subject.colorKey).name,
                    "iconKey" to SubjectIconKey.fromKey(subject.iconKey).name,
                    "orderIndex" to subject.orderIndex.coerceIn(0L, 10000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "title" to subject.title.trim(),
                    "code" to code,
                    "colorKey" to CardColorKey.fromKey(subject.colorKey).name,
                    "iconKey" to SubjectIconKey.fromKey(subject.iconKey).name,
                    "orderIndex" to subject.orderIndex.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                subject.subtitle?.trim()?.take(160)?.let { payload["subtitle"] = it }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (subject.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubjectCascade(subjectId: String, library: StudyLibrarySnapshot): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batch = db.batch()
            batch.delete(subjectsCol(uid).document(subjectId))
            library.topics.filter { it.subjectId == subjectId }.forEach { batch.delete(topicsCol(uid).document(it.id)) }
            library.slides.filter { it.subjectId == subjectId }.forEach { batch.delete(slidesCol(uid).document(it.id)) }
            library.tables.filter { it.subjectId == subjectId }.forEach { batch.delete(tablesCol(uid).document(it.id)) }
            library.sources.filter { it.subjectId == subjectId }.forEach { batch.delete(sourcesCol(uid).document(it.id)) }
            library.flashcards.filter { it.subjectId == subjectId }.forEach { batch.delete(flashcardsCol(uid).document(it.id)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/subjects/$subjectId")
            Result.failure(e)
        }
    }

    // --- Topics CRUD ---
    suspend fun saveTopic(topic: Topic): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/topics"
        return try {
            val uid = requireUserId()
            require(topic.subjectId.isNotBlank()) { "Please select a subject." }
            require(topic.title.isNotBlank()) { "Topic title cannot be empty." }
            val badge = topic.badge.trim().take(32).ifBlank { "TOPIC 01" }
            val isNew = topic.id.isBlank()
            val docRef = if (isNew) topicsCol(uid).document() else topicsCol(uid).document(topic.id)
            path = docRef.path
            if (isNew) {
                val payload = mapOf(
                    "subjectId" to topic.subjectId,
                    "title" to topic.title.trim().take(160),
                    "badge" to badge,
                    "summary" to topic.summary?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                    "orderIndex" to topic.orderIndex.coerceIn(0L, 10000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "subjectId" to topic.subjectId,
                    "title" to topic.title.trim().take(160),
                    "badge" to badge,
                    "orderIndex" to topic.orderIndex.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                topic.summary?.trim()?.take(600)?.let { payload["summary"] = it }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (topic.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTopicCascade(topicId: String, library: StudyLibrarySnapshot): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batch = db.batch()
            batch.delete(topicsCol(uid).document(topicId))
            library.slides.filter { it.topicId == topicId }.forEach { batch.delete(slidesCol(uid).document(it.id)) }
            library.tables.filter { it.topicId == topicId }.forEach { batch.delete(tablesCol(uid).document(it.id)) }
            library.sources.filter { it.topicId == topicId }.forEach { batch.delete(sourcesCol(uid).document(it.id)) }
            library.flashcards.filter { it.topicId == topicId }.forEach { batch.delete(flashcardsCol(uid).document(it.id)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/topics/$topicId")
            Result.failure(e)
        }
    }

    // --- Slides CRUD & Serial Reordering ---
    suspend fun saveSlide(slide: StudySlide): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/slides"
        return try {
            val uid = requireUserId()
            require(slide.title.isNotBlank()) { "Slide title cannot be empty." }
            require(slide.body.isNotBlank()) { "Slide content cannot be empty." }
            val badge = slide.badge.trim().take(32).ifBlank { "SLIDE" }
            val isNew = slide.id.isBlank()
            val docRef = if (isNew) slidesCol(uid).document() else slidesCol(uid).document(slide.id)
            path = docRef.path
            if (isNew) {
                val payload = mapOf(
                    "subjectId" to slide.subjectId,
                    "topicId" to slide.topicId,
                    "badge" to badge,
                    "orderIndex" to slide.orderIndex.coerceIn(0L, 10000L),
                    "title" to slide.title.trim().take(200),
                    "body" to slide.body.trim().take(8000),
                    "highlight" to slide.highlight?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                    "colorKey" to CardColorKey.fromKey(slide.colorKey).name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "subjectId" to slide.subjectId,
                    "topicId" to slide.topicId,
                    "badge" to badge,
                    "orderIndex" to slide.orderIndex.coerceIn(0L, 10000L),
                    "title" to slide.title.trim().take(200),
                    "body" to slide.body.trim().take(8000),
                    "colorKey" to CardColorKey.fromKey(slide.colorKey).name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                slide.highlight?.trim()?.take(1000)?.let { payload["highlight"] = it }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (slide.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun swapSlideOrder(first: StudySlide, second: StudySlide): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batch = db.batch()
            val firstNewOrder = if (first.orderIndex == second.orderIndex) second.orderIndex + 1L else second.orderIndex
            val secondNewOrder = first.orderIndex
            batch.update(
                slidesCol(uid).document(first.id),
                mapOf("orderIndex" to firstNewOrder, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                slidesCol(uid).document(second.id),
                mapOf("orderIndex" to secondNewOrder, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/slides")
            Result.failure(e)
        }
    }

    suspend fun deleteSlide(slideId: String): Result<Unit> = deleteDoc("slides", slideId)

    // --- Structured Tables CRUD ---
    suspend fun saveTable(table: StudyTable): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/tables"
        return try {
            val uid = requireUserId()
            require(table.title.isNotBlank()) { "Table title cannot be empty." }
            val cleanCols = table.columns.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            require(cleanCols.isNotEmpty()) { "Add at least one column header." }
            val cleanRows = table.rows.take(200).map { row ->
                val padded = List(cleanCols.size) { idx -> row.cells.getOrNull(idx)?.trim().orEmpty() }
                mapOf("cells" to padded)
            }
            val isNew = table.id.isBlank()
            val docRef = if (isNew) tablesCol(uid).document() else tablesCol(uid).document(table.id)
            path = docRef.path
            if (isNew) {
                val payload = mapOf(
                    "subjectId" to table.subjectId,
                    "topicId" to table.topicId,
                    "title" to table.title.trim().take(200),
                    "description" to table.description?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                    "columns" to cleanCols,
                    "rows" to cleanRows,
                    "orderIndex" to table.orderIndex.coerceIn(0L, 10000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "subjectId" to table.subjectId,
                    "topicId" to table.topicId,
                    "title" to table.title.trim().take(200),
                    "columns" to cleanCols,
                    "rows" to cleanRows,
                    "orderIndex" to table.orderIndex.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                table.description?.trim()?.take(600)?.let { payload["description"] = it }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (table.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTable(tableId: String): Result<Unit> = deleteDoc("tables", tableId)

    // --- Sources CRUD (Notes, Video Links, PDFs, Articles) ---
    suspend fun saveSource(source: StudySource): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/sources"
        return try {
            val uid = requireUserId()
            require(source.title.isNotBlank()) { "Source title cannot be empty." }
            val kind = SourceKind.fromKey(source.kind)
            val cleanedUrl = source.url?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            if (kind != SourceKind.NOTE && !cleanedUrl.isNullOrBlank()) {
                require(cleanedUrl.startsWith("http://") || cleanedUrl.startsWith("https://")) {
                    "Links must start with https:// or http://"
                }
            }
            val isNew = source.id.isBlank()
            val docRef = if (isNew) sourcesCol(uid).document() else sourcesCol(uid).document(source.id)
            path = docRef.path
            if (isNew) {
                val payload = mapOf(
                    "subjectId" to source.subjectId,
                    "topicId" to source.topicId,
                    "title" to source.title.trim().take(200),
                    "kind" to kind.name,
                    "url" to cleanedUrl,
                    "noteText" to source.noteText?.trim()?.takeIf { it.isNotEmpty() }?.take(10000),
                    "duration" to source.duration?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
                    "orderIndex" to source.orderIndex.coerceIn(0L, 10000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "subjectId" to source.subjectId,
                    "topicId" to source.topicId,
                    "title" to source.title.trim().take(200),
                    "kind" to kind.name,
                    "orderIndex" to source.orderIndex.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                cleanedUrl?.let { payload["url"] = it }
                source.noteText?.trim()?.take(10000)?.let { payload["noteText"] = it }
                source.duration?.trim()?.take(32)?.let { payload["duration"] = it }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (source.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSource(sourceId: String): Result<Unit> = deleteDoc("sources", sourceId)

    // --- Flashcards CRUD & Spaced-Repetition Recall Rating ---
    suspend fun saveFlashcard(card: Flashcard): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/flashcards"
        return try {
            val uid = requireUserId()
            require(card.front.isNotBlank()) { "Question (front) cannot be empty." }
            require(card.back.isNotBlank()) { "Answer (back) cannot be empty." }
            val badge = card.badge.trim().take(40).ifBlank { "BCS" }
            val isNew = card.id.isBlank()
            val docRef = if (isNew) flashcardsCol(uid).document() else flashcardsCol(uid).document(card.id)
            path = docRef.path
            if (isNew) {
                val payload = mapOf(
                    "subjectId" to card.subjectId,
                    "topicId" to card.topicId,
                    "front" to card.front.trim().take(1000),
                    "back" to card.back.trim().take(2000),
                    "hint" to card.hint?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                    "badge" to badge,
                    "colorKey" to CardColorKey.fromKey(card.colorKey).name,
                    "mastery" to MasteryStatus.NEW.name,
                    "reviewCount" to 0L,
                    "correctCount" to 0L,
                    "streakCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "subjectId" to card.subjectId,
                    "topicId" to card.topicId,
                    "front" to card.front.trim().take(1000),
                    "back" to card.back.trim().take(2000),
                    "badge" to badge,
                    "colorKey" to CardColorKey.fromKey(card.colorKey).name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                card.hint?.trim()?.take(500)?.let { payload["hint"] = it }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (card.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateFlashcard(card: Flashcard, newMastery: MasteryStatus): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/flashcards/${card.id}"
        return try {
            val isCorrect = newMastery == MasteryStatus.MASTERED
            val newStreak = when (newMastery) {
                MasteryStatus.MASTERED -> (card.streakCount + 1L).coerceAtMost(1000000L)
                MasteryStatus.HARD -> card.streakCount
                else -> 0L
            }
            flashcardsCol(uid).document(card.id).update(
                mapOf(
                    "mastery" to newMastery.name,
                    "reviewCount" to (card.reviewCount + 1L).coerceAtMost(1000000L),
                    "correctCount" to (if (isCorrect) card.correctCount + 1L else card.correctCount).coerceAtMost(1000000L),
                    "streakCount" to newStreak,
                    "lastReviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcard(cardId: String): Result<Unit> = deleteDoc("flashcards", cardId)

    private suspend fun deleteDoc(collectionName: String, docId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/$collectionName/$docId"
        return try {
            require(docId.isNotBlank()) { "Invalid item ID." }
            userDoc(uid).collection(collectionName).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Backend Data Export / Import (JSON) ---
    fun exportLibraryToJson(library: StudyLibrarySnapshot): String {
        val root = JSONObject()
        root.put("format", "bcs_pathshala_backup_v1")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val subjectsArr = JSONArray()
        library.subjects.forEach { s ->
            subjectsArr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("subtitle", s.subtitle ?: "")
                put("code", s.code)
                put("colorKey", s.colorKey)
                put("iconKey", s.iconKey)
                put("orderIndex", s.orderIndex)
            })
        }
        root.put("subjects", subjectsArr)

        val topicsArr = JSONArray()
        library.topics.forEach { t ->
            topicsArr.put(JSONObject().apply {
                put("id", t.id)
                put("subjectId", t.subjectId)
                put("title", t.title)
                put("badge", t.badge)
                put("summary", t.summary ?: "")
                put("orderIndex", t.orderIndex)
            })
        }
        root.put("topics", topicsArr)

        val slidesArr = JSONArray()
        library.slides.forEach { s ->
            slidesArr.put(JSONObject().apply {
                put("id", s.id)
                put("subjectId", s.subjectId)
                put("topicId", s.topicId)
                put("badge", s.badge)
                put("orderIndex", s.orderIndex)
                put("title", s.title)
                put("body", s.body)
                put("highlight", s.highlight ?: "")
                put("colorKey", s.colorKey)
            })
        }
        root.put("slides", slidesArr)

        val tablesArr = JSONArray()
        library.tables.forEach { tbl ->
            tablesArr.put(JSONObject().apply {
                put("id", tbl.id)
                put("subjectId", tbl.subjectId)
                put("topicId", tbl.topicId)
                put("title", tbl.title)
                put("description", tbl.description ?: "")
                put("columns", JSONArray(tbl.columns))
                val rowsArr = JSONArray()
                tbl.rows.forEach { r -> rowsArr.put(JSONArray(r.cells)) }
                put("rows", rowsArr)
                put("orderIndex", tbl.orderIndex)
            })
        }
        root.put("tables", tablesArr)

        val sourcesArr = JSONArray()
        library.sources.forEach { src ->
            sourcesArr.put(JSONObject().apply {
                put("id", src.id)
                put("subjectId", src.subjectId)
                put("topicId", src.topicId)
                put("title", src.title)
                put("kind", src.kind)
                put("url", src.url ?: "")
                put("noteText", src.noteText ?: "")
                put("duration", src.duration ?: "")
                put("orderIndex", src.orderIndex)
            })
        }
        root.put("sources", sourcesArr)

        val cardsArr = JSONArray()
        library.flashcards.forEach { fc ->
            cardsArr.put(JSONObject().apply {
                put("id", fc.id)
                put("subjectId", fc.subjectId)
                put("topicId", fc.topicId)
                put("front", fc.front)
                put("back", fc.back)
                put("hint", fc.hint ?: "")
                put("badge", fc.badge)
                put("colorKey", fc.colorKey)
                put("mastery", fc.mastery)
                put("reviewCount", fc.reviewCount)
                put("correctCount", fc.correctCount)
                put("streakCount", fc.streakCount)
            })
        }
        root.put("flashcards", cardsArr)

        return root.toString(2)
    }

    suspend fun importLibraryFromJson(rawJson: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val root = JSONObject(rawJson)
            var count = 0
            var batch = db.batch()
            var opsInBatch = 0

            suspend fun flushIfNeeded() {
                if (opsInBatch >= 400) {
                    batch.commit().await()
                    batch = db.batch()
                    opsInBatch = 0
                }
            }

            root.optJSONArray("subjects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id"))
                    val title = o.optString("title").trim().take(120)
                    if (title.isEmpty()) continue
                    val data = mapOf(
                        "title" to title,
                        "subtitle" to o.optString("subtitle").trim().takeIf { it.isNotEmpty() }?.take(160),
                        "code" to o.optString("code", "SUB").trim().uppercase().take(12).ifBlank { "SUB" },
                        "colorKey" to CardColorKey.fromKey(o.optString("colorKey")).name,
                        "iconKey" to SubjectIconKey.fromKey(o.optString("iconKey")).name,
                        "orderIndex" to o.optLong("orderIndex", i.toLong()).coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(subjectsCol(uid).document(id), data)
                    opsInBatch++; count++; flushIfNeeded()
                }
            }

            root.optJSONArray("topics")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id"))
                    val title = o.optString("title").trim().take(160)
                    if (title.isEmpty()) continue
                    val data = mapOf(
                        "subjectId" to sanitizeId(o.optString("subjectId")),
                        "title" to title,
                        "badge" to o.optString("badge", "TOPIC").trim().take(32).ifBlank { "TOPIC" },
                        "summary" to o.optString("summary").trim().takeIf { it.isNotEmpty() }?.take(600),
                        "orderIndex" to o.optLong("orderIndex", i.toLong()).coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(topicsCol(uid).document(id), data)
                    opsInBatch++; count++; flushIfNeeded()
                }
            }

            root.optJSONArray("slides")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id"))
                    val title = o.optString("title").trim().take(200)
                    val body = o.optString("body").trim().take(8000)
                    if (title.isEmpty() || body.isEmpty()) continue
                    val data = mapOf(
                        "subjectId" to sanitizeId(o.optString("subjectId")),
                        "topicId" to sanitizeId(o.optString("topicId")),
                        "badge" to o.optString("badge", "SLIDE").trim().take(32).ifBlank { "SLIDE" },
                        "orderIndex" to o.optLong("orderIndex", i.toLong()).coerceIn(0L, 10000L),
                        "title" to title,
                        "body" to body,
                        "highlight" to o.optString("highlight").trim().takeIf { it.isNotEmpty() }?.take(1000),
                        "colorKey" to CardColorKey.fromKey(o.optString("colorKey")).name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(slidesCol(uid).document(id), data)
                    opsInBatch++; count++; flushIfNeeded()
                }
            }

            root.optJSONArray("tables")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id"))
                    val title = o.optString("title").trim().take(200)
                    val colsArr = o.optJSONArray("columns") ?: continue
                    val cols = (0 until colsArr.length()).map { colsArr.optString(it).trim() }.filter { it.isNotEmpty() }.take(10)
                    if (title.isEmpty() || cols.isEmpty()) continue
                    val rowsArr = o.optJSONArray("rows") ?: JSONArray()
                    val rowMaps = mutableListOf<Map<String, List<String>>>()
                    for (r in 0 until minOf(rowsArr.length(), 200)) {
                        val rowArr = rowsArr.optJSONArray(r) ?: continue
                        val cells = List(cols.size) { c -> rowArr.optString(c).trim() }
                        rowMaps.add(mapOf("cells" to cells))
                    }
                    val data = mapOf(
                        "subjectId" to sanitizeId(o.optString("subjectId")),
                        "topicId" to sanitizeId(o.optString("topicId")),
                        "title" to title,
                        "description" to o.optString("description").trim().takeIf { it.isNotEmpty() }?.take(600),
                        "columns" to cols,
                        "rows" to rowMaps,
                        "orderIndex" to o.optLong("orderIndex", i.toLong()).coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(tablesCol(uid).document(id), data)
                    opsInBatch++; count++; flushIfNeeded()
                }
            }

            root.optJSONArray("sources")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id"))
                    val title = o.optString("title").trim().take(200)
                    if (title.isEmpty()) continue
                    val data = mapOf(
                        "subjectId" to sanitizeId(o.optString("subjectId")),
                        "topicId" to sanitizeId(o.optString("topicId")),
                        "title" to title,
                        "kind" to SourceKind.fromKey(o.optString("kind")).name,
                        "url" to o.optString("url").trim().takeIf { it.isNotEmpty() }?.take(1000),
                        "noteText" to o.optString("noteText").trim().takeIf { it.isNotEmpty() }?.take(10000),
                        "duration" to o.optString("duration").trim().takeIf { it.isNotEmpty() }?.take(32),
                        "orderIndex" to o.optLong("orderIndex", i.toLong()).coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(sourcesCol(uid).document(id), data)
                    opsInBatch++; count++; flushIfNeeded()
                }
            }

            root.optJSONArray("flashcards")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id"))
                    val front = o.optString("front").trim().take(1000)
                    val back = o.optString("back").trim().take(2000)
                    if (front.isEmpty() || back.isEmpty()) continue
                    val data = mapOf(
                        "subjectId" to sanitizeId(o.optString("subjectId")),
                        "topicId" to sanitizeId(o.optString("topicId")),
                        "front" to front,
                        "back" to back,
                        "hint" to o.optString("hint").trim().takeIf { it.isNotEmpty() }?.take(500),
                        "badge" to o.optString("badge", "BCS").trim().take(40).ifBlank { "BCS" },
                        "colorKey" to CardColorKey.fromKey(o.optString("colorKey")).name,
                        "mastery" to MasteryStatus.fromKey(o.optString("mastery")).name,
                        "reviewCount" to o.optLong("reviewCount", 0L).coerceIn(0L, 1000000L),
                        "correctCount" to o.optLong("correctCount", 0L).coerceIn(0L, 1000000L),
                        "streakCount" to o.optLong("streakCount", 0L).coerceIn(0L, 1000000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(flashcardsCol(uid).document(id), data)
                    opsInBatch++; count++; flushIfNeeded()
                }
            }

            if (opsInBatch > 0) batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/import")
            Result.failure(e)
        }
    }
}
