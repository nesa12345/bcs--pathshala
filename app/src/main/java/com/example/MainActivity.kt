package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOutFromGoogle
import com.example.data.Flashcard
import com.example.data.PreferencesRepository
import com.example.data.ReaderPreferences
import com.example.data.StudyLibrarySnapshot
import com.example.data.StudyRepository
import com.example.data.StudySlide
import com.example.data.StudySource
import com.example.data.StudyTable
import com.example.data.Subject
import com.example.data.Topic
import com.example.data.UiState
import com.example.ui.StudyViewModel
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.FlashcardEditorSheet
import com.example.ui.components.FontScaleSheet
import com.example.ui.components.SlideEditorSheet
import com.example.ui.components.SourceEditorSheet
import com.example.ui.components.SubjectEditorSheet
import com.example.ui.components.TableEditorSheet
import com.example.ui.components.TopicEditorSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ManageBackupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.screens.TopicWorkspaceScreen
import com.example.ui.theme.BcsPathshalaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_LIBRARY = "library"
private const val ROUTE_FLASHCARDS = "flashcards"
private const val ROUTE_MANAGE = "manage"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SUBJECT = "subject/{subjectId}"
private const val ROUTE_TOPIC = "topic/{subjectId}/{topicId}"
private const val ROUTE_TOPIC_FLASHCARDS = "topic_flashcards/{subjectId}/{topicId}"

private data class BottomTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
)

private val mainTabs = listOf(
    BottomTab(ROUTE_LIBRARY, "Library", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    BottomTab(ROUTE_FLASHCARDS, "Cards", Icons.Rounded.Style, Icons.Outlined.Style),
    BottomTab(ROUTE_MANAGE, "Modify", Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    BottomTab(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

private sealed interface ActiveEditorSheet {
    data class SubjectEdit(val initial: Subject?) : ActiveEditorSheet
    data class TopicEdit(val initial: Topic?, val defaultSubjectId: String) : ActiveEditorSheet
    data class SlideEdit(val initial: StudySlide?, val subjectId: String, val topicId: String, val nextOrder: Long) : ActiveEditorSheet
    data class TableEdit(val initial: StudyTable?, val subjectId: String, val topicId: String, val nextOrder: Long) : ActiveEditorSheet
    data class SourceEdit(val initial: StudySource?, val subjectId: String, val topicId: String, val nextOrder: Long) : ActiveEditorSheet
    data class FlashcardEdit(val initial: Flashcard?, val defaultSubjectId: String, val defaultTopicId: String) : ActiveEditorSheet
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { PreferencesRepository(context) }
            val readerPrefs by prefsRepo.preferences.collectAsStateWithLifecycle(initialValue = ReaderPreferences())
            BcsPathshalaTheme(themeMode = readerPrefs.themeMode) {
                AppContent(prefsRepo = prefsRepo)
            }
        }
    }
}

@Composable
private fun AppContent(prefsRepo: PreferencesRepository) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedStudyShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                prefsRepo = prefsRepo,
            )
        }
    }
}

