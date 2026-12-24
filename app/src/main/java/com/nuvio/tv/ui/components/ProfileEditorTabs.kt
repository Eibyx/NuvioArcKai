package com.nuvio.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.R
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.theme.NuvioTheme

enum class ProfileEditorTab {
    Avatar,
    Background
}

@Composable
fun ProfileEditorTabs(
    selectedTab: ProfileEditorTab,
    showBackgroundTab: Boolean,
    onTabSelected: (ProfileEditorTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        ProfileEditorTabItem(
            label = stringResource(R.string.profile_editor_tab_avatar),
            isSelected = selectedTab == ProfileEditorTab.Avatar,
            onClick = { onTabSelected(ProfileEditorTab.Avatar) }
        )
        if (showBackgroundTab) {
            ProfileEditorTabItem(
                label = stringResource(R.string.profile_editor_tab_background),
                isSelected = selectedTab == ProfileEditorTab.Background,
                onClick = { onTabSelected(ProfileEditorTab.Background) }
            )
        }
    }
}

@Composable
private fun ProfileEditorTabItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    KaiPill(
        text = label,
        onClick = onClick,
        selected = isSelected,
        height = 34.dp,
        fontSize = 13.sp,
        modifier = Modifier.semantics {
            role = Role.Tab
            selected = isSelected
        }
    )
}
