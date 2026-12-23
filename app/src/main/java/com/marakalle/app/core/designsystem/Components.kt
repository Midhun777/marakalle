package com.marakalle.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marakalle.app.R
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.ReminderSchedule
import java.time.DayOfWeek

/**
 * Refined Neo-Brutalist surface card.
 * Uses crisp rounded borders and optional restrained hard offset shadow (avoid heavy blur noise).
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MarakalleTheme.colors.surface,
    borderColor: Color = MarakalleTheme.colors.border,
    borderWidth: Dp = 1.5.dp,
    cornerRadius: Dp = 18.dp,
    shadowOffset: Dp = 0.dp,
    shadowColor: Color = MarakalleTheme.colors.shadow,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val shadowModifier = if (shadowOffset > 0.dp) {
        Modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val px = shadowOffset.toPx()
                val cr = cornerRadius.toPx()
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(px, px),
                    size = size,
                    cornerRadius = CornerRadius(cr, cr),
                )
            }
    } else Modifier

    Surface(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier,
            ),
        shape = shape,
        color = backgroundColor,
        border = if (borderWidth > 0.dp) BorderStroke(borderWidth, borderColor) else null,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Signature tactile Neo-Brutalist button with subtle press-down offset physics.
 */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MarakalleTheme.colors.ctaDark,
    contentColor: Color = MarakalleTheme.colors.onCtaDark,
    borderColor: Color = MarakalleTheme.colors.borderStrong,
    @DrawableRes leadingIcon: Int? = null,
    enabled: Boolean = true,
    shadowOffset: Dp = 2.5.dp,
    cornerRadius: Dp = 14.dp,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (pressed && enabled) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "neo_btn_shift",
    )
    val effectiveContainer = if (enabled) containerColor else MarakalleTheme.colors.surfaceMuted
    val effectiveContent = if (enabled) contentColor else MarakalleTheme.colors.inkSubtle
    val effectiveBorder = if (enabled) borderColor else MarakalleTheme.colors.divider
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                if (enabled && shadowOffset > 0.dp) {
                    val px = shadowOffset.toPx()
                    val cr = cornerRadius.toPx()
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(px, px),
                        size = size,
                        cornerRadius = CornerRadius(cr, cr),
                    )
                }
            },
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shift.roundToPx(), shift.roundToPx()) }
                .defaultMinSize(minHeight = minHeight)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            shape = shape,
            color = effectiveContainer,
            border = BorderStroke(1.5.dp, effectiveBorder),
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        painter = painterResource(leadingIcon),
                        contentDescription = null,
                        tint = effectiveContent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = effectiveContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun NeoIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MarakalleTheme.colors.surface,
    iconTint: Color = MarakalleTheme.colors.ink,
    size: Dp = 44.dp,
    borderWidth: Dp = 1.5.dp,
    cornerRadius: Dp = 14.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .size(size)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        shape = shape,
        color = containerColor,
        border = if (borderWidth > 0.dp) BorderStroke(borderWidth, MarakalleTheme.colors.border) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Signature retro toggle switch inspired by the reference's alarm card:
 * bordered pill track with a hollow ringed thumb knob.
 */
@Composable
fun NeoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeTrackColor: Color = MarakalleTheme.colors.marigold,
    contentDescription: String? = null,
) {
    val colors = MarakalleTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) activeTrackColor else colors.surfaceMuted,
        label = "neo_switch_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "neo_switch_thumb",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 32.dp)
            .semantics {
                role = Role.Switch
                if (contentDescription != null) this.contentDescription = contentDescription
            }
            .clip(CircleShape)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.5.dp, colors.borderStrong, CircleShape),
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.5.dp, Color(0xFF18171B), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color(0xFF18171B) else Color.Transparent)
                    .border(1.2.dp, Color(0xFF18171B), CircleShape),
            )
        }
    }
}

