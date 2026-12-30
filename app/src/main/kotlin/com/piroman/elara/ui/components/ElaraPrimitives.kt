package com.piroman.elara.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.theme.ElaraTheme

/** A 1 dp hairline in the palette divider colour. */
@Composable
fun ElaraDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset)
            .height(1.dp)
            .background(ElaraTheme.colors.divider)
    )
}

/** Root tab header: 33 sp title at the start and an optional 48 dp action slot. */
@Composable
fun ElaraLargeHeader(
    title: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    right: (@Composable () -> Unit)? = null
) {
    val colors = ElaraTheme.colors
    Column(modifier = modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 13.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = ElaraTheme.type.display,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (right != null) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    right()
                }
            }
        }
        if (showDivider) {
            ElaraDivider(startInset = 20.dp, endInset = 20.dp)
        }
    }
}

/** Detail header: Back action, optional trailing pill, then the page title. */
@Composable
fun ElaraCompactHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    right: (@Composable () -> Unit)? = null
) {
    val colors = ElaraTheme.colors
    Column(modifier = modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 20.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onBack)
                    .heightIn(min = 48.dp)
                    .padding(start = 12.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = ElaraIcons.Back,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Back",
                    style = ElaraTheme.type.action,
                    color = colors.accent
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (right != null) {
                Box(contentAlignment = Alignment.Center) {
                    right()
                }
            }
        }
        Text(
            text = title,
            style = ElaraTheme.type.detailTitle,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
        )
    }
}

/** A 20 sp section title with an optional accent text action on the right. */
@Composable
fun ElaraSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = ElaraTheme.type.sectionTitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = ElaraTheme.type.action,
                    color = colors.accent,
                    maxLines = 1
                )
            }
        }
    }
}

/** Filled pill action (34 dp visual, 30 dp small) inside a 48 dp touch target. */
@Composable
fun ElaraPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    small: Boolean = false
) {
    val colors = ElaraTheme.colors
    val foreground = if (enabled) colors.accent else colors.textDisabled
    val visualHeight = if (small) 30.dp else 34.dp
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(visualHeight)
                .clip(RoundedCornerShape(50))
                .background(if (enabled) colors.pillFill else colors.pillFill.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(if (small) 14.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = if (small) ElaraTheme.type.pillSmall else ElaraTheme.type.action,
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Rounded pill search field with a focus accent border and an inline clear action. */
@Composable
fun ElaraSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    imeSearch: Boolean = true,
    onSearch: (() -> Unit)? = null
) {
    val colors = ElaraTheme.colors
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(colors.pillFill)
            .then(
                if (focused) Modifier.border(1.5.dp, colors.accent, shape) else Modifier
            )
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = ElaraTheme.type.body,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = ElaraTheme.type.body.copy(color = colors.textPrimary),
                singleLine = true,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(
                    imeAction = if (imeSearch) ImeAction.Search else ImeAction.Default
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (onSearch != null) onSearch() else focusManager.clearFocus()
                    }
                )
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = { onValueChange("") }),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear search",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(10.dp))
        }
    }
}

/** Material-free switch: 44×26 track with a white 20 dp thumb in a 56×48 target. */
@Composable
fun ElaraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = ElaraTheme.colors
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = tween(durationMillis = 140),
        label = "ElaraSwitchThumb"
    )
    val trackShape = RoundedCornerShape(50)
    val trackColor = when {
        !enabled -> colors.divider
        checked -> colors.accent
        else -> colors.pillFill
    }
    Box(
        modifier = modifier
            .width(56.dp)
            .heightIn(min = 48.dp)
            .then(if (enabled) Modifier else Modifier.alpha(0.5f))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(26.dp)
                .clip(trackShape)
                .background(trackColor)
                .then(if (!checked) Modifier.border(1.dp, colors.divider, trackShape) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset, y = 3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun ElaraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val colors = ElaraTheme.colors
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            thumbColor = colors.accent,
            activeTrackColor = colors.accent,
            activeTickColor = colors.onAccent,
            inactiveTrackColor = colors.pillFill,
            inactiveTickColor = colors.chevron
        )
    )
}

/** Equal-weight segmented selector in a pillFill container with 4 dp padding. */
@Composable
fun <T> ElaraSegmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.pillFill)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val selectedFill = if (colors.isDark) colors.accentSoft else colors.accent
            val selectedText = if (colors.isDark) colors.accent else colors.onAccent
            // 48 dp selectable target; the visual segment stays 40 dp high with
            // the 4 dp container inset above and below it.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) }
                    )
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) selectedFill else Color.Transparent)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(option),
                        style = ElaraTheme.type.action,
                        color = if (isSelected) selectedText else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** 56 dp library/settings row with an accent leading icon and optional chevron. */
@Composable
fun ElaraMenuRow(
    icon: ImageVector?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showChevron: Boolean = true,
    enabled: Boolean = true
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 49.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) colors.accent else colors.textDisabled,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
        }
        Text(
            text = label,
            style = ElaraTheme.type.menuLabel,
            color = if (enabled) colors.textPrimary else colors.textDisabled,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showChevron) {
            Icon(
                imageVector = ElaraIcons.ChevronRight,
                contentDescription = null,
                tint = colors.chevron,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
