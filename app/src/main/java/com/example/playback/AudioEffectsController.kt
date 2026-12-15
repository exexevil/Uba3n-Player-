package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.data.preferences.SettingsRepository
import com.example.domain.model.EqualizerConfig
import com.example.domain.model.EqualizerPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import kotlin.math.roundToInt

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    MIN_45("45m", 45),
    MIN_60("60m", 60),
    END_OF_TRACK("End of Track", -1)
}

@OptIn(UnstableApi::class)
data class AudioEffectsHardwareState(
    val audioSessionId: Int = C.AUDIO_SESSION_ID_UNSET,
    val equalizerSupported: Boolean = false,
    val bassBoostSupported: Boolean = false,
    val virtualizerSupported: Boolean = false,
    val loudnessSupported: Boolean = false,
    val bandCount: Int = 5,
    val minBandLevelMb: Int = -1500,
    val maxBandLevelMb: Int = 1500,
    val bandCenterFreqHz: List<Int> = listOf(60, 230, 910, 3600, 14000)
)

@OptIn(UnstableApi::class)
class StereoBalanceAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var leftGain: Float = 1f

    @Volatile
    private var rightGain: Float = 1f

    fun setBalance(balance: Float) {
        val clamped = balance.coerceIn(-1f, 1f)
        leftGain = if (clamped > 0f) (1f - clamped).coerceIn(0f, 1f) else 1f
        rightGain = if (clamped < 0f) (1f + clamped).coerceIn(0f, 1f) else 1f
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (
            inputAudioFormat.encoding == C.ENCODING_PCM_16BIT &&
            inputAudioFormat.channelCount == 2
        ) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val lGain = leftGain
        val rGain = rightGain
        val out = replaceOutputBuffer(remaining)

        if (lGain >= 0.999f && rGain >= 0.999f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        while (inputBuffer.remaining() >= 4) {
            val leftSample = inputBuffer.short
            val rightSample = inputBuffer.short
            val scaledLeft = (leftSample * lGain).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            val scaledRight = (rightSample * rGain).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            out.putShort(scaledLeft)
            out.putShort(scaledRight)
        }
        while (inputBuffer.hasRemaining()) {
            out.put(inputBuffer.get())
        }
        out.flip()
    }
}