@Composable
fun NeoFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = MarakalleTheme.colors.marigold,
    @DrawableRes leadingIcon: Int? = null,
    dotColor: Color? = null,
) {
    val colors = MarakalleTheme.colors
    val bg = if (selected) selectedColor else colors.surface
    val fg = if (selected) readableInkOn(selectedColor) else colors.ink
    val border = if (selected) colors.borderStrong else colors.border

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(if (selected) 1.7.dp else 1.2.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(1.dp, Color(0xFF18171B), CircleShape),
                )
            } else if (leadingIcon != null) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun NeoBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color = readableInkOn(backgroundColor),
    borderColor: Color = MarakalleTheme.colors.border,
    @DrawableRes icon: Int? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(11.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PriorityPill(priority: Priority, modifier: Modifier = Modifier) {
    val colors = MarakalleTheme.colors
    val (bg, label) = when (priority) {
        Priority.HIGH -> colors.berry to "HIGH"
        Priority.MEDIUM -> colors.marigold to "MED"
        Priority.LOW -> colors.surfaceMint to "LOW"
    }
    NeoBadge(
        text = label,
        backgroundColor = bg,
        contentColor = if (priority == Priority.LOW) colors.ink else readableInkOn(bg),
        modifier = modifier,
    )
}

@Composable
fun WeekdayStrip(
    selectedMask: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = MarakalleTheme.colors.vermilion,
) {
    val colors = MarakalleTheme.colors
    val days = listOf(
        DayOfWeek.MONDAY to "M",
        DayOfWeek.TUESDAY to "T",
        DayOfWeek.WEDNESDAY to "W",
        DayOfWeek.THURSDAY to "T",
        DayOfWeek.FRIDAY to "F",
        DayOfWeek.SATURDAY to "S",
        DayOfWeek.SUNDAY to "S",
    )
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        days.forEach { (dow, letter) ->
            val bit = 1 shl (dow.value - 1)
            val active = (selectedMask and bit) != 0
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (active) accentColor else colors.surfaceMuted)
                    .border(
                        width = if (active) 1.dp else 0.75.dp,
                        color = if (active) Color(0xFF18171B) else colors.divider,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                    color = if (active) readableInkOn(accentColor) else colors.inkSubtle,
                )
            }
        }
    }
}

@Composable
fun IconContainer(
    @DrawableRes icon: Int,
    backgroundColor: Color,
    iconTint: Color = readableInkOn(backgroundColor),
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor)
            .border(1.4.dp, MarakalleTheme.colors.borderStrong, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun NeoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
    errorMessage: String? = null,
    @DrawableRes leadingIcon: Int? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = MarakalleTheme.colors
    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted,
                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp),
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkSubtle,
                )
            },
            leadingIcon = leadingIcon?.let { iconRes ->
                {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            trailingIcon = trailingContent,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            isError = isError,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                errorContainerColor = colors.surfacePeach,
                focusedBorderColor = colors.borderStrong,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.berry,
                cursorColor = colors.vermilion,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
            ),
        )
        if (isError && !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = colors.berry,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.vermilionDeep,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun EmptyStateBlock(
    @DrawableRes illustration: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(illustration),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(width = 148.dp, height = 124.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            NeoButton(
                text = actionLabel,
                onClick = onAction,
                containerColor = colors.vermilionDeep,
                contentColor = Color.White,
                leadingIcon = MarakalleIcons.Add,
                modifier = Modifier.width(200.dp),
            )
        }
    }
}

/**
 * Brand logo suite — authentic Malayalam wordmark **മറക്കല്ലേ** paired with custom vector chime emblem.
 */
@Composable
fun MarakalleBrandLockup(
    compact: Boolean = false,
    showTagline: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MarakalleTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_marakalle_emblem),
            contentDescription = "Marakalle logo",
            modifier = Modifier.size(if (compact) 38.dp else 48.dp),
        )
        Column {
            Text(
                text = "മറക്കല്ലേ",
                style = MalayalamWordmarkStyle.copy(
                    fontSize = if (compact) 20.sp else 26.sp,
                    lineHeight = if (compact) 26.sp else 33.sp,
                ),
                color = colors.ink,
            )
            Text(
                text = if (showTagline) "MARAKALLE · Never Forget What Matters." else "MARAKALLE",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = if (compact) 1.4.sp else 1.2.sp,
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                ),
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Animated rounded-square Neo-Brutalist task checkbox.
 */
@Composable
fun NeoCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedColor: Color = MarakalleTheme.colors.teal,
    contentDescription: String = "Toggle task completion",
) {
    val colors = MarakalleTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "neo_check_scale",
    )
    val bg by animateColorAsState(
        targetValue = if (checked) checkedColor else colors.surface,
        label = "neo_check_bg",
    )

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size((26f * scale).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .border(1.8.dp, colors.borderStrong, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    painter = painterResource(MarakalleIcons.Check),
                    contentDescription = null,
                    tint = readableInkOn(checkedColor),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Grouped settings card directly inspired by the reference's colored-dot menu card.
 */
@Composable
fun SettingsCardGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MarakalleTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkMuted,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
        )
        NeoCard(
            contentPadding = PaddingValues(vertical = 4.dp),
            shadowOffset = 2.dp,
            borderColor = colors.borderStrong,
            content = content,
        )
    }
}

@Composable
fun SettingsRow(
    dotColor: Color,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 58.dp)
                .then(
                    if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                    else Modifier,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.3.dp, Color(0xFF18171B), CircleShape),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            } else if (onClick != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(MarakalleIcons.ChevronRight),
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = colors.divider,
            )
        }
    }
}

fun formatScheduleBadge(schedule: ReminderSchedule): String =
    schedule.label.trim().takeIf { it.isNotEmpty() } ?: when {
        schedule.hour in 5..11 -> "Morning"
        schedule.hour in 12..16 -> "Afternoon"
        schedule.hour in 17..20 -> "Evening"
        else -> "Night"
    }
