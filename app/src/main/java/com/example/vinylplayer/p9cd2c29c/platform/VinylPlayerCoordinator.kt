package com.example.vinylplayer.p9cd2c29c.platform

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.vinylplayer.p9cd2c29c.data.repository.AndroidMediaSessionRepository
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ControlPlaybackUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ManageMusicSourceUseCase
import com.example.vinylplayer.p9cd2c29c.domain.usecase.ResolveLyricsUseCase
import com.example.vinylplayer.p9cd2c29c.ui.vinyldeck.VinylDeckViewModel

object VinylPlayerCoordinator {

    @Volatile
    private var sharedViewModel: VinylDeckViewModel? = null

    fun getSharedViewModel(application: Application?): VinylDeckViewModel {
        return sharedViewModel ?: synchronized(this) {
            sharedViewModel ?: run {
                VinylDeckViewModel(
                    application = application,
                ).also { sharedViewModel = it }
            }
        }
    }
}

class VinylDeckViewModelFactory(
    private val application: Application? = SpatialApplication.instance,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return VinylPlayerCoordinator.getSharedViewModel(application) as T
    }
}
