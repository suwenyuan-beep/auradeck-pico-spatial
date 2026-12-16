package com.example.vinylplayer.p9cd2c29c.ui.vinyldeck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class VinylDeckViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return VinylDeckViewModel() as T
    }
}
