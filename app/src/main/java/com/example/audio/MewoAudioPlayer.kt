package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.example.badges.PianoVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.EnumMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class MewoSound(val durationMs: Long) {
    MEOW(360L),
    MRRP(250L),
    PURR(460L),
    CHIRP(260L)
}

enum class BongoSound(val label: String, val durationMs: Long) {
    LEFT_BONGO("Left Bongo", 150L),
    RIGHT_BONGO("Right Bongo", 150L),
    PURR_KICK("Purr Kick", 190L),
    SPARKLE_BELL("Sparkle Bell", 220L)
}

enum class AmbientMode(val title: String, val subtitle: String) {
    WARM_PURR("Warm Cat Purr", "Steady soothing 26 Hz rhythmic purr"),
    SOFT_RAIN("Soft Pastel Rain", "Gentle filtered rain hush for cozy focus"),
    NIGHT_HUM("Starlight Hum", "Dreamy warm synth drone & soft crickets"),
    COZY_HEARTH("Cozy Hearth", "Warm low ember glow & gentle fireplace crackles")
}

data class AmbientPlaybackState(
    val isPlaying: Boolean = false,
    val selectedMode: AmbientMode = AmbientMode.WARM_PURR,
    val volume: Float = 0.55f,
    val timerMinutes: Int = 0,
    val secondsLeft: Int = 0
)

private data class PianoCacheKey(
    val freqHz: Float,
    val durationMs: Long,
    val voice: PianoVoice
)

