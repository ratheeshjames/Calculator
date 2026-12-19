package com.slatecalc.app.ui.modals

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.slatecalc.app.R
import com.slatecalc.app.domain.model.BackupPayload
import com.slatecalc.app.ui.components.WorkspaceBadgeTone
import com.slatecalc.app.ui.components.WorkspaceStatusPill
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape

enum class BackupDialogMode {
    EXPORT,
    IMPORT,
}

@Composable
fun BackupPassphraseDialog(
    initialMode: BackupDialogMode = BackupDialogMode.EXPORT,
    selectedFileName: String? = null,
    validationError: String? = null,
    onDismiss: () -> Unit,
    onLaunchFilePicker: (BackupDialogMode) -> Unit,
    onExportConfirmed: (passphrase: String?) -> Unit,
    onImportConfirmed: (passphrase: String?) -> Unit,
) {
    var mode by remember { mutableStateOf(initialMode) }
    var passphrase by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            passphrase = ""
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("backup_passphrase_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_backup_vault),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Backup & Restore",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    WorkspaceStatusPill(
                        text = "v${BackupPayload.CURRENT_SCHEMA_VERSION}",
                        tone = WorkspaceBadgeTone.PRIMARY,
                    )
                }

                // Mode Radio Pills
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = mode == BackupDialogMode.EXPORT,
                            onClick = { mode = BackupDialogMode.EXPORT },
                            shape = PillShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            label = {
                                Text(
                                    text = "Export Encrypted JSON",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            },
                            modifier = Modifier.testTag("backup_mode_export"),
                        )

                        FilterChip(
                            selected = mode == BackupDialogMode.IMPORT,
                            onClick = { mode = BackupDialogMode.IMPORT },
                            shape = PillShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            label = {
                                Text(
                                    text = "Import & Validate JSON",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            },
                            modifier = Modifier.testTag("backup_mode_import"),
                        )
                    }
                }

                // Passphrase & File Selection Card
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            label = { Text("Passphrase (optional)") },
                            singleLine = true,
                            visualTransformation = if (showPassphrase) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassphrase = !showPassphrase },
                                    modifier = Modifier.testTag("backup_passphrase_visibility_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (showPassphrase) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (showPassphrase) {
                                            "Hide passphrase"
                                        } else {
                                            "Show passphrase"
                                        },
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_passphrase_input"),
                        )

                        FilledTonalButton(
                            onClick = { onLaunchFilePicker(mode) },
                            shape = PillShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_pick_file_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedFileName ?: if (mode == BackupDialogMode.EXPORT) {
                                    "Choose Save Location"
                                } else {
                                    "Select Backup File"
                                },
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }

                        Text(
                            text = if (mode == BackupDialogMode.EXPORT) {
                                "Exports bookmarks, custom rules, subscriptions, allowlist, and preferences (schemaVersion = 2)."
                            } else {
                                "Validates schema integrity before applying. Existing data stays intact if the file is corrupt."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Atomic Validation Error Banner
                if (!validationError.isNullOrBlank()) {
                    Surface(
                        shape = CardContainerShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_validation_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = validationError,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(
                        onClick = {
                            passphrase = ""
                            onDismiss()
                        },
                        shape = PillShape,
                    ) {
                        Text(
                            text = "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }

                    Button(
                        onClick = {
                            val normalized = passphrase.takeIf { it.isNotEmpty() }
                            passphrase = ""
                            if (mode == BackupDialogMode.EXPORT) {
                                onExportConfirmed(normalized)
                            } else {
                                onImportConfirmed(normalized)
                            }
                        },
                        shape = PillShape,
                        modifier = Modifier.testTag("backup_confirm_button"),
                    ) {
                        Text(
                            text = if (mode == BackupDialogMode.EXPORT) "Export" else "Validate & Import",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }
        }
    }
}
