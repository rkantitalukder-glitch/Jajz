package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AdminConfig
import com.example.domain.GitHubUrlParser
import com.example.ui.ConfigTabUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKeyVaultColors

@Composable
fun ConfigScreen(
    config: AdminConfig,
    statusState: ConfigTabUiState,
    onSaveAndSync: (userkeyUrl: String, updateFilePath: String, telegramUrl: String, pat: String) -> Unit,
    onTestRepo: (userkeyUrl: String, updateFilePath: String, pat: String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalKeyVaultColors.current

    var userkeyUrl by rememberSaveable { mutableStateOf(config.userkeyUrl) }
    var updateFilePath by rememberSaveable { mutableStateOf(config.updateFilePath) }
    var telegramUrl by rememberSaveable { mutableStateOf(config.telegramChannelUrl) }
    var pat by rememberSaveable { mutableStateOf(config.pat) }
    var showPat by remember { mutableStateOf(false) }

    // Sync initial persisted values once loaded from DataStore
    LaunchedEffect(config.userkeyUrl, config.updateFilePath, config.telegramChannelUrl, config.pat) {
        if (userkeyUrl.isBlank() || userkeyUrl != config.userkeyUrl && pat.isBlank()) {
            userkeyUrl = config.userkeyUrl
        }
        if (updateFilePath.isBlank() || updateFilePath != config.updateFilePath && pat.isBlank()) {
            updateFilePath = config.updateFilePath
        }
        if (telegramUrl.isBlank() || telegramUrl != config.telegramChannelUrl && pat.isBlank()) {
            telegramUrl = config.telegramChannelUrl
        }
        if (pat.isBlank() && config.pat.isNotBlank()) {
            pat = config.pat
        }
    }

    val parsedTarget = remember(userkeyUrl) { GitHubUrlParser.parse(userkeyUrl) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ext.codeBoxBg,
        unfocusedContainerColor = ext.codeBoxBg,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = ext.cardBorder
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Main GitHub & Telegram Config Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "GitHub & Telegram Config",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = userkeyUrl,
                        onValueChange = { userkeyUrl = it },
                        label = { Text("GitHub Userkey.txt URL") },
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        maxLines = 3,
                        supportingText = {
                            Text(
                                text = if (parsedTarget != null) {
                                    "Parsed: ${parsedTarget.repoSlug} • branch '${parsedTarget.branch}' • ${parsedTarget.filePath}"
                                } else {
                                    "Enter a valid GitHub blob/raw URL to Userkey.txt"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp
                                ),
                                color = if (parsedTarget != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_userkey_url_input")
                    )

                    OutlinedTextField(
                        value = updateFilePath,
                        onValueChange = { updateFilePath = it },
                        label = { Text("Update File Path in Repo") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 14.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_update_path_input")
                    )

                    OutlinedTextField(
                        value = telegramUrl,
                        onValueChange = { telegramUrl = it },
                        label = { Text("Telegram Channel / Group URL") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 14.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_telegram_url_input")
                    )

                    OutlinedTextField(
                        value = pat,
                        onValueChange = { pat = it },
                        label = { Text("GitHub Personal Access Token (PAT)") },
                        placeholder = { Text("github_pat_... or ghp_...") },
                        singleLine = true,
                        visualTransformation = if (showPat) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showPat = !showPat },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toggle_pat_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showPat) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (showPat) "Hide PAT" else "Show PAT"
                                )
                            }
                        },
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 14.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_pat_input")
                    )

                    // Status banner
                    val bannerMessage = statusState.statusMessage ?: if (pat.isNotBlank()) {
                        "Token configured securely on device"
                    } else {
                        "Enter a GitHub PAT with Contents read/write access to push changes"
                    }
                    val isWarningOrError = if (statusState.statusMessage != null) {
                        statusState.isStatusError
                    } else {
                        pat.isBlank()
                    }
                    val bannerBg = when {
                        statusState.statusMessage != null && statusState.isStatusError -> ext.dangerBg
                        pat.isBlank() && statusState.statusMessage == null -> ext.amberBg
                        else -> ext.emeraldBadgeBg
                    }
                    val bannerFg = when {
                        statusState.statusMessage != null && statusState.isStatusError -> MaterialTheme.colorScheme.error
                        pat.isBlank() && statusState.statusMessage == null -> ext.amberText
                        else -> ext.emeraldBadgeText
                    }
                    val bannerIcon = when {
                        statusState.statusMessage != null && statusState.isStatusError -> Icons.Rounded.ErrorOutline
                        pat.isBlank() && statusState.statusMessage == null -> Icons.Rounded.WarningAmber
                        else -> Icons.Rounded.CheckCircle
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bannerBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = bannerIcon,
                                contentDescription = null,
                                tint = bannerFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerFg
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSaveAndSync(userkeyUrl, updateFilePath, telegramUrl, pat) },
                            enabled = !statusState.isSaving && !statusState.isTesting && parsedTarget != null,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_and_sync_button")
                        ) {
                            if (statusState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Save & Sync",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { onTestRepo(userkeyUrl, updateFilePath, pat) },
                            enabled = !statusState.isTesting && !statusState.isSaving && parsedTarget != null,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_repo_button")
                        ) {
                            if (statusState.isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Test Repo",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Dark Console Theme Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dark Console Theme",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Switch between Obsidian Dark and Crisp Slate Light",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = config.isDarkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("dark_theme_switch")
                    )
                }
            }

            // How GitHub Separation Works Info Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "How GitHub Separation Works",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "• GitHub Userkey.txt stores active licenses only (HWID for Lifetime, or HWID|expiry_ms for Timed plans).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• User names, notes, and ban reasons stay safely in this Admin APK's local database.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Banning a user removes their HWID from GitHub immediately; Unbanning restores it with your chosen duration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
