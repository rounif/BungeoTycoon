package com.example.bungeotycoon.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.bungeotycoon.game.GameViewModel
import com.example.bungeotycoon.game.TAG
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    vm: GameViewModel,
    onExit: () -> Unit,
    onCleared: () -> Unit,
) {
    val isResumed = rememberIsResumed(vm)
    // 세 루프 모두 이 값 하나를 key로 쓴다. false가 되는 순간 전부 취소된다.
    val running = isResumed && !vm.isPaused && !vm.isCleared

    BackHandler { onExit() }

    // [코루틴 1] 생산 루프: 1초마다 알바생이 붕어빵을 굽는다
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var tick = 0
        runLogged("생산 루프") {
            while (true) {
                delay(1_000)
                vm.produceTick()
                tick++
                Log.d(TAG, "[생산 루프] tick=$tick 재고=${vm.stock}")
            }
        }
    }

    // [코루틴 2] 손님 루프: 간판 레벨에 따라 일정 간격으로 손님이 온다
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        runLogged("손님 루프") {
            while (true) {
                delay(vm.customerIntervalMs())
                val joined = vm.spawnCustomer()
                Log.d(TAG, "[손님 루프] 도착 joined=$joined 대기열=${vm.customers.size}")
            }
        }
    }

    // [코루틴 3] 프레임 루프: 게임 시간을 흘리고, 인내심 체크와 판매를 한다
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var lastNanos = -1L
        var frames = 0
        runLogged("프레임 루프") {
            while (true) {
                withFrameNanos { now ->
                    val dtMs = if (lastNanos < 0) 0L else (now - lastNanos) / 1_000_000
                    lastNanos = now
                    vm.onFrame(dtMs)
                }
                frames++
                if (frames % 120 == 0) {
                    Log.d(TAG, "[프레임 루프] frames=$frames gameTime=${vm.gameTimeMs}ms")
                }
            }
        }
    }

    // [코루틴 4] 클리어 감지: 2호점을 열면 클리어 화면으로 이동
    LaunchedEffect(vm.isCleared) {
        if (vm.isCleared) {
            Log.d(TAG, "[클리어] 2호점 오픈 -> 클리어 화면으로 이동")
            onCleared()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            StatusBar(
                money = vm.money,
                stock = vm.stock,
                maxStock = vm.maxStock,
                perSec = vm.breadPerSec,
                price = vm.pricePerBread,
                onPause = vm::togglePause,
            )
            CustomerQueue(
                customers = vm.customers,
                gameTimeMs = { vm.gameTimeMs },
                lost = vm.lostCustomers,
            )
            BakeButton(perTap = vm.breadPerTap, onBake = vm::bake)
            UpgradeList(
                money = vm.money,
                levelOf = vm::level,
                onBuy = { vm.buy(it) },
                modifier = Modifier.weight(1f),
            )
            SecondStoreButton(money = vm.money, onOpen = vm::openSecondStore)
        }

        if (vm.isPaused) {
            PauseOverlay(onResume = vm::togglePause, onExit = onExit)
        }
        vm.offlineReward?.let { reward ->
            OfflineRewardDialog(reward = reward, onDismiss = vm::dismissOfflineReward)
        }
    }
}

/** 시작/취소/종료를 Logcat에 남기는 래퍼. 취소 증명용. */
private suspend fun runLogged(name: String, body: suspend () -> Unit) {
    Log.d(TAG, "[$name] 시작")
    try {
        body()
    } catch (e: CancellationException) {
        Log.d(TAG, "[$name] 취소됨: ${e.message}")
        throw e
    } finally {
        Log.d(TAG, "[$name] 종료")
    }
}

/** 앱이 RESUMED 상태인지 State로 돌려준다. 백그라운드 진입/복귀 시각도 ViewModel에 알린다. */
@Composable
private fun rememberIsResumed(vm: GameViewModel): Boolean {
    val owner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    resumed = true
                    vm.onForeground(System.currentTimeMillis())
                }
                Lifecycle.Event.ON_PAUSE -> {
                    resumed = false
                    vm.onBackground(System.currentTimeMillis())
                }
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}
