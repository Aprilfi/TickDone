package io.github.aprilfi.tickdone.widget

import android.content.Intent
import android.service.quicksettings.TileService
import io.github.aprilfi.tickdone.MainActivity

class QuickAddTileService : TileService() {

    override fun onClick() {
        super.onClick()
        startActivityAndCollapse(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_QUICK_ADD, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
