package com.leprompt.foundit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leprompt.foundit.domain.ClaimStep
import com.leprompt.foundit.ui.theme.FoundIt

@Composable
fun ClaimSteps(current: ClaimStep, modifier: Modifier = Modifier) {
    val steps = ClaimStep.entries
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Tahap ${current.ordinal + 1} dari ${steps.size}: ${current.label}"
        },
    ) {
        steps.forEach { step ->
            val done = step < current || current == ClaimStep.DONE
            val active = step == current
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Connector(visible = step.ordinal > 0, reached = step <= current, Modifier.weight(1f))
                    StepDot(done, active)
                    Connector(visible = step != steps.last(), reached = step < current, Modifier.weight(1f))
                }
                Text(
                    step.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.onSurface else FoundIt.colors.secondaryLabel,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StepDot(done: Boolean, active: Boolean) {
    val color = if (done || active) FoundIt.colors.success else FoundIt.colors.separator
    Box(
        Modifier.size(20.dp).clip(CircleShape)
            .background(if (done) color else Color.Transparent)
            .border(2.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            done -> Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
            active -> Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun Connector(visible: Boolean, reached: Boolean, modifier: Modifier) = Box(
    modifier.height(2.dp).background(
        when {
            !visible -> Color.Transparent
            reached -> FoundIt.colors.success
            else -> FoundIt.colors.separator
        }
    ),
)
