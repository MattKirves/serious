package com.tapserious.todos.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.tapserious.todos.R
import kotlin.random.Random

enum class Sfx(val res: Int) {
    SLAP_1(R.raw.slap_1), SLAP_2(R.raw.slap_2), SLAP_3(R.raw.slap_3), SLAP_4(R.raw.slap_4),
    CRACK(R.raw.crack), BREAK(R.raw.table_break), EXPLOSION(R.raw.explosion),
    POP(R.raw.pop), COMBO(R.raw.combo), ZAP(R.raw.zap), FANFARE(R.raw.fanfare),
}

/** Efeitos sonoros (todos gerados por síntese, sem direitos de terceiros). */
class SoundManager(context: Context) {

    var enabled: Boolean = true

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = HashMap<Sfx, Int>()
    private val loaded = HashSet<Int>()
    private var lastSlapAt = 0L
    private val slaps = listOf(Sfx.SLAP_1, Sfx.SLAP_2, Sfx.SLAP_3, Sfx.SLAP_4)

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) synchronized(loaded) { loaded += sampleId }
        }
        Sfx.entries.forEach { ids[it] = pool.load(context, it.res, 1) }
    }

    fun play(sfx: Sfx, volume: Float = 1f, rate: Float = 1f) {
        if (!enabled) return
        val id = ids[sfx] ?: return
        if (!synchronized(loaded) { id in loaded }) return
        pool.play(id, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    /** Estalo variado: amostra aleatória + pitch aleatório para não ficar monótono. */
    fun slap(critical: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (!critical && now - lastSlapAt < 30) return
        lastSlapAt = now
        val rate = if (critical) Random.nextDouble(0.72, 0.85).toFloat() else Random.nextDouble(0.88, 1.18).toFloat()
        play(slaps.random(), if (critical) 1f else 0.85f, rate)
    }
}
