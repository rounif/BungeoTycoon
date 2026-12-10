package com.example.bungeotycoon.game

import kotlin.math.pow

const val TAG = "Bungeo"

/** 2호점을 여는 비용. 이 돈을 모아서 오픈하면 게임 클리어. */
const val SECOND_STORE_COST = 300_000L

/** 손님 대기열 최대 인원. 꽉 차면 새 손님은 그냥 지나간다. */
const val MAX_QUEUE = 6

/** 손님 한 명이 기다려 주는 시간(게임 시간 기준, ms). */
const val CUSTOMER_PATIENCE_MS = 8_000L

/** 오프라인 보상은 최대 2시간까지만 쳐 준다. */
const val OFFLINE_CAP_SEC = 2 * 60 * 60L

enum class Upgrade(
    val title: String,
    val desc: String,
    val baseCost: Long,
    val growth: Double,
) {
    WORKER("알바생 고용", "1초마다 붕어빵 1개를 자동으로 굽는다", 3_000, 1.18),
    MOLD("붕어빵 틀 추가", "탭 한 번에 +1개, 재고 한도 +10", 2_000, 1.30),
    RED_BEAN("국산 팥", "붕어빵 가격 +100원", 8_000, 1.45),
    SIGN("네온 간판", "손님이 15% 더 자주 온다", 10_000, 1.60);

    /** 현재 레벨에서 다음 레벨로 올리는 비용 */
    fun costAt(level: Int): Long = (baseCost * growth.pow(level)).toLong()
}

data class Customer(
    val id: Long,
    val wants: Int,
    val arrivedAtMs: Long,
    val patienceMs: Long = CUSTOMER_PATIENCE_MS,
)

enum class Screen { TITLE, GAME, CLEAR }

fun formatWon(value: Long): String = "%,d원".format(value)
