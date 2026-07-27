package com.example.fitnesstracker.util

/** Plain x/y pair - deliberately not android.graphics.PointF so this stays plain-JVM testable. */
data class Point(val x: Float, val y: Float)

/**
 * Flattens a lat/lng breadcrumb trail into view-local pixel coordinates so it can be
 * drawn without any map tiles/SDK - just a bounding-box fit with the aspect ratio
 * preserved (so a route doesn't look stretched relative to its real shape).
 */
object RouteProjection {

    fun project(points: List<Pair<Double, Double>>, width: Float, height: Float, padding: Float): List<Point> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1) return listOf(Point(width / 2f, height / 2f))

        val lats = points.map { it.first }
        val lngs = points.map { it.second }
        val minLat = lats.min()
        val maxLat = lats.max()
        val minLng = lngs.min()
        val maxLng = lngs.max()

        val latSpan = (maxLat - minLat).takeIf { it > 0.0 } ?: 1.0
        val lngSpan = (maxLng - minLng).takeIf { it > 0.0 } ?: 1.0

        val drawableWidth = (width - 2 * padding).coerceAtLeast(1f)
        val drawableHeight = (height - 2 * padding).coerceAtLeast(1f)

        // One scale for both axes (not stretched independently) so the route's shape is preserved.
        val scale = minOf(drawableWidth / lngSpan, drawableHeight / latSpan).toFloat()

        val projectedWidth = (lngSpan * scale).toFloat()
        val projectedHeight = (latSpan * scale).toFloat()
        val xOffset = padding + (drawableWidth - projectedWidth) / 2f
        val yOffset = padding + (drawableHeight - projectedHeight) / 2f

        return points.map { (lat, lng) ->
            val x = xOffset + ((lng - minLng) * scale).toFloat()
            // Screen y grows downward; latitude grows northward - flip so north is up.
            val y = yOffset + ((maxLat - lat) * scale).toFloat()
            Point(x, y)
        }
    }
}
