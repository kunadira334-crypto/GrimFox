package com.grimfox.manager.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grimfox.api.Grimfox
import com.grimfox.api.core.GrimfoxSettings
import com.grimfox.manager.ui.theme.basePrimaryDefault
import com.grimfox.manager.ui.theme.toHexString
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
//    private val prefs = GrimfoxSettings.getPreferences()

    val themeOptions = listOf("Follow System", "Dark Theme", "Light Theme")

    var isIgniteWhenRelogEnabled by mutableStateOf(
        GrimfoxSettings.getEnableIgniteRelog()
    )
        private set

    var isActivateOnBootEnabled by mutableStateOf(
        GrimfoxSettings.getStartOnBoot()
    )
        private set

    var isPreferSystemBinariesEnabled by mutableStateOf(
        GrimfoxSettings.getPreferSystemBinaries()
    )
        private set

    var isTcpModeEnabled by mutableStateOf(
        GrimfoxSettings.getTcpMode()
    )
        private set

    var tcpPortInt: Int? by mutableStateOf(
        GrimfoxSettings.getTcpPort()
    )
        private set

    var isDynamicColorEnabled by mutableStateOf(
        GrimfoxSettings.getEnableDynamicColor()
    )
        private set

    var getAppThemeId by mutableIntStateOf(
        GrimfoxSettings.getAppThemeId()
    )
        private set

    var isDeveloperModeEnabled by mutableStateOf(
        GrimfoxSettings.getEnableDeveloperOptions()
    )
        private set

    var isWebDebuggingEnabled by mutableStateOf(
        GrimfoxSettings.getEnableWebDebugging()
    )
        private set

    // fungsi toggle / set manual

    fun setIgniteWhenRelog(enabled: Boolean) {
        viewModelScope.launch {
            isIgniteWhenRelogEnabled = enabled
            GrimfoxSettings.setEnableIgniteRelog(enabled)
        }
    }

    fun setActivateOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            isActivateOnBootEnabled = enabled
            GrimfoxSettings.setStartOnBoot(enabled)
        }
    }

    fun setPreferSystemBinaries(enabled: Boolean) {
        viewModelScope.launch {
            isPreferSystemBinariesEnabled = enabled
            GrimfoxSettings.setPreferSystemBinaries(enabled)
            if (Grimfox.pingBinder()) {
                Grimfox.setPreferSystemBinaries(enabled)
            }
        }
    }

    fun setTcpMode(enabled: Boolean) {
        viewModelScope.launch {
            isTcpModeEnabled = enabled
            GrimfoxSettings.setTcpMode(enabled)
        }
    }

    fun setTcpPort(port: Int?) {
        viewModelScope.launch {
            tcpPortInt = port
            GrimfoxSettings.setTcpPort(port)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            isDynamicColorEnabled = enabled
            GrimfoxSettings.setEnableDynamicColor(enabled)
        }
    }

    fun setAppTheme(themeId: Int) {
        viewModelScope.launch {
            getAppThemeId = themeId
            GrimfoxSettings.setAppThemeId(themeId)
        }
    }

    fun setDeveloperOptions(enabled: Boolean) {
        viewModelScope.launch {
            isDeveloperModeEnabled = enabled
            GrimfoxSettings.setEnableDeveloperOptions(enabled)
        }
    }

    fun setWebDebugging(enabled: Boolean) {
        viewModelScope.launch {
            isWebDebuggingEnabled = enabled
            GrimfoxSettings.setEnableWebDebugging(enabled)
        }
    }

    var customPrimaryColorHex by mutableStateOf(
        GrimfoxSettings.getCustomPrimaryColor() ?: basePrimaryDefault.toHexString()
    )
        private set

    fun setCustomPrimaryColor(hex: String) {
        viewModelScope.launch {
            customPrimaryColorHex = hex
            GrimfoxSettings.setPrimaryColor(hex)
        }
    }

    fun removeCustomPrimaryColor() {
        viewModelScope.launch {
            customPrimaryColorHex = basePrimaryDefault.toHexString()
            GrimfoxSettings.removePrimaryColor()
        }
    }

    /** Custom backdrop colour; blank = theme default. */
    var customBackgroundColorHex by mutableStateOf(
        GrimfoxSettings.getCustomBackgroundColor() ?: ""
    )
        private set

    fun setCustomBackgroundColor(hex: String) {
        viewModelScope.launch {
            customBackgroundColorHex = hex
            GrimfoxSettings.setBackgroundColor(hex)
        }
    }

    fun removeCustomBackgroundColor() {
        viewModelScope.launch {
            customBackgroundColorHex = ""
            GrimfoxSettings.removeBackgroundColor()
        }
    }

    /** Imported wallpaper behind the UI; version bumps make the layer reload the file. */
    var isBackgroundImageEnabled by mutableStateOf(GrimfoxSettings.getBackgroundImage())
        private set
    var backgroundImageVersion by mutableIntStateOf(0)
        private set

    fun changeBackgroundImage(enabled: Boolean) {
        viewModelScope.launch {
            isBackgroundImageEnabled = enabled
            backgroundImageVersion++
            GrimfoxSettings.setBackgroundImage(enabled)
        }
    }

}