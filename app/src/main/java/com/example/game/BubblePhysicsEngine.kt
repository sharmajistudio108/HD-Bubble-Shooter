package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class AimTrajectory(
    val points: List<Pair<Float, Float>>,
    val landingCell: GridPos?,
    val hitCell: GridPos? = null
)

object BubblePhysicsEngine {
    const val GRID_COLS = 8
    const val MAX_ROWS = 11
    const val DANGER_ROW = 9
    val SQRT_3 = sqrt(3f)

    // Angle limits so player never shoots horizontally into infinity
    const val MIN_AIM_ANGLE = (-PI + 0.22).toFloat()
    const val MAX_AIM_ANGLE = (-0.22).toFloat()

    fun colsInRow(row: Int, topRowParity: Int): Int {
        return if ((row + topRowParity) % 2 == 0) GRID_COLS else GRID_COLS - 1
    }

    fun isRowOffset(row: Int, topRowParity: Int): Boolean {
        return (row + topRowParity) % 2 != 0
    }

    fun cellToCenter(
        row: Int,
        col: Int,
        bubbleRadius: Float,
        topRowParity: Int
    ): Pair<Float, Float> {
        val xOffset = if (isRowOffset(row, topRowParity)) bubbleRadius * 2f else bubbleRadius
        val x = xOffset + col * (bubbleRadius * 2f)
        val y = bubbleRadius + row * (bubbleRadius * SQRT_3)
        return x to y
    }

    fun getNeighbors(row: Int, col: Int, topRowParity: Int): List<GridPos> {
        val isOffset = isRowOffset(row, topRowParity)
        val candidates = if (isOffset) {
            listOf(
                GridPos(row, col - 1),
                GridPos(row, col + 1),
                GridPos(row - 1, col),
                GridPos(row - 1, col + 1),
                GridPos(row + 1, col),
                GridPos(row + 1, col + 1)
            )
        } else {
            listOf(
                GridPos(row, col - 1),
                GridPos(row, col + 1),
                GridPos(row - 1, col - 1),
                GridPos(row - 1, col),
                GridPos(row + 1, col - 1),
                GridPos(row + 1, col)
            )
        }
        return candidates.filter { pos ->
            pos.row in 0 until MAX_ROWS && pos.col in 0 until colsInRow(pos.row, topRowParity)
        }
    }

    fun findNearestEmptyCell(
        x: Float,
        y: Float,
        bubbleRadius: Float,
        grid: Map<GridPos, BubbleCell>,
        topRowParity: Int
    ): GridPos? {
        val approxRow = ((y - bubbleRadius) / (bubbleRadius * SQRT_3)).toInt().coerceIn(0, MAX_ROWS - 1)
        var bestPos: GridPos? = null
        var bestDist = Float.MAX_VALUE

        val minRow = (approxRow - 2).coerceAtLeast(0)
        val maxRow = (approxRow + 2).coerceAtMost(MAX_ROWS - 1)

        for (r in minRow..maxRow) {
            val cols = colsInRow(r, topRowParity)
            for (c in 0 until cols) {
                val pos = GridPos(r, c)
                if (grid.containsKey(pos)) continue

                val hasSupport = r == 0 || getNeighbors(r, c, topRowParity).any { grid.containsKey(it) }
                if (!hasSupport) continue

                val (cx, cy) = cellToCenter(r, c, bubbleRadius, topRowParity)
                val dist = hypot(x - cx, y - cy)
                if (dist < bestDist) {
                    bestDist = dist
                    bestPos = pos
                }
            }
        }

        if (bestPos == null) {
            for (r in 0 until MAX_ROWS) {
                val cols = colsInRow(r, topRowParity)
                for (c in 0 until cols) {
                    val pos = GridPos(r, c)
                    if (grid.containsKey(pos)) continue
                    val (cx, cy) = cellToCenter(r, c, bubbleRadius, topRowParity)
                    val dist = hypot(x - cx, y - cy)
                    if (dist < bestDist) {
                        bestDist = dist
                        bestPos = pos
                    }
                }
            }
        }
        return bestPos
    }

