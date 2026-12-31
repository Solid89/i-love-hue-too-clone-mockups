package com.madder.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import madder.Board
import madder.Synth

/** Plays the engine's synthesized sounds. The sound itself is made by the shared engine; this only hands it to Android. */
class SoundPlayer {
    var muted = false
    private val work = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private val cache = HashMap<String, ShortArray>()

    private fun pcm(a: FloatArray): ShortArray = ShortArray(a.size) { (a[it].coerceIn(-1f, 1f) * 32767f).toInt().toShort() }

    private fun play(key: String, after: Double, make: () -> FloatArray) {
        if (muted) return
        work.execute {
            val s = cache.getOrPut(key) { pcm(make()) }
            val go = Runnable { if (!muted) start(s) }
            if (after <= 0) go.run() else ui.postDelayed(go, (after * 1000).toLong())
        }
    }

    private fun start(samples: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Synth.rate.toInt()).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.setNotificationMarkerPosition(samples.size - 1)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack) { t.release() }
                override fun onPeriodicNotification(t: AudioTrack) {}
            }, ui)
            track.play()
        } catch (_: Exception) {
            // no sound is better than a crash
        }
    }

    /** One tile note. Lighter colors sound higher. */
    fun note(lightness: Double, volume: Double = 0.026, right: Boolean = false, after: Double = 0.0) {
        val step = Synth.step(lightness)
        play("n$step/$volume/$right", after) { Synth.tile(step, volume, right) }
    }

    fun fanfare(board: Board, star: Boolean) {
        val l = board.labs.map { it[0] }
        play("f${board.id}/$star", 0.0) { Synth.fanfare(l, star) }
    }
}
