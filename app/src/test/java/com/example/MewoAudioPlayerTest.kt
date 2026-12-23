package com.example

import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MewoAudioPlayerTest {

    @Test
    fun synthesizedSoundsProduceAudibleWaveforms() {
        MewoSound.entries.forEach { sound ->
            val pcm = MewoAudioPlayer.synthesizeSound(sound)
            assertTrue(pcm.isNotEmpty())
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $sound, got $peak", peak > 10000)
        }
    }

    @Test
    fun synthesizedChimesProduceAudibleWaveforms() {
        listOf(523.25f, 659.25f, 783.99f, 1046.5f).forEach { freq ->
            val pcm = MewoAudioPlayer.synthesizeChime(freq)
            assertTrue(pcm.isNotEmpty())
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $freq Hz, got $peak", peak > 10000)
        }
    }

    @Test
    fun synthesizedPianoNotesHaveExpectedLengthAndPeak() {
        val pcm = MewoAudioPlayer.synthesizePianoNote(523.25f, 260L)
        assertTrue("Expected ~11466 samples, got ${pcm.size}", pcm.size in 11000..12000)
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible piano peak, got $peak", peak > 10000)
    }

    @Test
    fun synthesizedPianoVoicesAllProduceAudibleWaveforms() {
        com.example.badges.PianoVoice.entries.forEach { voice ->
            val pcm = MewoAudioPlayer.synthesizePianoNote(
                freqHz = 523.25f,
                durationMs = 260L,
                voice = voice
            )
            assertTrue("Expected non-empty PCM for $voice", pcm.isNotEmpty())
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $voice, got $peak", peak > 10000)
        }
    }

    @Test
    fun synthesizedBongoAndChimeAndAmbientLoopsProduceAudibleWaveforms() {
        com.example.audio.BongoSound.entries.forEach { bongo ->
            val pcm = MewoAudioPlayer.synthesizeBongo(bongo)
            assertTrue("Expected non-empty bongo PCM for $bongo", pcm.isNotEmpty())
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $bongo, got $peak", peak > 8000)
        }

        val chimePcm = MewoAudioPlayer.synthesizeOnlineChime()
        assertTrue(chimePcm.isNotEmpty())
        assertTrue(chimePcm.maxOf { abs(it.toInt()) } > 8000)

        com.example.audio.AmbientMode.entries.forEach { mode ->
            val loopPcm = MewoAudioPlayer.synthesizeAmbientLoop(mode)
            assertTrue("Expected 2s loop PCM for $mode", loopPcm.size == 44100 * 2)
            val peak = loopPcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $mode, got $peak", peak > 3000)
        }
    }

    @Test
    fun sfxMixerCapsVoicesAndMixesBongoHitsSafely() {
        MewoAudioPlayer.resetVoicesForTest()
        val kick = MewoAudioPlayer.synthesizeBongo(com.example.audio.BongoSound.PURR_KICK)
        val sparkle = MewoAudioPlayer.synthesizeBongo(com.example.audio.BongoSound.SPARKLE_BELL)

        // Rapidly enqueue 25 simultaneous hits (simulating loop + spamming Purr/Sparkle)
        var maxCount = 0
        repeat(25) { idx ->
            val count = MewoAudioPlayer.enqueueVoiceForTest(if (idx % 2 == 0) kick else sparkle)
            if (count > maxCount) maxCount = count
        }
        assertTrue("Voice pool should remain bounded at <= 8, got $maxCount", maxCount <= 8)

        val out = ShortArray(1024)
        var frames = 0
        while (MewoAudioPlayer.fillMixedFrame(out)) {
            frames++
            assertTrue(frames < 50)
        }
        assertTrue("Expected multiple mixed audio frames, got $frames", frames >= 8)
        MewoAudioPlayer.resetVoicesForTest()
    }

    @Test
    fun sfxMixerAppliesSoftHeadroomLimiterWithoutOverflow() {
        MewoAudioPlayer.resetVoicesForTest()
        val singleVoice = shortArrayOf(10000, -10000, 28000, -28000)
        MewoAudioPlayer.enqueueVoiceForTest(singleVoice)
        val outSingle = ShortArray(4)
        assertTrue(MewoAudioPlayer.fillMixedFrame(outSingle))
        assertTrue(outSingle[0] == 10000.toShort())
        assertTrue(outSingle[1] == (-10000).toShort())
        assertTrue(outSingle[2] == 28000.toShort())
        assertTrue(outSingle[3] == (-28000).toShort())

        MewoAudioPlayer.resetVoicesForTest()
        val hotVoice = shortArrayOf(20000, -20000, 30000, -30000)
        repeat(8) {
            MewoAudioPlayer.enqueueVoiceForTest(hotVoice)
        }
        val outHot = ShortArray(4)
        assertTrue(MewoAudioPlayer.fillMixedFrame(outHot))
        assertTrue("Positive peak should compress cleanly into 28001..32767, got ${outHot[0]}", outHot[0] in 28001..32767)
        assertTrue("Negative peak should compress cleanly into -32767..-28001, got ${outHot[1]}", outHot[1] in -32767..-28001)
        assertTrue("Extreme positive peak should compress cleanly, got ${outHot[2]}", outHot[2] in 28001..32767)
        assertTrue("Extreme negative peak should compress cleanly, got ${outHot[3]}", outHot[3] in -32767..-28001)
        MewoAudioPlayer.resetVoicesForTest()
    }

    @Test
    fun ambientStateUpdatesModeVolumeAndTimerSafely() {
        MewoAudioPlayer.stopAmbient()
        MewoAudioPlayer.selectAmbientMode(com.example.audio.AmbientMode.SOFT_RAIN)
        MewoAudioPlayer.setAmbientVolume(0.8f)
        MewoAudioPlayer.setAmbientTimerMinutes(15)

        val updated = MewoAudioPlayer.ambientState.value
        assertTrue(!updated.isPlaying)
        assertTrue(updated.selectedMode == com.example.audio.AmbientMode.SOFT_RAIN)
        assertTrue(abs(updated.volume - 0.8f) < 0.001f)
        assertTrue(updated.timerMinutes == 15)

        // Volume clamps safely above 0.05f
        MewoAudioPlayer.setAmbientVolume(0.0f)
        assertTrue(abs(MewoAudioPlayer.ambientState.value.volume - 0.05f) < 0.001f)

        MewoAudioPlayer.stopAmbient()
        assertTrue(!MewoAudioPlayer.ambientState.value.isPlaying)
        assertTrue(MewoAudioPlayer.ambientState.value.secondsLeft == 0)
    }

    @Test
    fun nyanCatMelodyStepsSynthesizeCleanly() {
        val steps = com.example.ui.settings.NYAN_CAT_MELODY
        assertTrue(steps.size >= 30)
        // Verify opening motif starts with D#5 -> E5 -> F#5 -> B5
        assertTrue(abs(steps[0].freqHz - 622.25f) < 0.1f)
        assertTrue(abs(steps[1].freqHz - 659.25f) < 0.1f)
        assertTrue(abs(steps[2].freqHz - 739.99f) < 0.1f)
        assertTrue(abs(steps[3].freqHz - 987.77f) < 0.1f)
        steps.forEach { step ->
            assertTrue(step.keyIndex in 0..7)
            assertTrue(step.durationMs in 80L..400L)
            assertTrue(step.delayMs >= step.durationMs)
            val pcm = MewoAudioPlayer.synthesizePianoNote(
                freqHz = step.freqHz,
                durationMs = step.durationMs,
                voice = com.example.badges.PianoVoice.MEOW_SYNTH
            )
            assertTrue(pcm.isNotEmpty())
            assertTrue(pcm.maxOf { abs(it.toInt()) } > 8000)
        }
    }
}
