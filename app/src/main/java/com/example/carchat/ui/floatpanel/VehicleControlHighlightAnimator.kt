package com.example.carchat.ui.floatpanel

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.example.carchat.R
import java.util.WeakHashMap

object VehicleControlHighlightAnimator {
    private const val DURATION_MS = 520L
    private const val HIGHLIGHT_SCALE = 1.04f
    private val RUNNING_ANIMATORS = WeakHashMap<View, AnimatorSet>()

    @JvmStatic
    fun play(view: View?) {
        if (view == null) return

        val running = RUNNING_ANIMATORS.remove(view)
        running?.cancel()

        val originalBackground = view.background
        val originalScaleX = view.scaleX
        val originalScaleY = view.scaleY
        val primary = resolveColor(view.context, com.google.android.material.R.attr.colorPrimary, R.color.primary)

        val highlight = GradientDrawable()
        highlight.setColor(withAlpha(primary, 0x33))
        highlight.cornerRadius = dpToPx(view.context, 12f)

        view.background = highlight

        val scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 1.0f, HIGHLIGHT_SCALE, 1.0f)
        val scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1.0f, HIGHLIGHT_SCALE, 1.0f)

        val set = AnimatorSet()
        set.playTogether(scaleX, scaleY)
        set.duration = DURATION_MS
        set.interpolator = DecelerateInterpolator(1.4f)
        set.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                restoreView(view, originalBackground, originalScaleX, originalScaleY)
                RUNNING_ANIMATORS.remove(view)
            }

            override fun onAnimationCancel(animation: Animator) {
                restoreView(view, originalBackground, originalScaleX, originalScaleY)
                RUNNING_ANIMATORS.remove(view)
            }
        })

        RUNNING_ANIMATORS[view] = set
        set.start()
    }

    private fun restoreView(view: View, background: Drawable?, scaleX: Float, scaleY: Float) {
        view.scaleX = scaleX
        view.scaleY = scaleY
        view.background = background
    }

    private fun resolveColor(context: Context, attr: Int, fallbackRes: Int): Int {
        val value = TypedValue()
        if (context.theme.resolveAttribute(attr, value, true)) {
            return value.data
        }
        return context.getColor(fallbackRes)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun dpToPx(context: Context, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics,
        )
    }
}
