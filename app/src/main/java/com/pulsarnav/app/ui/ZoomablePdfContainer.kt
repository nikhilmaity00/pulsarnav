package com.pulsarnav.app.ui

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Scrollable, pinch-to-zoom, and double-tap zoomable container for multi-page PDF bitmaps.
 */
class ZoomablePdfContainer(
    context: Context,
    private val contentView: View,
    private val onZoomChanged: ((Float) -> Unit)? = null
) : FrameLayout(context) {

    private var currentScale = 1.0f
    private var transX = 0f
    private var transY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val minScale = 1.0f
    private val maxScale = 4.0f

    init {
        clipChildren = true
        clipToPadding = true
        contentView.pivotX = 0f
        contentView.pivotY = 0f
        addView(
            contentView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
    }

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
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
                val targetScale = if (currentScale > 1.25f) 1.0f else 2.5f
                applyZoom(targetScale, e.x, e.y)
                return true
            }
        }
    )

    fun resetZoom() {
        applyZoom(1.0f, width / 2f, height / 2f)
    }

    fun zoomBy(factor: Float) {
        val target = (currentScale * factor).coerceIn(minScale, maxScale)
        applyZoom(target, width / 2f, height / 2f)
    }

    private fun applyZoom(newScale: Float, focusX: Float, focusY: Float) {
        if (abs(newScale - currentScale) < 0.001f) return
        val factor = newScale / currentScale
        transX = focusX - (focusX - transX) * factor
        transY = focusY - (focusY - transY) * factor
        currentScale = newScale
        clampAndApplyTransform()
        onZoomChanged?.invoke(currentScale)
    }

    private fun clampAndApplyTransform() {
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val contentW = contentView.width * currentScale
        val contentH = contentView.height * currentScale

        transX = if (contentW <= viewW) {
            (viewW - contentW) / 2f
        } else {
            transX.coerceIn(viewW - contentW, 0f)
        }

        transY = if (contentH <= viewH) {
            0f
        } else {
            transY.coerceIn(viewH - contentH, 0f)
        }

        contentView.scaleX = currentScale
        contentView.scaleY = currentScale
        contentView.translationX = transX
        contentView.translationY = transY
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        clampAndApplyTransform()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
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
                    clampAndApplyTransform()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remainingIdx = if (event.actionIndex == 0) 1 else 0
                if (remainingIdx < event.pointerCount) {
                    lastTouchX = event.getX(remainingIdx)
                    lastTouchY = event.getY(remainingIdx)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }
}
