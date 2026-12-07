package com.amdg.jajanyuks.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.domain.MAX_STARS
import com.amdg.jajanyuks.domain.RatingSummary
import com.amdg.jajanyuks.ui.theme.Spacing

// "★ 4,5 · 12 rating", or "Belum ada rating".
@Composable
fun RatingSummaryText(summary: RatingSummary?, modifier: Modifier = Modifier) {
    Text(
        if (summary == null) stringResource(R.string.rating_none)
        else stringResource(R.string.rating_summary, formatStars(summary.average), summary.count),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// 4 -> "★★★★☆"
fun starsText(stars: Int): String = "★".repeat(stars) + "☆".repeat(MAX_STARS - stars)

// Five tappable stars; `selected` is how many are filled (0 = none yet).
@Composable
fun StarPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row {
        for (n in 1..MAX_STARS) {
            // Screen readers say "3 bintang" instead of "black star".
            val description = stringResource(R.string.rate_star_desc, n)
            TextButton(
                onClick = { onSelect(n) },
                modifier = Modifier
                    .defaultMinSize(minWidth = Spacing.touchTarget, minHeight = Spacing.touchTarget)
                    .semantics { contentDescription = description },
            ) {
                Text(
                    if (n <= selected) "★" else "☆",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}
