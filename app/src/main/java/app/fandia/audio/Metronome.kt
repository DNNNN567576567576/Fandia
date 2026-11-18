package app.fandia.audio

import android.media.AudioTrack
import android.util.Log
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/** Loops one bar of clicks on its own static track, so timing is sample-exact and independent of [Player]. */
class Metronome {
    private var track: AudioTrack? = null
    var framesPerBar = 1
        private set

    /** Returns false (and stays silent) if the audio track could not be started. */
    fun start(bpm: Int, beats: Int): Boolean {
        stop()
        val pcm = bar(bpm, beats)
        framesPerBar = pcm.size
        var t: AudioTrack? = null
        return try {
            t = staticTrack(pcm)
            t.write(pcm, 0, pcm.size)
            t.setLoopPoints(0, pcm.size, -1)
            t.play()
            track = t
            true
        } catch (e: Exception) {
            Log.w("FandiaMetronome", "start failed", e)
            t?.release()
            false
        }
    }

    fun stop() {
        track?.run { stop(); release() }
        track = null
    }

    /** Position inside the bar, in frames. */
    fun position(): Int = (track?.playbackHeadPosition ?: 0) % framesPerBar

    companion object {
        private const val CLICK_MS = 25

        fun bar(bpm: Int, beats: Int): ShortArray {
            val rate = Synth.SAMPLE_RATE
            val total = (60.0 / bpm * beats * rate).roundToInt()
            val out = ShortArray(total)
            val len = rate * CLICK_MS / 1000
            for (b in 0 until beats) {
                val start = (b.toLong() * total / beats).toInt()
                val hz = if (b == 0) 1800.0 else 1200.0
                val gain = if (b == 0) 0.9 else 0.5
                for (i in 0 until minOf(len, total - start)) {
                    out[start + i] = (gain * exp(-i * 5.0 / len) * sin(2 * PI * hz * i / rate) * Short.MAX_VALUE).toInt().toShort()
                }
            }
            return out
        }
    }
}
