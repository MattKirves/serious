package com.tapserious.game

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
import com.tapserious.game.game.GameViewModel
import com.tapserious.game.ui.screens.AboutScreen
import com.tapserious.game.ui.screens.GameScreen
import com.tapserious.game.ui.screens.MenuScreen
import com.tapserious.game.ui.screens.SettingsScreen
import com.tapserious.game.ui.screens.StatsScreen
import com.tapserious.game.ui.theme.TapSeriousTheme

enum class Screen { MENU, GAME, STATS, SETTINGS, ABOUT }

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TapSeriousTheme {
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
                            onPlay = { screen = Screen.GAME },
                            onStats = { screen = Screen.STATS },
                            onSettings = { screen = Screen.SETTINGS },
                            onAbout = { screen = Screen.ABOUT },
                        )
                        Screen.GAME -> GameScreen(vm, onExit = toMenu)
                        Screen.STATS -> StatsScreen(vm, onBack = toMenu)
                        Screen.SETTINGS -> SettingsScreen(vm, onBack = toMenu)
                        Screen.ABOUT -> AboutScreen(onBack = toMenu)
                    }
                }
            }
        }
    }

    override fun onStop() {
        vm.save()
        super.onStop()
    }
}
