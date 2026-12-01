package com.grimfox.manager.data

import android.content.ContentResolver
import android.provider.Settings
import com.grimfox.api.Grimfox
import com.grimfox.shell.Grimsh
import com.grimfox.api.GrimfoxPluginService
import com.grimfox.manager.R
import com.grimfox.server.Environment
import com.grimfox.shared.GrimfoxApiConstant.server.TYPE_DEFAULT_ENV
import com.grimfox.shared.GrimfoxApiConstant.server.TYPE_NEW_ENV


private val SettingsRepository.SettingType.alias: String
    get() = when (this) {
        SettingsRepository.SettingType.GLOBAL -> "global"
        SettingsRepository.SettingType.SECURE -> "secure"
        SettingsRepository.SettingType.SYSTEM -> "system"
        SettingsRepository.SettingType.ANDROID_PROP -> "android_properties"
        SettingsRepository.SettingType.GRIMFOX_ENV -> "grimfox_environment"
    }

class SettingsRepository(private val contentResolver: ContentResolver) {

    /** [stringId] is the full name, [shortStringId] the tab label. */
    enum class SettingType(val stringId: Int, val shortStringId: Int) {
        GLOBAL(R.string.global_settings, R.string.settings_tab_global),
        SECURE(R.string.secure_settings, R.string.settings_tab_secure),
        SYSTEM(R.string.system_settings, R.string.settings_tab_system),
        ANDROID_PROP(R.string.android_properties, R.string.settings_tab_props),
        GRIMFOX_ENV(R.string.grimfox_environment, R.string.settings_tab_env);
    }


    /** Ambil satu nilai berdasarkan key */
    fun getValue(type: SettingType, key: String): String? {
        return when (type) {
            SettingType.GLOBAL -> Settings.Global.getString(contentResolver, key)
            SettingType.SECURE -> Settings.Secure.getString(contentResolver, key)
            SettingType.SYSTEM -> Settings.System.getString(contentResolver, key)
            SettingType.ANDROID_PROP -> getAndroidProp(key)
            SettingType.GRIMFOX_ENV -> getGrimfoxEnv(key)
        }
    }

    /**
     * Simpan / ubah nilai setting. Without the server, Global/Secure/System fall back to the
     * app's own WRITE_SECURE_SETTINGS / WRITE_SETTINGS (see [SettingsAccess]).
     */
    fun putValue(type: SettingType, key: String, value: String): Boolean {
        // The env lives in the server alone: without it there is nothing to fall back on.
        if (type == SettingType.GRIMFOX_ENV) return setGrimfoxEnv(key, value)
        if (!Grimfox.pingBinder()) return putDirect(type, key, value)
        return when (type) {
            SettingType.GLOBAL,
            SettingType.SECURE,
            SettingType.SYSTEM -> putSetting(type, key, value)

            SettingType.ANDROID_PROP -> setAndroidProp(key, value)
            SettingType.GRIMFOX_ENV -> setGrimfoxEnv(key, value)
        }
    }

    /**
     * Writes through the Settings provider as the app itself. System only takes public keys
     * from apps; a refused write (no permission, private key) returns false.
     */
    private fun putDirect(type: SettingType, key: String, value: String): Boolean = try {
        when (type) {
            SettingType.GLOBAL -> Settings.Global.putString(contentResolver, key, value)
            SettingType.SECURE -> Settings.Secure.putString(contentResolver, key, value)
            SettingType.SYSTEM -> Settings.System.putString(contentResolver, key, value)
            SettingType.ANDROID_PROP, SettingType.GRIMFOX_ENV -> false
        }
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }

    /** Hapus nilai setting (atau kosongkan) */
    fun deleteValue(type: SettingType, key: String): Boolean {
        return when (type) {
            SettingType.GLOBAL,
            SettingType.SECURE,
            SettingType.SYSTEM -> deleteSetting(type, key)

            SettingType.ANDROID_PROP -> setAndroidProp(key, "")
            SettingType.GRIMFOX_ENV -> unsetGrimfoxEnv(key)
        }
    }

