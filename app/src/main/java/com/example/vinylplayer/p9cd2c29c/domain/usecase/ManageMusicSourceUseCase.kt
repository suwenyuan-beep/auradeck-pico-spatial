package com.example.vinylplayer.p9cd2c29c.domain.usecase

import com.example.vinylplayer.p9cd2c29c.data.repository.VinylDeckRepository
import com.example.vinylplayer.p9cd2c29c.domain.model.DeckDataCaseSnapshot
import com.example.vinylplayer.p9cd2c29c.domain.model.InstalledPlayerScanResult
import com.example.vinylplayer.p9cd2c29c.domain.model.MusicSourceSpec

data class SourceLaunchResult(
    val selectedSourceIndex: Int,
    val activeSourceId: String,
    val activeSourceName: String,
    val activePackageName: String,
    val sourceSessionStatus: String,
    val isPlaying: Boolean,
    val rpmText: String,
)

class ManageMusicSourceUseCase(
    private val repository: VinylDeckRepository,
) {
    fun syncActiveMediaSession(selectedSourceIndex: Int): DeckDataCaseSnapshot {
        return repository.syncActiveSession(selectedSourceIndex)
    }

    fun inspectInstalledMusicApps(): InstalledPlayerScanResult {
        return repository.inspectInstalledMusicApps()
    }

    fun switchMusicSource(sourceIndex: Int): MusicSourceSpec {
        val sources = repository.getSupportedSources()
        val safeIndex = sourceIndex.coerceIn(0, sources.lastIndex)
        repository.syncActiveSession(safeIndex)
        return sources[safeIndex]
    }

    fun launchAndBindSource(packageName: String?, sourceIndex: Int): SourceLaunchResult {
        val sources = repository.getSupportedSources()
        val targetSource = if (packageName != null) {
            sources.firstOrNull { it.packageName == packageName }
                ?: MusicSourceSpec(
                    sourceIndex = sourceIndex.coerceIn(0, sources.lastIndex),
                    sourceId = packageName.substringAfterLast('.').ifBlank { "custom" },
                    displayName = "$packageName (配置/本机音源)",
                    packageName = packageName,
                )
        } else {
            sources[sourceIndex.coerceIn(0, sources.lastIndex)]
        }
        val statusMessage = repository.launchBackgroundMusicApp(
            packageName = targetSource.packageName,
            sourceIndex = targetSource.sourceIndex,
        )
        val succeeded = !statusMessage.startsWith("唤起失败")
        return SourceLaunchResult(
            selectedSourceIndex = targetSource.sourceIndex,
            activeSourceId = targetSource.sourceId,
            activeSourceName = if (succeeded) targetSource.displayName else "唤起失败 (${targetSource.packageName})",
            activePackageName = targetSource.packageName,
            sourceSessionStatus = statusMessage,
            isPlaying = succeeded,
            rpmText = if (succeeded) "33⅓ RPM · 唱臂已落轨" else "0 RPM · 播放器包名无效或未安装",
        )
    }

    fun grantNotificationAccess(): Boolean {
        return repository.openNotificationListenerSettings()
    }

    fun resetSessionWithConfirmation(): DeckDataCaseSnapshot {
        return repository.resetSessionAndCache()
    }

    fun loadDataCase(caseId: String): DeckDataCaseSnapshot {
        return repository.getDataCaseSnapshot(caseId)
    }

    fun setOnSessionChangedListener(listener: (() -> Unit)?) {
        repository.setOnSessionChangedListener(listener)
    }
}
