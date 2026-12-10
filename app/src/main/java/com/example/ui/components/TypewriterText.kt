package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialBlack
import kotlinx.coroutines.delay

/**
 * Animated Typewriter effect that types character by character,
 * pauses, backspaces, and proceeds to the next phrase in an infinite loop.
 */
@Composable
fun TypewriterText(
    texts: List<String>,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = EditorialBlack
    ),
    typingSpeedMs: Long = 45L,
    backspaceSpeedMs: Long = 25L,
    pauseDurationMs: Long = 1800L,
    textAlign: TextAlign = TextAlign.Center
) {
    if (texts.isEmpty()) return

    var currentTextIndex by remember { mutableIntStateOf(0) }
    var displayedText by remember { mutableStateOf("") }
    val cursorAlpha = remember { Animatable(1f) }

    // Blinking cursor animation
    LaunchedEffect(Unit) {
        cursorAlpha.animateTo(
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    // Typewriter and backspace loop
    LaunchedEffect(texts) {
        while (true) {
            val targetPhrase = texts[currentTextIndex]

            // 1. Typing phase: Add chars one by one
            for (i in 1..targetPhrase.length) {
                displayedText = targetPhrase.substring(0, i)
                delay(typingSpeedMs)
            }

            // 2. Pause phase
            delay(pauseDurationMs)

            // 3. Backspacing phase: Remove chars one by one
            for (i in targetPhrase.length downTo 0) {
                displayedText = targetPhrase.substring(0, i)
                delay(backspaceSpeedMs)
            }

            delay(200L)

            // 4. Move to next phrase
            currentTextIndex = (currentTextIndex + 1) % texts.size
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayedText,
            style = style,
            textAlign = textAlign
        )
        Text(
            text = " |",
            style = style.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.alpha(cursorAlpha.value)
        )
    }
}
