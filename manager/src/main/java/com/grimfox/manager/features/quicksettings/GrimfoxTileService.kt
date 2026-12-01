package com.grimfox.manager.features.quicksettings

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.widget.Toast
import com.grimfox.manager.R

class GrimfoxTileService : android.service.quicksettings.TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile.apply {
            label = "AxTest"
            icon = Icon.createWithResource(this@GrimfoxTileService, R.drawable.ic_grimfox)
            state = Tile.STATE_INACTIVE
            updateTile()
        }


    }

    override fun onClick() {
        super.onClick()
        Toast.makeText(this, "Clicked", Toast.LENGTH_SHORT).show()
    }


}