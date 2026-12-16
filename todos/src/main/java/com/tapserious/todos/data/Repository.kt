package com.tapserious.todos.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "eu_tenho_todos")

data class Settings(val sound: Boolean = true, val vibration: Boolean = true)

/** Persistência local (DataStore). O estado do jogo é um único texto; as escritas são agrupadas. */
class Repository(context: Context, private val scope: CoroutineScope) {

    private val store = context.applicationContext.dataStore

    private object K {
        val STATE = stringPreferencesKey("state_v1")
        val SOUND = booleanPreferencesKey("sound_on")
        val VIBRATION = booleanPreferencesKey("vibration_on")
    }

    private val data: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val settings: Flow<Settings> = data.map {
        Settings(sound = it[K.SOUND] ?: true, vibration = it[K.VIBRATION] ?: true)
    }

    private val pending = MutableStateFlow<String?>(null)

    init {
        scope.launch(Dispatchers.IO) {
            pending.filterNotNull().collect { write(it) }
        }
    }

    suspend fun loadState(): String? = data.map { it[K.STATE] }.first()

    /** Gravação assíncrona (não bloqueia o jogo). */
    fun saveState(encoded: String) {
        pending.value = encoded
    }

    /** Gravação imediata (ao sair da app). */
    suspend fun saveNow(encoded: String) = write(encoded)

    fun setSound(on: Boolean) {
        scope.launch(Dispatchers.IO) { store.edit { it[K.SOUND] = on } }
    }

    fun setVibration(on: Boolean) {
        scope.launch(Dispatchers.IO) { store.edit { it[K.VIBRATION] = on } }
    }

    private suspend fun write(encoded: String) {
        try {
            store.edit { it[K.STATE] = encoded }
        } catch (_: IOException) {
            // Falha de escrita não pode crashar o jogo; a próxima gravação tenta de novo.
        }
    }
}
