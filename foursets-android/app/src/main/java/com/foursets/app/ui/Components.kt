package com.foursets.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.ui.Motion.rise
import kotlinx.coroutines.launch

// ---------- Appearance ----------

/** Tap flips light/dark; long-press offers "Use device appearance", like the iOS context menu. */
@Composable
fun AppearanceButton(appearance: AppAppearance, onChange: (AppAppearance) -> Unit) {
    val dark = Brand.colors.dark
    var menu by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClickLabel = if (dark) "Switch to light mode" else "Switch to dark mode",
                    onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                    onClick = { onChange(if (dark) AppAppearance.Light else AppAppearance.Dark) },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(dark, animationSpec = tween(260), label = "appearanceIcon") { isDark ->
                Icon(
                    if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (isDark) "Switch to light mode" else "Switch to dark mode",
                    tint = Brand.ink, modifier = Modifier.size(25.dp),
                )
            }
        }
        DropdownMenu(menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem({ Text("Use device appearance") }, leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, null) },
                onClick = { menu = false; onChange(AppAppearance.System) })
            DropdownMenuItem({ Text("Light appearance") }, leadingIcon = { Icon(Icons.Outlined.LightMode, null) },
                onClick = { menu = false; onChange(AppAppearance.Light) })
            DropdownMenuItem({ Text("Dark appearance") }, leadingIcon = { Icon(Icons.Outlined.DarkMode, null) },
                onClick = { menu = false; onChange(AppAppearance.Dark) })
        }
    }
}

// ---------- Section scaffolding ----------

@Composable
fun SectionHeading(title: String, eyebrow: String, message: String) {
    Column(Modifier.padding(top = 24.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(eyebrow.uppercase(), style = Brand.eyebrow, color = Brand.secondary, modifier = Modifier.reveal(0))
        Text(title, style = Brand.headline(36.sp), color = Brand.ink, modifier = Modifier.reveal(1).semantics { heading() })
        Text(message, fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.reveal(2))
    }
}

/** Scrolling section body. Leaves room on the right for the navigation rail. */
@Composable
fun SectionPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 52.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

@Composable
fun JournalCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brand.surface)
            .border(0.7.dp, Brand.ink.copy(alpha = 0.07f), shape)
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun SmallLabel(title: String, modifier: Modifier = Modifier) {
    Text(title.uppercase(), style = Brand.eyebrow.copy(letterSpacing = 1.6.sp), color = Brand.secondary,
        modifier = modifier.semantics { heading() })
}

/** Numbers roll to their new value instead of jumping (like SwiftUI's numericText). */
@Composable
fun AnimatedNumber(value: String, style: TextStyle, color: Color = Brand.ink, modifier: Modifier = Modifier) {
    AnimatedContent(value, modifier, transitionSpec = { rise(up = true) }, label = "number") { text ->
        Text(text, style = style, color = color)
    }
}

@Composable
fun MetricValue(value: String, title: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnimatedNumber(value, TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold))
        Text(title, fontSize = 12.sp, color = Brand.secondary)
    }
}

@Composable
fun JournalEmpty(icon: ImageVector, title: String, detail: String, modifier: Modifier = Modifier) {
    JournalCard(modifier) {
        Icon(icon, null, tint = Brand.ink, modifier = Modifier.size(27.dp).padding(bottom = 4.dp))
        Spacer(Modifier.size(12.dp))
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
        Spacer(Modifier.size(12.dp))
        Text(detail, fontSize = 15.sp, color = Brand.secondary)
    }
}

@Composable
fun StoreError(message: String?) {
    AnimatedVisibility(message != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.ErrorOutline, null, tint = Color(0xFFFF5A4E), modifier = Modifier.size(16.dp))
            Text(message.orEmpty(), fontSize = 13.sp, color = Color(0xFFFF5A4E))
        }
    }
}

