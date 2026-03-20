package com.example.tp2

object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{stationId}"

    fun detail(stationId: Int) = "detail/$stationId"
}
