package com.smartlte.optimizer.util

object ChartMath {
    /** Evenly picks at most [max] items, always keeping the first and the last. */
    fun <T> downsample(list: List<T>, max: Int): List<T> {
        if (max < 2 || list.size <= max) return list
        return List(max) { i -> list[(i.toLong() * (list.size - 1) / (max - 1)).toInt()] }
    }
}
