package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.ApiKeySettingsScreen
import com.example.ui.screens.ChapterDetailsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MySubjectsScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.SubjectDetailsScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.viewmodel.StudyHubViewModel

object StudyHubRoutes {
    const val HOME = "home"
    const val MY_SUBJECTS = "my_subjects"
    const val API_SETTINGS = "api_settings"
    const val SUBJECT_DETAILS = "subject_details/{subjectId}"
    const val CHAPTER_DETAILS = "chapter_details/{chapterId}"
    const val SYLLABUS = "syllabus?subjectId={subjectId}"
    const val STUDY_MATERIALS = "study_materials"

    fun subjectDetails(subjectId: Long) = "subject_details/$subjectId"
    fun chapterDetails(chapterId: Long) = "chapter_details/$chapterId"
    fun syllabus(subjectId: Long? = null) =
        if (subjectId != null) "syllabus?subjectId=$subjectId" else "syllabus?subjectId=-1"
}

@Composable
fun StudyHubNavHost(viewModel: StudyHubViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = StudyHubRoutes.HOME
    ) {
        composable(StudyHubRoutes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onOpenSubject = { subjectId ->
                    navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                },
                onOpenChapter = { chapterId ->
                    navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
                },
                onOpenMySubjects = {
                    navController.navigate(StudyHubRoutes.MY_SUBJECTS)
                },
                onOpenApiKeySettings = {
                    navController.navigate(StudyHubRoutes.API_SETTINGS)
                },
                onOpenSyllabus = {
                    navController.navigate(StudyHubRoutes.syllabus())
                },
                onOpenMaterials = {
                    navController.navigate(StudyHubRoutes.STUDY_MATERIALS)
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
                    navController.navigate(StudyHubRoutes.STUDY_MATERIALS)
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

        composable(StudyHubRoutes.STUDY_MATERIALS) {
            StudyMaterialsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenChapter = { chapterId ->
                    navController.navigate(StudyHubRoutes.chapterDetails(chapterId))
                },
                onOpenSubject = { subjectId ->
                    navController.navigate(StudyHubRoutes.subjectDetails(subjectId))
                }
            )
        }
    }
}
