package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.Context
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.BuiltInWidget
import io.github.bonfiglioalessio.openlauncher.data.model.BuiltInWidgetKind
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSiobiDesign
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Built-in home widgets (clock/date/battery/shortcuts); no app data, vault-safe by construction. */
@Composable
fun BuiltInWidgetCard(
    widget: BuiltInWidget,
    nowMillis: Long,
    onOpenSearch: () -> Unit,
    onOpenTimeline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalSiobiDesign.current
    val overlay = LocalOverlayText.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(design.cardRadiusDp.dp)
    val locale = remember { Locale.getDefault() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(widget.size.heightDp.dp)
            .clip(shape)
            .background(if (overlay.isDarkText) Color.White.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.42f))
            .border(1.dp, overlay.text.copy(alpha = 0.14f), shape)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        when (widget.kind) {
            BuiltInWidgetKind.CLOCK -> Column {
                Text(
                    text = remember(nowMillis) { SimpleDateFormat("HH.mm", locale).format(Date(nowMillis)) },
                    color = overlay.text,
                    fontSize = (widget.size.heightDp * 0.42f).sp,
                    fontWeight = FontWeight.Light,
                )
                Text(
                    text = remember(nowMillis) { SimpleDateFormat("EEEE, d MMMM", locale).format(Date(nowMillis)) },
                    color = overlay.textDim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            BuiltInWidgetKind.DATE -> Column {
                Text(
                    text = remember(nowMillis) { SimpleDateFormat("d", locale).format(Date(nowMillis)) },
                    color = design.accent,
                    fontSize = (widget.size.heightDp * 0.42f).sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = remember(nowMillis) { SimpleDateFormat("EEEE, MMMM yyyy", locale).format(Date(nowMillis)) },
                    color = overlay.text,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            BuiltInWidgetKind.BATTERY -> {
                val percent = remember(nowMillis / 60_000) { readBatteryPercent(context) }
                Column {
                    Text(
                        text = if (percent >= 0) "$percent%" else "—",
                        color = overlay.text,
                        fontSize = (widget.size.heightDp * 0.42f).sp,
                        fontWeight = FontWeight.Light,
                    )
                    Text(
                        text = stringResource(R.string.widget_builtin_battery),
                        color = overlay.textDim,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            BuiltInWidgetKind.SHORTCUTS -> Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShortcutPill(stringResource(R.string.widget_builtin_search), onOpenSearch)
                ShortcutPill(stringResource(R.string.widget_builtin_timeline), onOpenTimeline)
            }
        }
    }
}

@Composable
private fun ShortcutPill(label: String, onClick: () -> Unit) {
    val design = LocalSiobiDesign.current
    val overlay = LocalOverlayText.current
    val shape = RoundedCornerShape(design.cardRadiusDp.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(design.accent.copy(alpha = 0.18f))
            .border(1.dp, design.accent.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(text = label, color = overlay.text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
    val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (level in 0..100) level else -1
}
