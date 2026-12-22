package com.pulsarnav.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.OverScroller
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Hardware-accelerated single-View PDF page canvas with 60/120fps pinch-to-zoom,
 * double-tap zoom, 2D pan, and inertial fling.
 */
class ZoomablePdfContainer(
    context: Context,
    private val pages: List<Bitmap>,
    private val totalPages: Int,
    private val labelColor: Int,
    private val onZoomChanged: ((Float) -> Unit)? = null
) : View(context) {

    private val density = resources.displayMetrics.density
    private val horizontalPad = 12f * density
    private val pageGap = 10f * density
    private val labelGap = if (totalPages > 1) 18f * density else 0f

    private var currentScale = 1.0f
    private var transX = 0f
    private var transY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val minScale = 1.0f
    private val maxScale = 4.0f

    private var contentWidth = 0f
    private var contentHeight = 0f
    private val pageRects = mutableListOf<RectF>()

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pageBgPaint = Paint().apply { color = Color.WHITE }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = labelColor
        textSize = 11f * density
    }

    private val scroller = OverScroller(context)
    private var velocityTracker: VelocityTracker? = null
    private val minFlingVelocity = ViewConfiguration.get(context).scaledMinimumFlingVelocity
    private val maxFlingVelocity = ViewConfiguration.get(context).scaledMaximumFlingVelocity

    private val flingRunnable = object : Runnable {
        override fun run() {
            if (scroller.computeScrollOffset()) {
                transX = scroller.currX.toFloat()
                transY = scroller.currY.toFloat()
                clampTransform()
                invalidate()
                postOnAnimation(this)
            }
        }
    }

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                scroller.forceFinished(true)
                val nextScale = (currentScale * detector.scaleFactor).coerceIn(minScale, maxScale)
                applyZoom(nextScale, detector.focusX, detector.focusY)
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                scroller.forceFinished(true)
                val targetScale = if (currentScale > 1.25f) 1.0f else 2.5f
                applyZoom(targetScale, e.x, e.y)
                return true
            }
        }
    )

    fun resetZoom() {
        scroller.forceFinished(true)
        applyZoom(1.0f, width / 2f, height / 2f)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildPageLayout(w.toFloat())
        clampTransform()
    }

    private fun rebuildPageLayout(viewW: Float) {
        pageRects.clear()
        contentWidth = viewW
        val drawW = (viewW - 2f * horizontalPad).coerceAtLeast(1f)
        var y = 8f * density
        for (bmp in pages) {
            if (totalPages > 1) {
                y += labelGap
            }
            val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
            val drawH = drawW * aspect
            pageRects.add(RectF(horizontalPad, y, horizontalPad + drawW, y + drawH))
            y += drawH + pageGap
        }
        contentHeight = y
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (pageRects.isEmpty()) return

        canvas.save()
        canvas.translate(transX, transY)
        canvas.scale(currentScale, currentScale)

        val visTop = -transY / currentScale
        val visBottom = (-transY + height) / currentScale

        for (i in pages.indices) {
            val rect = pageRects[i]
            val bmp = pages[i]
            if (bmp.isRecycled) continue
            if (rect.bottom < visTop || rect.top - labelGap > visBottom) continue

            if (totalPages > 1) {
                canvas.drawText("${i + 1} / $totalPages", rect.left, rect.top - 5f * density, labelPaint)
            }
            canvas.drawRect(rect, pageBgPaint)
            canvas.drawBitmap(bmp, null, rect, bitmapPaint)
        }

        canvas.restore()
    }

    private fun applyZoom(newScale: Float, focusX: Float, focusY: Float) {
        if (abs(newScale - currentScale) < 0.001f) return
        val factor = newScale / currentScale
        transX = focusX - (focusX - transX) * factor
        transY = focusY - (focusY - transY) * factor
        currentScale = newScale
        clampTransform()
        invalidate()
        onZoomChanged?.invoke(currentScale)
    }

    private fun minTransX(): Float {
        val scaledW = contentWidth * currentScale
        val viewW = width.toFloat()
        return if (scaledW <= viewW) (viewW - scaledW) / 2f else viewW - scaledW
    }

    private fun maxTransX(): Float {
        val scaledW = contentWidth * currentScale
        val viewW = width.toFloat()
        return if (scaledW <= viewW) (viewW - scaledW) / 2f else 0f
    }

    private fun minTransY(): Float {
        val scaledH = contentHeight * currentScale
        val viewH = height.toFloat()
        return if (scaledH <= viewH) 0f else viewH - scaledH
    }

    private fun clampTransform() {
        transX = transX.coerceIn(minTransX(), maxTransX())
        transY = transY.coerceIn(minTransY(), 0f)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain()
        }
        velocityTracker?.addMovement(event)

        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                scroller.forceFinished(true)
                removeCallbacks(flingRunnable)
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && isDragging && event.pointerCount == 1) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    transX += dx
                    transY += dy
                    lastTouchX = event.x
                    lastTouchY = event.y
                    clampTransform()
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remainingIdx = if (event.actionIndex == 0) 1 else 0
                if (remainingIdx < event.pointerCount) {
                    lastTouchX = event.getX(remainingIdx)
                    lastTouchY = event.getY(remainingIdx)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (isDragging && !scaleDetector.isInProgress) {
                    velocityTracker?.computeCurrentVelocity(1000, maxFlingVelocity.toFloat())
                    val vx = velocityTracker?.xVelocity?.roundToInt() ?: 0
                    val vy = velocityTracker?.yVelocity?.roundToInt() ?: 0
                    if (abs(vx) > minFlingVelocity || abs(vy) > minFlingVelocity) {
                        scroller.fling(
                            transX.roundToInt(),
                            transY.roundToInt(),
                            vx,
                            vy,
                            minTransX().roundToInt(),
                            maxTransX().roundToInt(),
                            minTransY().roundToInt(),
                            0
                        )
                        postOnAnimation(flingRunnable)
                    }
                }
                isDragging = false
                recycleVelocityTracker()
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                recycleVelocityTracker()
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }
}
