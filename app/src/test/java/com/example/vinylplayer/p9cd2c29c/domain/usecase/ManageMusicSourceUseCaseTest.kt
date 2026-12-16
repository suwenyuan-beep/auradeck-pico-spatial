package com.example.vinylplayer.p9cd2c29c.domain.usecase

import com.example.vinylplayer.p9cd2c29c.data.repository.FakeVinylDeckRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ManageMusicSourceUseCaseTest {

    private lateinit var repository: FakeVinylDeckRepository
    private lateinit var useCase: ManageMusicSourceUseCase

    @Before
    fun setUp() {
        repository = FakeVinylDeckRepository()
        useCase = ManageMusicSourceUseCase(repository)
    }

    @Test
    fun switchMusicSource_switchesBetweenNeteaseAndQqMusic() {
        val qqSource = useCase.switchMusicSource(1)
        assertEquals("qqmusic", qqSource.sourceId)
        assertEquals("com.tencent.qqmusic", qqSource.packageName)

        val neteaseSource = useCase.switchMusicSource(0)
        assertEquals("netease", neteaseSource.sourceId)
        assertEquals("com.netease.cloudmusic", neteaseSource.packageName)
    }

    @Test
    fun launchAndBindSource_wakesTargetPackageAndStartsPlayback() {
        val result = useCase.launchAndBindSource(
            packageName = "com.tencent.qqmusic",
            sourceIndex = 1,
        )
        assertEquals(1, result.selectedSourceIndex)
        assertEquals("qqmusic", result.activeSourceId)
        assertEquals("com.tencent.qqmusic", result.activePackageName)
        assertTrue(result.isPlaying)
        assertTrue(result.sourceSessionStatus.contains("com.tencent.qqmusic"))
    }

    @Test
    fun loadDataCase_returnsNormalFallbackAndErrorSnapshots() {
        val normal = useCase.loadDataCase("data-case:normal")
        assertTrue(normal.permissionGranted)
        assertTrue(normal.isPlaying)

        val fallback = useCase.loadDataCase("data-case:fallback")
        assertTrue(fallback.permissionGranted)
        assertFalse(fallback.isPlaying)
        assertEquals("等待后台音乐播放…", fallback.trackTitle)

        val error = useCase.loadDataCase("data-case:error")
        assertFalse(error.permissionGranted)
        assertFalse(error.isPlaying)
        assertEquals("需要授予通知读取与媒体控制权限", error.trackTitle)
    }

    @Test
    fun inspectInstalledMusicApps_returnsOnlyInstalledPlayersWhenQueryAllowed() {
        val scanResult = useCase.inspectInstalledMusicApps()
        assertTrue(scanResult.installedOnlyMode)
        assertTrue(scanResult.candidates.isNotEmpty())
        assertTrue(scanResult.candidates.all { it.isInstalled && !it.fromConfigFallback })
    }

    @Test
    fun inspectInstalledMusicApps_fallsBackToConfigFileWhenPackageQueryRestricted() {
        repository.simulatePackageQueryRestricted = true
        val scanResult = useCase.inspectInstalledMusicApps()
        assertFalse(scanResult.installedOnlyMode)
        assertTrue(scanResult.candidates.isNotEmpty())
        assertTrue(scanResult.candidates.all { it.fromConfigFallback })
        assertEquals("com.netease.cloudmusic", scanResult.defaultFallbackPackage)
        assertTrue(scanResult.statusSummary.contains("music_players_config.json"))
    }

    @Test
    fun launchAndBindSource_returnsFailureGracefullyWhenPackageIsInvalidOrNotInstalled() {
        val result = useCase.launchAndBindSource(
            packageName = "com.invalid.nonexistent.player",
            sourceIndex = 0,
        )
        assertFalse(result.isPlaying)
        assertTrue(result.sourceSessionStatus.contains("唤起失败"))
    }
}
