package com.midiacast.protocol

import kotlin.math.roundToInt
import kotlin.math.sign

private const val VOLUME_STEPS = 20

fun volumePercent(index: Int, max: Int): Int =
    if (max <= 0) 0 else (index.coerceIn(0, max) * 100f / max).roundToInt()

fun volumeIndex(percent: Int, max: Int): Int = (percent.coerceIn(0, 100) * max / 100f).roundToInt()

fun volumeStepped(index: Int, direction: Int, max: Int): Int =
    (index + direction.sign * (max / VOLUME_STEPS).coerceAtLeast(1)).coerceIn(0, max.coerceAtLeast(0))
