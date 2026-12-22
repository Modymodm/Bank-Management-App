package com.example.smartbank.ui.dashboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Simple line chart used by the "Account Overview" card.
 * Draws a smooth filled curve, horizontal grid lines, axis labels and a
 * tooltip above the last point. No external chart library is needed.
 */
class ChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    /** Balance values in EGP. One value per label. */
    var values: List<Float> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var labels: List<String> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    /** Rounds the largest value up to a "nice" axis maximum (1, 2, 5 x 10^n). */
    private fun niceMax(v: Float): Float {
        if (v <= 0f) return 100f
        val magnitude = 10.0.pow(floor(log10(v.toDouble())))
        val n = v / magnitude
        val step = when {
            n <= 1 -> 1
            n <= 2 -> 2
            n <= 5 -> 5
            else -> 10
        }
        return (step * magnitude).toFloat()
    }

    private fun axisLabel(v: Float): String =
        if (v >= 1000f) {
            val k = v / 1000f
            (if (k % 1f == 0f) k.toInt().toString() else String.format(Locale.US, "%.1f", k)) + "k"
        } else {
            v.toInt().toString()
        }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#26FFFFFF")
        strokeWidth = dp(1f)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#A9B8D9")
        textSize = dp(12f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#29B6F6")
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#29B6F6") }
    private val dotRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val tipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0A1B45")
        textSize = dp(12f)
        isFakeBoldText = true
    }

    private val linePath = Path()
    private val fillPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.size < 2) return

        val maxValue = niceMax(values.maxOrNull() ?: 0f)
        val yTicks = List(4) { maxValue * it / 3f }

        val left = dp(40f)
        val right = width - dp(12f)
        val top = dp(34f)          // space for the tooltip
        val bottom = height - dp(26f)  // space for month labels
        val chartH = bottom - top

        fun yFor(v: Float) = bottom - (v / maxValue) * chartH
        val stepX = (right - left) / (values.size - 1)
        fun xFor(i: Int) = left + i * stepX

        // Grid + y labels
        for (tick in yTicks) {
            val y = yFor(tick)
            canvas.drawLine(left, y, right, y, gridPaint)
            val text = axisLabel(tick)
            canvas.drawText(text, left - dp(8f) - textPaint.measureText(text), y + dp(4f), textPaint)
        }

        // x labels
        for ((i, label) in labels.withIndex()) {
            val x = xFor(i) - textPaint.measureText(label) / 2
            canvas.drawText(label, x.coerceAtLeast(0f), height - dp(6f), textPaint)
        }

        // Smooth curve
        linePath.reset()
        linePath.moveTo(xFor(0), yFor(values[0]))
        for (i in 1 until values.size) {
            val midX = (xFor(i - 1) + xFor(i)) / 2
            linePath.cubicTo(midX, yFor(values[i - 1]), midX, yFor(values[i]), xFor(i), yFor(values[i]))
        }

        // Gradient fill under the curve
        fillPath.set(linePath)
        fillPath.lineTo(xFor(values.size - 1), bottom)
        fillPath.lineTo(xFor(0), bottom)
        fillPath.close()
        fillPaint.shader = LinearGradient(
            0f, top, 0f, bottom,
            Color.parseColor("#661E6BFF"), Color.parseColor("#051E6BFF"),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        // Last point + tooltip
        val lastX = xFor(values.size - 1)
        val lastY = yFor(values.last())
        canvas.drawCircle(lastX, lastY, dp(7f), dotRingPaint)
        canvas.drawCircle(lastX, lastY, dp(4.5f), dotPaint)

        val tip = String.format(Locale.US, "%,d EGP", values.last().toInt())
        val tipW = tipTextPaint.measureText(tip) + dp(20f)
        val tipH = dp(26f)
        val tipLeft = (lastX - tipW / 2).coerceIn(0f, width - tipW)
        val tipTop = (lastY - dp(14f) - tipH).coerceAtLeast(0f)
        val rect = RectF(tipLeft, tipTop, tipLeft + tipW, tipTop + tipH)
        canvas.drawRoundRect(rect, dp(8f), dp(8f), tipPaint)
        canvas.drawText(tip, rect.left + dp(10f), rect.centerY() + dp(4.5f), tipTextPaint)
    }
}
