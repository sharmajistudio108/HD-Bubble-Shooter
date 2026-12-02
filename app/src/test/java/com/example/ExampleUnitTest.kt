package com.example

import com.example.game.BubbleCell
import com.example.game.BubbleColor
import com.example.game.BubblePhysicsEngine
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.LevelManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun levelManagerEscalatesDifficultyAcrossStages() {
        val stage1 = LevelManager.difficultyForStage(1)
        val stage3 = LevelManager.difficultyForStage(3)
        val stage6 = LevelManager.difficultyForStage(6)

        assertEquals(3, stage1.colorCount)
        assertTrue(stage3.colorCount > stage1.colorCount)
        assertEquals(6, stage6.colorCount)
        assertTrue(stage3.missesPerDrop < stage1.missesPerDrop)
        assertTrue(stage6.descentTimerSeconds < stage1.descentTimerSeconds)
    }

    @Test
    fun colorClusterFindsConnectedSameColorBubbles() {
        val grid = mapOf(
            GridPos(0, 0) to BubbleCell(0, 0, BubbleColor.RED),
            GridPos(0, 1) to BubbleCell(0, 1, BubbleColor.RED),
            GridPos(1, 0) to BubbleCell(1, 0, BubbleColor.RED),
            GridPos(0, 2) to BubbleCell(0, 2, BubbleColor.CYAN)
        )
        val cluster = BubblePhysicsEngine.findColorCluster(
            start = GridPos(1, 0),
            targetColor = BubbleColor.RED,
            grid = grid,
            topRowParity = 0
        )
        assertEquals(3, cluster.size)
        assertTrue(GridPos(0, 0) in cluster)
        assertTrue(GridPos(0, 1) in cluster)
        assertTrue(GridPos(1, 0) in cluster)
    }

    @Test
    fun colorBombFindsAllBubblesOfTargetColorAcrossBoard() {
        val grid = mapOf(
            GridPos(0, 0) to BubbleCell(0, 0, BubbleColor.RED),
            GridPos(0, 5) to BubbleCell(0, 5, BubbleColor.RED),
            GridPos(3, 2) to BubbleCell(3, 2, BubbleColor.RED),
            GridPos(1, 1) to BubbleCell(1, 1, BubbleColor.CYAN)
        )
        val targets = BubblePhysicsEngine.findAllOfColor(BubbleColor.RED, grid)
        assertEquals(setOf(GridPos(0, 0), GridPos(0, 5), GridPos(3, 2)), targets)
    }

    @Test
    fun floatingBubblesDetectsDisconnectedIsland() {
        val grid = mapOf(
            GridPos(0, 0) to BubbleCell(0, 0, BubbleColor.CYAN),
            GridPos(1, 0) to BubbleCell(1, 0, BubbleColor.CYAN),
            GridPos(3, 4) to BubbleCell(3, 4, BubbleColor.AMBER),
            GridPos(4, 4) to BubbleCell(4, 4, BubbleColor.AMBER)
        )
        val floating = BubblePhysicsEngine.findFloatingBubbles(grid, topRowParity = 0)
        assertEquals(setOf(GridPos(3, 4), GridPos(4, 4)), floating)
    }

    @Test
    fun raycastBouncesOffWallAndFindsCeilingLanding() {
        val width = 800f
        val r = width / (BubblePhysicsEngine.GRID_COLS * 2f)
        val trajectory = BubblePhysicsEngine.computeAimTrajectory(
            startX = width / 2f,
            startY = 1000f,
            angleRad = -2.5f,
            boardWidth = width,
            bubbleRadius = r,
            grid = emptyMap(),
            topRowParity = 0,
            maxBounces = 2
        )
        assertTrue(trajectory.points.size >= 3)
        assertNotNull(trajectory.landingCell)
        assertEquals(0, trajectory.landingCell?.row)
    }

    @Test
    fun allCampaignLevelsHaveNonEmptyInitialGrid() {
        for (levelId in 1..LevelCatalog.TOTAL_CAMPAIGN_LEVELS) {
            val level = LevelCatalog.getLevel(levelId)
            assertTrue("Level $levelId should have bubbles", level.initialCells.isNotEmpty())
            assertTrue("Level $levelId should allow enough shots", level.maxShots >= 20)
        }
    }
}
