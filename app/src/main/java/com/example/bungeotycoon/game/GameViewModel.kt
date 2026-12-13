package com.example.bungeotycoon.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * 게임 상태와 규칙만 가진다. 시간 흐름(코루틴)은 여기 없고 GameScreen에 있다.
 * 화면 회전이 일어나도 돈/재고가 날아가지 않게 ViewModel에 둔다.
 */
class GameViewModel : ViewModel() {

    var money by mutableLongStateOf(0L)
        private set
    var stock by mutableIntStateOf(0)
        private set
    var totalSold by mutableLongStateOf(0L)
        private set
    var lostCustomers by mutableIntStateOf(0)
        private set

    val levels = mutableStateMapOf<Upgrade, Int>().apply {
        Upgrade.entries.forEach { put(it, 0) }
    }
    val customers = mutableStateListOf<Customer>()

    /** 게임이 실제로 진행된 시간. 일시정지/백그라운드 동안에는 늘지 않는다. */
    var gameTimeMs by mutableLongStateOf(0L)
        private set

    var isPaused by mutableStateOf(false)
        private set
    var isCleared by mutableStateOf(false)
        private set
    var offlineReward by mutableStateOf<Long?>(null)
        private set

    private var backgroundAtMs: Long? = null
    private var nextCustomerId = 0L

    fun level(u: Upgrade): Int = levels[u] ?: 0

    val pricePerBread: Long get() = 500L + 100L * level(Upgrade.RED_BEAN)
    val breadPerTap: Int get() = 1 + level(Upgrade.MOLD)
    val breadPerSec: Int get() = level(Upgrade.WORKER)
    val maxStock: Int get() = 20 + 10 * level(Upgrade.MOLD)

    fun customerIntervalMs(): Long =
        (4_000 * 0.85.pow(level(Upgrade.SIGN))).toLong().coerceAtLeast(800L)

    /** 탭 한 번. 실제로 구워진 개수를 돌려준다(재고가 꽉 차면 0). */
    fun bake(): Int {
        val add = min(breadPerTap, maxStock - stock)
        stock += add
        return add
    }

    /** 생산 루프가 1초마다 부른다. */
    fun produceTick() {
        stock = min(maxStock, stock + breadPerSec)
    }

    /** 손님 루프가 부른다. 대기열이 꽉 차면 false. */
    fun spawnCustomer(): Boolean {
        if (customers.size >= MAX_QUEUE) return false
        customers += Customer(
            id = nextCustomerId++,
            wants = Random.nextInt(1, 4),
            arrivedAtMs = gameTimeMs,
        )
        return true
    }

    /** 프레임 루프가 매 프레임 부른다. dtMs = 지난 프레임과의 간격 */
    fun onFrame(dtMs: Long) {
        gameTimeMs += dtMs

        // 1) 너무 오래 기다린 손님은 떠난다
        val now = gameTimeMs
        val before = customers.size
        customers.removeAll { now - it.arrivedAtMs > it.patienceMs }
        lostCustomers += before - customers.size

        // 2) 맨 앞 손님에게 판매
        val first = customers.firstOrNull() ?: return
        if (stock >= first.wants) {
            stock -= first.wants
            money += first.wants * pricePerBread
            totalSold += first.wants
            customers.removeAt(0)
        }
    }

    fun buy(u: Upgrade): Boolean {
        val cost = u.costAt(level(u))
        if (money < cost) return false
        money -= cost
        levels[u] = level(u) + 1
        return true
    }

    fun openSecondStore() {
        if (money < SECOND_STORE_COST || isCleared) return
        money -= SECOND_STORE_COST
        isCleared = true
    }

    fun togglePause() {
        isPaused = !isPaused
    }

    fun resume() {
        isPaused = false
    }

    fun onBackground(wallClockMs: Long) {
        backgroundAtMs = wallClockMs
    }

    /** 백그라운드에 있던 시간만큼 알바생 생산량의 절반을 돈으로 준다. */
    fun onForeground(wallClockMs: Long) {
        val since = backgroundAtMs ?: return
        backgroundAtMs = null
        if (isCleared) return
        val sec = ((wallClockMs - since) / 1000).coerceIn(0L, OFFLINE_CAP_SEC)
        if (sec < 60) return   // 1분 미만은 보상 없음
        val reward = sec * breadPerSec * pricePerBread / 2
        if (reward > 0) {
            money += reward
            offlineReward = reward
        }
    }

    fun dismissOfflineReward() {
        offlineReward = null
    }

    fun reset() {
        money = 0L
        stock = 0
        totalSold = 0L
        lostCustomers = 0
        Upgrade.entries.forEach { levels[it] = 0 }
        customers.clear()
        gameTimeMs = 0L
        isPaused = false
        isCleared = false
        offlineReward = null
        backgroundAtMs = null
    }

}
