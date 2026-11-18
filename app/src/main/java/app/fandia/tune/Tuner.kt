package app.fandia.tune

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

object Tuner {
    private const val RATE = 44100
    private const val WINDOW = 4096
    private const val HOP = 2048
    private const val SILENT_HOPS = 11 // ~0.5 s
    private const val MEDIAN_OF = 5

    /** Records while collected (cancel to stop). Emits a smoothed reading per hop; null = no pitch. Needs RECORD_AUDIO. */
    @SuppressLint("MissingPermission")
    fun readings(): Flow<Pitch?> = flow {
        val rec = open() ?: return@flow
        try {
            rec.startRecording()
            val win = FloatArray(WINDOW)
            val hop = ShortArray(HOP)
            val history = ArrayDeque<Double>()
            var misses = 0
            while (true) {
                if (rec.read(hop, 0, HOP) != HOP) break
                System.arraycopy(win, HOP, win, 0, WINDOW - HOP)
                for (i in 0 until HOP) win[WINDOW - HOP + i] = hop[i] / 32768f
                val hz = Yin.detect(win, RATE)
                if (hz != null) {
                    misses = 0
                    history.addLast(hz)
                    if (history.size > MEDIAN_OF) history.removeFirst()
                } else if (++misses >= SILENT_HOPS) {
                    history.clear()
                }
                emit(history.sorted().let { if (it.isEmpty()) null else pitchOf(it[it.size / 2]) })
            }
        } finally {
            rec.release()
        }
    }.flowOn(Dispatchers.Default)

    @SuppressLint("MissingPermission")
    private fun open(): AudioRecord? {
        val size = maxOf(AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), HOP * 4)
        for (source in intArrayOf(MediaRecorder.AudioSource.UNPROCESSED, MediaRecorder.AudioSource.MIC)) {
            val rec = runCatching {
                AudioRecord(source, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            }.getOrNull() ?: continue
            if (rec.state == AudioRecord.STATE_INITIALIZED) return rec
            rec.release()
        }
        return null
    }
}
