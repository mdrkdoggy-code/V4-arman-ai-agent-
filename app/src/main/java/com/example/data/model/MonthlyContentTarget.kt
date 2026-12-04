package com.example.data.model

data class MonthlyContentTarget(
    val reelsTarget: Int = 0,
    val postsTarget: Int = 0,
    val storiesTarget: Int = 0,
    val motionTarget: Int = 0,
    val notes: String = ""
) {
    val totalMonthlyUnits: Int
        get() = reelsTarget + postsTarget + storiesTarget + motionTarget
}
