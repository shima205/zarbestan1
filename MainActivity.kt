package com.zarbestan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZarbTheme {
                val vm: AppVM = viewModel()
                App(vm)
            }
        }
    }
}

@Composable
fun App(vm: AppVM) {
    val nav = remember {
        Nav(mutableStateListOf<Screen>(if (vm.profile.onboarded) Screen.Home else Screen.Onboarding))
    }
    BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
    val s = nav.stack.last()
    key(s) {
        when (s) {
            Screen.Onboarding -> OnboardingScreen(vm, nav)
            Screen.Home -> HomeScreen(vm, nav)
            Screen.Learn -> LearnScreen(vm, nav)
            is Screen.Lesson -> LessonScreen(vm, s.table, nav)
            is Screen.Practice -> PracticeScreen(vm, s.table, nav)
            Screen.Games -> GamesScreen(vm, nav)
            Screen.Speed -> SpeedScreen(vm, nav)
            Screen.Memory -> MemoryScreen(vm, nav)
            Screen.Balloon -> BalloonScreen(vm, nav)
            Screen.Dashboard -> DashboardScreen(vm, nav)
            Screen.Settings -> SettingsScreen(vm, nav)
        }
    }
}
