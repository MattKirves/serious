package com.tapserious.todos

import android.app.Application
import com.tapserious.todos.audio.Haptics
import com.tapserious.todos.audio.SoundManager
import com.tapserious.todos.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Dependências partilhadas da app (injeção manual). */
class TodosApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val repository by lazy { Repository(this, appScope) }
    val sound by lazy { SoundManager(this) }
    val haptics by lazy { Haptics(this) }
}