private class MixedVoice(
    val pcm: ShortArray,
    var cursor: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
object MewoAudioPlayer {

    private const val TAG = "MewoAudioPlayer"
    private const val SAMPLE_RATE = 44100
    private const val MIX_FRAME_SAMPLES = 1024
    private const val MAX_MIXED_VOICES = 8
    private const val MAX_IDLE_FRAMES = 8

    // Dedicated single-thread dispatchers guarantee each AudioTrack is created, written,
    // stopped, and released on one thread only — preventing native AudioTrack JNI races.
    private val sfxDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val ambientDispatcher = Dispatchers.IO.limitedParallelism(1)

    private val sfxScope = CoroutineScope(SupervisorJob() + sfxDispatcher)
    private val ambientScope = CoroutineScope(SupervisorJob() + ambientDispatcher)
    private val synthScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val voiceLock = Any()
    private val activeVoices = ArrayList<MixedVoice>(MAX_MIXED_VOICES)
    private var sfxLoopRunning = false
    private val sfxStopToken = AtomicLong(0L)

    private val ambientGeneration = AtomicLong(0L)
    private var ambientJob: Job? = null
    private var ambientTimerJob: Job? = null

    private val _ambientState = MutableStateFlow(AmbientPlaybackState())
    val ambientState: StateFlow<AmbientPlaybackState> = _ambientState.asStateFlow()

    @Volatile
    private var ambientVolumeLevel: Float = 0.55f

    fun isMediaVolumeMuted(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 }.getOrDefault(false)
    }

    private val tapVoiceCursor = AtomicInteger(0)

    fun playTapSound(randomVoicesEnabled: Boolean) {
        if (!randomVoicesEnabled) {
            playSound(MewoSound.MEOW)
            return
        }
        val entries = MewoSound.entries
        val idx = (tapVoiceCursor.getAndIncrement() and Int.MAX_VALUE) % entries.size
        playSound(entries[idx])
    }

    private val soundCache = EnumMap<MewoSound, ShortArray>(MewoSound::class.java)
    private val bongoCache = EnumMap<BongoSound, ShortArray>(BongoSound::class.java)
    private val chimeCache = HashMap<Int, ShortArray>()
    private val pianoCache = HashMap<PianoCacheKey, ShortArray>()
    private val ambientCache = EnumMap<AmbientMode, ShortArray>(AmbientMode::class.java)
    private val cachedOnlineChime: ShortArray by lazy { synthesizeOnlineChime() }

    private fun cachedSound(sound: MewoSound): ShortArray = synchronized(soundCache) {
        soundCache.getOrPut(sound) { synthesizeSound(sound) }
    }

    private fun cachedBongo(sound: BongoSound): ShortArray = synchronized(bongoCache) {
        bongoCache.getOrPut(sound) { synthesizeBongo(sound) }
    }

    private fun cachedChime(padIndex: Int): ShortArray = synchronized(chimeCache) {
        chimeCache.getOrPut(padIndex) {
            val freq = when (padIndex) {
                0 -> 523.25f // C5
                1 -> 659.25f // E5
                2 -> 783.99f // G5
                else -> 1046.5f // C6
            }
            synthesizeChime(freq)
        }
    }

    private fun cachedPianoNote(
        freqHz: Float,
        durationMs: Long,
        voice: PianoVoice
    ): ShortArray {
        val safeDuration = durationMs.coerceIn(80L, 1000L)
        val key = PianoCacheKey(freqHz, safeDuration, voice)
        return synchronized(pianoCache) {
            pianoCache.getOrPut(key) {
                synthesizePianoNote(freqHz, safeDuration, voice)
            }
        }
    }

    private fun cachedAmbientLoop(mode: AmbientMode): ShortArray = synchronized(ambientCache) {
        ambientCache.getOrPut(mode) { synthesizeAmbientLoop(mode) }
    }

    fun playSound(sound: MewoSound) {
        val hit = synchronized(soundCache) { soundCache[sound] }
        if (hit != null) {
            enqueueSfxVoice(hit)
        } else {
            synthScope.launch { enqueueSfxVoice(cachedSound(sound)) }
        }
    }

    fun playBongo(sound: BongoSound) {
        val hit = synchronized(bongoCache) { bongoCache[sound] }
        if (hit != null) {
            enqueueSfxVoice(hit)
        } else {
            synthScope.launch { enqueueSfxVoice(cachedBongo(sound)) }
        }
    }

    fun playOnlineChime() {
        synthScope.launch { enqueueSfxVoice(cachedOnlineChime) }
    }

    fun playChime(padIndex: Int) {
        val hit = synchronized(chimeCache) { chimeCache[padIndex] }
        if (hit != null) {
            enqueueSfxVoice(hit)
        } else {
            synthScope.launch { enqueueSfxVoice(cachedChime(padIndex)) }
        }
    }

    fun playPianoNote(
        freqHz: Float,
        durationMs: Long = 260L,
        voice: PianoVoice = PianoVoice.BELL_CHIME
    ) {
        val safeDuration = durationMs.coerceIn(80L, 1000L)
        val key = PianoCacheKey(freqHz, safeDuration, voice)
        val hit = synchronized(pianoCache) { pianoCache[key] }
        if (hit != null) {
            enqueueSfxVoice(hit)
        } else {
            synthScope.launch { enqueueSfxVoice(cachedPianoNote(freqHz, safeDuration, voice)) }
        }
    }

    private fun enqueueSfxVoice(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val shouldStartLoop: Boolean
        synchronized(voiceLock) {
            while (activeVoices.size >= MAX_MIXED_VOICES) {
                activeVoices.removeAt(0)
            }
            activeVoices.add(MixedVoice(pcm))
            shouldStartLoop = !sfxLoopRunning
            if (shouldStartLoop) {
                sfxLoopRunning = true
            }
        }
        if (shouldStartLoop) {
            val tokenAtStart = sfxStopToken.get()
            sfxScope.launch {
                runSfxMixerLoop(tokenAtStart)
            }
        }
    }

    internal fun enqueueVoiceForTest(pcm: ShortArray): Int {
        synchronized(voiceLock) {
            while (activeVoices.size >= MAX_MIXED_VOICES) {
                activeVoices.removeAt(0)
            }
            activeVoices.add(MixedVoice(pcm))
            return activeVoices.size
        }
    }

    internal fun resetVoicesForTest() {
        synchronized(voiceLock) {
            activeVoices.clear()
        }
    }

    private fun runSfxMixerLoop(startToken: Long) {
        var track: AudioTrack? = null
        try {
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).let { if (it <= 0) 8192 else it }

            val frameBytes = MIX_FRAME_SAMPLES * 2
            val bufferBytes = maxOf(minBufBytes, frameBytes * 4).coerceAtLeast(8192)

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val created = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (created.state != AudioTrack.STATE_INITIALIZED) {
                Log.w(TAG, "SFX AudioTrack failed to initialize (state=${created.state})")
                runCatching { created.release() }
                return
            }

            track = created
            created.setVolume(AudioTrack.getMaxVolume())
            created.play()

            val mixBuf = ShortArray(MIX_FRAME_SAMPLES)
            var idleFrames = 0

            while (sfxStopToken.get() == startToken) {
                val hadSamples = fillMixedFrame(mixBuf)
                if (hadSamples) {
                    idleFrames = 0
                } else {
                    idleFrames++
                    if (idleFrames > MAX_IDLE_FRAMES) {
                        // Re-check atomically before exiting so a newly enqueued voice isn't dropped
                        val shouldExit = synchronized(voiceLock) {
                            if (activeVoices.isEmpty()) {
                                sfxLoopRunning = false
                                true
                            } else {
                                false
                            }
                        }
                        if (shouldExit) break
                        idleFrames = 0
                        continue
                    }
                }

                val written = created.write(
                    mixBuf,
                    0,
                    mixBuf.size,
                    AudioTrack.WRITE_BLOCKING
                )
                if (written <= 0) {
                    Log.w(TAG, "SFX AudioTrack write returned $written")
                    break
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "SFX mixer loop stopped", t)
        } finally {
            synchronized(voiceLock) {
                if (sfxStopToken.get() != startToken) {
                    activeVoices.clear()
                }
                sfxLoopRunning = false
            }
            if (track != null) {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause()
                        track.flush()
                    }
                }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    internal fun fillMixedFrame(out: ShortArray): Boolean {
        val acc = IntArray(out.size)
        var anyActive = false
        synchronized(voiceLock) {
            if (activeVoices.isEmpty()) {
                out.fill(0)
                return false
            }
            anyActive = true
            val iter = activeVoices.iterator()
            while (iter.hasNext()) {
                val voice = iter.next()
                val src = voice.pcm
                var pos = voice.cursor
                val remaining = src.size - pos
                val count = minOf(out.size, remaining)
                for (i in 0 until count) {
                    acc[i] += src[pos + i].toInt()
                }
                pos += count
                if (pos >= src.size) {
                    iter.remove()
                } else {
                    voice.cursor = pos
                }
            }
        }
        for (i in out.indices) {
            out[i] = softLimitSample(acc[i])
        }
        return anyActive
    }

    private fun softLimitSample(sample: Int): Short {
        val absVal = if (sample < 0) -sample else sample
        if (absVal <= 28_000) return sample.toShort()
        val excess = absVal - 28_000
        val compressed = 28_000 + ((excess.toLong() * 4_767L) / (excess.toLong() + 16_384L)).toInt()
        val bounded = compressed.coerceAtMost(Short.MAX_VALUE.toInt())
        return if (sample < 0) (-bounded).toShort() else bounded.toShort()
    }

    fun selectAmbientMode(mode: AmbientMode) {
        val current = _ambientState.value
        _ambientState.update { it.copy(selectedMode = mode) }
        if (current.isPlaying && current.selectedMode != mode) {
            startAmbient(mode, current.volume, restartTimer = false)
        }
    }

    fun setAmbientTimerMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceAtLeast(0)
        _ambientState.update {
            it.copy(
                timerMinutes = safeMinutes,
                secondsLeft = if (it.isPlaying && safeMinutes > 0) safeMinutes * 60 else 0
            )
        }
        if (_ambientState.value.isPlaying) {
            startOrResetAmbientTimer(safeMinutes)
        }
    }

    fun toggleAmbient() {
        val current = _ambientState.value
        if (current.isPlaying) {
            stopAmbient()
        } else {
            startAmbient(current.selectedMode, current.volume, restartTimer = true)
        }
    }

    fun startAmbient(
        mode: AmbientMode,
        volume: Float = ambientVolumeLevel,
        restartTimer: Boolean = true
    ) {
        val safeVol = volume.coerceIn(0.05f, 1f)
        ambientVolumeLevel = safeVol
        val timerMins = _ambientState.value.timerMinutes
        _ambientState.update {
            it.copy(
                isPlaying = true,
                selectedMode = mode,
                volume = safeVol,
                secondsLeft = if (restartTimer) timerMins * 60 else it.secondsLeft
            )
        }
        if (restartTimer || ambientTimerJob?.isActive != true) {
            startOrResetAmbientTimer(timerMins)
        }

        val myGen = ambientGeneration.incrementAndGet()
        ambientJob?.cancel()

        ambientJob = ambientScope.launch {
            val loopPcm = cachedAmbientLoop(mode)
            if (!isActive || ambientGeneration.get() != myGen) return@launch

            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).let { if (it <= 0) 8192 else it }

                val bufferBytes = maxOf(minBuf * 2, 16384)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val created = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (created.state != AudioTrack.STATE_INITIALIZED) {
                    runCatching { created.release() }
                    return@launch
                }

                track = created
                var appliedVolume = ambientVolumeLevel
                created.setVolume(appliedVolume)
                created.play()

                val chunkSize = 2048
                var cursor = 0
                while (isActive && ambientGeneration.get() == myGen) {
                    val targetVolume = ambientVolumeLevel
                    if (targetVolume != appliedVolume) {
                        appliedVolume = targetVolume
                        created.setVolume(appliedVolume)
                    }
                    val count = minOf(chunkSize, loopPcm.size - cursor)
                    val written = created.write(loopPcm, cursor, count, AudioTrack.WRITE_BLOCKING)
                    if (written <= 0) break
                    cursor = (cursor + written) % loopPcm.size
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Ambient audio stopped", t)
            } finally {
                if (track != null) {
                    runCatching {
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.pause()
                            track.flush()
                        }
                    }
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    private fun startOrResetAmbientTimer(timerMinutes: Int) {
        ambientTimerJob?.cancel()
        if (timerMinutes <= 0) {
            _ambientState.update { it.copy(secondsLeft = 0) }
            return
        }
        _ambientState.update { it.copy(secondsLeft = timerMinutes * 60) }
        ambientTimerJob = synthScope.launch {
            while (isActive && _ambientState.value.isPlaying && _ambientState.value.secondsLeft > 0) {
                delay(1000L)
                val nextLeft = (_ambientState.value.secondsLeft - 1).coerceAtLeast(0)
                _ambientState.update { it.copy(secondsLeft = nextLeft) }
                if (nextLeft <= 0) {
                    stopAmbient()
                    break
                }
            }
        }
    }

    fun setAmbientVolume(volume: Float) {
        val safeVol = volume.coerceIn(0.05f, 1f)
        ambientVolumeLevel = safeVol
        _ambientState.update { it.copy(volume = safeVol) }
    }

    fun stopAmbient() {
        ambientTimerJob?.cancel()
        ambientTimerJob = null
        ambientGeneration.incrementAndGet()
        ambientJob?.cancel()
        ambientJob = null
        _ambientState.update { it.copy(isPlaying = false, secondsLeft = 0) }
    }

    fun stopAll() {
        sfxStopToken.incrementAndGet()
        synchronized(voiceLock) {
            activeVoices.clear()
        }
        stopAmbient()
    }

    internal fun synthesizeSound(sound: MewoSound): ShortArray {
        val count = ((SAMPLE_RATE * sound.durationMs) / 1000L).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        var phase = 0.0

        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val fadeIn = (t / 0.06f).coerceIn(0f, 1f)
            val fadeOut = ((1f - t) / 0.14f).coerceIn(0f, 1f)
            val env = fadeIn * fadeOut * (0.65f + 0.35f * sin(PI * t.toDouble()).toFloat())

            val freq = when (sound) {
                MewoSound.MEOW -> {
                    val vib = 12f * sin(2.0 * PI * 7.0 * i / SAMPLE_RATE).toFloat()
                    val base = if (t < 0.38f) {
                        440f + (t / 0.38f) * 350f
                    } else {
                        790f - ((t - 0.38f) / 0.62f) * 360f
                    }
                    base + vib
                }

                MewoSound.MRRP -> {
                    420f + t * 440f + 28f * sin(2.0 * PI * 28.0 * i / SAMPLE_RATE).toFloat()
                }

                MewoSound.PURR -> 112f

                MewoSound.CHIRP -> {
                    when {
                        t < 0.42f -> 680f + (t / 0.42f) * 340f
                        t < 0.56f -> 0f
                        else -> 760f + ((t - 0.56f) / 0.44f) * 360f
                    }
                }
            }

            val ampMod = if (sound == MewoSound.PURR) {
                0.48f + 0.52f * sin(2.0 * PI * 26.0 * i / SAMPLE_RATE).toFloat()
            } else {
                1f
            }

            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = when {
                freq == 0f -> 0.0
                sound == MewoSound.PURR -> {
                    sin(phase) * 0.46 + sin(phase * 2.0) * 0.34 + sin(phase * 3.0) * 0.20
                }
                else -> {
                    sin(phase) * 0.72 + sin(phase * 2.0) * 0.20 + sin(phase * 3.0) * 0.08
                }
            }

            val amp = (wave * env * ampMod * 22500.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = amp.toShort()
        }
        return samples
    }

    internal fun synthesizeBongo(sound: BongoSound): ShortArray {
        val count = ((SAMPLE_RATE * sound.durationMs) / 1000L).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        var phase = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val attack = (t / 0.025).coerceIn(0.0, 1.0)
            val tailFade = ((1.0 - t) / 0.1).coerceIn(0.0, 1.0)
            val freq = when (sound) {
                BongoSound.LEFT_BONGO -> 240.0 + 130.0 * exp(-10.0 * t)
                BongoSound.RIGHT_BONGO -> 340.0 + 160.0 * exp(-10.0 * t)
                BongoSound.PURR_KICK -> 72.0 + 115.0 * exp(-14.0 * t)
                BongoSound.SPARKLE_BELL -> 1046.5
            }
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = when (sound) {
                BongoSound.LEFT_BONGO,
                BongoSound.RIGHT_BONGO -> sin(phase) * 0.78 + sin(phase * 1.5) * 0.22
                BongoSound.PURR_KICK -> sin(phase) * 0.88 + sin(phase * 2.0) * 0.12
                BongoSound.SPARKLE_BELL -> sin(phase) * 0.65 + sin(phase * 2.0) * 0.25 + sin(phase * 3.0) * 0.10
            }
            val decay = when (sound) {
                BongoSound.PURR_KICK -> exp(-4.8 * t)
                BongoSound.SPARKLE_BELL -> exp(-3.5 * t)
                else -> exp(-6.0 * t)
            }
            val amp = (wave * attack * decay * tailFade * 23500.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = amp.toShort()
        }
        return samples
    }

    internal fun synthesizeOnlineChime(): ShortArray {
        val count = ((SAMPLE_RATE * 280L) / 1000L).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        val half = count / 2
        for (i in 0 until count) {
            val isSecond = i >= half
            val localT = if (isSecond) {
                (i - half).toDouble() / (count - half).coerceAtLeast(1)
            } else {
                i.toDouble() / half.coerceAtLeast(1)
            }
            val freq = if (isSecond) 1046.5 else 783.99
            val attack = (localT / 0.05).coerceIn(0.0, 1.0)
            val decay = exp(-3.2 * localT)
            val phase = 2.0 * PI * freq * i / SAMPLE_RATE
            val wave = sin(phase) * 0.76 + sin(phase * 2.0) * 0.24
            val amp = (wave * attack * decay * 18500.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = amp.toShort()
        }
        return samples
    }

    internal fun synthesizeAmbientLoop(mode: AmbientMode): ShortArray {
        // Exact 2-second seamless loop
        val count = SAMPLE_RATE * 2
        val samples = ShortArray(count)
        val rng = Random(42)
        var filteredNoise = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = when (mode) {
                AmbientMode.WARM_PURR -> {
                    val mod = 0.45 + 0.55 * sin(2.0 * PI * 26.0 * t)
                    val breath = 0.8 + 0.2 * sin(2.0 * PI * 0.5 * t)
                    val base = sin(2.0 * PI * 110.0 * t) * 0.55 +
                        sin(2.0 * PI * 220.0 * t) * 0.30 +
                        sin(2.0 * PI * 55.0 * t) * 0.15
                    base * mod * breath * 0.65
                }

                AmbientMode.SOFT_RAIN -> {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    filteredNoise = filteredNoise * 0.88 + white * 0.12
                    val swell = 0.85 + 0.15 * sin(2.0 * PI * 0.5 * t)
                    filteredNoise * swell * 1.4
                }

                AmbientMode.NIGHT_HUM -> {
                    val drone = sin(2.0 * PI * 196.0 * t) * 0.40 +
                        sin(2.0 * PI * 293.5 * t) * 0.25
                    val shimmer = sin(2.0 * PI * 1320.0 * t) *
                        (0.5 + 0.5 * sin(2.0 * PI * 4.0 * t)).let { if (it > 0.88) 0.16 else 0.0 }
                    (drone + shimmer) * 0.55
                }

                AmbientMode.COZY_HEARTH -> {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    filteredNoise = filteredNoise * 0.94 + white * 0.06
                    val emberGlow = sin(2.0 * PI * 68.0 * t) * 0.22 +
                        sin(2.0 * PI * 102.0 * t) * 0.10
                    val crackleGate = if (rng.nextDouble() > 0.9965) (rng.nextDouble() * 0.55) else 0.0
                    val swell = 0.82 + 0.18 * sin(2.0 * PI * 0.5 * t)
                    (filteredNoise * 1.45 + emberGlow + crackleGate) * swell
                }
            }
            val amp = (wave * 13500.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = amp.toShort()
        }
        return samples
    }

    internal fun synthesizeChime(freqHz: Float): ShortArray {
        val count = ((SAMPLE_RATE * 180L) / 1000L).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val attack = (t / 0.05).coerceIn(0.0, 1.0)
            val decay = exp(-3.4 * t)
            val phase = 2.0 * PI * freqHz * i / SAMPLE_RATE
            val wave = sin(phase) * 0.80 + sin(phase * 2.0) * 0.20
            val amp = (wave * attack * decay * 21000.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = amp.toShort()
        }
        return samples
    }

    internal fun synthesizePianoNote(
        freqHz: Float,
        durationMs: Long = 260L,
        voice: PianoVoice = PianoVoice.BELL_CHIME
    ): ShortArray {
        val safeDuration = durationMs.coerceIn(80L, 1000L)
        val count = ((SAMPLE_RATE * safeDuration) / 1000L).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        var meowPhase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val attack = (t / 0.04).coerceIn(0.0, 1.0)
            val tailFade = ((1.0 - t) / 0.12).coerceIn(0.0, 1.0)
            val phase = 2.0 * PI * freqHz * i / SAMPLE_RATE

            val (wave, decay) = when (voice) {
                PianoVoice.BELL_CHIME -> {
                    val w = sin(phase) * 0.68 + sin(phase * 2.0) * 0.22 + sin(phase * 3.0) * 0.10
                    w to exp(-2.8 * t)
                }
                PianoVoice.PURR_ORGAN -> {
                    val trem = 0.85 + 0.15 * sin(2.0 * PI * 6.0 * i / SAMPLE_RATE)
                    val w = (sin(phase * 0.5) * 0.42 + sin(phase) * 0.42 + sin(phase * 2.0) * 0.16) * trem
                    w to exp(-1.6 * t)
                }
                PianoVoice.CHIP_ARCADE -> {
                    val w = sin(phase) * 0.65 + sin(phase * 3.0) * 0.25 + sin(phase * 5.0) * 0.10
                    w to exp(-3.4 * t)
                }
                PianoVoice.MEOW_SYNTH -> {
                    val bend = if (t < 0.35) 1.0 + 0.18 * (t / 0.35) else 1.18 - 0.22 * ((t - 0.35) / 0.65)
                    meowPhase += 2.0 * PI * (freqHz * bend) / SAMPLE_RATE
                    val w = sin(meowPhase) * 0.72 + sin(meowPhase * 2.0) * 0.20 + sin(meowPhase * 3.0) * 0.08
                    w to exp(-2.2 * t)
                }
            }
            val amp = (wave * attack * decay * tailFade * 21500.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = amp.toShort()
        }
        return samples
    }
}