class AudioEffectsController(
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository
) {
    val balanceAudioProcessor = StereoBalanceAudioProcessor()

    private val _config = MutableStateFlow(EqualizerConfig())
    val config: StateFlow<EqualizerConfig> = _config.asStateFlow()

    private val _hardwareState = MutableStateFlow(AudioEffectsHardwareState())
    val hardwareState: StateFlow<AudioEffectsHardwareState> = _hardwareState.asStateFlow()

    private val _activeSleepOption = MutableStateFlow(SleepTimerOption.OFF)
    val activeSleepOption: StateFlow<SleepTimerOption> = _activeSleepOption.asStateFlow()

    private val _sleepRemainingMs = MutableStateFlow(0L)
    val sleepRemainingMs: StateFlow<Long> = _sleepRemainingMs.asStateFlow()

    private val _stopAfterCurrentTrack = MutableStateFlow(false)
    val stopAfterCurrentTrack: StateFlow<Boolean> = _stopAfterCurrentTrack.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var sleepTimerJob: Job? = null
    private var onSleepPauseCallback: (() -> Unit)? = null

    init {
        scope.launch {
            settingsRepository.settingsFlow.collect { snapshot ->
                _config.value = snapshot.equalizer
                applyConfigToHardware(snapshot.equalizer)
            }
        }
    }

    fun setSleepPauseHandler(handler: (() -> Unit)?) {
        onSleepPauseCallback = handler
    }

    @OptIn(UnstableApi::class)
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        if (_hardwareState.value.audioSessionId == audioSessionId && equalizer != null) {
            applyConfigToHardware(_config.value)
            return
        }

        releaseEffectsOnly()

        var eqSupported = false
        var eqBands = 5
        var minMb = -1500
        var maxMb = 1500
        var freqs = listOf(60, 230, 910, 3600, 14000)

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            eqSupported = true
            eqBands = eq.numberOfBands.toInt().coerceIn(1, 10)
            val range = eq.bandLevelRange
            if (range.size >= 2) {
                minMb = range[0].toInt()
                maxMb = range[1].toInt()
            }
            freqs = List(eqBands) { idx ->
                runCatching { eq.getCenterFreq(idx.toShort()) / 1000 }.getOrDefault(1000)
            }
        }

        var bassSupported = false
        runCatching {
            val bass = BassBoost(0, audioSessionId)
            bassSupported = bass.strengthSupported
            bassBoost = bass
        }

        var virtSupported = false
        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            virtSupported = virt.strengthSupported
            virtualizer = virt
        }

        var loudSupported = false
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
            loudSupported = true
        }

        _hardwareState.value = AudioEffectsHardwareState(
            audioSessionId = audioSessionId,
            equalizerSupported = eqSupported,
            bassBoostSupported = bassSupported,
            virtualizerSupported = virtSupported,
            loudnessSupported = loudSupported,
            bandCount = eqBands,
            minBandLevelMb = minMb,
            maxBandLevelMb = maxMb,
            bandCenterFreqHz = freqs
        )
        applyConfigToHardware(_config.value)
    }

    fun detachSession() {
        releaseEffectsOnly()
        _hardwareState.value = AudioEffectsHardwareState()
    }

    fun updateConfig(newConfig: EqualizerConfig) {
        _config.value = newConfig
        applyConfigToHardware(newConfig)
        scope.launch {
            settingsRepository.updateEqualizer(newConfig)
        }
    }

    fun selectPreset(preset: EqualizerPreset) {
        val current = _config.value
        val count = _hardwareState.value.bandCount.coerceAtLeast(5)
        val expandedBands = if (preset == EqualizerPreset.CUSTOM) {
            current.normalizedBands(count)
        } else {
            EqualizerConfig(preset = preset, bandLevelsMb = emptyList()).normalizedBands(count)
        }
        updateConfig(
            current.copy(
                enabled = if (preset != EqualizerPreset.NORMAL) true else current.enabled,
                preset = preset,
                bandLevelsMb = expandedBands
            )
        )
    }

    fun updateBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _config.value
        val hw = _hardwareState.value
        val count = hw.bandCount.coerceAtLeast(5)
        val bands = current.normalizedBands(count).toMutableList()
        if (bandIndex in bands.indices) {
            bands[bandIndex] = levelMb.coerceIn(hw.minBandLevelMb, hw.maxBandLevelMb)
        }
        updateConfig(
            current.copy(
                enabled = true,
                preset = EqualizerPreset.CUSTOM,
                bandLevelsMb = bands
            )
        )
    }

    fun resetToDefault() {
        updateConfig(EqualizerConfig())
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _activeSleepOption.value = option

        when (option) {
            SleepTimerOption.OFF -> {
                _sleepRemainingMs.value = 0L
                _stopAfterCurrentTrack.value = false
            }
            SleepTimerOption.END_OF_TRACK -> {
                _sleepRemainingMs.value = 0L
                _stopAfterCurrentTrack.value = true
            }
            else -> {
                _stopAfterCurrentTrack.value = false
                val totalMs = option.minutes * 60_000L
                _sleepRemainingMs.value = totalMs
                sleepTimerJob = scope.launch(Dispatchers.Main) {
                    var remaining = totalMs
                    while (isActive && remaining > 0L) {
                        delay(1000L)
                        remaining = (remaining - 1000L).coerceAtLeast(0L)
                        _sleepRemainingMs.value = remaining
                    }
                    if (isActive) {
                        _activeSleepOption.value = SleepTimerOption.OFF
                        _sleepRemainingMs.value = 0L
                        onSleepPauseCallback?.invoke()
                    }
                }
            }
        }
    }

    fun setStopAfterCurrentTrack(enabled: Boolean) {
        _stopAfterCurrentTrack.value = enabled
        if (enabled) {
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            _sleepRemainingMs.value = 0L
            _activeSleepOption.value = SleepTimerOption.END_OF_TRACK
        } else if (_activeSleepOption.value == SleepTimerOption.END_OF_TRACK) {
            _activeSleepOption.value = SleepTimerOption.OFF
        }
    }

    fun consumeStopAfterCurrentTrack(): Boolean {
        val armed = _stopAfterCurrentTrack.value
        if (armed) {
            _stopAfterCurrentTrack.value = false
            if (_activeSleepOption.value == SleepTimerOption.END_OF_TRACK) {
                _activeSleepOption.value = SleepTimerOption.OFF
            }
        }
        return armed
    }

    private fun applyConfigToHardware(cfg: EqualizerConfig) {
        balanceAudioProcessor.setBalance(if (cfg.enabled) cfg.channelBalance else cfg.channelBalance)
        val hw = _hardwareState.value

        runCatching {
            equalizer?.let { eq ->
                eq.enabled = cfg.enabled
                val bands = cfg.normalizedBands(hw.bandCount)
                for (i in 0 until eq.numberOfBands.toInt().coerceAtMost(bands.size)) {
                    val target = if (cfg.enabled) {
                        bands[i].coerceIn(hw.minBandLevelMb, hw.maxBandLevelMb)
                    } else {
                        0
                    }
                    eq.setBandLevel(i.toShort(), target.toShort())
                }
            }
        }

        runCatching {
            bassBoost?.let { bass ->
                val active = cfg.enabled && cfg.bassBoostStrength > 0
                bass.enabled = active
                if (active && bass.strengthSupported) {
                    bass.setStrength(cfg.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            virtualizer?.let { virt ->
                val active = cfg.enabled && cfg.virtualizerStrength > 0
                virt.enabled = active
                if (active && virt.strengthSupported) {
                    virt.setStrength(cfg.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            loudnessEnhancer?.let { enhancer ->
                val gain = if (cfg.enabled) cfg.preampGainMb.coerceIn(-600, 1200) else 0
                enhancer.enabled = cfg.enabled && gain != 0
                enhancer.setTargetGain(gain)
            }
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
