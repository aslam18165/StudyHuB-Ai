package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.FloatingCapsuleNavigationBar
import com.example.ui.components.FloatingNavTabUi
import com.example.ui.screens.ApiKeySettingsScreen
import com.example.ui.screens.ChapterDetailsScreen
import com.example.ui.screens.ChapterPracticeScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MySubjectsScreen
import com.example.ui.screens.RevisionQuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.SubjectDetailsScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.viewmodel.StudyHubViewModel

object StudyHubRoutes {
    const val HOME = "home"
    const val SUBJECTS = "subjects"
    const val STUDY_MATERIALS = "study_materials"
    const val SETTINGS = "settings"

    const val GLOBAL_SEARCH = "global_search"
    const val REVISION_QUIZ = "revision_quiz"
    const val MY_SUBJECTS = "my_subjects"
    const val API_SETTINGS = "api_settings"
    const val SUBJECT_DETAILS = "subject_details/{subjectId}"
    const val CHAPTER_DETAILS = "chapter_details/{chapterId}"
    const val CHAPTER_PRACTICE = "chapter_practice/{chapterId}"
    const val SYLLABUS = "syllabus?subjectId={subjectId}"

    fun subjectDetails(subjectId: Long) = "subject_details/$subjectId"
    fun chapterDetails(chapterId: Long) = "chapter_details/$chapterId"
    fun chapterPractice(chapterId: Long) = "chapter_practice/$chapterId"
    fun syllabus(subjectId: Long? = null) =
        if (subjectId != null) "syllabus?subjectId=$subjectId" else "syllabus?subjectId=-1"
}

