package com.lucastestlab.myrobotfriends.ui.arena

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.lucastestlab.myrobotfriends.model.CubeColors
import com.lucastestlab.myrobotfriends.model.CubeState
import com.lucastestlab.myrobotfriends.model.RobotMood
import com.lucastestlab.myrobotfriends.model.RobotState
import kotlin.math.hypot

@Composable
fun IsometricArenaCanvas(
    robotState: RobotState,
    cubes: List<CubeState>,
    onTapFloor: (Float, Float) -> Unit,
    onTapCube: (Int) -> Unit,
    onTapRobot: () -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(robotState, cubes) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()

                    val centerX = w / 2f
                    val centerY = h * 0.45f
                    val isoDx = (w * 0.92f) / 10f
                    val isoDy = isoDx * 0.5f

                    // Inverse Isometric Projection
                    val dx = tapOffset.x - centerX
                    val dy = tapOffset.y - centerY

                    val worldX = (dx / isoDx) + (dy / isoDy)
                    val worldY = (dy / isoDy) - (dx / isoDx)

                    // 1. Hit test Robot
                    val robotScreenX = centerX + (robotState.x - robotState.y) * (isoDx / 2f)
                    val robotScreenY = centerY + (robotState.x + robotState.y) * (isoDy / 2f)
                    val distRobot = hypot((tapOffset.x - robotScreenX).toDouble(), (tapOffset.y - (robotScreenY - 30f)).toDouble()).toFloat()

                    if (distRobot < 65f) {
                        onTapRobot()
                        return@detectTapGestures
                    }

                    // 2. Hit test Cubes
                    for (cube in cubes) {
                        val cubeScreenX = centerX + (cube.x - cube.y) * (isoDx / 2f)
                        val cubeScreenY = centerY + (cube.x + cube.y) * (isoDy / 2f) - (cube.zIndex * 35f)
                        val distCube = hypot((tapOffset.x - cubeScreenX).toDouble(), (tapOffset.y - (cubeScreenY - 15f)).toDouble()).toFloat()
                        if (distCube < 50f) {
                            onTapCube(cube.id)
                            return@detectTapGestures
                        }
                    }

                    // 3. Hit test Floor
                    if (worldX in 0.0f..10.0f && worldY in 0.0f..10.0f) {
                        onTapFloor(worldX, worldY)
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        val centerX = w / 2f
        val centerY = h * 0.45f
        val isoDx = (w * 0.92f) / 10f
        val isoDy = isoDx * 0.5f

        fun toScreen(x: Float, y: Float, z: Float = 0.0f): Offset {
            val sx = centerX + (x - y) * (isoDx / 2f)
            val sy = centerY + (x + y) * (isoDy / 2f) - (z * isoDy * 1.2f)
            return Offset(sx, sy)
        }

        // --- 1. Back Walls & Background Room ---
        drawRect(
            color = Color(0xFF1A1D24),
            size = Size(w, h)
        )

        // Upper wall gradient/fill
        val wallPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, toScreen(10f, 0f).y)
            lineTo(toScreen(0f, 0f).x, toScreen(0f, 0f).y)
            lineTo(0f, toScreen(0f, 10f).y)
            close()
        }
        drawPath(wallPath, Color(0xFF2E3440))

        // Window on back wall
        val winLeft = toScreen(3f, 0f)
        val winRight = toScreen(7f, 0f)
        val winPath = Path().apply {
            moveTo(winLeft.x, winLeft.y - 140f)
            lineTo(winRight.x, winRight.y - 140f)
            lineTo(winRight.x, winRight.y - 40f)
            lineTo(winLeft.x, winLeft.y - 40f)
            close()
        }
        drawPath(winPath, Color(0xFF88C0D0))
        drawPath(winPath, Color(0xFFECEFF4), style = Stroke(width = 4f))

        // Sunlight beam onto floor
        val beamPath = Path().apply {
            moveTo(winLeft.x, winLeft.y - 40f)
            lineTo(winRight.x, winRight.y - 40f)
            lineTo(toScreen(8f, 5f).x, toScreen(8f, 5f).y)
            lineTo(toScreen(2f, 5f).x, toScreen(2f, 5f).y)
            close()
        }
        drawPath(beamPath, Color(0x22FFF099))

        // --- 1b. Cozmo 3D Charging Dock (Back Right Wall: x=7.5..9.5, y=0..1.5) ---
        val dockP1 = toScreen(7.5f, 0.0f)
        val dockP2 = toScreen(9.5f, 0.0f)
        val dockP3 = toScreen(9.5f, 1.5f)
        val dockP4 = toScreen(7.5f, 1.5f)

        // Floor Base Plate
        val dockFloorPath = Path().apply {
            moveTo(dockP1.x, dockP1.y)
            lineTo(dockP2.x, dockP2.y)
            lineTo(dockP3.x, dockP3.y)
            lineTo(dockP4.x, dockP4.y)
            close()
        }
        drawPath(dockFloorPath, Color(0xFF1C2430))
        drawPath(dockFloorPath, Color(0xFF384758), style = Stroke(width = 3f))

        // Back Charging Wall (slanted upwards against back wall)
        val wallH = 45f
        val wallTop1 = Offset(dockP1.x, dockP1.y - wallH)
        val wallTop2 = Offset(dockP2.x, dockP2.y - wallH)
        val dockWallPath = Path().apply {
            moveTo(dockP1.x, dockP1.y)
            lineTo(dockP2.x, dockP2.y)
            lineTo(wallTop2.x, wallTop2.y)
            lineTo(wallTop1.x, wallTop1.y)
            close()
        }
        drawPath(dockWallPath, Color(0xFF283344))
        drawPath(dockWallPath, Color(0xFF475870), style = Stroke(width = 2f))

        // Gold Charging Contacts on Dock Wall
        val contact1 = Offset((dockP1.x + dockP2.x) / 2f - 14f, (dockP1.y + wallTop1.y) / 2f)
        val contact2 = Offset((dockP1.x + dockP2.x) / 2f + 14f, (dockP1.y + wallTop1.y) / 2f)
        drawRect(Color(0xFFFFD600), topLeft = Offset(contact1.x - 5f, contact1.y - 8f), size = Size(10f, 16f))
        drawRect(Color(0xFFFFD600), topLeft = Offset(contact2.x - 5f, contact2.y - 8f), size = Size(10f, 16f))

        // Dock Status LED Light (Green / Pulsing Cyan when docked)
        val isRobotDocked = (robotState.x in 7.2f..9.8f && robotState.y in 0.0f..1.8f)
        val ledColor = if (isRobotDocked) Color(0xFF00E5FF) else Color(0xFF10B981)
        val ledPos = Offset((wallTop1.x + wallTop2.x) / 2f, (wallTop1.y + wallTop2.y) / 2f + 8f)

        if (isRobotDocked) {
            drawCircle(ledColor.copy(alpha = 0.4f), radius = 12f, center = ledPos)
        }
        drawCircle(ledColor, radius = 6f, center = ledPos)

        // --- 2. Wooden Floor & Area Rug ---
        // Floor grid
        for (x in 0 until 10) {
            for (y in 0 until 10) {
                val p1 = toScreen(x.toFloat(), y.toFloat())
                val p2 = toScreen((x + 1).toFloat(), y.toFloat())
                val p3 = toScreen((x + 1).toFloat(), (y + 1).toFloat())
                val p4 = toScreen(x.toFloat(), (y + 1).toFloat())

                val tilePath = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    close()
                }

                val tileColor = if ((x + y) % 2 == 0) Color(0xFF5E4B3C) else Color(0xFF524032)
                drawPath(tilePath, tileColor)
                drawPath(tilePath, Color(0xFF3B2D23), style = Stroke(width = 1f))
            }
        }

        // Cream Rug with Dark Green Trim (x: 1.5..8.5, y: 1.5..8.5)
        val rugOuter1 = toScreen(1.5f, 1.5f)
        val rugOuter2 = toScreen(8.5f, 1.5f)
        val rugOuter3 = toScreen(8.5f, 8.5f)
        val rugOuter4 = toScreen(1.5f, 8.5f)

        val rugTrimPath = Path().apply {
            moveTo(rugOuter1.x, rugOuter1.y)
            lineTo(rugOuter2.x, rugOuter2.y)
            lineTo(rugOuter3.x, rugOuter3.y)
            lineTo(rugOuter4.x, rugOuter4.y)
            close()
        }
        drawPath(rugTrimPath, Color(0xFF1F4E3D))

        val rugInner1 = toScreen(1.8f, 1.8f)
        val rugInner2 = toScreen(8.2f, 1.8f)
        val rugInner3 = toScreen(8.2f, 8.2f)
        val rugInner4 = toScreen(1.8f, 8.2f)

        val rugInnerPath = Path().apply {
            moveTo(rugInner1.x, rugInner1.y)
            lineTo(rugInner2.x, rugInner2.y)
            lineTo(rugInner3.x, rugInner3.y)
            lineTo(rugInner4.x, rugInner4.y)
            close()
        }
        drawPath(rugInnerPath, Color(0xFFE5D5C5))

        // Target marker if robot driving
        if (robotState.isDriving) {
            val targetPos = toScreen(robotState.targetX, robotState.targetY)
            drawCircle(Color(0x6600E5FF), radius = 24f, center = targetPos)
            drawCircle(Color(0xFF00E5FF), radius = 8f, center = targetPos)
        }

        // --- Sort Cubes & Robot for Depth Rendering ---
        val sortedCubes = cubes.sortedBy { it.x + it.y + it.zIndex * 2f }
        val robotDepth = robotState.x + robotState.y

        var robotDrawn = false

        for (cube in sortedCubes) {
            val cubeDepth = cube.x + cube.y + cube.zIndex * 2f
            if (!robotDrawn && robotDepth < cubeDepth) {
                drawRobot(robotState, ::toScreen, isoDx, isoDy)
                robotDrawn = true
            }
            drawCube(cube, ::toScreen, isoDx, isoDy)
        }

        if (!robotDrawn) {
            drawRobot(robotState, ::toScreen, isoDx, isoDy)
        }
    }
}

