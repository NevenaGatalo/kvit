package rs.tapizlabs.kvit.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import rs.tapizlabs.kvit.ui.theme.KvitTheme

/** Lime filled CTA — the single strong action per screen. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = KvitTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = KvitTheme.radius.pill,
        contentPadding = PaddingValues(vertical = 16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.surfaceMuted,
            disabledContentColor = colors.textLo,
        ),
        modifier = modifier.height(56.dp),
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

/** Bordered secondary action. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    OutlinedButton(
        onClick = onClick,
        shape = KvitTheme.radius.pill,
        contentPadding = PaddingValues(vertical = 16.dp),
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textHi),
        modifier = modifier.height(56.dp),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** Low-emphasis inline text action ("Skip", "Use locally"). */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text, color = colors.textLo, fontWeight = FontWeight.SemiBold)
    }
}
