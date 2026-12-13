package com.example.bungeotycoon.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bungeotycoon.game.GameViewModel
import com.example.bungeotycoon.game.Screen

val Brown = Color(0xFF6D4C41)
val Dough = Color(0xFFFFF4E0)

@Composable
fun BungeoTycoonApp(vm: GameViewModel = viewModel()) {
    var screen by rememberSaveable { mutableStateOf(Screen.TITLE) }

    MaterialTheme(colorScheme = lightColorScheme(primary = Brown, secondary = Color(0xFFE0A040))) {
        Surface(Modifier.fillMaxSize(), color = Dough) {
            when (screen) {
                Screen.TITLE -> TitleScreen(
                    canContinue = vm.totalSold > 0 && !vm.isCleared,
                    onContinue = { screen = Screen.GAME },
                    onNewGame = {
                        vm.reset()
                        screen = Screen.GAME
                    },
                )

                Screen.GAME -> GameScreen(
                    vm = vm,
                    onExit = {
                        vm.resume()
                        screen = Screen.TITLE
                    },
                    onCleared = { screen = Screen.CLEAR },
                )

                Screen.CLEAR -> ClearScreen(
                    totalSold = vm.totalSold,
                    lostCustomers = vm.lostCustomers,
                    onRestart = {
                        vm.reset()
                        screen = Screen.TITLE
                    },
                )
            }
        }
    }
}
