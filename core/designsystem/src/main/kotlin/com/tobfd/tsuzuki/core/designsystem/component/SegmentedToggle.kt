package com.tobfd.tsuzuki.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.tobfd.tsuzuki.core.designsystem.preview.ThemePreviews
import com.tobfd.tsuzuki.core.designsystem.preview.TsuzukiPreview
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Single choice between a few options, e.g. Anime / Manga or Following / Global: an M3 Expressive
 * connected button group (material3 1.5), which replaces segmented buttons. The options share the
 * row's width equally; the selected one turns `primary` and fully round, and each one morphs its
 * corners while pressed. TalkBack reads the options as radio buttons in a group.
 */
@Composable
fun SegmentedToggle(
    options: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, label ->
            ToggleButton(
                checked = index == selectedIndex,
                onCheckedChange = { onSelect(index) },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
                shapes = connectedShapes(index, options.size)
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun connectedShapes(index: Int, count: Int): ToggleButtonShapes = when (index) {
    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}

@ThemePreviews
@Composable
private fun SegmentedTogglePreview() {
    TsuzukiPreview {
        SegmentedToggle(
            options = persistentListOf("Anime", "Manga"),
            selectedIndex = 0,
            onSelect = {}
        )
        SegmentedToggle(
            options = persistentListOf("Romaji", "English", "Native"),
            selectedIndex = 1,
            onSelect = {}
        )
    }
}
