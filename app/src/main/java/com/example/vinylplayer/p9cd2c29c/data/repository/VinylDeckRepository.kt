package com.example.vinylplayer.p9cd2c29c.data.repository

import com.example.vinylplayer.p9cd2c29c.domain.model.DeckDataCaseSnapshot
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerScanResult
import com.example.vinylplayer.p9cd2c29c.domain.model.MusicSourceSpec
import com.example.vinylplayer.p9cd2c29c.domain.model.VinylTrack

interface VinylDeckRepository {
    fun getSupportedSources(): List<MusicSourceSpec>
    fun inspectInstalledMusicApps(): InstalledPlayerScanResult
    fun getDataCaseSnapshot(caseId: String): DeckDataCaseSnapshot
    fun getCatalogTracks(): List<VinylTrack>
    fun syncActiveSession(selectedSourceIndex: Int): DeckDataCaseSnapshot
    fun sendPlayPauseCommand(currentlyPlaying: Boolean): Boolean
    fun sendSkipCommand(direction: String, currentTrackIndex: Int): Int
    fun readSystemVolumePercent(): Int
    fun updateSystemVolumePercent(volumePercent: Int): Int
    fun launchBackgroundMusicApp(packageName: String, sourceIndex: Int): String
    fun checkNotificationListenerAccess(): Boolean
    fun openNotificationListenerSettings(): Boolean
    fun resetSessionAndCache(): DeckDataCaseSnapshot
    fun setOnSessionChangedListener(listener: (() -> Unit)?) {}
}
