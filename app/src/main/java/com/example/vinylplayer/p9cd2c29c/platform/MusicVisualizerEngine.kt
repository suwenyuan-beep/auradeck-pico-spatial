package com.example.vinylplayer.p9cd2c29c.platform

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.Visualizer
import android.util.Log
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VisualizerFrame(
    val spectrum: List<Float>,
    val beatPulse: Float,
    val bass: Float = 0f,
    val mid: Float = 0f,
    val high: Float = 0f,
    val isRealFft: Boolean = false,
    val rawSpectrum: List<Float> = spectrum,
    val pcmSignedPeak: Float = 0f,
    val pcmRms: Float = 0f,
    val spectralFlux: Float = 0f,
    val pcmSamples: List<Float> = emptyList(),
    val spectralCentroid: Float = 0.5f,
    val pcmZeroCrossingRate: Float = 0f,
    val isAudioOutputActive: Boolean = false,
)

class MusicVisualizerEngine(private val context: Context?) {

    private val audioManager: AudioManager? =
        context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _frame = MutableStateFlow(VisualizerFrame(List(16) { 0f }, 0f))
    val frame: StateFlow<VisualizerFrame> = _frame.asStateFlow()

    private var androidVisualizer: Visualizer? = null
    private var engineJob: Job? = null
    private var phase = 0f
    @Volatile
    private var lastRealFftTimestampMs = 0L
    @Volatile
    private var latestPcmSignedPeak = 0f
    @Volatile
    private var latestPcmRms = 0f
    @Volatile
    private var latestPcmZcr = 0f
    @Volatile
    private var lastEmitTimestampMs = 0L

    private val pcmSampleBuffer = FloatArray(64)
    private val smoothedBands = FloatArray(16) { 0.02f }
    private val rawBands = FloatArray(16) { 0f }
    private val prevRawBands = FloatArray(16) { 0f }
    private var smoothedBass = 0f
    private var attachedSessionId: Int? = null
    private var lastAttachAttemptMs = 0L

