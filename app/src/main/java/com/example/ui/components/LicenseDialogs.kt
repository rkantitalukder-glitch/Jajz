package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LicenseDuration
import com.example.domain.LicenseEntry
import com.example.domain.UserkeyCodec
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKeyVaultColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DurationSelectorChips(
    selected: LicenseDuration,
    onSelected: (LicenseDuration) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalKeyVaultColors.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LicenseDuration.entries.forEach { duration ->
            val isSelected = duration == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelected(duration) },
                label = {
                    Text(
                        text = duration.label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = ext.cardBorder,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("duration_chip_${duration.name.lowercase(Locale.US)}")
            )
        }
    }
}

@Composable
fun AddOrRenewKeyDialog(
    initialEntry: LicenseEntry?,
    onDismiss: () -> Unit,
    onConfirm: (hwid: String, userName: String, note: String, duration: LicenseDuration) -> Unit
) {
    val isRenew = initialEntry != null
    var hwid by remember { mutableStateOf(initialEntry?.hwid.orEmpty()) }
    var userName by remember { mutableStateOf(initialEntry?.userName.orEmpty()) }
    var note by remember { mutableStateOf(initialEntry?.note.orEmpty()) }
    var selectedDuration by remember { mutableStateOf(LicenseDuration.DAYS_30) }
    val normalizedHwid = remember(hwid) { UserkeyCodec.normalizeHwid(hwid) }
    val isValid = UserkeyCodec.isValidHwid(normalizedHwid)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isRenew) Icons.Rounded.Schedule else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isRenew) "Extend / Renew Key" else "Add New HWID Key",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = hwid,
                    onValueChange = { if (!isRenew) hwid = it.uppercase(Locale.US) },
                    readOnly = isRenew,
                    label = { Text("HWID") },
                    placeholder = { Text("e.g. NX-45D1-0A68-BA57-B66C") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 14.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_hwid_input")
                )

                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("User Name (optional)") },
                    placeholder = { Text("Stored locally in Admin APK") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_username_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Device, reseller, or payment note") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_note_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Select Plan Duration (Required)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    DurationSelectorChips(
                        selected = selectedDuration,
                        onSelected = { selectedDuration = it }
                    )
                    Text(
                        text = if (selectedDuration == LicenseDuration.LIFETIME) {
                            "Saved to GitHub as: ${normalizedHwid.ifBlank { "HWID" }}"
                        } else {
                            "Saved to GitHub as: ${normalizedHwid.ifBlank { "HWID" }}|<expiry_epoch_ms>"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(normalizedHwid, userName, note, selectedDuration) },
                enabled = isValid,
                modifier = Modifier.testTag("dialog_save_key_button")
            ) {
                Text(if (isRenew) "Renew & Push" else "Add & Push")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditMetadataDialog(
    entry: LicenseEntry,
    onDismiss: () -> Unit,
    onConfirm: (userName: String, note: String) -> Unit
) {
    var userName by remember { mutableStateOf(entry.userName) }
    var note by remember { mutableStateOf(entry.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text("Edit Local User Info", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LocalKeyVaultColors.current.codeBoxBg,
                    border = BorderStroke(1.dp, LocalKeyVaultColors.current.cardBorder)
                ) {
                    Text(
                        text = entry.hwid,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            color = LocalKeyVaultColors.current.cyanMono
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("User Name") },
                    placeholder = { Text("Enter customer or device name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Admin Note") },
                    placeholder = { Text("Optional private note") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(userName, note) },
                modifier = Modifier.testTag("save_metadata_button")
            ) {
                Text("Save Locally")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BulkLineUploadDialog(
    onDismiss: () -> Unit,
    onConfirm: (rawLines: String, duration: LicenseDuration) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf(LicenseDuration.DAYS_30) }
    val validCount = remember(rawText) { UserkeyCodec.parse(rawText).size }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text("Bulk Line Upload", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Paste one HWID per line. Duplicates and empty lines are cleaned automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("HWID Lines") },
                    placeholder = { Text("NX-1111-2222-3333\nNX-4444-5555-6666") },
                    minLines = 5,
                    maxLines = 8,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_upload_input")
                )
                Text(
                    text = "Duration for all $validCount valid key(s)",
                    style = MaterialTheme.typography.labelLarge
                )
                DurationSelectorChips(
                    selected = selectedDuration,
                    onSelected = { selectedDuration = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(rawText, selectedDuration) },
                enabled = validCount > 0,
                modifier = Modifier.testTag("confirm_bulk_upload_button")
            ) {
                Text("Upload $validCount Key(s)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RawUserkeyEditorDialog(
    initialRawText: String,
    onDismiss: () -> Unit,
    onSaveAndPush: (String) -> Unit
) {
    var editedText by remember(initialRawText) { mutableStateOf(initialRawText) }
    val parsedPreviewCount = remember(editedText) { UserkeyCodec.parse(editedText).size }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text("Raw Userkey.txt", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Format: HWID (Lifetime) or HWID|epoch_ms (Timed). Valid lines: $parsedPreviewCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    minLines = 8,
                    maxLines = 12,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("raw_userkey_editor_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndPush(editedText) },
                modifier = Modifier.testTag("push_raw_userkey_button")
            ) {
                Text("Clean & Push")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun BanUserDialog(
    entry: LicenseEntry,
    onDismiss: () -> Unit,
    onConfirmBan: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(10.dp))
                Text("Ban HWID", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Removes ${entry.hwid} from GitHub Userkey.txt immediately and moves ${entry.userName.ifBlank { "Unnamed User" }} to Banned.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Ban Reason") },
                    placeholder = { Text("e.g. Chargeback, key sharing, abuse") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ban_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmBan(reason) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_ban_button")
            ) {
                Text("Ban & Remove", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UnbanDurationDialog(
    hwid: String,
    userName: String,
    onDismiss: () -> Unit,
    onConfirmUnban: (LicenseDuration) -> Unit
) {
    var selectedDuration by remember { mutableStateOf(LicenseDuration.LIFETIME) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Restore License", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Restore ${userName.ifBlank { hwid }} back to GitHub Userkey.txt with:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DurationSelectorChips(
                    selected = selectedDuration,
                    onSelected = { selectedDuration = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmUnban(selectedDuration) },
                modifier = Modifier.testTag("confirm_unban_button")
            ) {
                Text("Unban & Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
