package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyAmbientEffectShell
import com.example.ui.designsystem.selectiveFrostBackdrop
import com.example.ui.designsystem.studyCardBorder
import com.example.ui.designsystem.studyCardGlow
import com.example.ui.designsystem.studyElevatedGlassColor
import com.example.ui.designsystem.studyNavEnterTransition
import com.example.ui.designsystem.studyNavExitTransition
import com.example.ui.designsystem.studyNavPopEnterTransition
import com.example.ui.designsystem.studyNavPopExitTransition
import com.example.ui.navigation.FloatingCapsuleNavigationBar
import com.example.ui.navigation.RightFloatingMenuBar
import com.example.ui.navigation.StudyNavRail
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
import com.example.ui.screens.RevisionSystemScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.SubjectDetailsScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.theme.StudyHubTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val studyViewModel: StudyHubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute synchronously before any Firebase.ai call or ViewModel access
        configureAppCheck(this, intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        enableEdgeToEdge()

        setContent {
            val uiState by studyViewModel.uiState.collectAsStateWithLifecycle()

            StudyHubTheme(
                themeMode = uiState.preferences.themeMode,
                materialThemeStyle = uiState.preferences.materialThemeStyle,
                colorPreset = uiState.preferences.themeColorPreset,
                customAccentArgb = uiState.preferences.customAccentColorArgb,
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
    var isFloatingMenuOpen by rememberSaveable { mutableStateOf(false) }
    var showFloatingSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (showFloatingSplash) {
            delay(460L)
            showFloatingSplash = false
        }
    }

    BackHandler(enabled = isFloatingMenuOpen) {
        isFloatingMenuOpen = false
    }

    val currentTab: TopTabKey? = when (currentRoute) {
        StudyRoutes.HOME -> TopTabKey.HOME
        StudyRoutes.SUBJECTS -> TopTabKey.SUBJECTS
        StudyRoutes.STUDY_MATERIALS -> TopTabKey.STUDY_MATERIALS
        StudyRoutes.SETTINGS -> TopTabKey.SETTINGS
        StudyRoutes.REVISION_HUB -> TopTabKey.REVISION
        else -> null
    }

    val navigateTopDestination: (String) -> Unit = remember(navController) {
        { route ->
            isFloatingMenuOpen = false
            navController.navigate(route) {
                popUpTo(StudyRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val onSelectTab: (TopTabKey) -> Unit = remember(navigateTopDestination) {
        { tab ->
            when (tab) {
                TopTabKey.HOME -> navigateTopDestination(StudyRoutes.HOME)
                TopTabKey.SUBJECTS -> navigateTopDestination(StudyRoutes.SUBJECTS)
                TopTabKey.STUDY_MATERIALS -> navigateTopDestination(StudyRoutes.STUDY_MATERIALS)
                TopTabKey.SETTINGS -> navigateTopDestination(StudyRoutes.SETTINGS)
                TopTabKey.REVISION -> navigateTopDestination(StudyRoutes.REVISION_HUB)
                TopTabKey.MORE_MENU -> isFloatingMenuOpen = !isFloatingMenuOpen
            }
        }
    }

    StudyAmbientEffectShell(
        effects = uiState.preferences.uiEffects,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Never wrap Scaffold or scrolling screens in BlurModifier/RenderEffect.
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
                                currentRoute = currentRoute,
                                onSelectTab = onSelectTab,
                                onOpenSubjects = { navigateTopDestination(StudyRoutes.SUBJECTS) },
                                onOpenSettings = { navigateTopDestination(StudyRoutes.SETTINGS) },
                            )
                        }

                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            val navInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            val bottomBarPad = if (!isWideScreen && currentTab != null) {
                                navInsetBottom + 96.dp
                            } else {
                                navInsetBottom + 28.dp
                            }

                            Box(
                                modifier = Modifier
                                    .widthIn(max = 860.dp)
                                    .fillMaxSize(),
                            ) {
                                val motion = LocalStudyMotionConfig.current
                                NavHost(
                                    navController = navController,
                                    startDestination = StudyRoutes.HOME,
                                    enterTransition = { studyNavEnterTransition(motion) },
                                    exitTransition = { studyNavExitTransition(motion) },
                                    popEnterTransition = { studyNavPopEnterTransition(motion) },
                                    popExitTransition = { studyNavPopExitTransition(motion) },
                                ) {
                                    composable(StudyRoutes.HOME) {
                                        HomeScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            onOpenSubjects = { navigateTopDestination(StudyRoutes.SUBJECTS) },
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

                                    composable(StudyRoutes.REVISION_HUB) {
                                        RevisionSystemScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            onOpenChapter = { chapterId ->
                                                navController.navigate(StudyRoutes.chapterDetails(chapterId))
                                            },
                                            onOpenRevisionQuiz = { sid, cid ->
                                                navController.navigate(StudyRoutes.revisionQuiz(sid, cid))
                                            },
                                            onOpenAiSettings = {
                                                navController.navigate(StudyRoutes.AI_SETTINGS)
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
                                            onOpenStudyMaterials = {
                                                navigateTopDestination(StudyRoutes.STUDY_MATERIALS)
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
                                            },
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
                                RightFloatingMenuBar(
                                    visible = isFloatingMenuOpen,
                                    currentRoute = currentRoute,
                                    onDismiss = { isFloatingMenuOpen = false },
                                    onOpenRevisionHub = { navigateTopDestination(StudyRoutes.REVISION_HUB) },
                                    onOpenMySubjects = {
                                        isFloatingMenuOpen = false
                                        navController.navigate(StudyRoutes.MY_SUBJECTS)
                                    },
                                    onOpenAiSettings = {
                                        isFloatingMenuOpen = false
                                        navController.navigate(StudyRoutes.AI_SETTINGS)
                                    },
                                    onOpenUiCustomization = {
                                        isFloatingMenuOpen = false
                                        navController.navigate(StudyRoutes.UI_CUSTOMIZATION)
                                    },
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                )
                                FloatingCapsuleNavigationBar(
                                    currentTab = currentTab,
                                    isMenuOpen = isFloatingMenuOpen,
                                    onSelectTab = onSelectTab,
                                    onToggleMenu = { isFloatingMenuOpen = !isFloatingMenuOpen },
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showFloatingSplash,
                enter = fadeIn(tween(100)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ),
                exit = fadeOut(tween(160)) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(160),
                ),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("floating_splash_overlay"),
                ) {
                    // Selective frost backdrop applied solely to the non-scrolling scrim layer
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f))
                            .selectiveFrostBackdrop(enabled = showFloatingSplash, radiusDp = 12.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = studyElevatedGlassColor(MaterialTheme.colorScheme.surface),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 4.dp,
                        shadowElevation = 10.dp,
                        border = studyCardBorder(),
                        modifier = Modifier
                            .padding(horizontal = 32.dp)
                            .widthIn(min = 228.dp, max = 276.dp)
                            .studyCardGlow(cornerRadius = 30.dp, elevatedDepth = true),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.studyhub_logo),
                                    contentDescription = "StudyHub",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .padding(5.dp)
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(13.dp)),
                                )
                            }
                            Text(
                                text = "StudyHub",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "প্রস্তুতি লোড হচ্ছে...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
