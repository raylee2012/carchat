package com.example.carchat.ui.floatpanel;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.example.carchat.R;

import java.util.WeakHashMap;

public final class VehicleControlHighlightAnimator {
    private static final long DURATION_MS = 520L;
    private static final float HIGHLIGHT_SCALE = 1.04f;
    private static final WeakHashMap<View, AnimatorSet> RUNNING_ANIMATORS = new WeakHashMap<>();

    private VehicleControlHighlightAnimator() {
    }

    public static void play(View view) {
        if (view == null) return;

        AnimatorSet running = RUNNING_ANIMATORS.remove(view);
        if (running != null) {
            running.cancel();
        }

        Drawable originalBackground = view.getBackground();
        float originalScaleX = view.getScaleX();
        float originalScaleY = view.getScaleY();
        int primary = resolveColor(view.getContext(), com.google.android.material.R.attr.colorPrimary, R.color.primary);

        GradientDrawable highlight = new GradientDrawable();
        highlight.setColor(withAlpha(primary, 0x33));
        highlight.setCornerRadius(dpToPx(view.getContext(), 12));

        view.setBackground(highlight);

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 1.0f, HIGHLIGHT_SCALE, 1.0f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1.0f, HIGHLIGHT_SCALE, 1.0f);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(DURATION_MS);
        set.setInterpolator(new DecelerateInterpolator(1.4f));
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                restoreView(view, originalBackground, originalScaleX, originalScaleY);
                RUNNING_ANIMATORS.remove(view);
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                restoreView(view, originalBackground, originalScaleX, originalScaleY);
                RUNNING_ANIMATORS.remove(view);
            }
        });

        RUNNING_ANIMATORS.put(view, set);
        set.start();
    }

    private static void restoreView(View view, Drawable background, float scaleX, float scaleY) {
        view.setScaleX(scaleX);
        view.setScaleY(scaleY);
        view.setBackground(background);
    }

    private static int resolveColor(Context context, int attr, int fallbackRes) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            return value.data;
        }
        return context.getColor(fallbackRes);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static float dpToPx(Context context, float dp) {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.getResources().getDisplayMetrics()
        );
    }
}
