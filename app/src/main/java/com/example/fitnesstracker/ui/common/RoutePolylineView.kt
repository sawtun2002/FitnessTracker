package com.example.fitnesstracker.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.fitnesstracker.R
import com.example.fitnesstracker.util.RouteProjection

/**
 * Draws a GPS breadcrumb trail as a flattened polyline - no map tiles/SDK involved, just
 * RouteProjection's bounding-box fit. Green dot = start, red dot = end.
 */
class RoutePolylineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var route: List<Pair<Double, Double>> = emptyList()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.primary)
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val startPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.primary) }
    private val endPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.error) }

    fun setRoute(points: List<Pair<Double, Double>>) {
        route = points
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val padding = 24f
        val projected = RouteProjection.project(route, width.toFloat(), height.toFloat(), padding)
        if (projected.size < 2) return

        val path = Path()
        path.moveTo(projected.first().x, projected.first().y)
        for (point in projected.drop(1)) path.lineTo(point.x, point.y)
        canvas.drawPath(path, linePaint)

        val start = projected.first()
        val end = projected.last()
        canvas.drawCircle(start.x, start.y, 10f, startPaint)
        canvas.drawCircle(end.x, end.y, 10f, endPaint)
    }
}
