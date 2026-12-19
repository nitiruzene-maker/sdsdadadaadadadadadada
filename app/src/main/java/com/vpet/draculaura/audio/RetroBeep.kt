package com.vpet.draculaura.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Sintetizador de bips retrô estilo LCD (onda quadrada piezo) usando AudioTrack em tempo real.
 * 100% offline, sem depender de arquivos .mp3 ou .wav externos.
 */
object RetroBeep {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    enum class Kind(val notes: List<Pair<Int, Int>>) {
        NAV(listOf(1120 to 38)),
        CONFIRM(listOf(880 to 42, 0 to 14, 1320 to 58)),
        CANCEL(listOf(784 to 42, 0 to 14, 523 to 62)),
        EAT(listOf(660 to 55, 0 to 20, 880 to 55, 0 to 20, 990 to 75)),
        HAPPY(listOf(784 to 55, 0 to 16, 988 to 55, 0 to 16, 1175 to 55, 0 to 16, 1568 to 110)),
        ANGRY(listOf(320 to 90, 0 to 20, 260 to 120)),
        SICK(listOf(440 to 110, 0 to 25, 392 to 110, 0 to 25, 330 to 160)),
        CLEAN(listOf(1046 to 40, 0 to 12, 1318 to 40, 0 to 12, 1568 to 70)),
        HEAL(listOf(523 to 65, 0 to 15, 659 to 65, 0 to 15, 784 to 65, 0 to 15, 1046 to 120)),
        EVOLVE(listOf(523 to 70, 0 to 18, 659 to 70, 0 to 18, 784 to 70, 0 to 18, 1046 to 90, 0 to 18, 1568 to 180)),
        ALERT(listOf(1480 to 65, 0 to 45, 1480 to 65)),
        WIN(listOf(784 to 75, 0 to 15, 1046 to 75, 0 to 15, 1318 to 75, 0 to 15, 1568 to 140)),
        LOSE(listOf(494 to 90, 0 to 20, 440 to 90, 0 to 20, 349 to 150)),
        COUNT_BAT(listOf(1397 to 45, 0 to 14, 1760 to 85)),
        SLEEP(listOf(523 to 95, 0 to 25, 392 to 140))
    }

    fun play(kind: Kind) {
        if (!enabled) return
        scope.launch {
            runCatching {
                val samples = synthesizeSquareSequence(kind.notes)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                val totalMs = kind.notes.sumOf { it.second }.toLong() + 40L
                Thread.sleep(totalMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeSquareSequence(notes: List<Pair<Int, Int>>): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        val pcm = ShortArray(totalSamples)
        var cursor = 0
        val amp = 6500
        for ((freq, durMs) in notes) {
            val count = (SAMPLE_RATE * durMs) / 1000
            if (freq <= 0) {
                cursor += count
                continue
            }
            val period = SAMPLE_RATE.toDouble() / freq.toDouble()
            for (i in 0 until count) {
                val phase = (i % period) / period
                val env = when {
                    i < 48 -> i / 48.0
                    i > count - 96 -> (count - i) / 96.0
                    else -> 1.0
                }.coerceIn(0.0, 1.0)
                val sample = if (phase < 0.5) amp else -amp
                pcm[cursor + i] = (sample * env).toInt().toShort()
            }
            cursor += count
        }
        return pcm
    }
}