    fun start(
        scope: CoroutineScope,
        isPlayingProvider: () -> Boolean,
        audioSessionIdProvider: () -> Int?,
        isLocalSourceProvider: () -> Boolean = { false },
    ) {
        stop()

        val initialTarget = resolveTargetSessionId(isLocalSourceProvider(), audioSessionIdProvider())
        var attachedRealFft = attachHardwareVisualizer(initialTarget)
        lastAttachAttemptMs = System.currentTimeMillis()

        // Monitor & fallback loop at ~30 FPS. Never overwrites active real FFT frames.
        engineJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val playing = isPlayingProvider()
                val isLocal = isLocalSourceProvider()
                val now = System.currentTimeMillis()
                val (sysAudible, volScale) = queryAudioOutputState()
                val desiredSession = resolveTargetSessionId(isLocal, audioSessionIdProvider())

                if (!isLocal && attachedRealFft) {
                    releaseVisualizer()
                    attachedRealFft = false
                }
                if (isLocal && playing && desiredSession != null && (!attachedRealFft || desiredSession != attachedSessionId)) {
                    if (now - lastAttachAttemptMs >= 1500L) {
                        lastAttachAttemptMs = now
                        attachedRealFft = attachHardwareVisualizer(desiredSession)
                    }
                }
                val hasFreshRealFft = isLocal && attachedRealFft && (now - lastRealFftTimestampMs < 250L)
                val shouldAnimate = playing && if (isLocal) (volScale > 0f) else sysAudible

                if (!shouldAnimate) {
                    var anyAboveFloor = false
                    for (i in 0 until 16) {
                        smoothedBands[i] = 0f
                        rawBands[i] = 0f
                        prevRawBands[i] = 0f
                    }
                    if (_frame.value.beatPulse > 0.001f || _frame.value.pcmRms > 0.001f || _frame.value.isAudioOutputActive) {
                        anyAboveFloor = true
                    }
                    smoothedBass = 0f
                    latestPcmSignedPeak = 0f
                    latestPcmRms = 0f
                    latestPcmZcr = 0f
                    pcmSampleBuffer.fill(0f)
                    if (anyAboveFloor) {
                        _frame.value = VisualizerFrame(
                            spectrum = smoothedBands.toList(),
                            beatPulse = 0f,
                            bass = 0f,
                            mid = 0f,
                            high = 0f,
                            isRealFft = hasFreshRealFft,
                            rawSpectrum = rawBands.toList(),
                            pcmSignedPeak = 0f,
                            pcmRms = 0f,
                            spectralFlux = 0f,
                            pcmSamples = emptyList(),
                            spectralCentroid = 0.5f,
                            pcmZeroCrossingRate = 0f,
                            isAudioOutputActive = false,
                        )
                    }
                } else if (!isLocal) {
                    // External source is actively playing & audible (not muted / volume > 0): volume-scaled fallback
                    val gain = 0.35f + 0.65f * volScale
                    phase += 0.14f
                    val beat = abs(sin(phase * 1.6f)) * 0.85f * gain
                    var fluxSum = 0f
                    var energySum = 0f
                    var weightedIdxSum = 0f
                    for (i in 0 until 16) {
                        val freqFactor = (i + 1) * 0.38f
                        val wave = (sin(phase * freqFactor + i * 0.7f) + 1f) * 0.5f
                        val bassBoost = if (i < 4) 0.42f * beat else if (i < 10) 0.22f * beat else 0.12f * beat
                        val target = ((wave * 0.58f * gain) + bassBoost).coerceIn(0.04f, 1.0f)
                        fluxSum += max(0f, target - prevRawBands[i])
                        prevRawBands[i] = target
                        rawBands[i] = target
                        smoothedBands[i] = smoothedBands[i] * 0.45f + target * 0.55f
                        energySum += target
                        weightedIdxSum += i * target
                    }
                    smoothedBass = (smoothedBands[0] + smoothedBands[1] + smoothedBands[2]) / 3f
                    val fbPeak = (sin(phase * 4.3f) * (0.4f + beat * 0.5f)).coerceIn(-1f, 1f)
                    val fbRms = ((0.25f + beat * 0.55f) * gain).coerceIn(0f, 1f)
                    val fbCentroid = if (energySum > 0.001f) (weightedIdxSum / (energySum * 15f)).coerceIn(0f, 1f) else 0.5f
                    val fbZcr = (0.22f + 0.36f * abs(sin(phase * 2.1f))).coerceIn(0f, 1f)
                    val fbSamples = List(64) { k ->
                        val carrier = sin(phase * 5.2f + k * 0.65f)
                        val harmonic = sin(phase * 11.4f + k * 1.35f) * 0.45f
                        ((carrier * 0.7f + harmonic) * (0.35f + beat * 0.65f) * gain).coerceIn(-1f, 1f)
                    }
                    _frame.value = VisualizerFrame(
                        spectrum = smoothedBands.toList(),
                        beatPulse = smoothedBass,
                        bass = smoothedBass,
                        mid = (smoothedBands[3] + smoothedBands[4] + smoothedBands[5] + smoothedBands[6] + smoothedBands[7] + smoothedBands[8]) / 6f,
                        high = (smoothedBands[9] + smoothedBands[10] + smoothedBands[11] + smoothedBands[12] + smoothedBands[13] + smoothedBands[14] + smoothedBands[15]) / 7f,
                        isRealFft = false,
                        rawSpectrum = rawBands.toList(),
                        pcmSignedPeak = fbPeak,
                        pcmRms = fbRms,
                        spectralFlux = (fluxSum / 2.0f).coerceIn(0f, 1f),
                        pcmSamples = fbSamples,
                        spectralCentroid = fbCentroid,
                        pcmZeroCrossingRate = fbZcr,
                        isAudioOutputActive = true,
                    )
                }
                delay(32L)
            }
        }
    }

    private fun queryAudioOutputState(): Pair<Boolean, Float> {
        val am = audioManager ?: return true to 1f
        val muted = am.isStreamMute(AudioManager.STREAM_MUSIC)
        val vol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val active = am.isMusicActive
        val audible = active && !muted && vol > 0
        val volScale = if (muted || vol <= 0) 0f else (vol.toFloat() / maxVol.toFloat()).coerceIn(0.18f, 1.0f)
        return audible to volScale
    }

    private fun resolveTargetSessionId(isLocalSource: Boolean, localSessionId: Int?): Int? {
        return if (isLocalSource) {
            localSessionId?.takeIf { it > 0 }
        } else {
            null // External session 0 is blocked on PICO OS 6 (error -3); rely on AudioManager playback state
        }
    }

    private fun releaseVisualizer() {
        runCatching {
            androidVisualizer?.enabled = false
            androidVisualizer?.release()
        }
        androidVisualizer = null
        attachedSessionId = null
    }

    private fun attachHardwareVisualizer(targetSessionId: Int?): Boolean {
        releaseVisualizer()
        if (targetSessionId == null) return false

        val result = runCatching {
            Visualizer(targetSessionId).apply {
                val maxCap = Visualizer.getCaptureSizeRange()[1]
                captureSize = maxCap
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (waveform != null && waveform.isNotEmpty()) {
                                processPcmWaveformBytes(waveform)
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft != null && fft.isNotEmpty()) {
                                processFftBytes(fft)
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate(),
                    true,
                    true,
                )
                enabled = true
            }
        }
        val attached = result.getOrNull()
        return if (attached != null) {
            androidVisualizer = attached
            attachedSessionId = targetSessionId
            val modeLabel = if (targetSessionId == 0) "EXTERNAL_MIX_0" else "LOCAL_SESSION_$targetSessionId"
            Log.i(
                "MusicVisualizerEngine",
                "Attached Visualizer mode=$modeLabel captureSize=${attached.captureSize} maxRate=${Visualizer.getMaxCaptureRate()}",
            )
            true
        } else {
            Log.w(
                "MusicVisualizerEngine",
                "Failed to attach Visualizer targetSession=$targetSessionId: ${result.exceptionOrNull()?.message}",
            )
            false
        }
    }

    private fun processPcmWaveformBytes(waveform: ByteArray) {
        var sumSq = 0.0
        var extremeSigned = 0f
        var maxAbs = 0f
        var prevS = 0f
        var crossings = 0
        for (idx in waveform.indices) {
            val rawS = ((waveform[idx].toInt() and 0xFF) - 128) / 128f
            val s = if (abs(rawS) < 0.022f) 0f else rawS
            sumSq += (s * s).toDouble()
            val a = abs(s)
            if (a > maxAbs) {
                maxAbs = a
                extremeSigned = s
            }
            if (idx > 0 && prevS * s < 0f) {
                crossings++
            }
            if (s != 0f) prevS = s
        }
        val rms = sqrt(sumSq / waveform.size).toFloat()
        val cleanRms = ((rms - 0.025f) / 0.34f).coerceIn(0f, 1f)
        val zcr = if (waveform.isNotEmpty()) (crossings.toFloat() / waveform.size * 4.5f).coerceIn(0f, 1f) else 0f

        val sampleCount = pcmSampleBuffer.size
        if (cleanRms <= 0f || waveform.isEmpty()) {
            pcmSampleBuffer.fill(0f)
        } else {
            val binSize = (waveform.size / sampleCount).coerceAtLeast(1)
            for (k in 0 until sampleCount) {
                val start = k * binSize
                val end = minOf(waveform.size, start + binSize)
                var binPeak = 0f
                var binMaxAbs = 0f
                for (j in start until end) {
                    val rawS = ((waveform[j].toInt() and 0xFF) - 128) / 128f
                    val s = if (abs(rawS) < 0.022f) 0f else rawS
                    val a = abs(s)
                    if (a > binMaxAbs) {
                        binMaxAbs = a
                        binPeak = s
                    }
                }
                pcmSampleBuffer[k] = binPeak.coerceIn(-1f, 1f)
            }
        }
        latestPcmSignedPeak = if (cleanRms <= 0f) 0f else extremeSigned.coerceIn(-1f, 1f)
        latestPcmRms = cleanRms
        latestPcmZcr = if (cleanRms <= 0f) 0f else zcr
    }

    private fun processFftBytes(fft: ByteArray) {
        val n = (fft.size / 2).coerceAtLeast(32)
        // Logarithmic musical frequency bin edges (roughly 40 Hz .. 10 kHz) so ALL 16 bands respond vividly!
        val normEdges = floatArrayOf(
            0.002f, 0.004f, 0.007f, 0.011f, 0.016f, 0.023f, 0.032f, 0.045f,
            0.062f, 0.085f, 0.115f, 0.155f, 0.210f, 0.285f, 0.385f, 0.520f, 0.720f,
        )
        var fluxSum = 0f
        var energySum = 0f
        var weightedIdxSum = 0f
        val tempBands = FloatArray(16)
        for (i in 0 until 16) {
            val startBin = (normEdges[i] * n).toInt().coerceIn(1, n - 1)
            val endBin = (normEdges[i + 1] * n).toInt().coerceIn(startBin + 1, n)
            var sum = 0f
            var peak = 0f
            val count = (endBin - startBin).coerceAtLeast(1)
            for (b in startBin until endBin) {
                val idx = b * 2
                if (idx + 1 < fft.size) {
                    val r = fft[idx].toFloat()
                    val im = fft[idx + 1].toFloat()
                    val mag = sqrt(r * r + im * im)
                    sum += mag
                    if (mag > peak) peak = mag
                }
            }
            val avg = sum / count
            val blendedMag = avg * 0.62f + peak * 0.38f
            // Musical headroom + gentle dynamic compression so normal passages sit at 0.20..0.75 and only real beats peak near 1.0
            val trebleBoost = 1.0f + (i / 15f) * 0.90f
            val normalized = ((blendedMag / 58f) * trebleBoost).coerceIn(0f, 1.35f)
            val perceptual = Math.pow(normalized.toDouble(), 0.78).toFloat().coerceIn(0f, 1f)
            tempBands[i] = ((perceptual - 0.05f) / 0.95f).coerceIn(0f, 1f)
        }
        // Subtle neighbor coupling + studio VU-meter attack/release smoothing for silky-fluid motion
        for (i in 0 until 16) {
            val left = tempBands[(i - 1 + 16) % 16]
            val right = tempBands[(i + 1) % 16]
            val raw = (tempBands[i] * 0.70f + (left + right) * 0.15f).coerceIn(0f, 1f)
            fluxSum += max(0f, raw - prevRawBands[i])
            prevRawBands[i] = raw
            rawBands[i] = raw
            val prev = smoothedBands[i]
            smoothedBands[i] = if (raw > prev) {
                prev * 0.56f + raw * 0.44f
            } else {
                prev * 0.78f + raw * 0.22f
            }
            energySum += raw
            weightedIdxSum += i * raw
        }
        val bass = (smoothedBands[0] + smoothedBands[1] + smoothedBands[2]) / 3f
        val mid = (smoothedBands[3] + smoothedBands[4] + smoothedBands[5] + smoothedBands[6] + smoothedBands[7] + smoothedBands[8]) / 6f
        val high = (smoothedBands[9] + smoothedBands[10] + smoothedBands[11] + smoothedBands[12] + smoothedBands[13] + smoothedBands[14] + smoothedBands[15]) / 7f
        smoothedBass = smoothedBass * 0.25f + bass * 0.75f
        val spectralFlux = (fluxSum / 2.2f).coerceIn(0f, 1f)
        val centroid = if (energySum > 0.001f) (weightedIdxSum / (energySum * 15f)).coerceIn(0f, 1f) else 0.5f
        val now = System.currentTimeMillis()
        lastRealFftTimestampMs = now
        val volScale = queryAudioOutputState().second
        if (volScale > 0f && now - lastEmitTimestampMs >= 33L) {
            lastEmitTimestampMs = now
            _frame.value = VisualizerFrame(
                spectrum = smoothedBands.toList(),
                beatPulse = smoothedBass,
                bass = bass,
                mid = mid,
                high = high,
                isRealFft = true,
                rawSpectrum = rawBands.toList(),
                pcmSignedPeak = latestPcmSignedPeak,
                pcmRms = latestPcmRms,
                spectralFlux = spectralFlux,
                pcmSamples = pcmSampleBuffer.toList(),
                spectralCentroid = centroid,
                pcmZeroCrossingRate = latestPcmZcr,
                isAudioOutputActive = true,
            )
        }
    }

    fun stop() {
        engineJob?.cancel()
        engineJob = null
        releaseVisualizer()
        lastRealFftTimestampMs = 0L
        lastAttachAttemptMs = 0L
        lastEmitTimestampMs = 0L
        latestPcmSignedPeak = 0f
        latestPcmRms = 0f
        latestPcmZcr = 0f
        pcmSampleBuffer.fill(0f)
        smoothedBass = 0f
        for (i in 0 until 16) {
            smoothedBands[i] = 0f
            rawBands[i] = 0f
            prevRawBands[i] = 0f
        }
        _frame.value = VisualizerFrame(List(16) { 0f }, 0f)
    }
}
