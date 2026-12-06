package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.security.configureAppCheck
import com.example.ui.StudyHubViewModel
import com.example.ui.components.FloatingCapsuleNavigationBar
import com.example.ui.components.StudyAmbientEffectShell
import com.example.ui.components.StudyNavRail
import com.example.ui.navigation.StudyRoutes
import com.example.ui.navigation.TopTabKey
import com.example.ui.screens.AiModeSettingsScreen
import com.example.ui.screens.ChapterDetailsScreen
import com.example.ui.screens.ChapterPracticeScreen
import com.example.ui.screens.CustomizeUiScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MySubjectsScreen
import com.example.ui.screens.RevisionQuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.SubjectDetailsScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.theme.StudyHubTheme

class MainActivity : ComponentActivity() {
    private val studyViewModel: StudyHubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute synchronously before any Firebase.ai call or ViewModel access
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val uiState by studyViewModel.uiState.collectAsStateWithLifecycle()

            StudyHubTheme(
                themeMode = uiState.preferences.themeMode,
                materialThemeStyle = uiState.preferences.materialThemeStyle,
                colorPreset = uiState.preferences.themeColorPreset,
                uiEffects = uiState.preferences.uiEffects,
                textMergeMode = uiState.preferences.textMergeMode,
            ) {
                StudyHubAppShell(viewModel = studyViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (configureAppCheck(this, intent)) {
            studyViewModel.onAppCheckTokenUpdated()
        }
    }
}

@Composable
private fun StudyHubAppShell(viewModel: StudyHubViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val currentTab: TopTabKey? = when (currentRoute) {
        StudyRoutes.HOME -> TopTabKey.HOME
        StudyRoutes.SUBJECTS -> TopTabKey.SUBJECTS
        StudyRoutes.STUDY_MATERIALS -> TopTabKey.STUDY_MATERIALS
        StudyRoutes.SETTINGS -> TopTabKey.SETTINGS
        else -> null
    }

    val onSelectTab: (TopTabKey) -> Unit = { tab ->
        val route = when (tab) {
            TopTabKey.HOME -> StudyRoutes.HOME
            TopTabKey.SUBJECTS -> StudyRoutes.SUBJECTS
            TopTabKey.STUDY_MATERIALS -> StudyRoutes.STUDY_MATERIALS
            TopTabKey.SETTINGS -> StudyRoutes.SETTINGS
        }
        navController.navigate(route) {
            popUpTo(StudyRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    StudyAmbientEffectShell(
        effects = uiState.preferences.uiEffects,
        showScreenEdgeGlow = true,
        modifier = Modifier.fillMaxSize(),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
            val isWideScreen = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen) {
                    StudyNavRail(
                        currentTab = currentTab ?: TopTabKey.HOME,
                        onSelectTab = onSelectTab,
                    )
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val bottomBarPad = if (!isWideScreen && currentTab != null) 96.dp else 28.dp

                    Box(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = StudyRoutes.HOME,
                        ) {
                            composable(StudyRoutes.HOME) {
                                HomeScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenSubjects = { onSelectTab(TopTabKey.SUBJECTS) },
                                    onOpenSubject = { subjectId ->
                                        navController.navigate(StudyRoutes.subjectDetails(subjectId))
                                    },
                                    onOpenChapter = { chapterId ->
                                        navController.navigate(StudyRoutes.chapterDetails(chapterId))
                                    },
                                    onOpenSearch = {
                                        navController.navigate(StudyRoutes.GLOBAL_SEARCH)
                                    },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                    onOpenRevisionQuiz = {
                                        navController.navigate(StudyRoutes.revisionQuiz())
                                    },
                                    bottomContentPadding = bottomBarPad,
                                )
                            }

                            composable(StudyRoutes.SUBJECTS) {
                                SubjectsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenSubject = { subjectId ->
                                        navController.navigate(StudyRoutes.subjectDetails(subjectId))
                                    },
                                    onOpenSearch = {
                                        navController.navigate(StudyRoutes.GLOBAL_SEARCH)
                                    },
                                    onOpenMySubjects = {
                                        navController.navigate(StudyRoutes.MY_SUBJECTS)
                                    },
                                    bottomContentPadding = bottomBarPad,
                                )
                            }

                            composable(StudyRoutes.STUDY_MATERIALS) {
                                StudyMaterialsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenChapter = { chapterId ->
                                        navController.navigate(StudyRoutes.chapterDetails(chapterId))
                                    },
                                    onOpenRevisionQuiz = {
                                        navController.navigate(StudyRoutes.revisionQuiz())
                                    },
                                    bottomContentPadding = bottomBarPad,
                                )
                            }

                            composable(StudyRoutes.SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenMySubjects = {
                                        navController.navigate(StudyRoutes.MY_SUBJECTS)
                                    },
                                    onOpenSyllabus = {
                                        navController.navigate(StudyRoutes.syllabus())
                                    },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                    onOpenUiCustomization = {
                                        navController.navigate(StudyRoutes.UI_CUSTOMIZATION)
                                    },
                                    bottomContentPadding = bottomBarPad,
                                )
                            }

                            composable(
                                route = StudyRoutes.SUBJECT_DETAILS,
                                arguments = listOf(navArgument("subjectId") { type = NavType.LongType }),
                            ) { entry ->
                                val subjectId = entry.arguments?.getLong("subjectId") ?: -1L
                                SubjectDetailsScreen(
                                    subjectId = subjectId,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenChapter = { chapterId ->
                                        navController.navigate(StudyRoutes.chapterDetails(chapterId))
                                    },
                                    onOpenSyllabus = { sid ->
                                        navController.navigate(StudyRoutes.syllabus(sid))
                                    },
                                    onOpenQuiz = { sid ->
                                        navController.navigate(StudyRoutes.revisionQuiz(subjectId = sid))
                                    },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                )
                            }

                            composable(
                                route = StudyRoutes.CHAPTER_DETAILS,
                                arguments = listOf(navArgument("chapterId") { type = NavType.LongType }),
                            ) { entry ->
                                val chapterId = entry.arguments?.getLong("chapterId") ?: -1L
                                ChapterDetailsScreen(
                                    chapterId = chapterId,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenPractice = { cid ->
                                        navController.navigate(StudyRoutes.chapterPractice(cid))
                                    },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                )
                            }

                            composable(
                                route = StudyRoutes.CHAPTER_PRACTICE,
                                arguments = listOf(navArgument("chapterId") { type = NavType.LongType }),
                            ) { entry ->
                                val chapterId = entry.arguments?.getLong("chapterId") ?: -1L
                                ChapterPracticeScreen(
                                    chapterId = chapterId,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenRevisionQuiz = { sid, cid ->
                                        navController.navigate(StudyRoutes.revisionQuiz(sid, cid))
                                    },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                )
                            }

                            composable(
                                route = StudyRoutes.SYLLABUS,
                                arguments = listOf(
                                    navArgument("subjectId") {
                                        type = NavType.LongType
                                        defaultValue = -1L
                                    }
                                ),
                            ) { entry ->
                                val subjectId = entry.arguments?.getLong("subjectId") ?: -1L
                                SyllabusScreen(
                                    initialSubjectId = subjectId.takeIf { it > 0L },
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                )
                            }

                            composable(StudyRoutes.MY_SUBJECTS) {
                                MySubjectsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenSubject = { sid ->
                                        navController.navigate(StudyRoutes.subjectDetails(sid))
                                    },
                                )
                            }

                            composable(StudyRoutes.AI_SETTINGS) {
                                AiModeSettingsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                )
                            }

