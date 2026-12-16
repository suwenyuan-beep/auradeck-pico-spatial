package com.example.vinylplayer.p9cd2c29c.platform

import android.app.Application
import com.example.vinylplayer.p9cd2c29c.mainApp
import com.pico.spatial.ui.foundation.dsl.launch

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        VinylPlaybackEngine.initEngine(this)
        launch(::mainApp)
    }

    companion object {
        @Volatile
        var instance: SpatialApplication? = null
            private set
    }
}