    fun computeAimTrajectory(
        startX: Float,
        startY: Float,
        angleRad: Float,
        boardWidth: Float,
        bubbleRadius: Float,
        grid: Map<GridPos, BubbleCell>,
        topRowParity: Int,
        maxBounces: Int = 2
    ): AimTrajectory {
        if (boardWidth <= 0f || bubbleRadius <= 0f) return AimTrajectory(emptyList(), null)

        val clampedAngle = angleRad.coerceIn(MIN_AIM_ANGLE, MAX_AIM_ANGLE)
        var x = startX
        var y = startY
        var dx = cos(clampedAngle)
        var dy = sin(clampedAngle)
        val step = (bubbleRadius * 0.22f).coerceAtLeast(2f)
        val hitThreshold = bubbleRadius * 1.84f

        val points = mutableListOf(x to y)
        var bounces = 0
        var iterations = 0
        val maxIterations = 900

        while (iterations < maxIterations) {
            iterations++
            val nextX = x + dx * step
            val nextY = y + dy * step

            if (nextX <= bubbleRadius) {
                val t = if (dx != 0f) (bubbleRadius - x) / (dx * step) else 0f
                val bounceY = y + dy * step * t
                x = bubbleRadius
                y = bounceY
                points.add(x to y)
                if (bounces >= maxBounces) break
                dx = -dx
                bounces++
                continue
            } else if (nextX >= boardWidth - bubbleRadius) {
                val rightWall = boardWidth - bubbleRadius
                val t = if (dx != 0f) (rightWall - x) / (dx * step) else 0f
                val bounceY = y + dy * step * t
                x = rightWall
                y = bounceY
                points.add(x to y)
                if (bounces >= maxBounces) break
                dx = -dx
                bounces++
                continue
            }

            x = nextX
            y = nextY

            if (y <= bubbleRadius) {
                y = bubbleRadius
                points.add(x to y)
                val landing = findNearestEmptyCell(x, y, bubbleRadius, grid, topRowParity)
                return AimTrajectory(points, landing, hitCell = null)
            }

            var collidedCell: GridPos? = null
            for ((pos, cell) in grid) {
                val (cx, cy) = cellToCenter(cell.row, cell.col, bubbleRadius, topRowParity)
                if (kotlin.math.abs(y - cy) <= hitThreshold && hypot(x - cx, y - cy) <= hitThreshold) {
                    collidedCell = pos
                    break
                }
            }
            if (collidedCell != null) {
                points.add(x to y)
                val landing = findNearestEmptyCell(x, y, bubbleRadius, grid, topRowParity)
                return AimTrajectory(points, landing, hitCell = collidedCell)
            }
        }

        points.add(x to y)
        return AimTrajectory(points, null, null)
    }

    fun findColorCluster(
        start: GridPos,
        targetColor: BubbleColor,
        grid: Map<GridPos, BubbleCell>,
        topRowParity: Int
    ): Set<GridPos> {
        val visited = mutableSetOf<GridPos>()
        val queue = ArrayDeque<GridPos>()
        val startCell = grid[start] ?: return emptySet()
        if (startCell.color != targetColor) return emptySet()

        visited.add(start)
        queue.add(start)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (neighbor in getNeighbors(current.row, current.col, topRowParity)) {
                if (neighbor in visited) continue
                val cell = grid[neighbor] ?: continue
                if (cell.color == targetColor) {
                    visited.add(neighbor)
                    queue.add(neighbor)
                }
            }
        }
        return visited
    }

    fun findBombTargets(
        center: GridPos,
        grid: Map<GridPos, BubbleCell>,
        topRowParity: Int,
        radiusSteps: Int = 2
    ): Set<GridPos> {
        val visited = mutableSetOf(center)
        val queue = ArrayDeque<Pair<GridPos, Int>>()
        queue.add(center to 0)
        val targets = mutableSetOf<GridPos>()
        if (grid.containsKey(center)) targets.add(center)

        while (queue.isNotEmpty()) {
            val (current, dist) = queue.removeFirst()
            if (dist >= radiusSteps) continue
            for (neighbor in getNeighbors(current.row, current.col, topRowParity)) {
                if (neighbor !in visited) {
                    visited.add(neighbor)
                    if (grid.containsKey(neighbor)) {
                        targets.add(neighbor)
                    }
                    queue.add(neighbor to dist + 1)
                }
            }
        }
        return targets
    }

    fun findAllOfColor(
        targetColor: BubbleColor,
        grid: Map<GridPos, BubbleCell>
    ): Set<GridPos> {
        return grid.filterValues { it.color == targetColor }.keys
    }

    fun findFloatingBubbles(
        grid: Map<GridPos, BubbleCell>,
        topRowParity: Int
    ): Set<GridPos> {
        val anchored = mutableSetOf<GridPos>()
        val queue = ArrayDeque<GridPos>()

        for (pos in grid.keys) {
            if (pos.row == 0) {
                anchored.add(pos)
                queue.add(pos)
            }
        }

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (neighbor in getNeighbors(current.row, current.col, topRowParity)) {
                if (neighbor !in anchored && grid.containsKey(neighbor)) {
                    anchored.add(neighbor)
                    queue.add(neighbor)
                }
            }
        }

        return grid.keys - anchored
    }
}
