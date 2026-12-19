package com.slatecalc.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.ui.navigation.AppDestination
import com.slatecalc.app.ui.navigation.BottomNavTab
import com.slatecalc.app.ui.theme.SlateNumericTextStyles

@Composable
fun WorkspaceBottomBar(
    currentDestination: AppDestination,
    openTabCount: Int,
    hasDetectedMedia: Boolean,
    onSelectDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier.testTag("workspace_bottom_bar"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = NavigationBarDefaults.windowInsets,
    ) {
        BottomNavTab.entries.forEach { tab ->
            val isSelected = currentDestination == tab.destination
            val label = stringResource(id = tab.labelRes)

            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelectDestination(tab.destination) },
                modifier = Modifier.testTag(tab.testTag),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                icon = {
                    if (tab == BottomNavTab.BROWSE && (openTabCount > 0 || hasDetectedMedia)) {
                        BadgedBox(
                            badge = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.wrapContentWidth(),
                                ) {
                                    if (openTabCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ) {
                                            Text(
                                                text = openTabCount.toString(),
                                                style = SlateNumericTextStyles.CounterBadge,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.wrapContentWidth(),
                                            )
                                        }
                                    }
                                    if (hasDetectedMedia) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(8.dp),
                                        ) {}
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                        )
                    }
                },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.wrapContentWidth(),
                    )
                },
                alwaysShowLabel = true,
            )
        }
    }
}
