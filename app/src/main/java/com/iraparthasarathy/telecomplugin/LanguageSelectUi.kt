package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.trWithLang
import com.iraparthasarathy.telecomplugin.localization.AppLang
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.elvan.navil.cssShadow
import com.elvan.navil.navigationBarsPaddingIfMobile
import com.elvan.navil.rememberShellColors
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.delay

private val EaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1.0f)

private data class LangChoice(val lang: AppLang, val title: String, val subtitle: String)

/**
 * Exact reuse of Udukkai's first-launch `LanguageSelectScreen` (Neram style),
 * limited strictly to Tamil (`தமிழ்`) and English (`English`).
 */
@Composable
fun LanguageSelectScreen(
    initialLang: AppLang,
    onContinue: (AppLang) -> Unit,
    colors: ShellColors = rememberShellColors()
) {
    var selected by remember { mutableStateOf(initialLang) }
    val preview = selected.resolve()
    val choices = listOf(
        LangChoice(AppLang.SYSTEM, K.deviceLanguage.trWithLang(preview), K.deviceLanguageDescAuto.trWithLang(preview, if (AppLang.fromDeviceLocale() == AppLang.TAMIL) "தமிழ்" else "English")),
        LangChoice(AppLang.TAMIL, "தமிழ்", K.langTamilDesc.trWithLang(preview)),
        LangChoice(AppLang.TAMIL_LATIN, "Thamizh", K.langTamilLatinDesc.trWithLang(preview)),
        LangChoice(AppLang.ENGLISH, "English", K.langEnglishDesc.trWithLang(preview))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .padding(bottom = 96.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NeramStep(delayIndex = 0) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Language,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = colors.textPrimary
                    )
                }

                Spacer(Modifier.height(14.dp))

                NeramStep(delayIndex = 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = K.languageTitle.trWithLang(selected),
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
                            text = K.languageSubtitle.trWithLang(selected),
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

                Spacer(Modifier.height(8.dp))

                NeramStep(delayIndex = 2, modifier = Modifier.fillMaxWidth()) {
                    val cardShape = RoundedCornerShape(24.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (colors.isDark) Modifier
                                else Modifier.cssShadow(
                                    color = Color.Black,
                                    alpha = 0.12f,
                                    blurRadius = 14.dp,
                                    offsetY = 4.dp
                                )
                            )
                            .clip(cardShape)
                            .background(colors.surface)
                            .padding(vertical = 4.dp)
                    ) {
                        choices.forEachIndexed { index, choice ->
                            val isSelected = selected == choice.lang
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(
                                            color = if (colors.isDark) Color.White else Color.Black,
                                            bounded = true
                                        )
                                    ) { selected = choice.lang }
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = choice.title,
                                        style = TextStyle(
                                            fontFamily = ElvanSansFontFamily,
                                            fontSize = 16.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            lineHeight = 21.sp
                                        ),
                                        color = if (isSelected) colors.textPrimary else colors.textPrimary.copy(alpha = 0.75f)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = choice.subtitle,
                                        style = TextStyle(
                                            fontFamily = ElvanSansFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = colors.textSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.CheckCircleFill,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (index < choices.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    thickness = 1.dp,
                                    color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                )
                            }
                        }
                    }
                }
            }
        }

        NeramStep(
            delayIndex = 3,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPaddingIfMobile()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.link)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = Color.Black.copy(alpha = 0.35f), bounded = true),
                        onClick = { onContinue(selected) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = K.continueText.trWithLang(selected),
                    style = TextStyle(
                        fontFamily = ElvanSansFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun NeramStep(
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
        tween(500, easing = EaseOutCubic),
        label = "step_alpha"
    )
    val offset by animateDpAsState(
        if (started) 0.dp else 20.dp,
        tween(500, easing = EaseOutCubic),
        label = "step_offset"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offset.toPx()
        }
    ) { content() }
}
