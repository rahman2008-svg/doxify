package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.ScannerViewModel
import com.example.util.ImageProcessor.CropCorner
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropScreen(
    viewModel: ScannerViewModel,
    onNavigateToFilter: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = viewModel.cropSourceBitmap
    val corners = viewModel.activePageCorners

    val primaryColor = Color(0xFF0D4B2E)
    val accentColor = Color(0xFFC5A059)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Adjust Borders",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    // Rotate Button
                    IconButton(onClick = { viewModel.rotateCropSource() }) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90°", tint = Color.White)
                    }

                    // Reset Button
                    IconButton(
                        onClick = {
                            val b = viewModel.cropSourceBitmap
                            if (b != null) {
                                val w = b.width.toFloat()
                                val h = b.height.toFloat()
                                viewModel.activePageCorners = listOf(
                                    CropCorner(w * 0.05f, h * 0.05f),
                                    CropCorner(w * 0.95f, h * 0.05f),
                                    CropCorner(w * 0.95f, h * 0.95f),
                                    CropCorner(w * 0.05f, h * 0.95f)
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Crop", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = primaryColor)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = Color.White,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onNavigateBack,
                        colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
                    ) {
                        Text("Retake", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            viewModel.applyCrop()
                            onNavigateToFilter()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("crop_next_trigger")
                    ) {
                        Text("Next", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF1E1E1E)),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null && corners.size == 4) {
                InteractiveCropCanvas(
                    bitmap = bitmap,
                    corners = corners,
                    onCornersUpdated = { updatedCorners ->
                        viewModel.activePageCorners = updatedCorners
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            } else {
                CircularProgressIndicator(color = accentColor)
            }
        }
    }
}

@Composable
fun InteractiveCropCanvas(
    bitmap: Bitmap,
    corners: List<CropCorner>,
    onCornersUpdated: (List<CropCorner>) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize(0, 0)) }
    var activeDraggedIndex by remember { mutableStateOf(-1) }

    val handleRadius = 14.dp
    val handleStrokeWidth = 3.dp

    // Calculate scaling and offsets to draw the bitmap fitted inside the canvas
    val bitmapWidth = bitmap.width.toFloat()
    val bitmapHeight = bitmap.height.toFloat()

    val scaleX = if (canvasSize.width > 0) canvasSize.width.toFloat() / bitmapWidth else 1f
    val scaleY = if (canvasSize.height > 0) canvasSize.height.toFloat() / bitmapHeight else 1f
    val scale = scaleX.coerceAtMost(scaleY)

    val displayWidth = bitmapWidth * scale
    val displayHeight = bitmapHeight * scale

    val offsetX = if (canvasSize.width > 0) (canvasSize.width - displayWidth) / 2f else 0f
    val offsetY = if (canvasSize.height > 0) (canvasSize.height - displayHeight) / 2f else 0f

    // Helper to map Bitmap coordinates to Screen (Canvas) coordinates
    fun mapBitmapToScreen(corner: CropCorner): Offset {
        return Offset(
            corner.x * scale + offsetX,
            corner.y * scale + offsetY
        )
    }

    // Helper to map Screen (Canvas) coordinates back to Bitmap coordinates
    fun mapScreenToBitmap(offset: Offset): CropCorner {
        val x = ((offset.x - offsetX) / scale).coerceIn(0f, bitmapWidth)
        val y = ((offset.y - offsetY) / scale).coerceIn(0f, bitmapHeight)
        return CropCorner(x, y)
    }

    Box(
        modifier = modifier
            .pointerInput(canvasSize, corners) {
                detectDragGestures(
                    onDragStart = { startOffset: Offset ->
                        // Find the nearest handle within 45dp (screen space)
                        var minDistance = Float.MAX_VALUE
                        var nearestIndex = -1

                        for (i in 0..3) {
                            val screenPos = mapBitmapToScreen(corners[i])
                            val dx = screenPos.x - startOffset.x
                            val dy = screenPos.y - startOffset.y
                            val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()

                            if (dist < minDistance) {
                                minDistance = dist
                                nearestIndex = i
                            }
                        }

                        // Max interactive distance is 45dp on screen
                        val maxDistanceThreshold = 45.dp.toPx()
                        if (minDistance < maxDistanceThreshold) {
                            activeDraggedIndex = nearestIndex
                        } else {
                            activeDraggedIndex = -1
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (activeDraggedIndex in 0..3) {
                            change.consume()
                            val currentScreenPos = mapBitmapToScreen(corners[activeDraggedIndex])
                            val targetScreenPos = currentScreenPos + dragAmount
                            val targetBitmapCorner = mapScreenToBitmap(targetScreenPos)

                            val updatedList = corners.toMutableList()
                            updatedList[activeDraggedIndex] = targetBitmapCorner
                            onCornersUpdated(updatedList)
                        }
                    },
                    onDragEnd = {
                        activeDraggedIndex = -1
                    },
                    onDragCancel = {
                        activeDraggedIndex = -1
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
        ) {
            if (size.width.toInt() != canvasSize.width || size.height.toInt() != canvasSize.height) {
                canvasSize = IntSize(size.width.toInt(), size.height.toInt())
            }

            if (displayWidth > 0 && displayHeight > 0) {
                // 1. Draw the bitmap fitted
                val srcSize = IntSize(bitmap.width, bitmap.height)
                val dstSize = IntSize(displayWidth.toInt(), displayHeight.toInt())
                val dstOffset = androidx.compose.ui.unit.IntOffset(offsetX.toInt(), offsetY.toInt())

                drawImage(
                    image = bitmap.asImageBitmap(),
                    dstOffset = dstOffset,
                    dstSize = dstSize
                )

                // Map all 4 corners to screen coordinates
                val p0 = mapBitmapToScreen(corners[0]) // Top-Left
                val p1 = mapBitmapToScreen(corners[1]) // Top-Right
                val p2 = mapBitmapToScreen(corners[2]) // Bottom-Right
                val p3 = mapBitmapToScreen(corners[3]) // Bottom-Left

                // 2. Draw semi-transparent background overlay outside the crop quadrilateral
                val fullPath = Path().apply {
                    moveTo(offsetX, offsetY)
                    lineTo(offsetX + displayWidth, offsetY)
                    lineTo(offsetX + displayWidth, offsetY + displayHeight)
                    lineTo(offsetX, offsetY + displayHeight)
                    close()
                }

                val cropPath = Path().apply {
                    moveTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    close()
                }

                // Color the cropped area translucent dark
                drawPath(
                    path = fullPath,
                    color = Color.Black.copy(alpha = 0.45f)
                )

                // Clear/highlight the cropped area inside by drawing it transparent or lightly accented
                drawPath(
                    path = cropPath,
                    color = Color.Transparent,
                    blendMode = androidx.compose.ui.graphics.BlendMode.Clear
                )

                // Draw translucent green highlight over inside crop area
                drawPath(
                    path = cropPath,
                    color = Color(0x223DDC84)
                )

                // 3. Draw crop lines with bold emerald green stroke
                drawPath(
                    path = cropPath,
                    color = Color(0xFF3DDC84),
                    style = Stroke(width = 3.dp.toPx())
                )

                // 4. Draw interactive circular handles at corners
                val points = listOf(p0, p1, p2, p3)
                for (i in 0..3) {
                    val isDragged = i == activeDraggedIndex
                    val center = points[i]

                    // Draggable handle fill (Accent Gold or Emerald Green)
                    drawCircle(
                        color = if (isDragged) Color(0xFFC5A059) else Color.White,
                        radius = handleRadius.toPx(),
                        center = center
                    )

                    // Draggable handle border
                    drawCircle(
                        color = Color(0xFF0D4B2E),
                        radius = handleRadius.toPx(),
                        center = center,
                        style = Stroke(width = handleStrokeWidth.toPx())
                    )

                    // Draw inner dot
                    drawCircle(
                        color = Color(0xFF0D4B2E),
                        radius = 4.dp.toPx(),
                        center = center
                    )
                }
            }
        }
    }
}
