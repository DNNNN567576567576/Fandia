package app.fandia.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object Player {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var track: AudioTrack? = null

    /** Plays the chord low string (3) to high (1); [gapMs] apart. */
    fun play(frets: List<Int>, gapMs: Int) = playMidis((2 downTo 0).map { Instrument.midi(it, frets[it]) }, gapMs)

    fun playMidis(midis: List<Int>, gapMs: Int) {
        job?.cancel()
        job = scope.launch {
            var next: AudioTrack? = null
            try {
                val pcm = Synth.chord(midis, gapMs)
                // shortcut: one static AudioTrack per chord; the metronome has its own track, so the two do not interfere
                next = staticTrack(pcm)
                synchronized(this@Player) {
                    if (!isActive) return@synchronized next.release()
                    track?.run { stop(); release() }
                    next.write(pcm, 0, pcm.size)
                    next.play()
                    track = next
                }
            } catch (e: Exception) {
                Log.w("FandiaPlayer", "playback failed", e)
                next?.release()
            }
        }
    }
}

internal fun staticTrack(pcm: ShortArray): AudioTrack = AudioTrack.Builder()
    .setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
    )
    .setAudioFormat(
        AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(Synth.SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build(),
    )
    .setBufferSizeInBytes(pcm.size * 2)
    .setTransferMode(AudioTrack.MODE_STATIC)
    .build()
