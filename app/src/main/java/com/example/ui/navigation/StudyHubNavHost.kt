package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.ApiKeySettingsScreen
import com.example.ui.screens.ChapterDetailsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MySubjectsScreen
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

    const val MY_SUBJECTS = "my_subjects"
    const val API_SETTINGS = "api_settings"
    const val SUBJECT_DETAILS = "subject_details/{subjectId}"
    const val CHAPTER_DETAILS = "chapter_details/{chapterId}"
    const val SYLLABUS = "syllabus?subjectId={subjectId}"

    fun subjectDetails(subjectId: Long) = "subject_details/$subjectId"
    fun chapterDetails(chapterId: Long) = "chapter_details/$chapterId"
    fun syllabus(subjectId: Long? = null) =
        if (subjectId != null) "syllabus?subjectId=$subjectId" else "syllabus?subjectId=-1"
}

private data class TopLevelTab(
    val route: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelTabs = listOf(
    TopLevelTab(
        route = StudyHubRoutes.HOME,
        labelBn = "হোম",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    TopLevelTab(
        route = StudyHubRoutes.SUBJECTS,
        labelBn = "বিষয়",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_tab_subjects"
    ),
    TopLevelTab(
        route = StudyHubRoutes.STUDY_MATERIALS,
        labelBn = "সংগ্রহ",
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "nav_tab_materials"
    ),
    TopLevelTab(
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

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val tabWindowInsets = if (useRail) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
        } else {
            WindowInsets.statusBars
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isTopLevelRoute && useRail) {
                NavigationRail(
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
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

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (isTopLevelRoute && !useRail) {
                        NavigationBar {
                            TopLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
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
                }
            ) { outerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = StudyHubRoutes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(150)) }
                ) {
                    composable(StudyHubRoutes.HOME) {
                        HomeScreen(
                            viewModel = viewModel,
                            onOpenChapter = { chapterId ->
                                navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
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
            }
        }
    }
}
