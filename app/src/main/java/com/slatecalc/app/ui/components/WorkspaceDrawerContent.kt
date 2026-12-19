package com.slatecalc.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.R
import com.slatecalc.app.domain.model.AppMode
import com.slatecalc.app.ui.navigation.AppDestination
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles

@Composable
fun WorkspaceDrawerContent(
    appMode: AppMode,
    currentDestination: AppDestination,
    isScientificExpanded: Boolean,
    openTabCount: Int,
    sessionBlockedCount: Int,
    onSelectCalculatorStandard: () -> Unit,
    onSelectCalculatorScientific: () -> Unit,
    onOpenCalculatorHistory: () -> Unit,
    onOpenDisplayPreferences: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenSecurityPin: () -> Unit,
    onQuickLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalDrawerSheet(
        modifier = modifier
            .widthIn(max = 320.dp)
            .testTag("workspace_drawer_sheet"),
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = DrawerDefaults.windowInsets,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (appMode == AppMode.CALCULATOR) {
                Text(
                    text = stringResource(id = R.string.drawer_calc_header),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_calc_standard),
                    icon = Icons.Rounded.Calculate,
                    selected = currentDestination == AppDestination.Calculator && !isScientificExpanded,
                    onClick = onSelectCalculatorStandard,
                    testTag = "drawer_calc_standard",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_calc_scientific),
                    icon = Icons.Rounded.Functions,
                    selected = currentDestination == AppDestination.Calculator && isScientificExpanded,
                    onClick = onSelectCalculatorScientific,
                    testTag = "drawer_calc_scientific",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_calc_history),
                    icon = Icons.Rounded.History,
                    selected = currentDestination == AppDestination.History,
                    onClick = onOpenCalculatorHistory,
                    testTag = "drawer_calc_history",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_calc_preferences),
                    icon = Icons.Rounded.Tune,
                    selected = currentDestination == AppDestination.Settings,
                    onClick = onOpenDisplayPreferences,
                    testTag = "drawer_calc_preferences",
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.drawer_workspace_primary),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (appMode == AppMode.BROWSER_DECOY) {
                        Surface(
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                text = stringResource(id = R.string.drawer_workspace_decoy),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_browser_home),
                    icon = Icons.Rounded.Public,
                    selected = currentDestination == AppDestination.Browse,
                    onClick = { onNavigate(AppDestination.Browse) },
                    testTag = "drawer_browser_home",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_open_tabs),
                    icon = Icons.Rounded.Tab,
                    selected = currentDestination == AppDestination.Tabs,
                    badgeCount = openTabCount.takeIf { it > 0 },
                    onClick = { onNavigate(AppDestination.Tabs) },
                    testTag = "drawer_open_tabs",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_bookmarks),
                    icon = Icons.Rounded.Bookmarks,
                    selected = currentDestination == AppDestination.Bookmarks,
                    onClick = { onNavigate(AppDestination.Bookmarks) },
                    testTag = "drawer_bookmarks",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_shield_filters),
                    icon = Icons.Rounded.Shield,
                    selected = currentDestination == AppDestination.Shield,
                    badgeCount = sessionBlockedCount.takeIf { it > 0 },
                    onClick = { onNavigate(AppDestination.Shield) },
                    testTag = "drawer_shield_filters",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_sandbox_downloads),
                    icon = Icons.Rounded.Download,
                    selected = currentDestination == AppDestination.Downloads,
                    onClick = { onNavigate(AppDestination.Downloads) },
                    testTag = "drawer_sandbox_downloads",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_backup_restore),
                    icon = Icons.Rounded.Backup,
                    selected = false,
                    onClick = onOpenBackupRestore,
                    testTag = "drawer_backup_restore",
                )

                DrawerNavPillItem(
                    label = stringResource(id = R.string.drawer_security_pin),
                    icon = Icons.Rounded.Security,
                    selected = currentDestination == AppDestination.Settings,
                    onClick = onOpenSecurityPin,
                    testTag = "drawer_security_pin",
                )

                Spacer(modifier = Modifier.weight(1f, fill = true))
                Spacer(modifier = Modifier.height(16.dp))

                NavigationDrawerItem(
                    label = {
                        Text(
                            text = stringResource(id = R.string.drawer_quick_lock),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                        )
                    },
                    selected = false,
                    onClick = onQuickLock,
                    shape = PillShape,
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.testTag("drawer_quick_lock"),
                )
            }
        }
    }
}

@Composable
private fun DrawerNavPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int? = null,
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.wrapContentWidth(),
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        },
        badge = badgeCount?.let { count ->
            {
                Text(
                    text = count.toString(),
                    style = SlateNumericTextStyles.CounterBadge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
        selected = selected,
        onClick = onClick,
        shape = PillShape,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
            unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.testTag(testTag),
    )
}