private fun DrawScope.drawCube(
    cube: CubeState,
    toScreen: (Float, Float, Float) -> Offset,
    isoDx: Float,
    isoDy: Float
) {
    val z = cube.zIndex * 0.8f
    val base = toScreen(cube.x, cube.y, z)
    val cubeW = isoDx * 0.55f
    val cubeH = isoDy * 0.75f

    // Shadow
    drawOval(
        color = Color(0x44000000),
        topLeft = Offset(base.x - cubeW / 2f, base.y - cubeH / 4f),
        size = Size(cubeW, cubeH / 2f)
    )

    // Cube 3D isometric faces
    val pCenter = Offset(base.x, base.y - cubeH)
    val pTop = Offset(base.x, base.y - cubeH * 1.6f)
    val pLeft = Offset(base.x - cubeW / 2f, base.y - cubeH * 1.3f)
    val pRight = Offset(base.x + cubeW / 2f, base.y - cubeH * 1.3f)
    val pBottomLeft = Offset(base.x - cubeW / 2f, base.y - cubeH * 0.3f)
    val pBottomRight = Offset(base.x + cubeW / 2f, base.y - cubeH * 0.3f)
    val pBottomCenter = base

    val glowColor = if (cube.glowColor != CubeColors.OFF) Color(cube.glowColor.toInt()) else Color(0xFF3B4252)

    // Top face
    val topFace = Path().apply {
        moveTo(pCenter.x, pCenter.y)
        lineTo(pRight.x, pRight.y)
        lineTo(pTop.x, pTop.y)
        lineTo(pLeft.x, pLeft.y)
        close()
    }
    drawPath(topFace, Color(0xFF4C566A))

    // Left face
    val leftFace = Path().apply {
        moveTo(pCenter.x, pCenter.y)
        lineTo(pLeft.x, pLeft.y)
        lineTo(pBottomLeft.x, pBottomLeft.y)
        lineTo(pBottomCenter.x, pBottomCenter.y)
        close()
    }
    drawPath(leftFace, Color(0xFF3B4252))

    // Right face
    val rightFace = Path().apply {
        moveTo(pCenter.x, pCenter.y)
        lineTo(pRight.x, pRight.y)
        lineTo(pBottomRight.x, pBottomRight.y)
        lineTo(pBottomCenter.x, pBottomCenter.y)
        close()
    }
    drawPath(rightFace, Color(0xFF2E3440))

    // Glowing LED Edges
    if (cube.glowColor != CubeColors.OFF) {
        val strokeW = if (cube.isFlashing) 6f else 4f
        drawPath(topFace, glowColor, style = Stroke(width = strokeW))
        drawPath(leftFace, glowColor, style = Stroke(width = strokeW))
        drawPath(rightFace, glowColor, style = Stroke(width = strokeW))
    } else {
        drawPath(topFace, Color(0xFF88C0D0), style = Stroke(width = 2f))
    }

    // Top Symbol Icon
    val textPaint = Paint().apply {
        color = if (cube.glowColor != CubeColors.OFF) glowColor.toArgb() else Color.White.toArgb()
        textSize = cubeW * 0.45f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    val topCenter = Offset(base.x, base.y - cubeH * 1.3f)
    drawContext.canvas.nativeCanvas.drawText(
        cube.symbol,
        topCenter.x,
        topCenter.y + (textPaint.textSize / 3f),
        textPaint
    )
}

private fun DrawScope.drawRobot(
    state: RobotState,
    toScreen: (Float, Float, Float) -> Offset,
    isoDx: Float,
    isoDy: Float
) {
    val pos = toScreen(state.x, state.y, 0f)
    val robotW = isoDx * 0.9f
    val robotH = isoDy * 1.3f

    // Robot Shadow
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(pos.x - robotW / 2f, pos.y - robotH / 4f),
        size = Size(robotW, robotH / 2f)
    )

    val bodyCenter = Offset(pos.x, pos.y - robotH * 0.5f)

    // 1. Treads / Wheels
    val treadW = robotW * 0.3f
    val treadH = robotH * 0.5f
    // Left tread
    drawRoundRect(
        color = Color(0xFF1E222A),
        topLeft = Offset(bodyCenter.x - robotW * 0.55f, bodyCenter.y - treadH * 0.2f),
        size = Size(treadW, treadH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
    )
    // Right tread
    drawRoundRect(
        color = Color(0xFF1E222A),
        topLeft = Offset(bodyCenter.x + robotW * 0.25f, bodyCenter.y - treadH * 0.2f),
        size = Size(treadW, treadH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
    )

    // Moving tread wheel dots animation
    val animOffset = if (state.isDriving) (System.currentTimeMillis() % 600) / 600f * 20f else 0f
    drawCircle(Color(0xFF4C566A), radius = 6f, center = Offset(bodyCenter.x - robotW * 0.4f, bodyCenter.y + animOffset - 5f))
    drawCircle(Color(0xFF4C566A), radius = 6f, center = Offset(bodyCenter.x + robotW * 0.4f, bodyCenter.y + animOffset - 5f))

    // 2. Chassis / Main Body
    val chassisPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = bodyCenter.x - robotW * 0.38f,
                top = bodyCenter.y - robotH * 0.45f,
                right = bodyCenter.x + robotW * 0.38f,
                bottom = bodyCenter.y + robotH * 0.35f,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f)
            )
        )
    }
    drawPath(chassisPath, Color(0xFF2E3440))
    drawPath(chassisPath, Color(0xFF434C5E), style = Stroke(width = 3f))

    // 3. Articulated Lift Arms
    val liftOffset = state.liftHeight * (robotH * 0.6f)
    val armY = bodyCenter.y - robotH * 0.1f - liftOffset

    val leftArmPath = Path().apply {
        moveTo(bodyCenter.x - robotW * 0.42f, bodyCenter.y)
        lineTo(bodyCenter.x - robotW * 0.5f, armY)
        lineTo(bodyCenter.x - robotW * 0.2f, armY)
    }
    val rightArmPath = Path().apply {
        moveTo(bodyCenter.x + robotW * 0.42f, bodyCenter.y)
        lineTo(bodyCenter.x + robotW * 0.5f, armY)
        lineTo(bodyCenter.x + robotW * 0.2f, armY)
    }
    drawPath(leftArmPath, Color(0xFFD8DEE9), style = Stroke(width = 8f))
    drawPath(rightArmPath, Color(0xFFD8DEE9), style = Stroke(width = 8f))

    // 4. Head Unit & OLED Screen
    val headY = bodyCenter.y - robotH * 0.7f - (state.headTilt * 0.8f)
    val headW = robotW * 0.72f
    val headH = robotH * 0.52f
    val headRect = Offset(bodyCenter.x - headW / 2f, headY - headH / 2f)

    // Head casing
    drawRoundRect(
        color = Color(0xFF3B4252),
        topLeft = headRect,
        size = Size(headW, headH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
    )

    // Glossy OLED Screen
    val screenMargin = 6f
    val screenW = headW - screenMargin * 2
    val screenH = headH - screenMargin * 2
    val screenPos = Offset(headRect.x + screenMargin, headRect.y + screenMargin)

    drawRoundRect(
        color = Color(0xFF090C10),
        topLeft = screenPos,
        size = Size(screenW, screenH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF00E5FF),
        topLeft = screenPos,
        size = Size(screenW, screenH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
        style = Stroke(width = 2f)
    )

    // Expressive Pixel Eyes
    val eyeColor = Color(0xFF00F5FF)
    val eyeY = screenPos.y + screenH * 0.5f
    val leftEyeX = screenPos.x + screenW * 0.3f
    val rightEyeX = screenPos.x + screenW * 0.7f

    if (state.isBlinking) {
        // Flat line eyelids when blinking
        drawLine(eyeColor, Offset(leftEyeX - 12f, eyeY), Offset(leftEyeX + 12f, eyeY), strokeWidth = 5f)
        drawLine(eyeColor, Offset(rightEyeX - 12f, eyeY), Offset(rightEyeX + 12f, eyeY), strokeWidth = 5f)
    } else {
        when (state.mood) {
            RobotMood.HAPPY -> {
                // Curved arch eyes ^ ^
                val archLeft = Path().apply {
                    moveTo(leftEyeX - 14f, eyeY + 4f)
                    quadraticTo(leftEyeX, eyeY - 14f, leftEyeX + 14f, eyeY + 4f)
                }
                val archRight = Path().apply {
                    moveTo(rightEyeX - 14f, eyeY + 4f)
                    quadraticTo(rightEyeX, eyeY - 14f, rightEyeX + 14f, eyeY + 4f)
                }
                drawPath(archLeft, eyeColor, style = Stroke(width = 6f))
                drawPath(archRight, eyeColor, style = Stroke(width = 6f))
            }
            RobotMood.CURIOUS -> {
                // One wide eye, one tilted slightly smaller eye
                drawCircle(eyeColor, radius = 12f, center = Offset(leftEyeX, eyeY - 2f))
                drawCircle(eyeColor, radius = 8f, center = Offset(rightEyeX, eyeY + 2f))
            }
            RobotMood.EXCITED, RobotMood.VICTORY -> {
                // Star / big happy arches
                val archLeft = Path().apply {
                    moveTo(leftEyeX - 16f, eyeY + 6f)
                    quadraticTo(leftEyeX, eyeY - 18f, leftEyeX + 16f, eyeY + 6f)
                }
                val archRight = Path().apply {
                    moveTo(rightEyeX - 16f, eyeY + 6f)
                    quadraticTo(rightEyeX, eyeY - 18f, rightEyeX + 16f, eyeY + 6f)
                }
                drawPath(archLeft, eyeColor, style = Stroke(width = 7f))
                drawPath(archRight, eyeColor, style = Stroke(width = 7f))
                // Sparkle dots
                drawCircle(Color.White, radius = 3f, center = Offset(leftEyeX + 4f, eyeY - 8f))
                drawCircle(Color.White, radius = 3f, center = Offset(rightEyeX + 4f, eyeY - 8f))
            }
            RobotMood.SLEEPY -> {
                // Flat line eyelids - -
                drawLine(eyeColor, Offset(leftEyeX - 12f, eyeY + 4f), Offset(leftEyeX + 12f, eyeY + 4f), strokeWidth = 5f)
                drawLine(eyeColor, Offset(rightEyeX - 12f, eyeY + 4f), Offset(rightEyeX + 12f, eyeY + 4f), strokeWidth = 5f)
            }
            RobotMood.SAD -> {
                // Drooping sad eyes ~ ~
                val sadLeft = Path().apply {
                    moveTo(leftEyeX - 14f, eyeY - 6f)
                    quadraticTo(leftEyeX, eyeY + 12f, leftEyeX + 14f, eyeY - 6f)
                }
                val sadRight = Path().apply {
                    moveTo(rightEyeX - 14f, eyeY - 6f)
                    quadraticTo(rightEyeX, eyeY + 12f, rightEyeX + 14f, eyeY - 6f)
                }
                drawPath(sadLeft, eyeColor, style = Stroke(width = 5f))
                drawPath(sadRight, eyeColor, style = Stroke(width = 5f))
            }
            RobotMood.PLAYFUL -> {
                // Wink! Right eye winking, left eye happy arch
                val archLeft = Path().apply {
                    moveTo(leftEyeX - 14f, eyeY + 4f)
                    quadraticTo(leftEyeX, eyeY - 14f, leftEyeX + 14f, eyeY + 4f)
                }
                drawPath(archLeft, eyeColor, style = Stroke(width = 6f))
                drawLine(eyeColor, Offset(rightEyeX - 12f, eyeY), Offset(rightEyeX + 12f, eyeY), strokeWidth = 5f)
            }
        }
    }
}
