package com.tapserious.todos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tapserious.todos.ui.screens.AboutScreen
import com.tapserious.todos.ui.screens.MenuScreen
import com.tapserious.todos.ui.screens.PlayScreen
import com.tapserious.todos.ui.screens.SettingsScreen
import com.tapserious.todos.ui.screens.StatsScreen
import com.tapserious.todos.ui.theme.TodosTheme
import com.tapserious.todos.vm.GameViewModel

enum class Screen { MENU, PLAY, STATS, SETTINGS, ABOUT }

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Só na versão de teste (debug): o smoke test do CI multiplica os toques do adb, que são lentos.
        if (BuildConfig.DEBUG) vm.debugTapMultiplier = intent.getIntExtra("smoke_tap_mult", 1).coerceIn(1, 20)
        setContent {
            TodosTheme {
                var screen by rememberSaveable { mutableStateOf(Screen.MENU) }
                val toMenu = { screen = Screen.MENU }
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.96f)) togetherWith fadeOut(tween(120)) },
                    label = "nav",
                ) { s ->
                    when (s) {
                        Screen.MENU -> MenuScreen(
                            vm,
                            onPlay = { screen = Screen.PLAY },
                            onStats = { screen = Screen.STATS },
                            onSettings = { screen = Screen.SETTINGS },
                            onAbout = { screen = Screen.ABOUT },
                        )
                        Screen.PLAY -> PlayScreen(vm, onExit = toMenu)
                        Screen.STATS -> StatsScreen(vm, onBack = toMenu)
                        Screen.SETTINGS -> SettingsScreen(vm, onBack = toMenu)
                        Screen.ABOUT -> AboutScreen(onBack = toMenu)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onStart()
    }

    override fun onStop() {
        vm.onStop()
        super.onStop()
    }
}
