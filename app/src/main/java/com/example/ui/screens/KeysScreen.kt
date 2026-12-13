package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.KeyFilter
import com.example.domain.LicenseDuration
import com.example.domain.LicenseEntry
import com.example.domain.UserkeyCodec
import com.example.ui.KeysUiState
import com.example.ui.components.AddOrRenewKeyDialog
import com.example.ui.components.BanUserDialog
import com.example.ui.components.BulkLineUploadDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EditMetadataDialog
import com.example.ui.components.RawUserkeyEditorDialog
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKeyVaultColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KeysScreen(
    state: KeysUiState,
    onSyncClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterSelected: (KeyFilter) -> Unit,
    onAddOrRenewKey: (hwid: String, userName: String, note: String, duration: LicenseDuration) -> Unit,
    onBulkUpload: (rawLines: String, duration: LicenseDuration) -> Unit,
    onPushRawUserkey: (String) -> Unit,
    onUpdateMetadata: (hwid: String, userName: String, note: String) -> Unit,
    onBanKey: (hwid: String, reason: String) -> Unit,
    onDeleteKey: (hwid: String) -> Unit,
    onCopyHwid: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalKeyVaultColors.current
    val clipboard = LocalClipboardManager.current

    var showAddDialog by remember { mutableStateOf(false) }
    var renewEntry by remember { mutableStateOf<LicenseEntry?>(null) }
    var editMetaEntry by remember { mutableStateOf<LicenseEntry?>(null) }
    var banEntry by remember { mutableStateOf<LicenseEntry?>(null) }
    var deleteEntry by remember { mutableStateOf<LicenseEntry?>(null) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var showRawDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                KeysHeaderCard(
                    state = state,
                    onSyncClick = onSyncClick
                )
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_key_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Key",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Key",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { showBulkDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.tealPillBg,
                            contentColor = ext.tealPillText
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("line_upload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Line Upload",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Line Upload",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        onClick = { showRawDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("raw_userkey_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = "View or edit raw Userkey.txt",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item(key = "progress_or_error") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedVisibility(visible = state.isMutating || state.isSyncing) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = !state.errorBanner.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.dangerBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.errorBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissError,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Dismiss error",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "Search user name, HWID, or note...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ext.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("keys_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = listOf(
                            KeyFilter.ALL_ACTIVE to "All Active (${state.activeCount})",
                            KeyFilter.UNNAMED to "Unnamed (${state.unnamedCount})",
                            KeyFilter.TIMED to "Timed (${state.timedCount})",
                            KeyFilter.EXPIRED to "Expired (${state.expiredCount})"
                        )
                        chips.forEach { (filter, label) ->
                            val selected = state.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterSelected(filter) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.tealPillBg,
                                    selectedLabelColor = ext.tealPillText,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ext.cardBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase(Locale.US)}")
                            )
                        }
                    }
                }
            }

            if (state.filteredKeys.isEmpty()) {
                item(key = "empty_keys") {
                    EmptyKeysPlaceholder(
                        hasSyncedOnce = state.hasSyncedOnce,
                        hasFilter = state.searchQuery.isNotBlank() || state.selectedFilter != KeyFilter.ALL_ACTIVE,
                        onSyncClick = onSyncClick,
                        onAddClick = { showAddDialog = true }
                    )
                }
            } else {
                items(
                    items = state.filteredKeys,
                    key = { it.hwid }
                ) { entry ->
                    LicenseKeyCard(
                        entry = entry,
                        nowEpochMs = state.nowEpochMs,
                        onCopyClick = {
                            clipboard.setText(AnnotatedString(entry.hwid))
                            onCopyHwid(entry.hwid)
                        },
                        onEditMetadataClick = { editMetaEntry = entry },
                        onExtendRenewClick = { renewEntry = entry },
                        onBanClick = { banEntry = entry },
                        onDeleteClick = { deleteEntry = entry }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddDialog) {
        AddOrRenewKeyDialog(
            initialEntry = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { hwid, userName, note, duration ->
                showAddDialog = false
                onAddOrRenewKey(hwid, userName, note, duration)
            }
        )
    }

    renewEntry?.let { entry ->
        AddOrRenewKeyDialog(
            initialEntry = entry,
            onDismiss = { renewEntry = null },
            onConfirm = { hwid, userName, note, duration ->
                renewEntry = null
                onAddOrRenewKey(hwid, userName, note, duration)
            }
        )
    }

    editMetaEntry?.let { entry ->
        EditMetadataDialog(
            entry = entry,
            onDismiss = { editMetaEntry = null },
            onConfirm = { userName, note ->
                editMetaEntry = null
                onUpdateMetadata(entry.hwid, userName, note)
            }
        )
    }

    if (showBulkDialog) {
        BulkLineUploadDialog(
            onDismiss = { showBulkDialog = false },
            onConfirm = { rawLines, duration ->
                showBulkDialog = false
                onBulkUpload(rawLines, duration)
            }
        )
    }

    if (showRawDialog) {
        RawUserkeyEditorDialog(
            initialRawText = state.rawUserkeyText,
            onDismiss = { showRawDialog = false },
            onSaveAndPush = { edited ->
                showRawDialog = false
                onPushRawUserkey(edited)
            }
        )
    }

    banEntry?.let { entry ->
        BanUserDialog(
            entry = entry,
            onDismiss = { banEntry = null },
            onConfirmBan = { reason ->
                banEntry = null
                onBanKey(entry.hwid, reason)
            }
        )
    }

    deleteEntry?.let { entry ->
        ConfirmDeleteDialog(
            title = "Delete License Key?",
            message = "This will immediately remove ${entry.hwid} from GitHub Userkey.txt.",
            confirmLabel = "Delete Key",
            onDismiss = { deleteEntry = null },
            onConfirm = {
                deleteEntry = null
                onDeleteKey(entry.hwid)
            }
        )
    }
}

@Composable
private fun KeysHeaderCard(
    state: KeysUiState,
    onSyncClick: () -> Unit
) {
    val ext = LocalKeyVaultColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_rotation"
    )

    val syncText = remember(state.lastSyncEpochMs) {
        if (state.lastSyncEpochMs <= 0L) {
            "Not synced yet • GitHub stores HWIDs only (1 per line)"
        } else {
            val formatted = SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(Date(state.lastSyncEpochMs))
            "Synced at $formatted • GitHub stores HWIDs only (1 per line)"
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, ext.cardBorder),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(ext.heroGlowStart, ext.heroGlowEnd)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KeyVault Command",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.repoSlug,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Button(
                        onClick = onSyncClick,
                        enabled = !state.isSyncing,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.tealPillBg,
                            contentColor = ext.tealPillText
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Sync from GitHub",
                            modifier = Modifier
                                .size(18.dp)
                                .then(if (state.isSyncing) Modifier.rotate(spinAngle) else Modifier)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isSyncing) "Syncing" else "Sync",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCounterTile(
                        count = state.activeCount,
                        label = "Active HWID",
                        countColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCounterTile(
                        count = state.namedCount,
                        label = "Named",
                        countColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatCounterTile(
                        count = state.bannedCount,
                        label = "Banned",
                        countColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = syncText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatCounterTile(
    count: Int,
    label: String,
    countColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalKeyVaultColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.codeBoxBg.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                color = countColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LicenseKeyCard(
    entry: LicenseEntry,
    nowEpochMs: Long,
    onCopyClick: () -> Unit,
    onEditMetadataClick: () -> Unit,
    onExtendRenewClick: () -> Unit,
    onBanClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val ext = LocalKeyVaultColors.current
    val isExpired = entry.isExpired(nowEpochMs)
    val expiryLabel = UserkeyCodec.formatRemainingTime(entry.expiryEpochMs, nowEpochMs)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpired) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else ext.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("key_card_${entry.hwid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top identity + badges row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (entry.isNamed) ext.emeraldBadgeBg else ext.amberBg,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = if (entry.isNamed) ext.emeraldBadgeText else ext.amberText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (entry.isNamed) entry.userName else "Unnamed User",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (entry.isNamed) MaterialTheme.colorScheme.onSurface else ext.amberText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.note.isNotBlank()) {
                            Text(
                                text = entry.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // GITHUB sync badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ext.emeraldBadgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Synced to GitHub",
                                tint = ext.emeraldBadgeText,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "GITHUB",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.emeraldBadgeText
                            )
                        }
                    }

                    // Plan / Expiry badge
                    val badgeBg = when {
                        isExpired -> ext.dangerBg
                        entry.isLifetime -> ext.tealPillBg
                        else -> ext.amberBg
                    }
                    val badgeFg = when {
                        isExpired -> MaterialTheme.colorScheme.error
                        entry.isLifetime -> ext.tealPillText
                        else -> ext.amberText
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = expiryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Monospace HWID box with Copy button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.codeBoxBg,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.hwid,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = ext.cyanMono,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onCopyClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_hwid_${entry.hwid}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy HWID",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Action row: Add/Edit Name, Extend/Renew, Ban, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onEditMetadataClick,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_name_${entry.hwid}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (entry.isNamed) "Edit Name" else "Add Name",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onExtendRenewClick,
                    shape = RoundedCornerShape(12.dp),
                    color = ext.tealPillBg,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("renew_${entry.hwid}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = ext.tealPillText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isExpired) "Renew" else "Extend",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.tealPillText,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onBanClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ban_${entry.hwid}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Ban",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_${entry.hwid}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete HWID",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyKeysPlaceholder(
    hasSyncedOnce: Boolean,
    hasFilter: Boolean,
    onSyncClick: () -> Unit,
    onAddClick: () -> Unit
) {
    val ext = LocalKeyVaultColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = when {
                    hasFilter -> "No matching license keys"
                    hasSyncedOnce -> "No active HWIDs in Userkey.txt"
                    else -> "Ready to sync with GitHub"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when {
                    hasFilter -> "Try clearing your search query or switching filter chips."
                    hasSyncedOnce -> "Use + Add Key or Line Upload to publish new HWID licenses."
                    else -> "Enter your GitHub PAT in Config or tap Sync to fetch Userkey.txt."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onSyncClick) {
                    Text("Sync Now")
                }
                Button(onClick = onAddClick) {
                    Text("Add Key")
                }
            }
        }
    }
}
