package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.domain.UiLightingPreset
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.IosStyleSeekBar
import com.example.ui.components.StudyAmbientEffectShell
import com.example.ui.components.lightingPaletteSwatches
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudyTextMerge
import kotlin.math.abs
import kotlin.math.roundToInt

private val SELECTABLE_PRESETS = listOf(
    UiLightingPreset.CLASSIC,
    UiLightingPreset.FROST_STUDIO,
    UiLightingPreset.AURORA_GLOW,
    UiLightingPreset.NEON_CYBER,
    UiLightingPreset.SUNSET_AMBER,
)

private val TRANSPARENCY_PRESET_STOPS = listOf(
    0.0f to "০% সলিড",
    0.25f to "২৫%",
    0.50f to "৫০%",
    0.75f to "৭৫%",
    0.90f to "৯০%",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeUiScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
) {
    val effects = uiState.preferences.uiEffects

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("customize_ui_screen"),
    ) {
        item(key = "customize_header", contentType = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    BackNavigationButton(onClick = onBack)
                    Column {
                        Text(
                            text = "কাস্টোমাইজ UI",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "এজ গ্লো, গ্র্যাডিয়েন্ট লাইটিং ও গ্লাসমর্ফিজম স্টুডিও",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TextButton(
                    onClick = { viewModel.resetUiCustomization() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reset_ui_customization_button"),
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ডিফল্ট")
                }
            }
        }

        item(key = "customize_preview", contentType = "preview_stage") {
            LiveUiPreviewStage(effects = effects)
        }

        item(key = "customize_transparency", contentType = "transparency_card") {
            CardTransparencyControlCard(
                effects = effects,
                onTransparencyChange = { viewModel.setCardTransparency(it) },
            )
        }

        item(key = "customize_presets", contentType = "preset_carousel") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "ভিজ্যুয়াল প্রিসেট",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = effects.preset.labelBn,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = SELECTABLE_PRESETS,
                        key = { it.name },
                        contentType = { "preset_card" },
                    ) { preset ->
                        val selected = effects.preset == preset
                        val cfg = UiEffectSettings.forPreset(preset)
                        val swatches = lightingPaletteSwatches(
                            palette = cfg.palette,
                            fallbackPrimary = MaterialTheme.colorScheme.primary,
                            fallbackSecondary = MaterialTheme.colorScheme.tertiary,
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                studyCardContainerColor(MaterialTheme.colorScheme.primaryContainer)
                            } else {
                                studyCardContainerColor(MaterialTheme.colorScheme.surface)
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = if (selected) {
                                BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                studyCardBorder(effects)
                            },
                            modifier = Modifier
                                .width(154.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.applyUiLightingPreset(preset) }
                                .testTag("ui_preset_${preset.name}"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    swatches.forEach { dot ->
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(dot)
                                                .border(0.75.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                        )
                                    }
                                }
                                Text(
                                    text = preset.labelBn,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = preset.subtitleBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "customize_palette", contentType = "palette_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(effects = effects),
                border = studyCardBorder(effects),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "গ্লো ও লাইটিং রঙের প্যালেট",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UiLightingPalette.entries.forEach { palette ->
                            val selected = effects.palette == palette
                            val dots = lightingPaletteSwatches(
                                palette = palette,
                                fallbackPrimary = MaterialTheme.colorScheme.primary,
                                fallbackSecondary = MaterialTheme.colorScheme.tertiary,
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.4.dp else 0.85.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setUiLightingPalette(palette) }
                                    .testTag("ui_palette_${palette.name}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                        dots.forEach { dot ->
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(dot)
                                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                            )
                                        }
                                    }
                                    Text(
                                        text = palette.labelBn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "customize_effects", contentType = "toggles_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(effects = effects),
                border = studyCardBorder(effects),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ভিজ্যুয়াল ও লাইটিং ইফেক্ট",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    EffectToggleRow(
                        icon = Icons.Filled.Flare,
                        title = "১. অন-এজ গ্লো (On-Edge Glow)",
                        subtitle = "স্ক্রিনের চারপাশ ও প্রিমিয়াম কার্ডের কিনারায় আলোর গ্লো",
                        checked = effects.edgeGlowEnabled,
                        onCheckedChange = { viewModel.setEdgeGlowEnabled(it) },
                        testTag = "toggle_edge_glow",
                    )
                    EffectToggleRow(
                        icon = Icons.Filled.Gradient,
                        title = "২. ব্যাকগ্রাউন্ড গ্র্যাডিয়েন্ট লাইটিং",
                        subtitle = "পেছনের স্তরে প্রবহমান রঙিন অ্যাম্বিয়েন্ট আলো",
                        checked = effects.gradientLightingEnabled,
                        onCheckedChange = { viewModel.setGradientLightingEnabled(it) },
                        testTag = "toggle_gradient_lighting",
                    )
                    EffectToggleRow(
                        icon = Icons.Filled.BlurOn,
                        title = "৩. গ্লাসমর্ফিজম (Frosted Glass)",
                        subtitle = "কার্ড ও নেভিগেশন বারে ফ্রস্টেড গ্লাস ব্লার ও স্বচ্ছতা",
                        checked = effects.glassmorphismEnabled,
                        onCheckedChange = { viewModel.setGlassmorphismEnabled(it) },
                        testTag = "toggle_glassmorphism",
                    )
                    EffectToggleRow(
                        icon = Icons.Filled.TouchApp,
                        title = "৪. কার্সর / টাচ স্পটলাইট",
                        subtitle = "আঙুলের স্পর্শ বা কার্সরের সাথে আলোর ফোকাস মুভ করবে",
                        checked = effects.touchSpotlightEnabled,
                        onCheckedChange = { viewModel.setTouchSpotlightEnabled(it) },
                        testTag = "toggle_touch_spotlight",
                    )
                }
            }
        }

        item(key = "customize_sliders", contentType = "sliders_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(effects = effects),
                border = studyCardBorder(effects),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "তীব্রতা, ব্লার ও গতি নিয়ন্ত্রণ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    EffectSliderRow(
                        icon = Icons.Filled.BlurOn,
                        title = "ফ্রস্টেড ব্লার (Backdrop Blur)",
                        valueLabel = "${GuidanceEngine.toBanglaDigits((effects.glassBlurLevel * 100f).roundToInt())}%",
                        value = effects.glassBlurLevel,
                        valueRange = 0f..1f,
                        enabled = effects.glassmorphismEnabled || effects.gradientLightingEnabled || effects.cardTransparency > 0.01f,
                        onValueChange = { viewModel.setGlassBlurLevel(it) },
                        testTag = "slider_glass_blur",
                    )

                    EffectSliderRow(
                        icon = Icons.Filled.WbSunny,
                        title = "গ্লো ও লাইটিং উজ্জ্বলতা (Brightness)",
                        valueLabel = "${GuidanceEngine.toBanglaDigits((effects.glowIntensity * 100f).roundToInt())}%",
                        value = effects.glowIntensity,
                        valueRange = 0.15f..1f,
                        enabled = effects.edgeGlowEnabled || effects.gradientLightingEnabled || effects.touchSpotlightEnabled,
                        onValueChange = { viewModel.setGlowIntensity(it) },
                        testTag = "slider_glow_intensity",
                    )

                    val speedTenth = (effects.animationSpeed * 10f).roundToInt()
                    val speedWhole = GuidanceEngine.toBanglaDigits(speedTenth / 10)
                    val speedFrac = GuidanceEngine.toBanglaDigits(speedTenth % 10)
                    EffectSliderRow(
                        icon = Icons.Filled.Speed,
                        title = "রঙ পরিবর্তনের গতি (Animation Speed)",
                        valueLabel = "$speedWhole.${speedFrac}x",
                        value = effects.animationSpeed,
                        valueRange = 0.25f..2.5f,
                        enabled = effects.edgeGlowEnabled || effects.gradientLightingEnabled,
                        onValueChange = { viewModel.setAnimationSpeed(it) },
                        testTag = "slider_animation_speed",
                    )

                    AnimatedVisibility(
                        visible = !effects.edgeGlowEnabled && !effects.gradientLightingEnabled &&
                            !effects.glassmorphismEnabled && !effects.touchSpotlightEnabled &&
                            effects.cardTransparency <= 0.01f,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "সব ভিজ্যুয়াল ইফেক্ট বন্ধ আছে—উপর থেকে যেকোনো প্রিসেট বা সুইচ চালু করলে তাৎক্ষণিক প্রিভিউ দেখতে পাবেন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveUiPreviewStage(effects: UiEffectSettings) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(22.dp))
            .testTag("customize_ui_live_preview"),
    ) {
        StudyAmbientEffectShell(
            effects = effects,
            showScreenEdgeGlow = true,
            edgeCornerRadius = 22.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = studyCardContainerColor(MaterialTheme.colorScheme.primaryContainer),
                        border = studyCardBorder(effects),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "লাইভ প্রিভিউ • ${effects.preset.labelBn}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    if (effects.touchSpotlightEnabled) {
                        Text(
                            text = "স্পর্শ করে দেখুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = studyCardColors(effects = effects),
                    border = studyCardBorder(effects),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(18.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "হিসাববিজ্ঞান ১ম পত্র • অধ্যায় ২",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "৭৮%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { 0.78f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            strokeCap = StrokeCap.Round,
                        )
                        val textMerge = LocalStudyTextMerge.current
                        val transparencyPercent = (effects.cardTransparency * 100f).roundToInt()
                        Text(
                            text = when {
                                textMerge.enabled -> "টেক্সট মার্জ (${textMerge.mode.labelBn}): সমান ফন্ট ও জাস্টিফাইড মার্জিনে স্পষ্ট বাংলা পাঠযোগ্যতা"
                                transparencyPercent > 0 -> "সব কার্ডে ${GuidanceEngine.toBanglaDigits(transparencyPercent)}% ব্যাকগ্রাউন্ড ট্রান্সপারেন্সি প্রিভিউ"
                                else -> "১০০% সলিড কার্ড ব্যাকগ্রাউন্ড ও এজ গ্লো প্রিভিউ"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = textMerge.bodyTextAlign,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardTransparencyControlCard(
    effects: UiEffectSettings,
    onTransparencyChange: (Float) -> Unit,
) {
    val transparencyPct = (effects.cardTransparency.coerceIn(0f, 1f) * 100f).roundToInt()
    val opacityPct = 100 - transparencyPct

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(effects = effects),
        border = studyCardBorder(effects),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("card_transparency_controller_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Opacity,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "সব কার্ডের ব্যাকগ্রাউন্ড ট্রান্সপারেন্সি",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "সকল স্ক্রিনের কার্ড স্বচ্ছতা নিয়ন্ত্রণ করুন (${GuidanceEngine.toBanglaDigits(opacityPct)}% দৃশ্যমান)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${GuidanceEngine.toBanglaDigits(transparencyPct)}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                IosStyleSeekBar(
                    value = effects.cardTransparency,
                    onValueChange = onTransparencyChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ios_seekbar_card_transparency"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "০% (সলিড)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "৫০% (ব্যালেন্সড)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "১০০% (সম্পূর্ণ স্বচ্ছ)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TRANSPARENCY_PRESET_STOPS.forEach { (presetValue, label) ->
                    val isSelected = abs(effects.cardTransparency - presetValue) < 0.03f
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 0.85.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onTransparencyChange(presetValue) }
                            .testTag("transparency_chip_${(presetValue * 100f).roundToInt()}"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun EffectSliderRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        IosStyleSeekBar(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}
