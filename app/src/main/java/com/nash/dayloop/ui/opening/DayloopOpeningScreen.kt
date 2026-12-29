package com.nash.dayloop.ui.opening

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.R
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

private val OpeningCream = Color(0xFFFAF3DD)
private val OpeningForest = Color(0xFF174E3A)
private val OpeningHint = Color(0xFFFFF8E8)

@Composable
fun DayloopOpeningScreen(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val latestOnOpen = rememberUpdatedState(onOpen)
    val swipeThresholdPx = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    val interactionSource = remember { MutableInteractionSource() }

    var symbolVisible by remember { mutableStateOf(false) }
    var wordmarkVisible by remember { mutableStateOf(false) }
    var taglineVisible by remember { mutableStateOf(false) }
    var hintVisible by remember { mutableStateOf(false) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            symbolVisible = true
            wordmarkVisible = true
            taglineVisible = true
            hintVisible = true
        } else {
            delay(90)
            symbolVisible = true
            delay(150)
            wordmarkVisible = true
            delay(130)
            taglineVisible = true
            delay(130)
            hintVisible = true
        }
    }

    val symbolAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (symbolVisible) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(480, reducedMotion = reducedMotion),
        label = "opening_symbol_alpha"
    )
    val symbolScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (symbolVisible) 1f else 0.88f,
        animationSpec = DayloopMotion.entranceSpec(560, reducedMotion = reducedMotion),
        label = "opening_symbol_scale"
    )
    val wordmarkAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (wordmarkVisible) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(400, reducedMotion = reducedMotion),
        label = "opening_wordmark_alpha"
    )
    val wordmarkOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (wordmarkVisible) 0.dp else 10.dp,
        animationSpec = DayloopMotion.entranceSpec(440, reducedMotion = reducedMotion),
        label = "opening_wordmark_offset"
    )
    val taglineAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (taglineVisible) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(380, reducedMotion = reducedMotion),
        label = "opening_tagline_alpha"
    )
    val hintAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (hintVisible) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(380, reducedMotion = reducedMotion),
        label = "opening_hint_alpha"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "opening_swipe_hint")
    val indicatorOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(980, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "opening_indicator_offset"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(OpeningCream)
            .semantics(mergeDescendants = true) {
                contentDescription = context.getString(R.string.opening_screen_accessibility)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.opening_screen_tap_label),
                onClick = { latestOnOpen.value() }
            )
            .pointerInput(swipeThresholdPx) {
                var upwardDistance = 0f
                detectVerticalDragGestures(
                    onDragStart = { upwardDistance = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        upwardDistance += dragAmount
                        if (upwardDistance <= -swipeThresholdPx) {
                            latestOnOpen.value()
                            upwardDistance = 0f
                        }
                        change.consume()
                    },
                    onDragEnd = { upwardDistance = 0f },
                    onDragCancel = { upwardDistance = 0f }
                )
            }
    ) {
        Image(
            painter = painterResource(R.drawable.dayloop_opening),
            contentDescription = null,
            alignment = Alignment.Center,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        val symbolSize = minOf(78.dp, maxWidth * 0.22f)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = maxHeight * 0.17f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.dayloop_icon_art),
                contentDescription = stringResource(R.string.opening_brand_symbol_description),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .size(symbolSize)
                    .scale(symbolScale)
                    .graphicsLayer { alpha = symbolAlpha }
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 31.sp,
                    lineHeight = 38.sp,
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = OpeningForest,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .graphicsLayer { alpha = wordmarkAlpha }
                    .offset(y = wordmarkOffset)
            )
            Text(
                text = stringResource(R.string.opening_tagline),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = 0.1.sp
                ),
                color = OpeningForest.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .graphicsLayer { alpha = taglineAlpha }
            )
        }

        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 30.dp + bottomInset)
                .graphicsLayer { alpha = hintAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = DayloopIcons.ChevronDown,
                contentDescription = null,
                tint = OpeningHint,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(180f)
                    .graphicsLayer { translationY = indicatorOffset * density }
            )
            Text(
                text = stringResource(R.string.opening_swipe_hint),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    letterSpacing = 0.15.sp
                ),
                color = OpeningHint
            )
        }
    }
}