@Composable
fun Hairline(alpha: Float = 0.12f, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().heightIn(min = 0.5.dp, max = 0.5.dp).background(Brand.ink.copy(alpha = alpha)))
}

// ---------- Buttons ----------

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brand.ink.copy(alpha = if (enabled) 1f else 0.45f))
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, color = Brand.onInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        if (icon != null) Icon(icon, null, tint = Brand.onInk, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Brand.ink, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 44.dp).pressable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 44.dp,
    iconSize: Dp = 18.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) Brand.ink else Brand.surface)
            .border(0.7.dp, Brand.ink.copy(alpha = if (filled) 0f else 0.18f), CircleShape)
            .pressable(label = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (filled) Brand.onInk else Brand.ink, modifier = Modifier.size(iconSize))
    }
}

// ---------- Inputs ----------

/** A labelled − value + control; the value rolls between numbers. */
@Composable
fun BrandStepper(
    label: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    display: (Int) -> String = { it.toString() },
    onChange: (Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = "$label ${display(value)}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
        CircleIconButton(Icons.Outlined.Remove, "Decrease $label", size = 38.dp, iconSize = 16.dp) {
            val next = (value - step).coerceIn(range)
            if (next != value) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onChange(next) }
        }
        Box(Modifier.width(64.dp), contentAlignment = Alignment.Center) {
            AnimatedNumber(display(value), TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
        }
        CircleIconButton(Icons.Outlined.Add, "Increase $label", size = 38.dp, iconSize = 16.dp) {
            val next = (value + step).coerceIn(range)
            if (next != value) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onChange(next) }
        }
    }
}

/** Pill segmented control with a sliding indicator. */
@Composable
fun <T> SegmentedControl(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(
        modifier.fillMaxWidth().heightIn(min = 40.dp).clip(RoundedCornerShape(12.dp)).background(Brand.surface).padding(3.dp),
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(segment * index, tween(320, easing = Motion.Emphasized), label = "segment")
        Box(
            Modifier.offset(x = offset).width(segment).heightIn(min = 34.dp)
                .clip(RoundedCornerShape(10.dp)).background(Brand.ink),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, (value, title) ->
                val color by androidx.compose.animation.animateColorAsState(
                    if (i == index) Brand.onInk else Brand.ink, tween(260), label = "segmentText",
                )
                Box(
                    Modifier.weight(1f).heightIn(min = 34.dp).clip(RoundedCornerShape(10.dp))
                        .combinedClickable(remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = {
                            if (value != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(value)
                        }),
                    contentAlignment = Alignment.Center,
                ) { Text(title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
            }
        }
    }
}

@Composable
fun BrandTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    suffix: String? = null,
) {
    TextField(
        value, onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = Brand.secondary) },
        suffix = suffix?.let { { Text(it, color = Brand.secondary) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Brand.surface, unfocusedContainerColor = Brand.surface,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Brand.ink, focusedTextColor = Brand.ink, unfocusedTextColor = Brand.ink,
        ),
    )
}

// ---------- Sheets ----------

/**
 * A full-height bottom sheet with a title bar. The sheet slides and fades in; its
 * content reveals itself; Done animates the sheet away before it is removed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String = "Done",
    confirmEnabled: Boolean = true,
    onConfirm: (() -> Unit)? = null,
    cancelLabel: String? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Brand.background,
        contentColor = Brand.ink,
        scrimColor = Color.Black.copy(alpha = 0.42f),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (cancelLabel != null) GhostButton(cancelLabel, Modifier.padding(start = 8.dp), onClick = close)
                }
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Brand.ink)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        confirmLabel,
                        color = Brand.ink.copy(alpha = if (confirmEnabled) 1f else 0.35f),
                        fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                        modifier = Modifier.padding(end = 8.dp).pressable(enabled = confirmEnabled) {
                            if (onConfirm != null) onConfirm() else close()
                        },
                    )
                }
            }
            content(close)
        }
    }
}

val MonoCaption = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 2.sp)
