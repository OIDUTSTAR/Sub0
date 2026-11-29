package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCream
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow

val PopBorderWidth: Dp = 3.dp
val PopShadowOffset: Dp = 6.dp
val PopCompactShadowOffset: Dp = 4.dp

fun popContrastInk(background: Color): Color =
    if (background.luminance() < 0.32f) PopWhite else PopBlack

@Composable
fun DotGridBackground(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PopCream,
    dotColor: Color = PopBlack.copy(alpha = 0.16f),
    dotSpacing: Dp = 20.dp,
    dotRadius: Dp = 1.6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = dotSpacing.toPx().coerceAtLeast(8f)
            val radiusPx = dotRadius.toPx().coerceAtLeast(1f)
            var y = stepPx / 2f
            while (y < size.height) {
                var x = stepPx / 2f
                while (x < size.width) {
                    drawCircle(
                        color = dotColor,
                        radius = radiusPx,
                        center = Offset(x, y)
                    )
                    x += stepPx
                }
                y += stepPx
            }
        }
        content()
    }
}

@Composable
fun PopCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PopWhite,
    borderColor: Color = PopBlack,
    borderWidth: Dp = PopBorderWidth,
    shadowOffset: Dp = PopShadowOffset,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (onClick != null && enabled && isPressed) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = 1200f),
        label = "pop_card_press"
    )
    val inkColor = popContrastInk(containerColor)

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(PopBlack)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val px = shift.toPx()
                    translationX = px
                    translationY = px
                }
                .background(containerColor, RectangleShape)
                .border(BorderStroke(borderWidth, borderColor), RectangleShape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = enabled,
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding)
        ) {
            CompositionLocalProvider(LocalContentColor provides inkColor) {
                content()
            }
        }
    }
}

@Composable
fun PopButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = PopYellow,
    contentColor: Color = popContrastInk(containerColor),
    enabled: Boolean = true,
    isLoading: Boolean = false,
    showArrow: Boolean = true,
    leadingIcon: ImageVector? = null,
    shadowOffset: Dp = PopShadowOffset,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (enabled && !isLoading && isPressed) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = 1400f),
        label = "pop_button_press"
    )
    val displayText = if (showArrow && !text.trim().endsWith("→")) {
        "${text.uppercase()} →"
    } else {
        text.uppercase()
    }
    val effectiveBg = if (enabled) containerColor else containerColor.copy(alpha = 0.55f)
    val effectiveFg = if (enabled) contentColor else contentColor.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(PopBlack)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .graphicsLayer {
                    val px = shift.toPx()
                    translationX = px
                    translationY = px
                }
                .background(effectiveBg, RectangleShape)
                .border(PopBorderWidth, PopBlack, RectangleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled && !isLoading,
                    onClick = onClick
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = effectiveFg,
                    strokeWidth = 2.5.dp
                )
            } else {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = effectiveFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.labelLarge,
                    color = effectiveFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PopTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    fieldTestTag: String? = null
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) MaterialTheme.colorScheme.error else PopBlack
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = PopShadowOffset, bottom = PopShadowOffset)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = PopShadowOffset, y = PopShadowOffset)
                    .background(PopBlack)
            )
            TextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                placeholder = if (placeholder.isNotBlank()) {
                    {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PopBlack.copy(alpha = 0.45f)
                        )
                    }
                } else null,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                isError = isError,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                shape = RectangleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = PopWhite,
                    unfocusedContainerColor = PopWhite,
                    disabledContainerColor = PopCream,
                    errorContainerColor = Color(0xFFFFE4EA),
                    focusedTextColor = PopBlack,
                    unfocusedTextColor = PopBlack,
                    disabledTextColor = PopBlack.copy(alpha = 0.6f),
                    cursorColor = PopBlack,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        PopBorderWidth,
                        if (isError) Color(0xFFE11D48) else PopBlack,
                        RectangleShape
                    )
                    .then(if (fieldTestTag != null) Modifier.testTag(fieldTestTag) else Modifier)
            )
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) Color(0xFFE11D48) else PopBlack.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun PopTag(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = PopBlack,
    contentColor: Color = PopYellow,
    borderColor: Color = PopBlack
) {
    Box(
        modifier = modifier
            .background(containerColor, RectangleShape)
            .border(2.dp, borderColor, RectangleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PopRibbonHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .background(PopBlack, RectangleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "/// ${title.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = PopYellow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = trailing
            )
        }
    }
}

@Composable
fun PopDashedDivider(
    modifier: Modifier = Modifier,
    color: Color = PopBlack
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
        )
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    subtitle: String,
    containerColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val ink = popContrastInk(containerColor)
    PopCard(
        modifier = modifier,
        containerColor = containerColor,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            PopIconSquare(
                icon = icon,
                contentDescription = label,
                containerColor = PopWhite,
                iconTint = PopBlack,
                size = 30.dp,
                shadowOffset = 0.dp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ink.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PopIconSquare(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerColor: Color = PopYellow,
    iconTint: Color = popContrastInk(containerColor),
    size: Dp = 44.dp,
    shadowOffset: Dp = PopCompactShadowOffset,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (onClick != null && isPressed) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = 1400f),
        label = "pop_icon_press"
    )

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .size(size)
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(PopBlack)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
                .graphicsLayer {
                    val px = shift.toPx()
                    translationX = px
                    translationY = px
                }
                .background(containerColor, RectangleShape)
                .border(PopBorderWidth, PopBlack, RectangleShape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun PopChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = PopYellow,
    leadingIcon: ImageVector? = null
) {
    val bg = if (selected) selectedColor else PopWhite
    val fg = popContrastInk(bg)
    Row(
        modifier = modifier
            .padding(end = PopCompactShadowOffset, bottom = PopCompactShadowOffset)
            .let { outer -> outer }
    ) {
        Box {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = PopCompactShadowOffset, y = PopCompactShadowOffset)
                    .background(PopBlack)
            )
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .background(bg, RectangleShape)
                    .border(PopBorderWidth, PopBlack, RectangleShape)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}
