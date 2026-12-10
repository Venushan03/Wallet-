package com.example.nfc

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object NfcSoundFeedback {
  private const val SAMPLE_RATE = 44100
  private val audioScope = CoroutineScope(Dispatchers.Default)

  /**
   * Bright, ascending harmonic chime (C6 -> E6 -> G6) for NFC payment success.
   */
  fun playSuccessSound() {
    audioScope.launch {
      val notes =
        listOf(
          1046.50 to 110, // C6
          1318.51 to 110, // E6
          1567.98 to 220, // G6
        )
      playSequence(notes, isHarshWave = false)
    }
  }

  /**
   * Low, descending double warning tone (320 Hz -> 220 Hz) for NFC payment denied / error.
   */
  fun playDeniedSound() {
    audioScope.launch {
      val notes =
        listOf(
          310.0 to 170,
          0.0 to 60, // brief gap
          210.0 to 260,
        )
      playSequence(notes, isHarshWave = true)
    }
  }

  private fun playSequence(notes: List<Pair<Double, Int>>, isHarshWave: Boolean) {
    try {
      val totalSamples = notes.sumOf { (_, ms) -> (SAMPLE_RATE * ms) / 1000 }
      if (totalSamples <= 0) return
      val buffer = ShortArray(totalSamples)
      var offset = 0

      notes.forEach { (freqHz, durationMs) ->
        val count = (SAMPLE_RATE * durationMs) / 1000
        for (i in 0 until count) {
          val sample =
            if (freqHz <= 0.0) {
              0.0
            } else {
              val t = i.toDouble() / SAMPLE_RATE
              val progress = i.toDouble() / count
              val envelope =
                when {
                  progress < 0.08 -> progress / 0.08
                  else -> exp(-3.5 * (progress - 0.08))
                }
              val wave =
                if (isHarshWave) {
                  // Saw/square-tinted warning tone for unmistakable denied alert
                  0.65 * sin(2.0 * PI * freqHz * t) +
                    0.25 * sin(2.0 * PI * (freqHz * 2.0) * t) +
                    0.15 * sin(2.0 * PI * (freqHz * 3.0) * t)
                } else {
                  // Pure bell-like chime with gentle octave shimmer
                  0.8 * sin(2.0 * PI * freqHz * t) +
                    0.2 * sin(2.0 * PI * (freqHz * 2.0) * t)
                }
              wave * envelope * 0.65
            }
          if (offset + i < buffer.size) {
            buffer[offset + i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
          }
        }
        offset += count
      }

      val minBufBytes =
        AudioTrack.getMinBufferSize(
          SAMPLE_RATE,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val trackBufferBytes = maxOf(minBufBytes, buffer.size * 2)
      val track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
          .setTransferMode(AudioTrack.MODE_STATIC)
          .setBufferSizeInBytes(trackBufferBytes)
          .build()

      track.write(buffer, 0, buffer.size)
      track.play()
      val totalMs = notes.sumOf { it.second }.toLong() + 120L
      Thread.sleep(totalMs)
      track.stop()
      track.release()
    } catch (_: Throwable) {
      // Ignore audio errors on headless/muted environments
    }
  }
}
