package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BubbleAmberBase
import com.example.ui.theme.BubbleAmberDark
import com.example.ui.theme.BubbleAmberLight
import com.example.ui.theme.BubbleCyanBase
import com.example.ui.theme.BubbleCyanDark
import com.example.ui.theme.BubbleCyanLight
import com.example.ui.theme.BubbleEmeraldBase
import com.example.ui.theme.BubbleEmeraldDark
import com.example.ui.theme.BubbleEmeraldLight
import com.example.ui.theme.BubbleOrangeBase
import com.example.ui.theme.BubbleOrangeDark
import com.example.ui.theme.BubbleOrangeLight
import com.example.ui.theme.BubbleRedBase
import com.example.ui.theme.BubbleRedDark
import com.example.ui.theme.BubbleRedLight
import com.example.ui.theme.BubbleVioletBase
import com.example.ui.theme.BubbleVioletDark
import com.example.ui.theme.BubbleVioletLight

enum class BubbleColor(
    val id: Int,
    val displayName: String,
    val baseColor: Color,
    val lightColor: Color,
    val darkColor: Color
) {
    RED(0, "Ruby", BubbleRedBase, BubbleRedLight, BubbleRedDark),
    AMBER(1, "Gold", BubbleAmberBase, BubbleAmberLight, BubbleAmberDark),
    EMERALD(2, "Mint", BubbleEmeraldBase, BubbleEmeraldLight, BubbleEmeraldDark),
    CYAN(3, "Cyan", BubbleCyanBase, BubbleCyanLight, BubbleCyanDark),
    VIOLET(4, "Berry", BubbleVioletBase, BubbleVioletLight, BubbleVioletDark),
    ORANGE(5, "Coral", BubbleOrangeBase, BubbleOrangeLight, BubbleOrangeDark)
}

enum class SpecialBubbleType {
    NONE,
    BOMB,
    COLOR_BOMB,
    RAINBOW
}

enum class GameMode {
    LEVEL,
    ENDLESS
}

enum class GameStatus {
    PLAYING,
    PAUSED,
    WON,
    GAME_OVER
}

data class GridPos(val row: Int, val col: Int)

data class BubbleCell(
    val row: Int,
    val col: Int,
    val color: BubbleColor,
    val spawnScale: Float = 1f
)

data class FlyingBubble(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: BubbleColor,
    val special: SpecialBubbleType,
    val trail: List<Pair<Float, Float>> = emptyList()
)

data class FallingBubble(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: BubbleColor,
    val alpha: Float = 1f,
    val rotation: Float = 0f,
    val angularVelocity: Float = 0f
)

data class PopParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val radius: Float,
    val life: Float,
    val maxLife: Float
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    val color: Color,
    val currentRadius: Float,
    val maxRadius: Float,
    val life: Float,
    val maxLife: Float
)

data class ScorePopup(
    val x: Float,
    val y: Float,
    val text: String,
    val subText: String? = null,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class LevelConfig(
    val levelId: Int,
    val title: String,
    val subtitle: String,
    val maxShots: Int,
    val starOneScore: Int,
    val starTwoScore: Int,
    val starThreeScore: Int,
    val availableColors: List<BubbleColor>,
    val initialCells: List<BubbleCell>
)

object LevelCatalog {
    const val TOTAL_CAMPAIGN_LEVELS = 18

    private val levelNames = listOf(
        "Neon Dawn" to "Warm up your aim",
        "Ruby Arch" to "Bank shots off the walls",
        "Twin Pillars" to "Drop the floating clusters",
        "Emerald Wave" to "Ride the combo streak",
        "Starlight Core" to "Crack the glowing center",
        "Violet Cascade" to "Chain drops for 2x bonus",
        "Prism Gate" to "Aim high for avalanches",
        "Candy Matrix" to "Precision angles pay off",
        "Cosmic Chevron" to "Slice through the V-shield",
        "Solar Flare" to "Use bombs on dense knots",
        "Crystal Lattice" to "Clear the anchor ceiling",
        "Nebula Bridges" to "Sever the side supports",
        "Meteor Shower" to "Watch the shot counter",
        "Supernova Ring" to "Break the outer barrier",
        "Quantum Maze" to "Find the hidden pocket",
        "Galaxy Crown" to "Master bank-shot geometry",
        "Hyperion Spire" to "High-risk ceiling anchors",
        "Omega Nexus" to "The ultimate bubble trial"
    )

    fun getLevel(levelId: Int): LevelConfig {
        val safeId = levelId.coerceAtLeast(1)
        val meta = levelNames.getOrElse(safeId - 1) {
            "Cosmic Sector $safeId" to "Procedural arcade challenge"
        }
        val colorCount = when {
            safeId <= 2 -> 3
            safeId <= 6 -> 4
            safeId <= 12 -> 5
            else -> 6
        }
        val colors = BubbleColor.entries.take(colorCount)
        val cells = generatePattern(safeId, colors)
        val estimatedShots = (cells.size * 0.72f + 12).toInt().coerceIn(20, 42)
        val baseStar = cells.size * 35

        return LevelConfig(
            levelId = safeId,
            title = meta.first,
            subtitle = meta.second,
            maxShots = estimatedShots,
            starOneScore = baseStar,
            starTwoScore = (baseStar * 1.45f).toInt(),
            starThreeScore = (baseStar * 1.95f).toInt(),
            availableColors = colors,
            initialCells = cells
        )
    }

    private fun generatePattern(levelId: Int, colors: List<BubbleColor>): List<BubbleCell> {
        val cells = mutableListOf<BubbleCell>()
        val rows = when {
            levelId <= 3 -> 4
            levelId <= 8 -> 5
            else -> 6
        }

        for (r in 0 until rows) {
            val cols = BubblePhysicsEngine.colsInRow(r, 0)
            for (c in 0 until cols) {
                val include = when ((levelId - 1) % 6) {
                    0 -> true
                    1 -> !(r >= 2 && c in 2..(cols - 3)) // Archway
                    2 -> c < 2 || c >= cols - 2 || r < 2 // Twin towers
                    3 -> (r + c + levelId) % 4 != 0 // Perforated crystal
                    4 -> {
                        val center = (cols - 1) / 2f
                        kotlin.math.abs(c - center) <= (r + 1.8f)
                    } // Pyramid / V-formation
                    else -> r < 2 || (c % 2 == r % 2) || kotlin.math.abs(c - cols / 2) <= 1 // Crown
                }
                if (include) {
                    val colorIndex = when ((levelId - 1) % 4) {
                        0 -> ((r / 2) + (c / 2) + levelId) % colors.size
                        1 -> (c + r * 2 + levelId) % colors.size
                        2 -> (kotlin.math.abs(c - cols / 2) + r + levelId) % colors.size
                        else -> ((r * 3 + c / 2 + levelId) % colors.size)
                    }
                    cells.add(BubbleCell(row = r, col = c, color = colors[colorIndex]))
                }
            }
        }
        return cells
    }
}
