package rs.tapizlabs.kvit.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.tapizlabs.kvit.ui.theme.KvitTheme

/**
 * Consistent page title block: a small tracked/uppercase eyebrow above a bold
 * title. Used on Dashboard / Stats / Settings so headers read as one system.
 */
@Composable
fun PageHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    Column(modifier) {
        Text(
            eyebrow.uppercase(),
            color = colors.textLo,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            title,
            color = colors.textHi,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}
