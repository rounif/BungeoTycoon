package com.example.bungeotycoon.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bungeotycoon.game.SECOND_STORE_COST
import com.example.bungeotycoon.game.formatWon

@Composable
fun TitleScreen(canContinue: Boolean, onContinue: () -> Unit, onNewGame: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BungeoIcon(Modifier.size(160.dp))
        Text("붕어빵 타이쿤", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Brown)
        Spacer(Modifier.height(12.dp))
        Text(
            "붕어빵을 굽고, 손님에게 팔고, 알바생을 고용하세요.\n${formatWon(SECOND_STORE_COST)}을 모아 2호점을 열면 클리어!",
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        if (canContinue) {
            Button(onClick = onContinue, modifier = Modifier.width(220.dp)) { Text("이어하기") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onNewGame, modifier = Modifier.width(220.dp)) { Text("새로 시작") }
        } else {
            Button(onClick = onNewGame, modifier = Modifier.width(220.dp)) { Text("장사 시작") }
        }
    }
}

@Composable
fun ClearScreen(totalSold: Long, lostCustomers: Int, onRestart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🎉 2호점 오픈!", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Brown)
        Spacer(Modifier.height(16.dp))
        Text("판매한 붕어빵: ${totalSold}개")
        Text("놓친 손님: ${lostCustomers}명")
        Spacer(Modifier.height(32.dp))
        Button(onClick = onRestart, modifier = Modifier.width(220.dp)) { Text("처음으로") }
    }
}
