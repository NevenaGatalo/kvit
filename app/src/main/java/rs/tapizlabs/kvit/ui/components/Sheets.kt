package rs.tapizlabs.kvit.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import rs.tapizlabs.kvit.ui.theme.KvitTheme
import rs.tapizlabs.kvit.util.ReapplyAppLanguage

/** Kvit-styled modal bottom sheet shell (dark surface, rounded top, hairline handle). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KvitSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KvitTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceMuted,
        contentColor = colors.textHi,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        scrimColor = Color(0x66000000),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.glassBorder) },
    ) {
        // Sheets live in their own window, which resets LocalContext — re-localize.
        ReapplyAppLanguage {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                content = content,
            )
        }
    }
}

/** Single-choice picker rendered inside a [KvitSheet]. */
@Composable
fun <T> KvitPickerSheet(
    title: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KvitTheme.colors
    KvitSheet(onDismiss) {
        Text(title, color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        options.forEach { (value, label) ->
            val sel = value == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(value) }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    color = if (sel) colors.textHi else colors.textLo,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (sel) Icon(Icons.Rounded.Check, null, tint = colors.accent)
            }
        }
    }
}
