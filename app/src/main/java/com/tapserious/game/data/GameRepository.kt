package com.tapserious.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tapserious.game.game.Progress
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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tap_serious")

data class Settings(val sound: Boolean = true, val vibration: Boolean = true)

/** Persistência local (DataStore). Escritas são agrupadas: só a última versão pendente é gravada. */
class GameRepository(context: Context, private val scope: CoroutineScope) {

    private val store = context.applicationContext.dataStore

    private object K {
        val SCORE = longPreferencesKey("score")
        val BEST = longPreferencesKey("best_score")
        val TAPS = longPreferencesKey("total_taps")
        val POINTS = longPreferencesKey("total_points")
        val TABLES = longPreferencesKey("tables_destroyed")
        val COMBO = intPreferencesKey("highest_combo")
        val MILESTONES = stringPreferencesKey("milestones")
        val DAMAGE = intPreferencesKey("table_damage")
        val INSPECTION = booleanPreferencesKey("table_inspection")
        val SOUND = booleanPreferencesKey("sound_on")
        val VIBRATION = booleanPreferencesKey("vibration_on")
    }

    private val data: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val settings: Flow<Settings> = data.map {
        Settings(sound = it[K.SOUND] ?: true, vibration = it[K.VIBRATION] ?: true)
    }

    private val pending = MutableStateFlow<Progress?>(null)

    init {
        scope.launch(Dispatchers.IO) {
            pending.filterNotNull().collect { p -> write(p) }
        }
    }

    suspend fun loadProgress(): Progress = data.map { it.toProgress() }.first()

    /** Pede gravação assíncrona (não bloqueia o jogo). */
    fun saveProgress(progress: Progress) {
        pending.value = progress
    }

    fun setSound(on: Boolean) {
        scope.launch(Dispatchers.IO) { store.edit { it[K.SOUND] = on } }
    }

    fun setVibration(on: Boolean) {
        scope.launch(Dispatchers.IO) { store.edit { it[K.VIBRATION] = on } }
    }

    private suspend fun write(p: Progress) {
        try {
            store.edit {
                it[K.SCORE] = p.score
                it[K.BEST] = p.bestScore
                it[K.TAPS] = p.totalTaps
                it[K.POINTS] = p.totalPoints
                it[K.TABLES] = p.tablesDestroyed
                it[K.COMBO] = p.highestCombo
                it[K.MILESTONES] = p.milestones.sorted().joinToString(",")
                it[K.DAMAGE] = p.tableDamage
                it[K.INSPECTION] = p.tableInspection
            }
        } catch (_: IOException) {
            // Falha de escrita não pode crashar o jogo; a próxima gravação tenta de novo.
        }
    }

    private fun Preferences.toProgress() = Progress(
        score = this[K.SCORE] ?: 0L,
        bestScore = this[K.BEST] ?: 0L,
        totalTaps = this[K.TAPS] ?: 0L,
        totalPoints = this[K.POINTS] ?: 0L,
        tablesDestroyed = this[K.TABLES] ?: 0L,
        highestCombo = this[K.COMBO] ?: 0,
        milestones = (this[K.MILESTONES] ?: "").split(',').mapNotNull { it.trim().toIntOrNull() }.toSet(),
        tableDamage = this[K.DAMAGE] ?: 0,
        tableInspection = this[K.INSPECTION] ?: false,
    )
}