@Composable
private fun AuthenticatedStudyShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    prefsRepo: PreferencesRepository,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: StudyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudyViewModel(
                    repository = StudyRepository(db),
                    preferencesRepository = prefsRepo,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                )
            }
        }
    )

    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val readerPrefs by viewModel.readerPrefs.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var showFontSheet by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<ActiveEditorSheet?>(null) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in mainTabs.map { it.route }

    val library = (libraryState as? UiState.Success)?.data ?: StudyLibrarySnapshot()

    // Reusable sheet modals
    if (showFontSheet) {
        FontScaleSheet(
            fontScale = readerPrefs.fontScale,
            preferSerifBengali = readerPrefs.preferSerifBengali,
            onFontScaleChange = viewModel::setFontScale,
            onSerifToggle = viewModel::setPreferSerifBengali,
            onDismiss = { showFontSheet = false },
        )
    }

    when (val sheet = activeSheet) {
        is ActiveEditorSheet.SubjectEdit -> {
            SubjectEditorSheet(
                initial = sheet.initial,
                nextOrderIndex = (library.subjects.maxOfOrNull { it.orderIndex } ?: -1L) + 1L,
                onSave = { subject ->
                    viewModel.saveSubject(subject)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        is ActiveEditorSheet.TopicEdit -> {
            TopicEditorSheet(
                initial = sheet.initial,
                defaultSubjectId = sheet.defaultSubjectId,
                subjects = library.subjects,
                nextOrderIndex = (library.topics.filter { it.subjectId == sheet.defaultSubjectId }.maxOfOrNull { it.orderIndex } ?: -1L) + 1L,
                onSave = { topic ->
                    viewModel.saveTopic(topic)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        is ActiveEditorSheet.SlideEdit -> {
            SlideEditorSheet(
                initial = sheet.initial,
                subjectId = sheet.subjectId,
                topicId = sheet.topicId,
                nextOrderIndex = sheet.nextOrder,
                onSave = { slide ->
                    viewModel.saveSlide(slide)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        is ActiveEditorSheet.TableEdit -> {
            TableEditorSheet(
                initial = sheet.initial,
                subjectId = sheet.subjectId,
                topicId = sheet.topicId,
                nextOrderIndex = sheet.nextOrder,
                onSave = { table ->
                    viewModel.saveTable(table)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        is ActiveEditorSheet.SourceEdit -> {
            SourceEditorSheet(
                initial = sheet.initial,
                subjectId = sheet.subjectId,
                topicId = sheet.topicId,
                nextOrderIndex = sheet.nextOrder,
                onSave = { source ->
                    viewModel.saveSource(source)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        is ActiveEditorSheet.FlashcardEdit -> {
            FlashcardEditorSheet(
                initial = sheet.initial,
                defaultSubjectId = sheet.defaultSubjectId,
                defaultTopicId = sheet.defaultTopicId,
                subjects = library.subjects,
                topics = library.topics,
                onSave = { card ->
                    viewModel.saveFlashcard(card)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        null -> Unit
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = libraryState) {
                        UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                EmptyStudyState(
                                    title = "Unable to load study library",
                                    subtitle = state.message,
                                    actionLabel = "Sign Out",
                                    onAction = { signOutFromGoogle(credentialManager, scope) },
                                )
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_LIBRARY,
                            ) {
                                composable(ROUTE_LIBRARY) {
                                    LibraryScreen(
                                        library = data,
                                        searchQuery = searchQuery,
                                        userDisplayName = userDisplayName,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onOpenFontControls = { showFontSheet = true },
                                        onOpenSubject = { subjectId ->
                                            navController.navigate("subject/$subjectId")
                                        },
                                        onOpenTopic = { subjectId, topicId ->
                                            navController.navigate("topic/$subjectId/$topicId")
                                        },
                                        onOpenFlashcards = {
                                            navController.navigate(ROUTE_FLASHCARDS) {
                                                popUpTo(ROUTE_LIBRARY) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onAddSubject = { activeSheet = ActiveEditorSheet.SubjectEdit(null) },
                                        onEditSubject = { activeSheet = ActiveEditorSheet.SubjectEdit(it) },
                                        onDeleteSubject = { viewModel.deleteSubject(it.id) },
                                    )
                                }

                                composable(
                                    route = ROUTE_SUBJECT,
                                    arguments = listOf(navArgument("subjectId") { type = NavType.StringType }),
                                ) { entry ->
                                    val subjectId = entry.arguments?.getString("subjectId").orEmpty()
                                    SubjectDetailScreen(
                                        subjectId = subjectId,
                                        library = data,
                                        onBack = { navController.popBackStack() },
                                        onOpenFontControls = { showFontSheet = true },
                                        onOpenTopic = { topicId ->
                                            navController.navigate("topic/$subjectId/$topicId")
                                        },
                                        onAddTopic = { activeSheet = ActiveEditorSheet.TopicEdit(null, subjectId) },
                                        onEditTopic = { activeSheet = ActiveEditorSheet.TopicEdit(it, subjectId) },
                                        onDeleteTopic = { viewModel.deleteTopic(it.id) },
                                    )
                                }

                                composable(
                                    route = ROUTE_TOPIC,
                                    arguments = listOf(
                                        navArgument("subjectId") { type = NavType.StringType },
                                        navArgument("topicId") { type = NavType.StringType },
                                    ),
                                ) { entry ->
                                    val subjectId = entry.arguments?.getString("subjectId").orEmpty()
                                    val topicId = entry.arguments?.getString("topicId").orEmpty()
                                    TopicWorkspaceScreen(
                                        subjectId = subjectId,
                                        topicId = topicId,
                                        library = data,
                                        readerPrefs = readerPrefs,
                                        onBack = { navController.popBackStack() },
                                        onOpenFontControls = { showFontSheet = true },
                                        onPracticeDeck = {
                                            navController.navigate("topic_flashcards/$subjectId/$topicId")
                                        },
                                        onAddSlide = { nextOrder ->
                                            activeSheet = ActiveEditorSheet.SlideEdit(null, subjectId, topicId, nextOrder)
                                        },
                                        onEditSlide = { slide ->
                                            activeSheet = ActiveEditorSheet.SlideEdit(slide, subjectId, topicId, slide.orderIndex)
                                        },
                                        onMoveSlideUp = viewModel::moveSlideUp,
                                        onMoveSlideDown = viewModel::moveSlideDown,
                                        onDeleteSlide = { viewModel.deleteSlide(it.id) },
                                        onAddTable = { nextOrder ->
                                            activeSheet = ActiveEditorSheet.TableEdit(null, subjectId, topicId, nextOrder)
                                        },
                                        onEditTable = { table ->
                                            activeSheet = ActiveEditorSheet.TableEdit(table, subjectId, topicId, table.orderIndex)
                                        },
                                        onDeleteTable = { viewModel.deleteTable(it.id) },
                                        onAddSource = { nextOrder ->
                                            activeSheet = ActiveEditorSheet.SourceEdit(null, subjectId, topicId, nextOrder)
                                        },
                                        onEditSource = { source ->
                                            activeSheet = ActiveEditorSheet.SourceEdit(source, subjectId, topicId, source.orderIndex)
                                        },
                                        onDeleteSource = { viewModel.deleteSource(it.id) },
                                        onAddFlashcard = {
                                            activeSheet = ActiveEditorSheet.FlashcardEdit(null, subjectId, topicId)
                                        },
                                        onEditFlashcard = { card ->
                                            activeSheet = ActiveEditorSheet.FlashcardEdit(card, subjectId, topicId)
                                        },
                                        onDeleteFlashcard = { viewModel.deleteFlashcard(it.id) },
                                    )
                                }

                                composable(ROUTE_FLASHCARDS) {
                                    FlashcardScreen(
                                        library = data,
                                        readerPrefs = readerPrefs,
                                        onOpenFontControls = { showFontSheet = true },
                                        onAddFlashcard = {
                                            val defaultSub = data.subjects.firstOrNull()?.id.orEmpty()
                                            val defaultTop = data.topics.firstOrNull { it.subjectId == defaultSub }?.id.orEmpty()
                                            activeSheet = ActiveEditorSheet.FlashcardEdit(null, defaultSub, defaultTop)
                                        },
                                        onRateCard = viewModel::rateFlashcard,
                                        onJumpToTopic = { sId, tId ->
                                            navController.navigate("topic/$sId/$tId")
                                        },
                                    )
                                }

                                composable(
                                    route = ROUTE_TOPIC_FLASHCARDS,
                                    arguments = listOf(
                                        navArgument("subjectId") { type = NavType.StringType },
                                        navArgument("topicId") { type = NavType.StringType },
                                    ),
                                ) { entry ->
                                    val subjectId = entry.arguments?.getString("subjectId").orEmpty()
                                    val topicId = entry.arguments?.getString("topicId").orEmpty()
                                    FlashcardScreen(
                                        library = data,
                                        readerPrefs = readerPrefs,
                                        initialSubjectId = subjectId,
                                        initialTopicId = topicId,
                                        showBackButton = true,
                                        onBack = { navController.popBackStack() },
                                        onOpenFontControls = { showFontSheet = true },
                                        onAddFlashcard = {
                                            activeSheet = ActiveEditorSheet.FlashcardEdit(null, subjectId, topicId)
                                        },
                                        onRateCard = viewModel::rateFlashcard,
                                        onJumpToTopic = { _, _ -> navController.popBackStack() },
                                    )
                                }

                                composable(ROUTE_MANAGE) {
                                    val recentEdits = remember(data) { viewModel.buildRecentEdits(data) }
                                    val defaultSub = data.subjects.firstOrNull()?.id.orEmpty()
                                    val defaultTop = data.topics.firstOrNull { it.subjectId == defaultSub }?.id.orEmpty()
                                    ManageBackupScreen(
                                        library = data,
                                        recentEdits = recentEdits,
                                        onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                        onExportJson = { viewModel.exportJson(data) },
                                        onImportJson = viewModel::importJson,
                                        onReloadStarterPack = viewModel::reloadStarterPack,
                                        onQuickAddSubject = { activeSheet = ActiveEditorSheet.SubjectEdit(null) },
                                        onQuickAddTopic = { activeSheet = ActiveEditorSheet.TopicEdit(null, defaultSub) },
                                        onQuickAddSlide = {
                                            val next = (data.slides.filter { it.topicId == defaultTop }.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                                            activeSheet = ActiveEditorSheet.SlideEdit(null, defaultSub, defaultTop, next)
                                        },
                                        onQuickAddTable = {
                                            val next = (data.tables.filter { it.topicId == defaultTop }.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                                            activeSheet = ActiveEditorSheet.TableEdit(null, defaultSub, defaultTop, next)
                                        },
                                        onQuickAddSource = {
                                            val next = (data.sources.filter { it.topicId == defaultTop }.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                                            activeSheet = ActiveEditorSheet.SourceEdit(null, defaultSub, defaultTop, next)
                                        },
                                        onQuickAddFlashcard = {
                                            activeSheet = ActiveEditorSheet.FlashcardEdit(null, defaultSub, defaultTop)
                                        },
                                        onOpenRecentEntry = { entry ->
                                            if (!entry.topicId.isNullOrBlank()) {
                                                navController.navigate("topic/${entry.subjectId}/${entry.topicId}")
                                            } else {
                                                navController.navigate("subject/${entry.subjectId}")
                                            }
                                        },
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        readerPrefs = readerPrefs,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        onFontScaleChange = viewModel::setFontScale,
                                        onSerifToggle = viewModel::setPreferSerifBengali,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onSignOut = { signOutFromGoogle(credentialManager, scope) },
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
