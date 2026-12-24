package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.materialsymbols.MaterialSymbols as ComposeSymbols
import com.composables.icons.materialsymbols.roundedfilled.Dialer_sip
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.ShellColors
import com.elvan.navil.navigationBarsPaddingIfMobile
import kotlinx.coroutines.delay

private val EaseInOut = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)
private val WelcomeEaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1.0f)

/**
 * Exact 1:1 port of Udukkai's `AuthBackdrop` (`OnboardingComponents.kt`):
 * 4 animated floating & rotating geometric shapes drawn once behind all logged-out
 * and loading screens so motion stays uninterrupted across page crossfades.
 */
@Composable
fun AuthBackdrop(isDark: Boolean) {
    val bgColor = if (isDark) Color(0xFF0A0A0A) else Color(0xFFFAFAFA)
    val shapeColor = if (isDark) Color.White.copy(alpha = 0.03f) else Color(0xFFEAEAEA)

    val infiniteTransition = rememberInfiniteTransition(label = "auth_background_anim")

    // Shape 1 Rotate: 60s linear infinite
    val rotate1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate1"
    )

    // Shape 3 Rotate: 40s linear infinite reverse swing
    val rotate2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 40000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotate2"
    )

    // Shape 2 Float: 4s ease-in-out alternate (0 -> 30dp)
    val float1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float1"
    )

    // Shape 4 Float: 5s ease-in-out alternate (30dp -> 0dp)
    val float2 by infiniteTransition.animateFloat(
        initialValue = 30f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float2"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        val screenW = maxWidth
        val screenH = maxHeight

        // Shape 1: Top Right, Large Rounded Square (50% screen width, radius 80dp, rotate 60s)
        val s1Size = screenW * 0.5f
        Box(
            modifier = Modifier
                .offset(x = screenW * 0.6f, y = screenH * 0.02f)
                .size(s1Size)
                .graphicsLayer {
                    rotationZ = rotate1
                    transformOrigin = TransformOrigin(0.925f, 0.575f)
                }
                .background(shapeColor, RoundedCornerShape(80.dp))
        )

        // Shape 2: Bottom Left, Circle (70% screen width, float 4s)
        val s2Size = screenW * 0.7f
        Box(
            modifier = Modifier
                .offset(x = -screenW * 0.1f, y = screenH * 0.95f - s2Size + float1.dp)
                .size(s2Size)
                .background(shapeColor, CircleShape)
        )

        // Shape 3: Top Left, Small Rounded Square (20% screen width, radius 30dp, reverse rotate 40s)
        val s3Size = screenW * 0.2f
        Box(
            modifier = Modifier
                .offset(x = screenW * 0.05f, y = screenH * 0.15f)
                .size(s3Size)
                .rotate(rotate2)
                .background(shapeColor, RoundedCornerShape(30.dp))
        )

        // Shape 4: Center Right, Small Circle (15% screen width, float 5s)
        val s4Size = screenW * 0.15f
        Box(
            modifier = Modifier
                .offset(x = screenW * 0.75f, y = screenH * 0.60f + float2.dp)
                .size(s4Size)
                .background(shapeColor, CircleShape)
        )
    }
}

/**
 * Exact 1:1 port of Udukkai's `WelcomeScreen`:
 * floating & pulsing 112.dp rounded-square logo, centered welcome title + subtitle,
 * muted helper line, and pinned bottom One UI blue "Get Started" pill button.
 */
@Composable
fun WelcomeScreen(
    colors: ShellColors,
    onGetStarted: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "logo_float")
    val floatOffset by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            tween(4500, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "float_offset"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            tween(5000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPaddingIfMobile()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))

        WelcomeStep(delayIndex = 0) {
            val greenGrad = Brush.verticalGradient(
                listOf(Color(0xFF13E348), Color(0xFF0EBB4D), Color(0xFF0B9B4F))
            )
            val sheenGrad = Brush.linearGradient(
                listOf(Color.White, Color(0xFFE9F9EE), Color(0xFFC2EDD0))
            )
            Box(
                modifier = Modifier
                    .offset(y = floatOffset.dp)
                    .scale(pulse)
                    .size(112.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(greenGrad),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ComposeSymbols.RoundedFilled.Dialer_sip,
                    contentDescription = K.appName.tr(),
                    tint = Color.White,
                    modifier = Modifier
                        .size(58.dp)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithCache {
                            onDrawWithContent {
                                drawContent()
                                drawRect(sheenGrad, blendMode = BlendMode.SrcAtop)
                            }
                        }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        WelcomeStep(delayIndex = 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = K.welcomeTitle.tr(),
                    modifier = Modifier.padding(horizontal = 8.dp),
                    style = TextStyle(
                        fontFamily = ElvanSansFontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        lineHeight = 29.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = K.welcomeSubtitle.tr(),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = TextStyle(
                        fontFamily = ElvanSansFontFamily,
                        fontSize = 13.sp,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.weight(1f))

        WelcomeStep(delayIndex = 2, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = K.tapGetStarted.tr(),
                    style = TextStyle(
                        fontFamily = ElvanSansFontFamily,
                        fontSize = 11.sp,
                        color = colors.textSecondary.copy(alpha = 0.72f),
                        lineHeight = 16.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0072DE))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = Color.Black.copy(alpha = 0.35f), bounded = true),
                            onClick = onGetStarted
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = K.getStartedBtn.tr(),
                        style = TextStyle(
                            fontFamily = ElvanSansFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    delayIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80L + delayIndex * 90L)
        started = true
    }
    val alpha by animateFloatAsState(
        if (started) 1f else 0f,
        tween(500, easing = WelcomeEaseOutCubic),
        label = "welcome_a"
    )
    val offset by animateDpAsState(
        if (started) 0.dp else 20.dp,
        tween(500, easing = WelcomeEaseOutCubic),
        label = "welcome_y"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offset.toPx()
        }
    ) { content() }
}
