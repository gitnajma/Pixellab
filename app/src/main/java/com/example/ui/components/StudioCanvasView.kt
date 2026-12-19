package com.example.ui.components

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.CanvasRenderer
import com.example.model.CanvasDocument
import com.example.model.DrawPoint
import com.example.model.DrawToolMode
import com.example.model.LayerType
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioVoid
import kotlin.math.abs

@Composable
fun StudioCanvasView(
    document: CanvasDocument,
    renderer: CanvasRenderer,
    selectedLayerId: String?,
    showGrid: Boolean,
    snapToCenterEnabled: Boolean = true,
    isDrawMode: Boolean,
    drawToolMode: DrawToolMode,
    drawColor: Long,
    drawBrushSize: Float,
    onSelectLayer: (String?) -> Unit,
    onDoubleTapText: (String) -> Unit,
    onBeginTransform: () -> Unit,
    onTransformLayer: (layerId: String, x: Float, y: Float, scale: Float, rotation: Float) -> Unit,
    onFinishStroke: (List<DrawPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestDoc by rememberUpdatedState(document)
    val latestSelectedId by rememberUpdatedState(selectedLayerId)

    val livePoints = remember { mutableStateListOf<DrawPoint>() }
    var snapCenterX by remember { mutableStateOf(false) }
    var snapCenterY by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StudioVoid)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val maxH = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)

        val docAspect = (document.width.toFloat() / document.height.toFloat()).coerceIn(0.25f, 4f)
        val containerAspect = maxW / maxH

        val canvasW: Float
        val canvasH: Float
        if (docAspect > containerAspect) {
            canvasW = maxW
            canvasH = maxW / docAspect
        } else {
            canvasH = maxH
            canvasW = maxH * docAspect
        }

        val wDp = with(density) { canvasW.toDp() }
        val hDp = with(density) { canvasH.toDp() }

        Box(
            modifier = Modifier
                .size(width = wDp, height = hDp)
                .shadow(20.dp, RoundedCornerShape(4.dp))
                .border(
                    width = if (isDrawMode) 2.dp else 1.dp,
                    color = if (isDrawMode) PixelAmber else StudioBorder,
                    shape = RoundedCornerShape(4.dp)
                )
                .clip(RoundedCornerShape(4.dp))
                .testTag("studio_canvas_surface")
                .pointerInput(isDrawMode, canvasW, canvasH) {
                    if (isDrawMode) {
                        detectDragGestures(
                            onDragStart = { start ->
                                livePoints.clear()
                                livePoints.add(
                                    DrawPoint(
                                        (start.x / canvasW).coerceIn(0f, 1f),
                                        (start.y / canvasH).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                livePoints.add(
                                    DrawPoint(
                                        (change.position.x / canvasW).coerceIn(0f, 1f),
                                        (change.position.y / canvasH).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDragEnd = {
                                if (livePoints.size >= 2) {
                                    onFinishStroke(livePoints.toList())
                                }
                                livePoints.clear()
                            },
                            onDragCancel = { livePoints.clear() }
                        )
                    } else {
                        detectTapGestures(
                            onTap = { offset ->
                                val hit = renderer.hitTest(latestDoc, offset.x, offset.y, canvasW, canvasH)
                                onSelectLayer(hit?.id)
                            },
                            onDoubleTap = { offset ->
                                val hit = renderer.hitTest(latestDoc, offset.x, offset.y, canvasW, canvasH)
                                if (hit != null && hit.type == LayerType.TEXT) {
                                    onSelectLayer(hit.id)
                                    onDoubleTapText(hit.id)
                                }
                            }
                        )
                    }
                }
                .pointerInput(isDrawMode, canvasW, canvasH) {
                    if (isDrawMode) return@pointerInput
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false)
                        val startDoc = latestDoc
                        val hit = renderer.hitTest(startDoc, first.position.x, first.position.y, canvasW, canvasH)
                            ?: startDoc.layers.firstOrNull { it.id == latestSelectedId && !it.locked && !it.hidden }
                            ?: return@awaitEachGesture

                        var currentX = hit.x
                        var currentY = hit.y
                        var currentScale = hit.scale
                        var currentRot = hit.rotation
                        var hasPushedHistory = false

                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break

                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val rot = event.calculateRotation()
                            val moved = abs(pan.x) > 0.6f || abs(pan.y) > 0.6f ||
                                abs(zoom - 1f) > 0.005f || abs(rot) > 0.25f

                            if (moved && !hit.locked) {
                                if (!hasPushedHistory) {
                                    onSelectLayer(hit.id)
                                    onBeginTransform()
                                    hasPushedHistory = true
                                }
                                currentX = (currentX + pan.x / canvasW).coerceIn(-0.15f, 1.15f)
                                currentY = (currentY + pan.y / canvasH).coerceIn(-0.15f, 1.15f)
                                currentScale = (currentScale * zoom).coerceIn(0.2f, 4.5f)
                                currentRot = (currentRot + rot) % 360f

                                if (snapToCenterEnabled) {
                                    snapCenterX = abs(currentX - 0.5f) < 0.022f
                                    snapCenterY = abs(currentY - 0.5f) < 0.022f
                                } else {
                                    snapCenterX = false
                                    snapCenterY = false
                                }
                                val fx = if (snapCenterX) 0.5f else currentX
                                val fy = if (snapCenterY) 0.5f else currentY

                                onTransformLayer(hit.id, fx, fy, currentScale, currentRot)
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })

                        snapCenterX = false
                        snapCenterY = false
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                renderer.drawDocument(
                    canvas = drawContext.canvas.nativeCanvas,
                    doc = document,
                    destRect = RectF(0f, 0f, size.width, size.height),
                    forExport = false,
                    showGrid = showGrid,
                    selectedLayerId = if (isDrawMode) null else selectedLayerId
                )

                // Live snap-to-center guides
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                if (snapCenterX) {
                    drawLine(
                        color = PixelAmber,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 2.5f,
                        pathEffect = dash
                    )
                }
                if (snapCenterY) {
                    drawLine(
                        color = PixelAmber,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2.5f,
                        pathEffect = dash
                    )
                }

                // Live freehand drawing stroke preview
                if (livePoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(livePoints[0].x * size.width, livePoints[0].y * size.height)
                        for (i in 1 until livePoints.size) {
                            lineTo(livePoints[i].x * size.width, livePoints[i].y * size.height)
                        }
                    }
                    val strokeColor = if (drawToolMode == DrawToolMode.ERASER) {
                        Color.White.copy(alpha = 0.6f)
                    } else Color(drawColor)
                    val refScale = size.width / 1080f
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(
                            width = (drawBrushSize * refScale).coerceAtLeast(3f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }

        if (isDrawMode) {
            Surface(
                color = PixelAmber,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = if (drawToolMode == DrawToolMode.ERASER) "Eraser Active · Drag on Canvas" else "Draw Mode · Drag on Canvas",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioVoid,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Dimensions badge in bottom-end corner
        Surface(
            color = StudioVoid.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
        ) {
            Text(
                text = "${document.width} × ${document.height}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