                            composable(StudyRoutes.UI_CUSTOMIZATION) {
                                CustomizeUiScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                )
                            }

                            composable(StudyRoutes.GLOBAL_SEARCH) {
                                GlobalSearchScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onOpenChapter = { cid ->
                                        navController.navigate(StudyRoutes.chapterDetails(cid))
                                    },
                                    onOpenPractice = { cid ->
                                        navController.navigate(StudyRoutes.chapterPractice(cid))
                                    },
                                )
                            }

                            composable(
                                route = StudyRoutes.REVISION_QUIZ,
                                arguments = listOf(
                                    navArgument("subjectId") {
                                        type = NavType.LongType
                                        defaultValue = -1L
                                    },
                                    navArgument("chapterId") {
                                        type = NavType.LongType
                                        defaultValue = -1L
                                    },
                                ),
                            ) { entry ->
                                val sid = entry.arguments?.getLong("subjectId") ?: -1L
                                val cid = entry.arguments?.getLong("chapterId") ?: -1L
                                RevisionQuizScreen(
                                    initialSubjectId = sid.takeIf { it > 0L },
                                    initialChapterId = cid.takeIf { it > 0L },
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenAiSettings = {
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                )
                            }
                        }
                    }

                    if (!isWideScreen && currentTab != null) {
                        FloatingCapsuleNavigationBar(
                            currentTab = currentTab,
                            onSelectTab = onSelectTab,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
        }
    }
}
