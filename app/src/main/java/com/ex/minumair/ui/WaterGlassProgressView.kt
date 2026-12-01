package com.ex.minumair.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.sin

class WaterGlassProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var targetProgress: Float = 0f
    private var currentProgress: Float = 0f
    private var wavePhase: Float = 0f

    private var animator: ValueAnimator? = null
    private var waveAnimator: ValueAnimator? = null

    // Paints
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 10f
        color = Color.parseColor("#90CAF9")
    }

    private val glassBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#102196F3") // Very subtle glass tint
    }

    private val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val measurementLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#80B0BEC5")
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        color = Color.parseColor("#0D47A1")
    }

    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.parseColor("#546E7A")
    }

    private val glassPath = Path()
    private val waterClipPath = Path()
    private val wavePath = Path()

    init {
        // Subtle wave animation
        waveAnimator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
            duration = 2000
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                wavePhase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setProgress(progress: Float, animated: Boolean = true) {
        val clamped = progress.coerceIn(0f, 1.5f) // Support up to 150% (overachiever)
        targetProgress = clamped

        if (animated) {
            animator?.cancel()
            animator = ValueAnimator.ofFloat(currentProgress, targetProgress).apply {
                duration = 800
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    currentProgress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            currentProgress = targetProgress
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // Dimensions of the glass tumbler
        val padding = w * 0.12f
        val topY = h * 0.08f
        val bottomY = h * 0.90f
        val glassTopLeft = padding
        val glassTopRight = w - padding
        val bottomInset = w * 0.10f
        val glassBottomLeft = padding + bottomInset
        val glassBottomRight = w - padding - bottomInset
        val glassHeight = bottomY - topY

        // Build glass outline path (tapered tumbler shape with rounded bottom)
        glassPath.reset()
        val cornerRadius = 24f
        glassPath.moveTo(glassTopLeft, topY)
        glassPath.lineTo(glassBottomLeft, bottomY - cornerRadius)
        glassPath.quadTo(glassBottomLeft, bottomY, glassBottomLeft + cornerRadius, bottomY)
        glassPath.lineTo(glassBottomRight - cornerRadius, bottomY)
        glassPath.quadTo(glassBottomRight, bottomY, glassBottomRight, bottomY - cornerRadius)
        glassPath.lineTo(glassTopRight, topY)

        // Draw glass background
        canvas.drawPath(glassPath, glassBgPaint)

        // Clip region to inside the glass
        waterClipPath.reset()
        waterClipPath.addPath(glassPath)

        canvas.save()
        canvas.clipPath(waterClipPath)

        // Calculate water height based on currentProgress (capped at 1.0 inside glass for visualization)
        val fillFraction = currentProgress.coerceIn(0f, 1f)
        val waterLevelY = bottomY - (glassHeight * fillFraction)

        if (fillFraction > 0.01f) {
            // Gradient for water (lighter blue at top, deeper cyan-blue at bottom)
            waterPaint.shader = LinearGradient(
                0f, waterLevelY, 0f, bottomY,
                Color.parseColor("#42A5F5"),
                Color.parseColor("#0288D1"),
                Shader.TileMode.CLAMP
            )

            // Wave surface
            wavePath.reset()
            val waveAmplitude = if (fillFraction in 0.02f..0.98f) 8f else 0f
            val waveLength = w * 0.7f

            wavePath.moveTo(0f, h)
            wavePath.lineTo(0f, waterLevelY)

            var x = 0f
            while (x <= w) {
                val y = waterLevelY + waveAmplitude * sin((x / waveLength * 2 * Math.PI + wavePhase).toDouble()).toFloat()
                wavePath.lineTo(x, y)
                x += 10f
            }
            wavePath.lineTo(w, h)
            wavePath.close()

            canvas.drawPath(wavePath, waterPaint)
        }

        // Draw measurement marks on the glass (25%, 50%, 75%, 100%)
        val markLevels = listOf(0.25f, 0.50f, 0.75f, 1.0f)
        for (level in markLevels) {
            val markY = bottomY - (glassHeight * level)
            canvas.drawLine(glassTopRight - 35f, markY, glassTopRight - 15f, markY, measurementLinePaint)
        }

        canvas.restore()

        // Draw glass border outline
        canvas.drawPath(glassPath, glassPaint)

        // Draw lip rim line at top
        canvas.drawLine(glassTopLeft - 6f, topY, glassTopRight + 6f, topY, glassPaint)

        // Draw percentage text in center or bottom depending on water level
        val percent = (currentProgress * 100).toInt()
        textPaint.textSize = w * 0.15f
        subTextPaint.textSize = w * 0.06f

        val textY = h * 0.48f
        canvas.drawText("$percent%", w / 2f, textY, textPaint)

        val label = if (percent >= 100) "Target Tercapai! 🎉" else "Kebutuhan Harian"
        canvas.drawText(label, w / 2f, textY + textPaint.textSize * 0.7f, subTextPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
        waveAnimator?.cancel()
    }
}