    /** Ambil semua key-value untuk tipe tertentu */
    fun getAll(type: SettingType): Map<String, String> {
        return when (type) {
            SettingType.GLOBAL,
            SettingType.SECURE,
            SettingType.SYSTEM -> querySettings(type)
            SettingType.ANDROID_PROP -> getAllAndroidProps()
            SettingType.GRIMFOX_ENV -> getAllLinuxEnv()
        }
    }


    // ======= Android Settings (GLOBAL, SECURE, SYSTEM) =======

    fun putSetting(type: SettingType, key: String, value: String): Boolean {
        val alias = type.alias

        return try {
            Grimsh.exec(arrayOf("settings", "put", alias, key, value)).waitFor() == 0
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }


    fun deleteSetting(type: SettingType, key: String): Boolean {
        val alias = type.alias

        return try {
            Grimsh.exec(arrayOf("settings", "delete", alias, key)).waitFor() == 0
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }


    private fun querySettings(type: SettingType): Map<String, String> {
        val alias = type.alias
        val map = mutableMapOf<String, String>()

        try {
            val process = Grimsh.exec(arrayOf("settings", "list", alias))
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    // Format baris biasanya: name=value
                    val splitIndex = line.indexOf('=')
                    if (splitIndex != -1) {
                        val name = line.substring(0, splitIndex).trim()
                        val value = line.substring(splitIndex + 1).trim()
                        map[name] = value
                    }
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return map
    }


    // ======= AndroidProp =======
    private fun getAndroidProp(key: String): String? {
        return try {
            val process = Grimsh.exec(arrayOf(GrimfoxPluginService.RESETPROP, key))
            process.inputStream.bufferedReader().use { it.readText().trim() }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun setAndroidProp(key: String, value: String): Boolean {
        return try {
            Grimsh.exec(arrayOf(GrimfoxPluginService.RESETPROP, key, value)).waitFor() == 0
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun getAllAndroidProps(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            val process = Grimsh.newProcess("-c", GrimfoxPluginService.RESETPROP)
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    // Format output: [key]: [value]
                    val match = PROP_LINE.find(line)
                    if (match != null) {
                        val (key, value) = match.destructured
                        map[key] = value
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return map
    }

    // ======= Linux Env =======

    private fun getGrimfoxEnv(key: String): String? = Grimfox.getEnvironment()?.envMap?.get(key)


    // Throws rather than reading as empty: set/unset write this map back whole, and an empty
    // one would wipe every other variable.
    private val envMap: Map<String, String>
        get() = checkNotNull(Grimfox.getEnvironment(TYPE_NEW_ENV)) { "Server environment unavailable" }.envMap

    private fun setGrimfoxEnv(key: String, value: String): Boolean {
        val newEnvMap = HashMap(envMap) // mutable
        newEnvMap[key] = value
        return writeGrimfoxEnv(newEnvMap) { it[key] == value }
    }

    private fun unsetGrimfoxEnv(key: String): Boolean {
        val newEnvMap = HashMap(envMap) // mutable
        newEnvMap.remove(key)
        return writeGrimfoxEnv(newEnvMap) { key !in it }
    }

    /**
     * Writes the user's env straight to the service, then reads it back. Not through
     * Grimfox.setNewEnvironment: that one logs a refused or failed call and returns as if it
     * worked. Here a failure throws, with the server's reason, for the editor to show.
     */
    private fun writeGrimfoxEnv(map: Map<String, String>, written: (Map<String, String>) -> Boolean): Boolean {
        Grimfox.requireService().setNewEnvironment(Environment(map, true))
        check(written(envMap)) { "the server didn't keep the change" }
        return true
    }

    /** The server's default env: the user's env can't replace its variables (see EnvLock). */
    fun getDefaultEnv(): Map<String, String> =
        Grimfox.getEnvironment(TYPE_DEFAULT_ENV)?.envMap.orEmpty()

    /** The user's own env as saved, `$VAR`s unexpanded; empty when the server can't be reached. */
    fun getUserEnv(): Map<String, String> = runCatching { envMap }.getOrDefault(emptyMap())

    private fun getAllLinuxEnv(): Map<String, String> {
        return Grimfox.getEnvironment()?.envMap.orEmpty()
    }

    private companion object {
        // Compiled once: resetprop prints a line per property, often thousands.
        val PROP_LINE = Regex("\\[(.+?)]: \\[(.*?)]")
    }
}