private val TopLevelTabs = listOf(
    FloatingNavTabUi(
        route = StudyHubRoutes.HOME,
        labelBn = "হোম",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    FloatingNavTabUi(
        route = StudyHubRoutes.SUBJECTS,
        labelBn = "বিষয়",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_tab_subjects"
    ),
    FloatingNavTabUi(
        route = StudyHubRoutes.STUDY_MATERIALS,
        labelBn = "সংগ্রহ",
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "nav_tab_materials"
    ),
    FloatingNavTabUi(
        route = StudyHubRoutes.SETTINGS,
        labelBn = "সেটিংস",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

@Composable
fun StudyHubNavHost(viewModel: StudyHubViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevelRoute = TopLevelTabs.any { it.route == currentRoute }

    val useRail = LocalConfiguration.current.screenWidthDp >= 600
    val tabWindowInsets = if (useRail) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
    } else {
        WindowInsets.statusBars
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val topLevelRoutesSet = setOf(
        StudyHubRoutes.HOME,
        StudyHubRoutes.SUBJECTS,
        StudyHubRoutes.STUDY_MATERIALS,
        StudyHubRoutes.SETTINGS
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isTopLevelRoute && useRail) {
                NavigationRail(
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    TopLevelTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.labelBn
                                )
                            },
                            label = {
                                Text(
                                    text = tab.labelBn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = StudyHubRoutes.HOME,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = {
                        if (targetState.destination.route in topLevelRoutesSet &&
                            initialState.destination.route in topLevelRoutesSet
                        ) {
                            fadeIn(animationSpec = tween(180))
                        } else {
                            slideInHorizontally(animationSpec = tween(240)) { it / 5 } +
                                fadeIn(animationSpec = tween(220))
                        }
                    },
                    exitTransition = {
                        if (targetState.destination.route in topLevelRoutesSet &&
                            initialState.destination.route in topLevelRoutesSet
                        ) {
                            fadeOut(animationSpec = tween(160))
                        } else {
                            fadeOut(animationSpec = tween(180))
                        }
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(200))
                    },
                    popExitTransition = {
                        slideOutHorizontally(animationSpec = tween(220)) { it / 5 } +
                            fadeOut(animationSpec = tween(180))
                    }
                ) {
                    composable(StudyHubRoutes.HOME) {
                        HomeScreen(
                            viewModel = viewModel,
                            onOpenChapter = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
                            },
                            onOpenSubject = { subjectId ->
                                navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                            },
                            onOpenSearch = {
                                navController.navigate(StudyHubRoutes.GLOBAL_SEARCH)
                            },
                            onOpenRevisionQuiz = {
                                navController.navigate(StudyHubRoutes.REVISION_QUIZ)
                            },
                            onOpenApiKeySettings = {
                                navController.navigate(StudyHubRoutes.API_SETTINGS)
                            },
                            contentWindowInsets = tabWindowInsets
                        )
                    }

                    composable(StudyHubRoutes.SUBJECTS) {
                        SubjectsScreen(
                            viewModel = viewModel,
                            onOpenSubject = { subjectId ->
                                navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                            },
                            onOpenMySubjects = {
                                navController.navigate(StudyHubRoutes.MY_SUBJECTS)
                            },
                            onOpenSearch = {
                                navController.navigate(StudyHubRoutes.GLOBAL_SEARCH)
                            },
                            contentWindowInsets = tabWindowInsets
                        )
                    }

                    composable(StudyHubRoutes.STUDY_MATERIALS) {
                        StudyMaterialsScreen(
                            viewModel = viewModel,
                            onOpenChapter = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
                            },
                            onOpenSubject = { subjectId ->
                                navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                            },
                            onOpenSyllabus = {
                                navController.navigate(StudyHubRoutes.syllabus())
                            },
                            onOpenSearch = {
                                navController.navigate(StudyHubRoutes.GLOBAL_SEARCH)
                            },
                            onOpenRevisionQuiz = {
                                navController.navigate(StudyHubRoutes.REVISION_QUIZ)
                            },
                            contentWindowInsets = tabWindowInsets
                        )
                    }

                    composable(StudyHubRoutes.SETTINGS) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onOpenMySubjects = {
                                navController.navigate(StudyHubRoutes.MY_SUBJECTS)
                            },
                            onOpenSyllabus = {
                                navController.navigate(StudyHubRoutes.syllabus())
                            },
                            onOpenApiKeySettings = {
                                navController.navigate(StudyHubRoutes.API_SETTINGS)
                            },
                            contentWindowInsets = tabWindowInsets
                        )
                    }

                    composable(StudyHubRoutes.GLOBAL_SEARCH) {
                        GlobalSearchScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenSubject = { subjectId ->
                                navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                            },
                            onOpenChapter = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
                            },
                            onOpenPractice = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterPractice(chapterId))
                            }
                        )
                    }

                    composable(StudyHubRoutes.REVISION_QUIZ) {
                        RevisionQuizScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenPractice = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterPractice(chapterId))
                            }
                        )
                    }

                    composable(StudyHubRoutes.MY_SUBJECTS) {
                        MySubjectsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenSubject = { subjectId ->
                                navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                            }
                        )
                    }

                    composable(StudyHubRoutes.API_SETTINGS) {
                        ApiKeySettingsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = StudyHubRoutes.SUBJECT_DETAILS,
                        arguments = listOf(navArgument("subjectId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val subjectId = backStackEntry.arguments?.getLong("subjectId") ?: return@composable
                        SubjectDetailsScreen(
                            subjectId = subjectId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenChapter = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
                            },
                            onOpenSyllabus = { subId ->
                                navController.navigate(StudyHubRoutes.syllabus(subId))
                            },
                            onOpenMaterials = {
                                navigateTopLevel(StudyHubRoutes.STUDY_MATERIALS)
                            },
                            onOpenApiKeySettings = {
                                navController.navigate(StudyHubRoutes.API_SETTINGS)
                            }
                        )
                    }

                    composable(
                        route = StudyHubRoutes.CHAPTER_DETAILS,
                        arguments = listOf(navArgument("chapterId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val chapterId = backStackEntry.arguments?.getLong("chapterId") ?: return@composable
                        ChapterDetailsScreen(
                            chapterId = chapterId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenPractice = { targetChapterId ->
                                navController.navigate(StudyHubRoutes.chapterPractice(targetChapterId))
                            },
                            onOpenApiKeySettings = {
                                navController.navigate(StudyHubRoutes.API_SETTINGS)
                            }
                        )
                    }

                    composable(
                        route = StudyHubRoutes.CHAPTER_PRACTICE,
                        arguments = listOf(navArgument("chapterId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val chapterId = backStackEntry.arguments?.getLong("chapterId") ?: return@composable
                        ChapterPracticeScreen(
                            chapterId = chapterId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenApiKeySettings = {
                                navController.navigate(StudyHubRoutes.API_SETTINGS)
                            }
                        )
                    }

                    composable(
                        route = StudyHubRoutes.SYLLABUS,
                        arguments = listOf(
                            navArgument("subjectId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { backStackEntry ->
                        val argId = backStackEntry.arguments?.getLong("subjectId") ?: -1L
                        SyllabusScreen(
                            initialSubjectId = argId.takeIf { it > 0L },
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenApiKeySettings = {
                                navController.navigate(StudyHubRoutes.API_SETTINGS)
                            }
                        )
                    }
                }

                if (isTopLevelRoute && !useRail) {
                    FloatingCapsuleNavigationBar(
                        tabs = TopLevelTabs,
                        currentRoute = currentRoute,
                        onSelectTab = { route -> navigateTopLevel(route) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
