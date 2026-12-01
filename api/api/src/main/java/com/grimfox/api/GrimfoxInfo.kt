package com.grimfox.api

import android.os.Parcelable
import com.grimfox.server.ServerInfo
import com.grimfox.shared.GrimfoxApiConstant
import kotlinx.parcelize.Parcelize

@Parcelize
data class GrimfoxInfo(
    val serverInfo: ServerInfo = ServerInfo()
) : Parcelable {

    fun getVersionCode(): Long {
        return serverInfo.versionCode
    }

    fun isRunning(): Boolean {
        return Grimfox.pingBinder() && GrimfoxApiConstant.server.VERSION_CODE <= getVersionCode()
    }

    fun isNeedUpdate(): Boolean {
        return GrimfoxApiConstant.server.VERSION_CODE > getVersionCode() && Grimfox.pingBinder()
    }

    fun isNeedExtraStep(): Boolean {
        return isRunning() && !serverInfo.permission
    }

    fun isRoot(): Boolean {
        return serverInfo.uid == 0
    }

}