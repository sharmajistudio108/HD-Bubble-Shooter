package com.example.game

import kotlin.math.max
import kotlin.math.min

data class DifficultyProfile(
    val stage: Int,
    val colorCount: Int,
    val availableColors: List<BubbleColor>,
    val initialRows: Int,
    val missesPerDrop: Int,
    val descentTimerSeconds: Float,
    val scoreMultiplier: Float,
    val label: String
)

object LevelManager {

    fun difficultyForStage(stage: Int): DifficultyProfile {
        val safeStage = max(1, stage)
        val colorCount = when {
            safeStage == 1 -> 3
            safeStage == 2 -> 4
            safeStage in 3..4 -> 5
            else -> 6
        }.coerceAtMost(BubbleColor.entries.size)

        val colors = BubbleColor.entries.take(colorCount)
        val initialRows = min(6, 3 + (safeStage + 1) / 2) // 4, 4, 5, 5, 6...
        val missesPerDrop = max(2, 7 - safeStage) // 6, 5, 4, 3, 2, 2...
        val descentTimerSeconds = max(9f, 26f - (safeStage - 1) * 3.5f)
        val multiplier = 1f + (safeStage - 1) * 0.25f

        val label = when (safeStage) {
            1 -> "Stage 1 • Warmup"
            2 -> "Stage 2 • 4 Colors"
            3 -> "Stage 3 • 5 Colors"
            4 -> "Stage 4 • Rapid Drop"
            5 -> "Stage 5 • Full Prism"
            else -> "Stage $safeStage • Hyper"
        }

        return DifficultyProfile(
            stage = safeStage,
            colorCount = colorCount,
            availableColors = colors,
            initialRows = initialRows,
            missesPerDrop = missesPerDrop,
            descentTimerSeconds = descentTimerSeconds,
            scoreMultiplier = multiplier,
            label = label
        )
    }

    fun buildWaveGrid(
        profile: DifficultyProfile,
        topRowParity: Int
    ): Map<GridPos, BubbleCell> {
        val grid = mutableMapOf<GridPos, BubbleCell>()
        for (r in 0 until profile.initialRows) {
            val cols = BubblePhysicsEngine.colsInRow(r, topRowParity)
            for (c in 0 until cols) {
                grid[GridPos(r, c)] = BubbleCell(
                    row = r,
                    col = c,
                    color = profile.availableColors.random(),
                    spawnScale = 0.72f
                )
            }
        }
        return grid
    }
}
