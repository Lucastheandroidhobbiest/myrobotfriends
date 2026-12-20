package com.lucastestlab.myrobotfriends

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lucastestlab.myrobotfriends.model.TabType
import com.lucastestlab.myrobotfriends.ui.arena.IsometricArenaCanvas
import com.lucastestlab.myrobotfriends.ui.blockly.BlocklyScreen
import com.lucastestlab.myrobotfriends.ui.components.BottomNavBar
import com.lucastestlab.myrobotfriends.ui.components.TopStatusBar
import com.lucastestlab.myrobotfriends.ui.explorer.ExplorerScreen
import com.lucastestlab.myrobotfriends.ui.games.GamesOverlay
import com.lucastestlab.myrobotfriends.ui.theme.MyrobotfriendsTheme
import com.lucastestlab.myrobotfriends.viewmodel.RobotViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyrobotfriendsTheme {
                MyRobotFriendsApp()
            }
        }
    }
}

@Composable
fun MyRobotFriendsApp(
    viewModel: RobotViewModel = viewModel()
) {
    val robotState by viewModel.robotState.collectAsState()
    val cubes by viewModel.cubes.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val gameState by viewModel.gameState.collectAsState()
    val programBlocks by viewModel.programBlocks.collectAsState()
    val isProgramRunning by viewModel.isProgramRunning.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF191714),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopStatusBar(
                robotState = robotState,
                onPetClick = { viewModel.petRobot() },
                modifier = Modifier.statusBarsPadding()
            )
        },
        bottomBar = {
            BottomNavBar(
                selectedTab = currentTab,
                onTabSelected = { tab -> viewModel.selectTab(tab) },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF191714))
        ) {
            when (currentTab) {
                TabType.ARENA -> {
                    IsometricArenaCanvas(
                        robotState = robotState,
                        cubes = cubes,
                        onTapFloor = { x, y -> viewModel.tapFloor(x, y) },
                        onTapCube = { cubeId -> viewModel.tapCube(cubeId) },
                        onTapRobot = { viewModel.petRobot() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                TabType.GAMES -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        IsometricArenaCanvas(
                            robotState = robotState,
                            cubes = cubes,
                            onTapFloor = { x, y -> viewModel.tapFloor(x, y) },
                            onTapCube = { cubeId -> viewModel.tapCube(cubeId) },
                            onTapRobot = { viewModel.petRobot() },
                            modifier = Modifier.fillMaxSize()
                        )
                        GamesOverlay(
                            gameState = gameState,
                            onStartGame = { gameType -> viewModel.startGame(gameType) },
                            onQuitGame = { viewModel.quitGame() }
                        )
                    }
                }
                TabType.EXPLORER -> {
                    ExplorerScreen(
                        robotState = robotState,
                        cubes = cubes,
                        onDriveManual = { dx, dy, speed -> viewModel.driveManual(dx, dy, speed) },
                        onLiftArmDelta = { delta -> viewModel.liftArmDelta(delta) },
                        onGrabCube = { viewModel.grabCube() },
                        onBeep = { viewModel.soundManager.playBleep() },
                        onVictoryDance = {
                            viewModel.addBlock(com.lucastestlab.myrobotfriends.model.BlockCommandType.VICTORY_DANCE)
                            viewModel.runProgram()
                        }
                    )
                }
                TabType.BLOCKLY -> {
                    BlocklyScreen(
                        robotState = robotState,
                        cubes = cubes,
                        programBlocks = programBlocks,
                        isProgramRunning = isProgramRunning,
                        recipes = viewModel.recipes,
                        onRunProgram = { viewModel.runProgram() },
                        onStopProgram = { viewModel.stopProgram() },
                        onAddBlock = { type -> viewModel.addBlock(type) },
                        onUpdateBlock = { index, block -> viewModel.updateBlock(index, block) },
                        onMoveBlock = { from, to -> viewModel.moveBlock(from, to) },
                        onRemoveBlock = { index -> viewModel.removeBlock(index) },
                        onDuplicateBlock = { index -> viewModel.duplicateBlock(index) },
                        onLoadRecipe = { recipe -> viewModel.loadRecipe(recipe) },
                        onClearBlocks = { viewModel.clearBlocks() },
                        onToggleAi = { viewModel.toggleAutonomousAi() },
                        onToggleSound = { viewModel.toggleSound() },
                        onDockRobot = { viewModel.dockRobot() }
                    )
                }
            }
        }
    }
}
