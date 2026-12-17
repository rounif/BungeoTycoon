package com.example.bungeotycoon.ui

import android.util.Log
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bungeotycoon.game.Customer
import com.example.bungeotycoon.game.MAX_QUEUE
import com.example.bungeotycoon.game.SECOND_STORE_COST
import com.example.bungeotycoon.game.Upgrade
import com.example.bungeotycoon.game.formatWon
import kotlinx.coroutines.launch

// [실험3] 각 컴포저블이 몇 번 다시 실행됐는지 센다
private var statusBarCount = 0
private var queueCount = 0
private var cardCount = 0

@Composable
fun StatusBar(
    money: Long,
    stock: Int,
    maxStock: Int,
    perSec: Int,
    price: Long,
    onPause: () -> Unit,
) {
    SideEffect { statusBarCount++; Log.d("Recompose", "StatusBar #$statusBarCount") }
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brown)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(formatWon(money), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "재고 $stock/$maxStock · 자동 ${perSec}개/초 · 개당 ${formatWon(price)}",
                color = Color(0xFFFFE0B2),
                fontSize = 13.sp,
            )
        }
        FilledTonalButton(onClick = onPause) { Text("일시정지") }
    }
}

@Composable
fun CustomerQueue(
    customers: List<Customer>,
    gameTimeMs: () -> Long,
    lost: Int,
) {
    SideEffect { queueCount++; Log.d("Recompose", "CustomerQueue #$queueCount") }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("손님 대기열 ${customers.size}/$MAX_QUEUE · 놓친 손님 ${lost}명", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().height(80.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            customers.forEach { c ->
                key(c.id) { CustomerCard(c, gameTimeMs) }
            }
        }
    }
}

@Composable
private fun CustomerCard(c: Customer, gameTimeMs: () -> Long) {
    SideEffect { cardCount++; Log.d("Recompose", "CustomerCard #$cardCount") }
    Column(
        Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🙂", fontSize = 22.sp)
        Text("${c.wants}개", fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        // progress를 람다로 넘기면 매 프레임 바뀌는 시간을 그리기 단계에서만 읽는다
        LinearProgressIndicator(
            progress = {
                (1f - (gameTimeMs() - c.arrivedAtMs).toFloat() / c.patienceMs).coerceIn(0f, 1f)
            },
            modifier = Modifier.fillMaxWidth().height(4.dp),
        )
    }
}

private class BakePopup(val id: Long, val amount: Int) {
    val progress = Animatable(0f)
}

@Composable
fun BakeButton(perTap: Int, onBake: () -> Int) {
    val scope = rememberCoroutineScope()
    val popups = remember { mutableStateListOf<BakePopup>() }
    var nextId by remember { mutableLongStateOf(0L) }

    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(Color(0xFF4E342E))
                .clickable {
                    val baked = onBake()
                    val popup = BakePopup(nextId++, baked)
                    popups += popup
                    // [코루틴 5] 탭할 때마다 "+N" 글자가 떠오르는 애니메이션
                    scope.launch {
                        popup.progress.animateTo(1f, tween(durationMillis = 700))
                        popups.remove(popup)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            BungeoIcon(Modifier.size(96.dp))
        }
        Text(
            "탭해서 굽기 (+$perTap)",
            modifier = Modifier.align(Alignment.BottomCenter),
            fontSize = 13.sp,
            color = Brown,
        )
        popups.forEach { p ->
            key(p.id) {
                Text(
                    if (p.amount > 0) "+${p.amount}" else "재고 가득!",
                    modifier = Modifier.graphicsLayer {
                        translationY = -(70 + 60 * p.progress.value).dp.toPx()
                        alpha = 1f - p.progress.value
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD84315),
                )
            }
        }
    }
}

/** Canvas로 그린 붕어빵 */
@Composable
fun BungeoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = Color(0xFFE0A040)
        drawOval(body, topLeft = Offset(w * 0.05f, h * 0.25f), size = Size(w * 0.68f, h * 0.5f))
        val tail = Path().apply {
            moveTo(w * 0.66f, h * 0.5f)
            lineTo(w * 0.97f, h * 0.27f)
            lineTo(w * 0.97f, h * 0.73f)
            close()
        }
        drawPath(tail, body)
        drawCircle(Color(0xFF3E2723), radius = w * 0.04f, center = Offset(w * 0.2f, h * 0.43f))
        for (i in 0..2) {
            drawArc(
                color = Color(0xFFB0702A),
                startAngle = -60f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * (0.30f + i * 0.11f), h * 0.36f),
                size = Size(w * 0.12f, h * 0.28f),
                style = Stroke(width = w * 0.02f),
            )
        }
    }
}

@Composable
fun UpgradeList(
    money: Long,
    levelOf: (Upgrade) -> Int,
    onBuy: (Upgrade) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(Upgrade.entries) { u ->
            val lv = levelOf(u)
            val cost = u.costAt(lv)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${u.title} Lv.$lv", fontWeight = FontWeight.Bold)
                    Text(u.desc, fontSize = 12.sp, color = Color.Gray)
                }
                Button(onClick = { onBuy(u) }, enabled = money >= cost) {
                    Text(formatWon(cost), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun SecondStoreButton(money: Long, onOpen: () -> Unit) {
    val ratio = (money.toFloat() / SECOND_STORE_COST).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onOpen,
            enabled = money >= SECOND_STORE_COST,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("2호점 오픈 (${formatWon(SECOND_STORE_COST)})", fontSize = 16.sp)
        }
    }
}

@Composable
fun PauseOverlay(onResume: () -> Unit, onExit: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("일시정지", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onResume, modifier = Modifier.width(200.dp)) { Text("계속하기") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onExit, modifier = Modifier.width(200.dp)) {
                Text("타이틀로", color = Color.White)
            }
        }
    }
}

@Composable
fun OfflineRewardDialog(reward: Long, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("받기") } },
        title = { Text("자리를 비운 동안") },
        text = { Text("알바생들이 붕어빵을 팔아서 ${formatWon(reward)}을 벌었어요.") },
    )
}
