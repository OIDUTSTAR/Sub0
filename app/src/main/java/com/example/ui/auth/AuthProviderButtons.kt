package com.example.ui.auth

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopShadowOffset
import com.example.ui.components.popContrastInk
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow

@Composable
fun OfficialGoogleSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopProviderButton(
        label = "Continue with Google →",
        iconRes = R.drawable.ic_google_g,
        iconTint = null,
        badgeContainerColor = PopWhite,
        containerColor = PopYellow,
        contentColor = PopBlack,
        isLoading = isLoading,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("google_sign_in_button")
    )
}

@Composable
fun OfficialAppleSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopProviderButton(
        label = "Sign in with Apple →",
        iconRes = R.drawable.ic_apple,
        iconTint = PopBlack,
        badgeContainerColor = PopWhite,
        containerColor = PopBlack,
        contentColor = PopWhite,
        isLoading = isLoading,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("apple_sign_in_button")
    )
}

@Composable
fun OfficialGitHubSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopProviderButton(
        label = "GitHub →",
        iconRes = R.drawable.ic_github,
        iconTint = PopBlack,
        badgeContainerColor = PopWhite,
        containerColor = PopCyan,
        contentColor = PopBlack,
        isLoading = isLoading,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.testTag("github_sign_in_button")
    )
}

@Composable
fun OfficialMicrosoftSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopProviderButton(
        label = "Microsoft →",
        iconRes = R.drawable.ic_microsoft,
        iconTint = null,
        badgeContainerColor = PopWhite,
        containerColor = PopOrange,
        contentColor = PopBlack,
        isLoading = isLoading,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.testTag("microsoft_sign_in_button")
    )
}

@Composable
fun OfficialXSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PopTheme.colors
    PopProviderButton(
        label = "X (Twitter) →",
        iconRes = R.drawable.ic_x_twitter,
        iconTint = PopBlack,
        badgeContainerColor = PopWhite,
        containerColor = colors.surface,
        contentColor = colors.ink,
        isLoading = isLoading,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.testTag("x_sign_in_button")
    )
}

@Composable
fun OfficialYahooSignInButton(
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PopProviderButton(
        label = "Yahoo →",
        iconRes = R.drawable.ic_yahoo,
        iconTint = null,
        badgeContainerColor = PopWhite,
        containerColor = PopPink,
        contentColor = PopBlack,
        isLoading = isLoading,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.testTag("yahoo_sign_in_button")
    )
}

@Composable
private fun PopProviderButton(
    label: String,
    @DrawableRes iconRes: Int,
    iconTint: Color?,
    badgeContainerColor: Color,
    containerColor: Color,
    contentColor: Color,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PopTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (enabled && !isLoading && isPressed) PopShadowOffset else 0.dp,
        animationSpec = spring(stiffness = 1400f),
        label = "auth_btn_press"
    )
    val effectiveBg = if (enabled) containerColor else containerColor.copy(alpha = 0.6f)
    val effectiveFg = if (enabled) contentColor else popContrastInk(containerColor).copy(alpha = 0.65f)

    Box(
        modifier = modifier.padding(end = PopShadowOffset, bottom = PopShadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = PopShadowOffset, y = PopShadowOffset)
                .background(colors.shadow)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .graphicsLayer {
                    val px = shift.toPx()
                    translationX = px
                    translationY = px
                }
                .background(effectiveBg, RectangleShape)
                .border(PopBorderWidth, colors.border, RectangleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled && !isLoading,
                    onClick = onClick
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = effectiveFg,
                    strokeWidth = 2.5.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(badgeContainerColor, RectangleShape)
                        .border(2.dp, colors.border, RectangleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        colorFilter = iconTint?.let { ColorFilter.tint(it) },
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = effectiveFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
