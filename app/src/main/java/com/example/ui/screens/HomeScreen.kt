package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.data.UserSettings
import com.example.game.BubbleColor
import com.example.ui.components.drawGlossyBubble
import com.example.ui.theme.CandyMagenta
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import kotlin.math.sin

@Composable
fun HomeScreen(
    levelProgressMap: Map<Int, LevelProgressEntity>,
    overallBestScore: Int,
    bestEndlessScore: Int,
    settings: UserSettings,
    onPlayNextLevel: (Int) -> Unit,
    onPlayEndless: () -> Unit,
    onOpenLevelSelect: () -> Unit,
    onOpenScores: () -> Unit,
    onOpenVoiceTranscribe: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleSymbols: () -> Unit
) {
    val highestUnlocked = (levelProgressMap.values.filter { it.unlocked }.maxOfOrNull { it.levelId } ?: 1)
    val totalStars = levelProgressMap.values.sumOf { it.stars }
    val clearedCount = levelProgressMap.values.count { it.stars > 0 }

    val infiniteTransition = rememberInfiniteTransition(label = "bg_float")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Generated Cosmic Arcade background artwork
        Image(
            painter = painterResource(id = R.drawable.img_arcade_nebula),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Contrast scrim so text & glossy cards stay razor sharp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidNavy.copy(alpha = 0.65f),
                            VoidNavy.copy(alpha = 0.78f),
                            VoidNavy.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // Subtle floating hero bubble cluster behind title
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawGlossyBubble(
                center = Offset(w * 0.16f, h * 0.15f + sin(driftPhase) * 18f),
                radius = 30.dp.toPx(),
                bubbleColor = BubbleColor.CYAN,
                alpha = 0.55f
            )
            drawGlossyBubble(
                center = Offset(w * 0.85f, h * 0.19f + sin(driftPhase + 1.8f) * 20f),
                radius = 36.dp.toPx(),
                bubbleColor = BubbleColor.RED,
                alpha = 0.55f
            )
            drawGlossyBubble(
                center = Offset(w * 0.78f, h * 0.42f + sin(driftPhase + 3.4f) * 14f),
                radius = 22.dp.toPx(),
                bubbleColor = BubbleColor.AMBER,
                alpha = 0.45f
            )
            drawGlossyBubble(
                center = Offset(w * 0.14f, h * 0.55f + sin(driftPhase + 2.5f) * 16f),
                radius = 24.dp.toPx(),
                bubbleColor = BubbleColor.VIOLET,
                alpha = 0.45f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Hero Cluster Emblem + Game Title
            Box(
                modifier = Modifier.widthIn(max = 520.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = stringResource(R.string.home_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "BUBBLE POP",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 50.sp),
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Cosmic Arcade Shooter",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricGold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Stats Overview Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatPillCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.label_best_score),
                    value = overallBestScore.toString(),
                    accent = NeonCyan
                )
                StatPillCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.label_stars_earned),
                    value = "$totalStars ★",
                    accent = ElectricGold
                )
                StatPillCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.label_levels_cleared),
                    value = "$clearedCount",
                    accent = CandyMagenta
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Primary Campaign Play CTA
            Button(
                onClick = { onPlayNextLevel(highestUnlocked) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .height(64.dp)
                    .testTag("play_level_button"),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = VoidNavy
                ),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.action_play_level, highestUnlocked),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Endless Arcade Mode Card
            Card(
                onClick = onPlayEndless,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("play_endless_button"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = GlassSurface),
                border = BorderStroke(1.dp, ElectricGold.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElectricGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AllInclusive,
                            contentDescription = null,
                            tint = ElectricGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.action_endless_arcade),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (bestEndlessScore > 0) "Best Run: $bestEndlessScore pts"
                            else "Survive descending rows & chase high scores",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Secondary Action Row: Levels & High Scores
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenLevelSelect,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("levels_button"),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, GlassStroke),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeepIndigo.copy(alpha = 0.7f),
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.GridView,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_select_level),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onOpenScores,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("scores_button"),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, GlassStroke),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeepIndigo.copy(alpha = 0.7f),
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = ElectricGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_high_scores),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenVoiceTranscribe,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .height(54.dp)
                    .testTag("home_voice_transcribe_button"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CandyMagenta.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = DeepIndigo.copy(alpha = 0.72f),
                    contentColor = TextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = stringResource(R.string.cd_voice_transcribe),
                    tint = CandyMagenta,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.action_voice_transcribe),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Settings Quick Chips
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MidnightSlate.copy(alpha = 0.72f)),
                border = BorderStroke(1.dp, GlassStroke)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = settings.soundEnabled,
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("toggle_sound_chip"),
                        label = { Text(stringResource(R.string.label_sound)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp
                                else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            selectedLeadingIconColor = NeonCyan
                        )
                    )

                    FilterChip(
                        selected = settings.hapticsEnabled,
                        onClick = onToggleHaptics,
                        modifier = Modifier.testTag("toggle_haptics_chip"),
                        label = { Text(stringResource(R.string.label_haptics)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Vibration,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            selectedLeadingIconColor = NeonCyan
                        )
                    )

                    FilterChip(
                        selected = settings.colorblindSymbols,
                        onClick = onToggleSymbols,
                        modifier = Modifier.testTag("toggle_symbols_chip"),
                        label = { Text(stringResource(R.string.label_symbols)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricGold.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricGold,
                            selectedLeadingIconColor = ElectricGold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatPillCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
