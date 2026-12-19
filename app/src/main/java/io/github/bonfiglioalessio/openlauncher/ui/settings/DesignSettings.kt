package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AccentColor
import io.github.bonfiglioalessio.openlauncher.data.model.BuiltInWidget
import io.github.bonfiglioalessio.openlauncher.data.model.BuiltInWidgetKind
import io.github.bonfiglioalessio.openlauncher.data.model.HomeLayoutMode
import io.github.bonfiglioalessio.openlauncher.data.model.IconShape
import io.github.bonfiglioalessio.openlauncher.data.model.ListDensity
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_BUILTIN_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_CARD_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_ICON_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_SCRIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_HOME_ICON_DP
import io.github.bonfiglioalessio.openlauncher.data.model.moveItem
import io.github.bonfiglioalessio.openlauncher.data.model.scrimAlpha
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun DesignSettingsSection(homePrefs: HomePrefs, prefsRepository: PrefsRepository) {
    val scope = rememberCoroutineScope()
    val accent = AccentColor.fromId(homePrefs.accentColor)
    var scrim by remember(homePrefs.scrimPercent) { mutableFloatStateOf(homePrefs.scrimPercent.toFloat()) }
    var radius by remember(homePrefs.cardRadiusDp) { mutableFloatStateOf(homePrefs.cardRadiusDp.toFloat()) }
    var iconSize by remember(homePrefs.homeIconSizeDp) { mutableFloatStateOf(homePrefs.homeIconSizeDp.toFloat()) }

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.design_section))
    DesignPreview(homePrefs, scrim.roundToInt(), radius.roundToInt(), iconSize.roundToInt())

    Text(
        text = stringResource(R.string.design_accent),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccentColor.entries.forEach { option ->
            val selected = option == accent
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(option.argb))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = CircleShape,
                    )
                    .clickable { scope.launch { prefsRepository.setAccentColor(option.id) } },
            )
        }
    }
    Text(
        text = stringResource(accentLabelRes(accent)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
    )

    SettingsSliderRow(
        title = stringResource(R.string.design_scrim),
        subtitle = stringResource(R.string.design_scrim_desc),
        valueLabel = "${scrim.roundToInt()}%",
        value = scrim,
        onValueChange = { scrim = it },
        onValueChangeFinished = { scope.launch { prefsRepository.setScrimPercent(scrim.roundToInt()) } },
        valueRange = 0f..MAX_SCRIM_PERCENT.toFloat(),
        steps = 15,
    )
    SettingsSliderRow(
        title = stringResource(R.string.design_card_radius),
        valueLabel = "${radius.roundToInt()} dp",
        value = radius,
        onValueChange = { radius = it },
        onValueChangeFinished = { scope.launch { prefsRepository.setCardRadiusDp(radius.roundToInt()) } },
        valueRange = 0f..MAX_CARD_RADIUS_DP.toFloat(),
        steps = 15,
    )
    ChoiceChips(
        title = stringResource(R.string.design_density),
        options = ListDensity.entries.map { it.id to stringResource(densityLabelRes(it)) },
        selectedId = homePrefs.listDensity,
        onSelect = { scope.launch { prefsRepository.setListDensity(it) } },
    )
    ChoiceChips(
        title = stringResource(R.string.design_home_layout),
        options = listOf(
            HomeLayoutMode.IOS.id to stringResource(R.string.design_layout_ios),
            HomeLayoutMode.LIST.id to stringResource(R.string.design_layout_list),
            HomeLayoutMode.GRID.id to stringResource(R.string.design_layout_grid),
        ),
        selectedId = homePrefs.homeLayoutMode,
        onSelect = { scope.launch { prefsRepository.setHomeLayoutMode(it) } },
    )
    if (homePrefs.homeLayoutMode == HomeLayoutMode.GRID.id) {
        ChoiceChips(
            title = stringResource(R.string.design_grid_columns),
            options = listOf(4, 5, 6).map { it.toString() to it.toString() },
            selectedId = homePrefs.gridColumns.toString(),
            onSelect = { scope.launch { prefsRepository.setGridColumns(it.toInt()) } },
        )
    }
    SettingsSliderRow(
        title = stringResource(R.string.design_icon_size),
        valueLabel = "${iconSize.roundToInt()} dp",
        value = iconSize,
        onValueChange = { iconSize = it },
        onValueChangeFinished = { scope.launch { prefsRepository.setHomeIconSizeDp(iconSize.roundToInt()) } },
        valueRange = MIN_HOME_ICON_DP.toFloat()..MAX_HOME_ICON_DP.toFloat(),
        steps = 17,
    )
    ChoiceChips(
        title = stringResource(R.string.design_icon_shape),
        options = IconShape.entries.map { it.id to stringResource(shapeLabelRes(it)) },
        selectedId = homePrefs.iconShape,
        onSelect = { scope.launch { prefsRepository.setIconShape(it) } },
    )
    SettingsToggle(
        title = stringResource(R.string.design_icon_shape_drawer),
        subtitle = stringResource(R.string.design_icon_shape_drawer_desc),
        checked = homePrefs.iconShapeInDrawer,
        onCheckedChange = { scope.launch { prefsRepository.setIconShapeInDrawer(it) } },
    )
    SettingsToggle(
        title = stringResource(R.string.design_show_badges),
        subtitle = stringResource(R.string.design_show_badges_desc),
        checked = homePrefs.showBadges,
        onCheckedChange = { scope.launch { prefsRepository.setShowBadges(it) } },
    )
    SettingsToggle(
        title = stringResource(R.string.design_reduce_motion),
        subtitle = stringResource(R.string.design_reduce_motion_desc),
        checked = homePrefs.reduceMotion,
        onCheckedChange = { scope.launch { prefsRepository.setReduceMotion(it) } },
    )
    SettingsToggle(
        title = stringResource(R.string.design_performance_mode),
        subtitle = stringResource(R.string.design_performance_mode_desc),
        checked = homePrefs.performanceMode,
        onCheckedChange = { scope.launch { prefsRepository.setPerformanceMode(it) } },
    )
    SettingsToggle(
        title = stringResource(R.string.design_dark_icons),
        subtitle = stringResource(R.string.design_dark_icons_desc),
        checked = homePrefs.darkIcons,
        onCheckedChange = { scope.launch { prefsRepository.setDarkIcons(it) } },
    )
    if (homePrefs.homeLayoutMode == HomeLayoutMode.IOS.id) {
        SettingsAction(
            title = stringResource(R.string.design_reset_home_layout),
            subtitle = stringResource(R.string.design_reset_home_layout_desc),
            onClick = { scope.launch { prefsRepository.requestIosHomeReset() } },
        )
    }
    SettingsAction(
        title = stringResource(R.string.design_reset_icons),
        subtitle = stringResource(R.string.design_reset_icons_desc),
        onClick = { scope.launch { prefsRepository.clearCustomAppIcons() } },
    )
}

