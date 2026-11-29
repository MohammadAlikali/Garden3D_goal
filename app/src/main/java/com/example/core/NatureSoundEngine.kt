package com.example.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.models.UserSettings
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 100% offline nature sound synthesizer using Android AudioTrack.
 * Generates gentle wind, flowing stream water, soft rain, songbird chirps,
 * and night crickets without external or copyrighted audio files.
 * Never autoplays; only runs when explicitly enabled by the user.
 */
class NatureSoundEngine {

  @Volatile private var running = false
  @Volatile private var settings = UserSettings()
  private var thread: Thread? = null

  fun updateSettings(newSettings: UserSettings) {
    settings = newSettings
    if (newSettings.soundEnabled && !running) {
      start()
    } else if (!newSettings.soundEnabled && running) {
      stop()
    }
  }

  @Synchronized
  fun start() {
    if (running) return
    running = true
    thread = Thread({
      val sampleRate = 22050
      val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      ).coerceAtLeast(2048)

      val track = runCatching {
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(minBuf)
          .setTransferMode(AudioTrack.MODE_STREAM)
          .build()
      }.getOrNull()

      if (track == null) {
        running = false
        return@Thread
      }

      val buffer = ShortArray(1024)
      var pinkState = 0f
      var windLp = 0f
      var waterLp1 = 0f
      var waterLp2 = 0f
      var lfoPhase = 0.0
      var birdTimer = sampleRate * 2
      var birdFreq = 2400.0
      var birdPhase = 0.0
      var birdEnv = 0f
      var insectPhase = 0.0
      var insectEnvPhase = 0.0

      runCatching { track.play() }

      while (running) {
        val s = settings
        val master = s.masterVolume.coerceIn(0f, 1f)
        if (!s.soundEnabled || master <= 0.001f) {
          Thread.sleep(60)
          continue
        }

        for (i in buffer.indices) {
          val white = Random.nextFloat() * 2f - 1f
          pinkState = 0.96f * pinkState + 0.04f * white

          // Wind: slow LFO-modulated low-pass noise
          lfoPhase += (2.0 * PI * 0.14) / sampleRate
          if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI
          val windMod = 0.55f + 0.45f * sin(lfoPhase).toFloat()
          windLp = 0.985f * windLp + 0.015f * pinkState
          val windSample = windLp * windMod * s.windVolume * 0.55f

          // Flowing stream: band-limited babble
          waterLp1 = 0.90f * waterLp1 + 0.10f * white
          waterLp2 = 0.97f * waterLp2 + 0.03f * waterLp1
          val stream = (waterLp1 - waterLp2) * s.waterVolume * 0.40f

          // Light rain: crisp soft hiss
          val rainSample = (white * 0.35f + pinkState * 0.45f) * s.rainVolume * 0.25f

          // Occasional soft songbird chirp
          if (birdTimer > 0) {
            birdTimer--
          } else if (birdEnv <= 0.001f && s.birdsVolume > 0.05f) {
            birdFreq = 1900.0 + Random.nextDouble() * 1400.0
            birdEnv = 1.0f
            birdTimer = sampleRate * (2 + Random.nextInt(4))
          }
          var birdSample = 0f
          if (birdEnv > 0.001f) {
            birdPhase += (2.0 * PI * (birdFreq + 320.0 * sin(birdEnv * 18.0))) / sampleRate
            birdSample = sin(birdPhase).toFloat() * birdEnv * s.birdsVolume * 0.14f
            birdEnv *= 0.9992f
          }

          // Night crickets pulse
          var insectSample = 0f
          if (s.insectsVolume > 0.02f) {
            insectPhase += (2.0 * PI * 4100.0) / sampleRate
            insectEnvPhase += (2.0 * PI * 3.5) / sampleRate
            val pulse = ((sin(insectEnvPhase) + 1.0) * 0.5).toFloat()
            insectSample = sin(insectPhase).toFloat() * pulse * pulse * s.insectsVolume * 0.05f
          }

          val mixed = ((windSample + stream + rainSample + birdSample + insectSample) * master)
            .coerceIn(-0.95f, 0.95f)
          buffer[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }

        val written = runCatching { track.write(buffer, 0, buffer.size) }.getOrDefault(-1)
        if (written < 0) break
      }

      runCatching {
        track.stop()
        track.release()
      }
    }, "LifeGardenAudioThread").apply {
      isDaemon = true
      start()
    }
  }

  @Synchronized
  fun stop() {
    running = false
    thread?.interrupt()
    thread = null
  }
}
