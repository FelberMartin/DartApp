package com.development_felber.dartapp.ui.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.development_felber.dartapp.ui.theme.DartAppTheme

/** Displays centered, single-line text, shrinking its size only when needed to fit. */
@Composable
fun AutoShrinkingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val baseStyle = MaterialTheme.typography.labelLarge.merge(style)
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availableSpace = Constraints(
            maxWidth = constraints.maxWidth,
            maxHeight = constraints.maxHeight
        )
        val fittedStyle = remember(text, baseStyle, textMeasurer, availableSpace) {
            fun styleAt(fontSize: Float) = baseStyle.copy(
                fontSize = fontSize.sp,
                lineHeight = baseStyle.lineHeight * (fontSize / baseStyle.fontSize.value)
            )

            fun fits(fontSize: Float) = !textMeasurer.measure(
                text = text,
                style = styleAt(fontSize),
                maxLines = 1,
                softWrap = false,
                constraints = availableSpace,
                skipCache = true
            ).hasVisualOverflow

            // Find the largest fitting size before drawing, without recomposition loops.
            var lower = 0f
            var upper = baseStyle.fontSize.value
            if (fits(upper)) {
                baseStyle
            } else {
                while (upper - lower > 0.1f) {
                    val candidate = (lower + upper) / 2f
                    if (fits(candidate)) lower = candidate else upper = candidate
                }
                styleAt(lower)
            }
        }

        Text(
            text = text,
            color = color,
            style = fittedStyle,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(name = "Labels", showBackground = true)
@Preview(name = "Labels - large font", showBackground = true, fontScale = 2f)
@Composable
private fun AutoShrinkingTextPreview() {
    DartAppTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("History", "Table", "Longer statistics label").forEach { label ->
                AutoShrinkingText(
                    text = label,
                    modifier = Modifier.width(48.dp).height(32.dp)
                )
            }
        }
    }
}
