package com.grimfox.manager.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import com.grimfox.manager.ui.component.GrimfoxTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.manager.R
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.component.SettingsItem
import com.grimfox.manager.ui.util.LocalSnackbarHost
import com.grimfox.manager.ui.viewmodel.ViewModelGlobal

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun DeveloperScreen(navigator: DestinationsNavigator, viewModelGlobal: ViewModelGlobal) {
    val settingsViewModel = viewModelGlobal.settingsViewModel
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val snackBarHost = LocalSnackbarHost.current

    Scaffold(
        topBar = {
            TopBar(
                onBack = { navigator.popBackStack() },
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                // Padding inside the scroll lets content pass under the fading top bar.
                .padding(
                    top = paddingValues.calculateTopPadding() + 8.dp,
                    bottom = paddingValues.calculateBottomPadding() + LocalFloatingBarInset.current + 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            SettingsItem(
                iconVector = Icons.Outlined.DeveloperMode,
                label = stringResource(R.string.enable_developer_mode),
                description = stringResource(R.string.enable_developer_mode_msg),
                checked = settingsViewModel.isDeveloperModeEnabled,
                onSwitchChange = {
                    settingsViewModel.setDeveloperOptions(it)
                }
            )

            SettingsItem(
                enabled = settingsViewModel.isDeveloperModeEnabled,
                iconVector = Icons.Outlined.Web,
                label = stringResource(R.string.enable_debugging_webview),
                description = stringResource(R.string.enable_debugging_webview_msg),
                checked = settingsViewModel.isWebDebuggingEnabled,
                onSwitchChange = {
                    settingsViewModel.setWebDebugging(it)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    onBack: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    GrimfoxTopAppBar(
        title = { Text(
                text = stringResource(R.string.developer),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
            ) }, navigationIcon = {
            IconButton(
                onClick = onBack
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null) }
        },
        scrollBehavior = scrollBehavior
    )
}
