package com.lucastestlab.myrobotfriends.ui.blockly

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucastestlab.myrobotfriends.model.BlockCommand
import com.lucastestlab.myrobotfriends.model.BlockCommandType
import com.lucastestlab.myrobotfriends.model.BlockRecipe
import com.lucastestlab.myrobotfriends.model.CubeColors
import com.lucastestlab.myrobotfriends.model.CubeState
import com.lucastestlab.myrobotfriends.model.RobotMood
import com.lucastestlab.myrobotfriends.model.RobotState
import com.lucastestlab.myrobotfriends.ui.arena.IsometricArenaCanvas

@Composable
fun BlocklyScreen(
    robotState: RobotState,
    cubes: List<CubeState>,
    programBlocks: List<BlockCommand>,
    isProgramRunning: Boolean,
    recipes: List<BlockRecipe>,
    onRunProgram: () -> Unit,
    onStopProgram: () -> Unit,
    onAddBlock: (BlockCommandType) -> Unit,
    onUpdateBlock: (Int, BlockCommand) -> Unit,
    onMoveBlock: (Int, Int) -> Unit,
    onRemoveBlock: (Int) -> Unit,
    onDuplicateBlock: (Int) -> Unit,
    onLoadRecipe: (BlockRecipe) -> Unit,
    onClearBlocks: () -> Unit,
    onToggleAi: () -> Unit,
    onToggleSound: () -> Unit,
    onDockRobot: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddModal by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F141C))
            .padding(12.dp)
    ) {
        // --- 1. Top Mini Room Preview ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A24)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D3B))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                IsometricArenaCanvas(
                    robotState = robotState,
                    cubes = cubes,
                    onTapFloor = { _, _ -> },
                    onTapCube = {},
                    onTapRobot = {},
                    modifier = Modifier.fillMaxSize()
                )

                // Top Toolbar Buttons Overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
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
                            text = "Roko • ${robotState.mood.emoji} ${robotState.mood.label}",
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillIconButton(icon = "✨", onClick = onToggleAi)
                        PillIconButton(icon = if (robotState.soundEnabled) "🔊" else "🔇", onClick = onToggleSound)
                        PillIconButton(icon = "🔄", onClick = onDockRobot)
                        PillIconButton(icon = "🗑️", onClick = onClearBlocks)
                    }
                }

                // Run Button Overlay
                Button(
                    onClick = { if (isProgramRunning) onStopProgram() else onRunProgram() },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isProgramRunning) Color(0xFFEF4444) else Color(0xFF10B981)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (isProgramRunning) "⏹ Stop" else "▶ Run",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- 2. Program Tabs & Add Button ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF00E5FF))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "My Program (${programBlocks.size})",
                    color = Color(0xFF0F141C),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF182230))
                    .border(1.dp, Color(0xFF223246), RoundedCornerShape(16.dp))
                    .clickable { showAddModal = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "+ Add Command Blocks",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- 3. Presets / Recipes Bar ---
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Recipes:",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recipes) { recipe ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF182230))
                            .border(1.dp, Color(0xFF223246), RoundedCornerShape(12.dp))
                            .clickable { onLoadRecipe(recipe) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = recipe.title,
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- 4. Block Editor List ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A24)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D3B))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF59E0B))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "▶ WHEN RUN IS PRESSED (${programBlocks.size} blocks)",
                        color = Color(0xFF0F141C),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (programBlocks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No blocks added yet!\nTap '+ Add Command Blocks' or pick a Recipe.",
                            color = Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(programBlocks) { index, block ->
                            BlockItemCard(
                                index = index,
                                totalCount = programBlocks.size,
                                block = block,
                                onUpdate = { updated -> onUpdateBlock(index, updated) },
                                onMoveUp = { onMoveBlock(index, index - 1) },
                                onMoveDown = { onMoveBlock(index, index + 1) },
                                onDuplicate = { onDuplicateBlock(index) },
                                onRemove = { onRemoveBlock(index) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Block Modal Dialog
    if (showAddModal) {
        AlertDialog(
            onDismissRequest = { showAddModal = false },
            title = {
                Text(
                    text = "Add Command Block",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlockCommandType.entries.forEach { type ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E2D3B))
                                .clickable {
                                    onAddBlock(type)
                                    showAddModal = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = type.displayName,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddModal = false }) {
                    Text("Cancel", color = Color(0xFF00E5FF))
                }
            },
            containerColor = Color(0xFF131A24),
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun PillIconButton(
    icon: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xCC0F141C))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = icon, fontSize = 14.sp)
    }
}

@Composable
private fun BlockItemCard(
    index: Int,
    totalCount: Int,
    block: BlockCommand,
    onUpdate: (BlockCommand) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit
) {
    val blockColor = when (block.type) {
        BlockCommandType.SET_MOOD -> Color(0xFFEC4899)
        BlockCommandType.DRIVE_TO_CUBE -> Color(0xFF3B82F6)
        BlockCommandType.STACK_CUBES -> Color(0xFF8B5CF6)
        BlockCommandType.PLAY_SOUND -> Color(0xFFA855F7)
        BlockCommandType.VICTORY_DANCE -> Color(0xFFD946EF)
        BlockCommandType.GLOW_CUBE -> Color(0xFF06B6D4)
        BlockCommandType.WAIT -> Color(0xFF64748B)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(blockColor)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.type.displayName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Parameter Selectors
                when (block.type) {
                    BlockCommandType.SET_MOOD -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RobotMood.entries.forEach { m ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (block.mood == m) Color.White else Color(0x33FFFFFF))
                                        .clickable { onUpdate(block.copy(mood = m)) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = m.emoji,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                    BlockCommandType.DRIVE_TO_CUBE, BlockCommandType.STACK_CUBES -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3).forEach { cid ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (block.cubeId == cid) Color.White else Color(0x33FFFFFF))
                                        .clickable { onUpdate(block.copy(cubeId = cid)) }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Cube #$cid",
                                        fontSize = 11.sp,
                                        color = if (block.cubeId == cid) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }
                    BlockCommandType.GLOW_CUBE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Cyan" to CubeColors.CYAN,
                                "Yellow" to CubeColors.YELLOW,
                                "Green" to CubeColors.GREEN,
                                "Red" to CubeColors.RED
                            ).forEach { (name, colorHex) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (block.colorHex == colorHex) Color.White else Color(0x33FFFFFF))
                                        .clickable { onUpdate(block.copy(colorHex = colorHex)) }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = name,
                                        fontSize = 11.sp,
                                        color = if (block.colorHex == colorHex) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }
                    else -> {}
                }
            }

            // Controls (Up, Down, Duplicate, Delete)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .clickable { onMoveUp() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("▲", fontSize = 11.sp, color = Color.White)
                    }
                }
                if (index < totalCount - 1) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .clickable { onMoveDown() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("▼", fontSize = 11.sp, color = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .clickable { onDuplicate() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("📋", fontSize = 11.sp)
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .clickable { onRemove() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
