package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.tweenSpec
import com.example.ui.theme.CURATED_PASTEL_ACCENT_SWATCHES
import com.example.ui.theme.argbToHsv
import com.example.ui.theme.argbToRgb
import com.example.ui.theme.colorFromArgb
import com.example.ui.theme.formatArgbToHex
import com.example.ui.theme.hsvToArgb
import com.example.ui.theme.parseHexToArgb
import com.example.ui.theme.rgbToArgb
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FullCustomColorPickerCard(
    selectedArgb: Long,
    onSelectArgb: (Long) -> Unit,
) {
    val motion = LocalStudyMotionConfig.current
    var hue by remember { mutableFloatStateOf(argbToHsv(selectedArgb)[0]) }
    var sat by remember { mutableFloatStateOf(argbToHsv(selectedArgb)[1]) }
    var brightness by remember { mutableFloatStateOf(argbToHsv(selectedArgb)[2]) }
    var hexText by remember { mutableStateOf(formatArgbToHex(selectedArgb)) }
    var isHexInvalid by remember { mutableStateOf(false) }

    val rgb = remember(selectedArgb) { argbToRgb(selectedArgb) }
    var rText by remember { mutableStateOf(rgb.first.toString()) }
    var gText by remember { mutableStateOf(rgb.second.toString()) }
    var bText by remember { mutableStateOf(rgb.third.toString()) }

    LaunchedEffect(selectedArgb) {
        val currentLocalArgb = hsvToArgb(hue, sat, brightness)
        if ((currentLocalArgb and 0x00FFFFFFL) != (selectedArgb and 0x00FFFFFFL)) {
            val nextHsv = argbToHsv(selectedArgb)
            if (nextHsv[1] > 0.01f) hue = nextHsv[0]
            sat = nextHsv[1]
            brightness = nextHsv[2]
        }
        val expectedHex = formatArgbToHex(selectedArgb)
        if (parseHexToArgb(hexText)?.and(0x00FFFFFFL) != (selectedArgb and 0x00FFFFFFL)) {
            hexText = expectedHex
            isHexInvalid = false
        }
        val (nr, ng, nb) = argbToRgb(selectedArgb)
        if (rText.toIntOrNull() != nr) rText = nr.toString()
        if (gText.toIntOrNull() != ng) gText = ng.toString()
        if (bText.toIntOrNull() != nb) bText = nb.toString()
    }

    val animatedPreviewColor by animateColorAsState(
        targetValue = colorFromArgb(selectedArgb),
        animationSpec = motion.tweenSpec(160),
        label = "picker_preview_color",
    )

    StudyGlassCard(
        cornerRadius = 24.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_color_picker_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(18.dp),
        ) {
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
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "B. কাস্টম অ্যাকসেন্ট কালার",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "সম্পূর্ণ বর্ণালী, হিউ-স্যাচুরেশন, HEX/RGB ও প্রিসেট প্যালেট",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = animatedPreviewColor,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                ) {
                    val onSwatch = if (animatedPreviewColor.luminance() > 0.45f) Color(0xFF0B1C18) else Color.White
                    Text(
                        text = formatArgbToHex(selectedArgb),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = onSwatch,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            SaturationValueSpectrumPad(
                hue = hue,
                saturation = sat,
                value = brightness,
                onUpdateSatVal = { nextSat, nextVal ->
                    sat = nextSat
                    brightness = nextVal
                    onSelectArgb(hsvToArgb(hue, nextSat, nextVal))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .testTag("color_spectrum_pad"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "হিউ স্পেকট্রাম (Hue)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${GuidanceEngine.toBanglaDigits(hue.roundToInt())}°",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                HueSpectrumBar(
                    hue = hue,
                    onHueChange = { nextHue ->
                        hue = nextHue
                        val effSat = if (sat < 0.04f && brightness > 0.04f) 0.55f else sat
                        val effVal = if (brightness < 0.04f) 0.70f else brightness
                        sat = effSat
                        brightness = effVal
                        onSelectArgb(hsvToArgb(nextHue, effSat, effVal))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_hue_bar"),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().take(7)
                        hexText = cleaned
                        val parsed = parseHexToArgb(cleaned)
                        if (parsed != null) {
                            isHexInvalid = false
                            onSelectArgb(parsed)
                        } else {
                            isHexInvalid = cleaned.isNotBlank()
                        }
                    },
                    label = { Text("HEX") },
                    placeholder = { Text("#087F68") },
                    isError = isHexInvalid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("color_hex_input"),
                )

                RgbNumberField(
                    label = "R",
                    value = rText,
                    onValueChange = { txt ->
                        rText = txt.filter { it.isDigit() }.take(3)
                        val r = rText.toIntOrNull()?.coerceIn(0, 255) ?: return@RgbNumberField
                        onSelectArgb(rgbToArgb(r, rgb.second, rgb.third))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("color_rgb_r_input"),
                )
                RgbNumberField(
                    label = "G",
                    value = gText,
                    onValueChange = { txt ->
                        gText = txt.filter { it.isDigit() }.take(3)
                        val g = gText.toIntOrNull()?.coerceIn(0, 255) ?: return@RgbNumberField
                        onSelectArgb(rgbToArgb(rgb.first, g, rgb.third))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("color_rgb_g_input"),
                )
                RgbNumberField(
                    label = "B",
                    value = bText,
                    onValueChange = { txt ->
                        bText = txt.filter { it.isDigit() }.take(3)
                        val b = bText.toIntOrNull()?.coerceIn(0, 255) ?: return@RgbNumberField
                        onSelectArgb(rgbToArgb(rgb.first, rgb.second, b))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("color_rgb_b_input"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "প্রিসেট কালার প্যালেট",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CURATED_PASTEL_ACCENT_SWATCHES.forEachIndexed { index, swatch ->
                        val selected = (selectedArgb and 0x00FFFFFFL) == (swatch.argb and 0x00FFFFFFL)
                        val swatchColor = colorFromArgb(swatch.argb)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 0.85.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectArgb(swatch.argb) }
                                .testTag("accent_preset_swatch_$index"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = swatch.nameBn,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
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
private fun RgbNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    )
}

@Composable
private fun SaturationValueSpectrumPad(
    hue: Float,
    saturation: Float,
    value: Float,
    onUpdateSatVal: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestCallback by rememberUpdatedState(onUpdateSatVal)
    var padWidth by remember { mutableFloatStateOf(1f) }
    var padHeight by remember { mutableFloatStateOf(1f) }
    val pureHueColor = remember(hue) { colorFromArgb(hsvToArgb(hue, 1f, 1f)) }
    val selectedColor = remember(hue, saturation, value) { colorFromArgb(hsvToArgb(hue, saturation, value)) }

    fun emitOffset(pos: Offset) {
        val nextSat = (pos.x / padWidth.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val nextVal = (1f - (pos.y / padHeight.coerceAtLeast(1f))).coerceIn(0f, 1f)
        latestCallback(nextSat, nextVal)
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .onSizeChanged {
                padWidth = it.width.toFloat().coerceAtLeast(1f)
                padHeight = it.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                detectTapGestures { offset -> emitOffset(offset) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    emitOffset(change.position)
                }
            },
    ) {
        val radius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)),
            cornerRadius = radius,
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
            cornerRadius = radius,
        )

        val knobCenter = Offset(
            x = (saturation.coerceIn(0f, 1f) * size.width),
            y = ((1f - value.coerceIn(0f, 1f)) * size.height),
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = 12.dp.toPx(),
            center = knobCenter,
        )
        drawCircle(
            color = selectedColor,
            radius = 9.dp.toPx(),
            center = knobCenter,
        )
        drawCircle(
            color = Color.White,
            radius = 10.dp.toPx(),
            center = knobCenter,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnHue by rememberUpdatedState(onHueChange)
    var barWidth by remember { mutableFloatStateOf(1f) }
    val spectrumColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        )
    }

    fun emitX(x: Float) {
        val frac = (x / barWidth.coerceAtLeast(1f)).coerceIn(0f, 1f)
        latestOnHue(frac * 360f)
    }

    Canvas(
        modifier = modifier
            .height(48.dp)
            .onSizeChanged { barWidth = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset -> emitX(offset.x) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    emitX(change.position.x)
                }
            },
    ) {
        val barHeight = 18.dp.toPx()
        val top = (size.height - barHeight) / 2f
        val corner = CornerRadius(barHeight / 2f, barHeight / 2f)
        drawRoundRect(
            brush = Brush.horizontalGradient(spectrumColors),
            topLeft = Offset(0f, top),
            size = Size(size.width, barHeight),
            cornerRadius = corner,
        )

        val frac = (hue.coerceIn(0f, 360f) / 360f)
        val thumbX = (frac * size.width).coerceIn(12.dp.toPx(), (size.width - 12.dp.toPx()).coerceAtLeast(12.dp.toPx()))
        val thumbCenter = Offset(thumbX, size.height / 2f)
        val pureColor = colorFromArgb(hsvToArgb(hue, 1f, 1f))
        drawCircle(
            color = Color.Black.copy(alpha = 0.22f),
            radius = 13.dp.toPx(),
            center = thumbCenter,
        )
        drawCircle(
            color = pureColor,
            radius = 10.dp.toPx(),
            center = thumbCenter,
        )
        drawCircle(
            color = Color.White,
            radius = 11.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}
