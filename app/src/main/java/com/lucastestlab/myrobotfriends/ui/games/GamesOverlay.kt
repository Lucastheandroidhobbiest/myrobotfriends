package com.lucastestlab.myrobotfriends.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucastestlab.myrobotfriends.model.GameState
import com.lucastestlab.myrobotfriends.model.GameType

@Composable
fun GamesOverlay(
    gameState: GameState,
    onStartGame: (GameType) -> Unit,
    onQuitGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xAA0B0E14)),
        contentAlignment = Alignment.Center
    ) {
        if (gameState.activeGame == null) {
            // Games Menu Dialog
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131A24)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D3B)),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🎮", fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Cube Games with Roko",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "3 rounds each • Roko sets up the cubes",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E2D3B))
                                .clickable { onQuitGame() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "✕", color = Color(0xFF94A3B8), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 4 Game Cards
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameCardItem(
                            icon = "⚡",
                            title = "Quick Tap",
                            badgeText = "3 Rounds",
                            description = "Tap any cube when all 3 flash GREEN before I tap first!",
                            onClick = { onStartGame(GameType.QUICK_TAP) }
                        )
                        GameCardItem(
                            icon = "🎨",
                            title = "Color Pattern",
                            badgeText = "3 Rounds",
                            description = "Watch the musical color sequence on the cubes, then repeat it!",
                            onClick = { onStartGame(GameType.COLOR_PATTERN) }
                        )
                        GameCardItem(
                            icon = "🎯",
                            title = "Color Freeze",
                            badgeText = "3 Rounds",
                            description = "Cubes cycle colors — tap the cube flashing the target color first!",
                            onClick = { onStartGame(GameType.COLOR_FREEZE) }
                        )
                        GameCardItem(
                            icon = "🏃",
                            title = "Keep Away",
                            badgeText = "3 Rounds",
                            description = "Wait as I sneak up on the glowing cube, then tap to snatch it!",
                            onClick = { onStartGame(GameType.KEEP_AWAY) }
                        )
                    }
                }
            }
        } else {
            // Active Game HUD Card
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131A24)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D3B)),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = gameState.activeGame.title,
                                color = Color(0xFF00E5FF),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Round ${gameState.currentRound} of 3",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                        }

                        // Score Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1E2D3B))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "👤 You: ${gameState.scorePlayer}  |  Roko: ${gameState.scoreRobot} 🤖",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = gameState.message,
                        color = when (gameState.phase) {
                            "ROUND_WIN" -> Color(0xFF10B981)
                            "GAME_OVER" -> Color(0xFF00E5FF)
                            else -> Color(0xFFF59E0B)
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onQuitGame,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if (gameState.phase == "GAME_OVER") "Close Games" else "Quit Game",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCardItem(
    icon: String,
    title: String,
    badgeText: String,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF182230))
            .border(1.dp, Color(0xFF223246), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(text = icon, fontSize = 24.sp, modifier = Modifier.padding(top = 2.dp))

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = Color(0xFF10B981),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