@Composable
private fun DesignPreview(homePrefs: HomePrefs, scrimPercent: Int, radiusDp: Int, iconDp: Int) {
    val accent = Color(AccentColor.fromId(homePrefs.accentColor).argb)
    val density = ListDensity.fromId(homePrefs.listDensity)
    val shape = IconShape.fromId(homePrefs.iconShape)
    val cardShape = RoundedCornerShape(radiusDp.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B2340), Color(0xFF3A2A5E), Color(0xFF101018)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = scrimAlpha(scrimPercent))),
        )
        Column {
            Text(
                text = stringResource(R.string.design_preview),
                color = accent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            listOf("S", "M", "B").forEach { letter ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = density.rowPaddingDp.dp),
                ) {
                    val iconShape = if (shape == IconShape.ORIGINAL) {
                        RoundedCornerShape(22)
                    } else {
                        RoundedCornerShape(percent = shape.cornerPercent)
                    }
                    Box(
                        modifier = Modifier.size(iconDp.dp).clip(iconShape).background(accent.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(letter, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.design_preview_app),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (homePrefs.showBadges) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.clip(CircleShape).background(accent)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text("3", color = Color.Black, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChoiceChips(
    title: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(8.dp))
        options.chunked(3).forEach { rowOptions ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            rowOptions.forEach { (id, label) ->
                val selected = id == selectedId
                val chipShape = RoundedCornerShape(percent = 50)
                Box(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            chipShape,
                        )
                        .clickable { onSelect(id) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(text = label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        }
    }
}

@Composable
internal fun BuiltInWidgetManager(homePrefs: HomePrefs, prefsRepository: PrefsRepository) {
    val scope = rememberCoroutineScope()
    val widgets = homePrefs.builtInWidgets
    fun save(updated: List<BuiltInWidget>) {
        scope.launch { prefsRepository.setBuiltInWidgets(updated) }
    }
    SectionHeader(stringResource(R.string.widget_builtin_section))
    Text(
        text = stringResource(R.string.widget_builtin_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
    widgets.forEachIndexed { index, widget ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(builtInKindLabelRes(widget.kind)),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { save(moveItem(widgets, index, index - 1)) }, enabled = index > 0) {
                Text("↑")
            }
            TextButton(
                onClick = { save(moveItem(widgets, index, index + 1)) },
                enabled = index < widgets.lastIndex,
            ) { Text("↓") }
            TextButton(onClick = {
                save(widgets.mapIndexed { i, w -> if (i == index) w.copy(size = w.size.next()) else w })
            }) { Text(widget.size.id.uppercase().take(1)) }
            TextButton(onClick = { save(widgets.filterIndexed { i, _ -> i != index }) }) {
                Text(stringResource(R.string.action_remove))
            }
        }
    }
    val available = BuiltInWidgetKind.entries.filter { kind -> widgets.none { it.kind == kind } }
    if (available.isNotEmpty() && widgets.size < MAX_BUILTIN_WIDGETS) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            available.forEach { kind ->
                val chipShape = RoundedCornerShape(percent = 50)
                Box(
                    modifier = Modifier.clip(chipShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary, chipShape)
                        .clickable { save(widgets + BuiltInWidget(kind)) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "+ " + stringResource(builtInKindLabelRes(kind)),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private fun accentLabelRes(accent: AccentColor): Int = when (accent) {
    AccentColor.KUNYIT -> R.string.design_accent_kunyit
    AccentColor.BLUE -> R.string.design_accent_blue
    AccentColor.PURPLE -> R.string.design_accent_purple
    AccentColor.GREEN -> R.string.design_accent_green
    AccentColor.PINK -> R.string.design_accent_pink
    AccentColor.WHITE -> R.string.design_accent_white
}

private fun densityLabelRes(density: ListDensity): Int = when (density) {
    ListDensity.COMPACT -> R.string.design_density_compact
    ListDensity.NORMAL -> R.string.design_density_normal
    ListDensity.SPACIOUS -> R.string.design_density_spacious
}

private fun shapeLabelRes(shape: IconShape): Int = when (shape) {
    IconShape.ORIGINAL -> R.string.design_shape_original
    IconShape.CIRCLE -> R.string.design_shape_circle
    IconShape.SQUIRCLE -> R.string.design_shape_squircle
    IconShape.ROUNDED_SQUARE -> R.string.design_shape_rounded
    IconShape.TEARDROP -> R.string.design_shape_teardrop
}

private fun builtInKindLabelRes(kind: BuiltInWidgetKind): Int = when (kind) {
    BuiltInWidgetKind.CLOCK -> R.string.widget_builtin_clock
    BuiltInWidgetKind.DATE -> R.string.widget_builtin_date
    BuiltInWidgetKind.BATTERY -> R.string.widget_builtin_battery
    BuiltInWidgetKind.SHORTCUTS -> R.string.widget_builtin_shortcuts
}
