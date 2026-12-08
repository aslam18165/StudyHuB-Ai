package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardBorder
import com.example.ui.designsystem.studyCardGlow
import com.example.ui.designsystem.studyElevatedGlassColor
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.designsystem.studyScaleFadeEnter
import com.example.ui.designsystem.studyScaleFadeExit
import com.example.ui.designsystem.tweenSpec

private data class NavTabMeta(
    val tab: TopTabKey,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val CAPSULE_NAV_ITEMS = listOf(
    NavTabMeta(TopTabKey.HOME, "হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTabMeta(TopTabKey.SUBJECTS, "বিষয়", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_subjects"),
    NavTabMeta(TopTabKey.STUDY_MATERIALS, "সংগ্রহ", Icons.Filled.Layers, Icons.Outlined.Layers, "nav_materials"),
    NavTabMeta(TopTabKey.SETTINGS, "সেটিংস", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
)

@Composable
fun FloatingCapsuleNavigationBar(
    currentTab: TopTabKey,
    isMenuOpen: Boolean,
    onSelectTab: (TopTabKey) -> Unit,
    onToggleMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalStudyMotionConfig.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.widthIn(max = 520.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = studyElevatedGlassColor(MaterialTheme.colorScheme.surface),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
                border = studyCardBorder(),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .studyCardGlow(cornerRadius = 32.dp, elevatedDepth = false)
                    .testTag("floating_capsule_nav_bar"),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    CAPSULE_NAV_ITEMS.forEach { item ->
                        val selected = !isMenuOpen && currentTab == item.tab
                        val bg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = motion.tweenSpec(180),
                            label = "nav_bg_${item.tab.name}",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = motion.tweenSpec(180),
                            label = "nav_fg_${item.tab.name}",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.05f else 1.0f,
                            animationSpec = motion.springSpec(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "nav_scale_${item.tab.name}",
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .studyInteractiveSurface(
                                    shape = CircleShape,
                                    pressedScale = 0.96f,
                                    onClickLabel = item.labelBn,
                                    onClick = { onSelectTab(item.tab) },
                                )
                                .background(bg, CircleShape)
                                .padding(
                                    horizontal = if (selected) 15.dp else 13.dp,
                                    vertical = 10.dp,
                                )
                                .testTag(item.testTag),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.labelBn,
                                    tint = fg,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = fadeIn(motion.tweenSpec(160)),
                                    exit = fadeOut(motion.tweenSpec(90)),
                                ) {
                                    Text(
                                        text = item.labelBn,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = fg,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val gridBg by animateColorAsState(
                targetValue = if (isMenuOpen) {
                    MaterialTheme.colorScheme.primary
                } else {
                    studyElevatedGlassColor(MaterialTheme.colorScheme.surface)
                },
                animationSpec = motion.tweenSpec(180),
                label = "nav_grid_bg",
            )
            val gridFg by animateColorAsState(
                targetValue = if (isMenuOpen) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                animationSpec = motion.tweenSpec(180),
                label = "nav_grid_fg",
            )

            Surface(
                shape = CircleShape,
                color = gridBg,
                contentColor = gridFg,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
                border = studyCardBorder(),
                modifier = Modifier
                    .size(54.dp)
                    .minimumInteractiveComponentSize()
                    .studyCardGlow(cornerRadius = 27.dp, elevatedDepth = false)
                    .studyInteractiveSurface(
                        shape = CircleShape,
                        pressedScale = 0.94f,
                        onClickLabel = if (isMenuOpen) "মেনু বন্ধ করুন" else "দ্রুত মেনু",
                        onClick = onToggleMenu,
                    )
                    .testTag("nav_menu"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = isMenuOpen,
                        transitionSpec = {
                            fadeIn(motion.tweenSpec(140)) togetherWith fadeOut(motion.tweenSpec(100))
                        },
                        label = "grid_menu_icon_toggle",
                    ) { open ->
                        Icon(
                            imageVector = if (open) Icons.Outlined.Close else Icons.Outlined.GridView,
                            contentDescription = if (open) "মেনু বন্ধ করুন" else "দ্রুত মেনু",
                            tint = gridFg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

private data class FloatingMenuOptionMeta(
    val route: String,
    val labelBn: String,
    val subtitleBn: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String,
)

@Composable
fun RightFloatingMenuBar(
    visible: Boolean,
    currentRoute: String?,
    onDismiss: () -> Unit,
    onOpenRevisionHub: () -> Unit,
    onOpenMySubjects: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenUiCustomization: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        FloatingMenuOptionMeta(
            route = StudyRoutes.REVISION_HUB,
            labelBn = "রিভিশন সিস্টেম",
            subtitleBn = "বোর্ড ফোকাস ও পুনরাবৃত্তি",
            activeIcon = Icons.Filled.History,
            inactiveIcon = Icons.Outlined.History,
            testTag = "floating_menu_revision",
        ),
        FloatingMenuOptionMeta(
            route = StudyRoutes.MY_SUBJECTS,
            labelBn = "আমার বিষয়",
            subtitleBn = "কঠিনতা, বুকমার্ক ও সময়",
            activeIcon = Icons.Filled.Bookmarks,
            inactiveIcon = Icons.Outlined.Bookmarks,
            testTag = "floating_menu_my_subjects",
        ),
        FloatingMenuOptionMeta(
            route = StudyRoutes.AI_SETTINGS,
            labelBn = "AI মোড ও Key",
            subtitleBn = "ইঞ্জিন ও মডেল নিয়ন্ত্রণ",
            activeIcon = Icons.Filled.AutoAwesome,
            inactiveIcon = Icons.Outlined.AutoAwesome,
            testTag = "floating_menu_ai_settings",
        ),
        FloatingMenuOptionMeta(
            route = StudyRoutes.UI_CUSTOMIZATION,
            labelBn = "থিম স্বচ্ছতা ও কালার",
            subtitleBn = "গ্লোবাল স্বচ্ছতা ও কালার পিকার",
            activeIcon = Icons.Outlined.Palette,
            inactiveIcon = Icons.Outlined.Palette,
            testTag = "floating_menu_ui_customize",
        ),
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onDismiss,
                    )
                    .testTag("right_floating_menu_scrim"),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = studyScaleFadeEnter(),
            exit = studyScaleFadeExit(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 88.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = studyElevatedGlassColor(MaterialTheme.colorScheme.surface),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = studyCardBorder(),
                modifier = Modifier
                    .widthIn(min = 232.dp, max = 268.dp)
                    .studyCardGlow(cornerRadius = 26.dp, elevatedDepth = false)
                    .testTag("right_floating_menu_bar"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(10.dp),
                ) {
                    Text(
                        text = "দ্রুত শর্টকাট",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    options.forEach { option ->
                        val active = currentRoute == option.route
                        val itemBg = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        val itemFg = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        val subFg = if (active) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val rowShape = RoundedCornerShape(16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .studyInteractiveSurface(
                                    shape = rowShape,
                                    onClickLabel = option.labelBn,
                                    onClick = {
                                        onDismiss()
                                        when (option.route) {
                                            StudyRoutes.REVISION_HUB -> onOpenRevisionHub()
                                            StudyRoutes.MY_SUBJECTS -> onOpenMySubjects()
                                            StudyRoutes.AI_SETTINGS -> onOpenAiSettings()
                                            StudyRoutes.UI_CUSTOMIZATION -> onOpenUiCustomization()
                                        }
                                    },
                                )
                                .background(itemBg, rowShape)
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .testTag(option.testTag),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                        },
                                    ),
                            ) {
                                Icon(
                                    imageVector = if (active) option.activeIcon else option.inactiveIcon,
                                    contentDescription = option.labelBn,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.labelBn,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = itemFg,
                                    maxLines = 1,
                                )
                                Text(
                                    text = option.subtitleBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudyNavRail(
    currentTab: TopTabKey,
    currentRoute: String?,
    onSelectTab: (TopTabKey) -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        NavigationRail(
            containerColor = studyElevatedGlassColor(MaterialTheme.colorScheme.surface),
            header = {
                Image(
                    painter = painterResource(id = R.drawable.studyhub_logo),
                    contentDescription = "StudyHub লোগো",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 8.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(0.85.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
            },
        ) {
            NavigationRailItem(
                selected = currentTab == TopTabKey.HOME,
                onClick = { onSelectTab(TopTabKey.HOME) },
                icon = {
                    Icon(
                        imageVector = if (currentTab == TopTabKey.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                        contentDescription = "হোম",
                    )
                },
                label = { Text("হোম") },
                modifier = Modifier.testTag("rail_nav_home"),
            )
            NavigationRailItem(
                selected = currentRoute == StudyRoutes.SUBJECTS || currentTab == TopTabKey.SUBJECTS,
                onClick = onOpenSubjects,
                icon = {
                    Icon(
                        imageVector = if (currentRoute == StudyRoutes.SUBJECTS) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                        contentDescription = "বিষয়",
                    )
                },
                label = { Text("বিষয়") },
                modifier = Modifier.testTag("rail_nav_subjects"),
            )
            NavigationRailItem(
                selected = currentTab == TopTabKey.STUDY_MATERIALS,
                onClick = { onSelectTab(TopTabKey.STUDY_MATERIALS) },
                icon = {
                    Icon(
                        imageVector = if (currentTab == TopTabKey.STUDY_MATERIALS) Icons.Filled.Layers else Icons.Outlined.Layers,
                        contentDescription = "সংগ্রহ",
                    )
                },
                label = { Text("সংগ্রহ") },
                modifier = Modifier.testTag("rail_nav_materials"),
            )
            NavigationRailItem(
                selected = currentRoute == StudyRoutes.REVISION_HUB || currentTab == TopTabKey.REVISION,
                onClick = { onSelectTab(TopTabKey.REVISION) },
                icon = {
                    Icon(
                        imageVector = if (currentRoute == StudyRoutes.REVISION_HUB) Icons.Filled.History else Icons.Outlined.History,
                        contentDescription = "রিভিশন",
                    )
                },
                label = { Text("রিভিশন") },
                modifier = Modifier.testTag("rail_nav_revision"),
            )
            NavigationRailItem(
                selected = currentRoute == StudyRoutes.SETTINGS || currentTab == TopTabKey.SETTINGS,
                onClick = onOpenSettings,
                icon = {
                    Icon(
                        imageVector = if (currentRoute == StudyRoutes.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                        contentDescription = "সেটিংস",
                    )
                },
                label = { Text("সেটিংস") },
                modifier = Modifier.testTag("rail_nav_settings"),
            )
        }
        VerticalDivider(
            thickness = 0.85.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        )
    }
}
