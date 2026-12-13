package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.KeyVaultViewModel
import com.example.ui.screens.BannedScreen
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.KeysScreen
import com.example.ui.screens.UpdateScreen
import com.example.ui.theme.KeyVaultTheme
import com.example.ui.theme.LocalKeyVaultColors

enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    KEYS("Keys", Icons.Filled.Key, Icons.Outlined.Key),
    BANNED("Banned", Icons.Filled.Block, Icons.Outlined.Block),
    UPDATE("Update", Icons.Filled.SystemUpdateAlt, Icons.Outlined.SystemUpdateAlt),
    CONFIG("Config", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: KeyVaultViewModel = viewModel()
            val config by viewModel.config.collectAsStateWithLifecycle()

            KeyVaultTheme(darkTheme = config.isDarkTheme) {
                KeyVaultAdminApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun KeyVaultAdminApp(viewModel: KeyVaultViewModel) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val keysState by viewModel.keysUiState.collectAsStateWithLifecycle()
    val bannedList by viewModel.bannedList.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val configStatus by viewModel.configStatus.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AdminTab.KEYS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val ext = LocalKeyVaultColors.current

    if (currentTab != AdminTab.KEYS) {
        BackHandler { currentTab = AdminTab.KEYS }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ext.navBarBg,
                        tonalElevation = 0.dp
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        bannedCount = bannedList.size
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ext.tealPillText,
                                    selectedTextColor = ext.tealPillText,
                                    indicatorColor = ext.tealPillBg,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ext.navBarBg,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        bannedCount = bannedList.size
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ext.tealPillText,
                                    selectedTextColor = ext.tealPillText,
                                    indicatorColor = ext.tealPillBg,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        color = ext.cardBorder
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentTab) {
                        AdminTab.KEYS -> KeysScreen(
                            state = keysState,
                            onSyncClick = { viewModel.syncUserkey() },
                            onSearchChange = viewModel::onSearchQueryChanged,
                            onFilterSelected = viewModel::onFilterSelected,
                            onAddOrRenewKey = viewModel::addOrRenewKey,
                            onBulkUpload = viewModel::bulkUploadLines,
                            onPushRawUserkey = viewModel::pushRawUserkey,
                            onUpdateMetadata = viewModel::updateLocalMetadata,
                            onBanKey = viewModel::banKey,
                            onDeleteKey = viewModel::deleteKey,
                            onCopyHwid = { hwid -> viewModel.showToast("Copied $hwid") },
                            onDismissError = viewModel::dismissKeysError
                        )

                        AdminTab.BANNED -> BannedScreen(
                            bannedList = bannedList,
                            onUnbanKey = viewModel::unbanKey,
                            onDeletePermanently = viewModel::deleteBannedPermanently,
                            onCopyHwid = { hwid -> viewModel.showToast("Copied $hwid") }
                        )

                        AdminTab.UPDATE -> UpdateScreen(
                            state = updateState,
                            userkeyUrl = config.userkeyUrl,
                            updateFilePath = config.updateFilePath,
                            onPullClick = { viewModel.fetchUpdateJson() },
                            onFormChange = viewModel::updateUpdateForm,
                            onPushClick = viewModel::pushUpdateJson
                        )

                        AdminTab.CONFIG -> ConfigScreen(
                            config = config,
                            statusState = configStatus,
                            onSaveAndSync = viewModel::saveConfigAndSync,
                            onTestRepo = viewModel::testRepo,
                            onToggleDarkTheme = viewModel::setDarkTheme
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AdminTab,
    selected: Boolean,
    bannedCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AdminTab.BANNED && bannedCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) {
                    Text(bannedCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
