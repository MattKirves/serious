package com.tapserious.game

import android.app.Application
import com.tapserious.game.audio.Haptics
import com.tapserious.game.audio.SoundManager
import com.tapserious.game.data.GameRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Dependências partilhadas da app (injeção manual — o jogo é pequeno). */
class TapSeriousApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val repository by lazy { GameRepository(this, appScope) }
    val sound by lazy { SoundManager(this) }
    val haptics by lazy { Haptics(this) }
}
