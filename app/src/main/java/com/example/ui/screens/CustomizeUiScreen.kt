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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.UiEffectSettings
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.IosStyleSeekBar
import com.example.ui.designsystem.StudyAmbientEffectShell
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardBorder
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCardGlow
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.theme.LocalStudyTextMerge
import com.example.ui.theme.colorFromArgb
import com.example.ui.theme.formatArgbToHex
import kotlin.math.abs
import kotlin.math.roundToInt

private val TRANSPARENCY_PRESET_STOPS = listOf(
    0.0f to "০% সলিড",
    0.25f to "২৫%",
    0.50f to "৫০%",
    0.75f to "৭৫%",
    0.90f to "৯০%",
    1.0f to "১০০%",
)

@Composable
fun CustomizeUiScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
) {
    val effects = uiState.preferences.uiEffects
    val customAccentArgb = uiState.preferences.customAccentColorArgb

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("customize_ui_screen"),
    ) {
        item(key = "customize_header", contentType = "header") {
            StudyModernTopBar(
                title = "কাস্টোমাইজ UI",
                subtitle = "গ্লোবাল স্বচ্ছতা ও কাস্টম অ্যাকসেন্ট রঙ",
                leading = { BackNavigationButton(onClick = onBack) },
                trailing = {
                    TextButton(
                        onClick = { viewModel.resetUiCustomization() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback()
                            .testTag("reset_ui_customization_button"),
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ডিফল্ট")
                    }
                },
            )
        }

        item(key = "customize_preview", contentType = "preview_stage") {
            LiveUiPreviewStage(
                effects = effects,
                customAccentArgb = customAccentArgb,
            )
        }

        item(key = "customize_transparency", contentType = "transparency_card") {
            GlobalTransparencyControlCard(
                effects = effects,
                onTransparencyChange = { viewModel.setCardTransparency(it) },
            )
        }

        item(key = "customize_color_picker", contentType = "color_picker_card") {
            FullCustomColorPickerCard(
                selectedArgb = customAccentArgb,
                onSelectArgb = { viewModel.setCustomAccentColor(it) },
            )
        }
    }
}

@Composable
private fun LiveUiPreviewStage(
    effects: UiEffectSettings,
    customAccentArgb: Long,
) {
    val activeHex = remember(customAccentArgb) { formatArgbToHex(customAccentArgb) }
    val transparencyPercent = (effects.cardTransparency.coerceIn(0f, 1f) * 100f).roundToInt()

    Surface(
        shape = RoundedCornerShape(28.dp),
        border = studyCardBorder(effects),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp))
            .studyCardGlow(cornerRadius = 28.dp, elevatedDepth = true)
            .testTag("customize_ui_live_preview"),
    ) {
        StudyAmbientEffectShell(
            effects = effects,
            showScreenEdgeGlow = false,
            edgeCornerRadius = 28.dp,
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "লাইভ প্রিভিউ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                            border = studyCardBorder(effects),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(colorFromArgb(customAccentArgb))
                                        .border(0.75.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                )
                                Text(
                                    text = activeHex,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = studyCardContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                            border = studyCardBorder(effects),
                        ) {
                            Text(
                                text = "${GuidanceEngine.toBanglaDigits(transparencyPercent)}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                StudyGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = if (transparencyPercent > 0) {
                                "প্যাস্টেল গ্লাস ও ${GuidanceEngine.toBanglaDigits(transparencyPercent)}% স্বচ্ছতায় স্পষ্ট পাঠযোগ্যতা"
                            } else {
                                "১০০% সলিড সারফেস ও সফট নিউমর্ফিক লেআউট প্রিভিউ"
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
private fun GlobalTransparencyControlCard(
    effects: UiEffectSettings,
    onTransparencyChange: (Float) -> Unit,
) {
    val transparencyPct = (effects.cardTransparency.coerceIn(0f, 1f) * 100f).roundToInt()
    val opacityPct = 100 - transparencyPct

    StudyGlassCard(
        cornerRadius = 24.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_transparency_controller_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(18.dp)) {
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Opacity,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "A. গ্লোবাল ট্রান্সপারেন্সি",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "০% থেকে ১০০% স্বচ্ছতা (${GuidanceEngine.toBanglaDigits(opacityPct)}% সারফেস ঘনত্ব)",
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
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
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
                        text = "৫০% (ফ্রস্টেড)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "১০০% (ক্রিস্টাল)",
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
                            .pressScaleFeedback()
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

            AnimatedVisibility(
                visible = transparencyPct >= 75,
                enter = studyExpandTransition(),
                exit = studyCollapseTransition(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "উচ্চ স্বচ্ছতাতেও সফট নিউমর্ফিক হেয়ারলাইন বর্ডার ও হাই-কনট্রাস্ট লেখা স্পষ্ট পড়ার উপযোগী থাকে।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
