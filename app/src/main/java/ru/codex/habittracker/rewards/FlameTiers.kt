package ru.codex.habittracker.rewards

data class FlameTier(val threshold: Int, val name: String, val colorArgb: Int)

object FlameTiers {
    val all = listOf(
        FlameTier(7, "Искра", 0xFFDF8A38.toInt()),
        FlameTier(14, "Огонёк", 0xFFE06C43.toInt()),
        FlameTier(30, "Пламя", 0xFFD85776.toInt()),
        FlameTier(60, "Жар", 0xFFA467C5.toInt()),
        FlameTier(100, "Факел", 0xFF4F8BD0.toInt()),
        FlameTier(180, "Легенда", 0xFFD2AC43.toInt()),
    )

    fun current(streak: Int): FlameTier? = all.lastOrNull { streak >= it.threshold }
    fun next(streak: Int): FlameTier? = all.firstOrNull { streak < it.threshold }
}
