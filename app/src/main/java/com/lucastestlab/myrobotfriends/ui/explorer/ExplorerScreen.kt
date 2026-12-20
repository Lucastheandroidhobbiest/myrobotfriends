package com.lucastestlab.myrobotfriends.ui.explorer

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucastestlab.myrobotfriends.model.CubeColors
import com.lucastestlab.myrobotfriends.model.CubeState
import com.lucastestlab.myrobotfriends.model.RobotState

@Composable
fun ExplorerScreen(
    robotState: RobotState,
    cubes: List<CubeState>,
    onDriveManual: (Float, Float, Float) -> Unit,
    onLiftArmDelta: (Float) -> Unit,
    onGrabCube: () -> Unit,
    onBeep: () -> Unit,
    onVictoryDance: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isOverheadView by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) }
    var isSafeCapEnabled by remember { mutableStateOf(true) }

    val effectiveSpeed = if (isSafeCapEnabled) speedMultiplier.coerceAtMost(1.0f) else speedMultiplier

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F141C))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. Top POV Camera Frame ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A24)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D3B))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    if (!isOverheadView) {
                        val horizonY = h * 0.45f + (robotState.headTilt * 2f)
                        drawRect(Color(0xFF1B2230), topLeft = Offset(0f, 0f), size = Size(w, horizonY))
                        drawRect(Color(0xFF2D3748), topLeft = Offset(0f, horizonY), size = Size(w, h - horizonY))
                        drawLine(Color(0xFF00E5FF), Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = 2f)

                        val gridPath = Path().apply {
                            for (i in -4..4) {
                                moveTo(w / 2f + (i * w * 0.05f), horizonY)
                                lineTo(w / 2f + (i * w * 0.35f), h)
                            }
                        }
                        drawPath(gridPath, Color(0x3300E5FF), style = Stroke(width = 1.5f))

                        for (cube in cubes) {
                            val dx = cube.x - robotState.x
                            val dy = cube.y - robotState.y
                            val screenX = w / 2f + (dx * 60f)
                            val screenY = horizonY + (dy * 40f)

                            if (screenX in 20f..(w - 20f) && screenY in horizonY..h) {
                                val cubeGlow = if (cube.glowColor != CubeColors.OFF) Color(cube.glowColor.toInt()) else Color(0xFF88C0D0)
                                drawRect(
                                    color = cubeGlow,
                                    topLeft = Offset(screenX - 25f, screenY - 25f),
                                    size = Size(50f, 50f)
                                )
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(screenX - 25f, screenY - 25f),
                                    size = Size(50f, 50f),
                                    style = Stroke(width = 2f)
                                )
                            }
                        }
                    } else {
                        drawRect(Color(0xFF151922), size = Size(w, h))

                        val arenaMargin = 40f
                        val arenaW = w - arenaMargin * 2
                        val arenaH = h - arenaMargin * 2

                        drawRect(Color(0xFF2E3440), topLeft = Offset(arenaMargin, arenaMargin), size = Size(arenaW, arenaH), style = Stroke(width = 3f))

                        for (cube in cubes) {
                            val cx = arenaMargin + (cube.x / 10f) * arenaW
                            val cy = arenaMargin + (cube.y / 10f) * arenaH
                            val glowColor = if (cube.glowColor != CubeColors.OFF) Color(cube.glowColor.toInt()) else Color(0xFFFFD600)
                            drawCircle(glowColor, radius = 12f, center = Offset(cx, cy))
                        }

                        val rx = arenaMargin + (robotState.x / 10f) * arenaW
                        val ry = arenaMargin + (robotState.y / 10f) * arenaH
                        drawCircle(Color(0xFF00E5FF), radius = 18f, center = Offset(rx, ry))
                        drawCircle(Color.White, radius = 6f, center = Offset(rx, ry))
                    }

                    // Reticle
                    val cx = w / 2f
                    val cy = h / 2f
                    drawCircle(Color(0x8800E5FF), radius = 6f, center = Offset(cx, cy))
                }

                // Camera POV Top Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC0F141C))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "📹 Roko CAM • LIVE POV",
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC0F141C))
                            .clickable { isOverheadView = !isOverheadView }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isOverheadView) "⇄ Room" else "⇄ Radar",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Camera Bottom Mode Tag
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xCC0F141C))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🧐 Explorer Mode",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- 2. Bottom Control Panel ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A24)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D3B))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Speed Bar Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "🏎️", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Speed ${String.format("%.1fx", effectiveSpeed)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Slider(
                            value = speedMultiplier,
                            onValueChange = { speedMultiplier = it },
                            valueRange = 0.2f..2.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF00E5FF),
                                activeTrackColor = Color(0xFF00E5FF)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF182230))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Safe Arena Cap",
                            color = Color(0xFF10B981),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // D-Pad + Actions Layout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // D-Pad
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF182230))
                            .border(1.dp, Color(0xFF223246), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        // Up
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(42.dp)
                                .clickable { onDriveManual(0f, -1.0f, effectiveSpeed) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "▲", fontSize = 20.sp, color = Color(0xFF00E5FF))
                        }
                        // Down
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(42.dp)
                                .clickable { onDriveManual(0f, 1.0f, effectiveSpeed) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "▼", fontSize = 20.sp, color = Color(0xFF00E5FF))
                        }
                        // Left
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(42.dp)
                                .clickable { onDriveManual(-1.0f, 0f, effectiveSpeed) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "◄", fontSize = 20.sp, color = Color(0xFF00E5FF))
                        }
                        // Right
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(42.dp)
                                .clickable { onDriveManual(1.0f, 0f, effectiveSpeed) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "►", fontSize = 20.sp, color = Color(0xFF00E5FF))
                        }

                        // Center Eye Icon
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF223246)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🧐", fontSize = 16.sp)
                        }
                    }

                    // Action Controls Column
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLiftArmDelta(0.2f) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2D3B)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Lift ▲", fontSize = 12.sp, color = Color.White)
                            }
                            Button(
                                onClick = { onLiftArmDelta(-0.2f) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2D3B)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Lift ▼", fontSize = 12.sp, color = Color.White)
                            }
                        }

                        Button(
                            onClick = onGrabCube,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (robotState.heldCubeId != null) "Drop Cube" else "Grab Cube",
                                color = Color(0xFF0F141C),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onBeep,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2D3B)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Beep / Say Hi", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
