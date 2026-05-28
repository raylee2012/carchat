package com.example.carchat.ui.floatpanel;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.example.carchat.R;

public class ChatBubbleView extends FrameLayout {

    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private OnClickListener onExpandListener;

    private float initialTouchX, initialTouchY;
    private float initialX, initialY;
    private boolean isDragging;
    private static final int CLICK_THRESHOLD = 10;
    private long lastClickTime = 0;
    private static final long DEBOUNCE_MS = 300;

    public ChatBubbleView(Context context) {
        super(context);
        init(context);
    }

    public void setWindowParams(WindowManager wm, WindowManager.LayoutParams params) {
        this.windowManager = wm;
        this.layoutParams = params;
    }

    public void setOnExpandListener(OnClickListener listener) {
        this.onExpandListener = listener;
    }

    public WindowManager.LayoutParams getLayoutParams() {
        return layoutParams;
    }

    private void init(Context context) {
        LayoutInflater.from(context).inflate(R.layout.view_chat_bubble, this, true);

        setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    initialX = layoutParams.x;
                    initialY = layoutParams.y;
                    isDragging = false;
                    return true;

                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - initialTouchX;
                    float dy = event.getRawY() - initialTouchY;
                    if (Math.abs(dx) > CLICK_THRESHOLD || Math.abs(dy) > CLICK_THRESHOLD) {
                        isDragging = true;
                    }
                    if (isDragging) {
                        layoutParams.x = (int) (initialX + dx);
                        layoutParams.y = (int) (initialY + dy);
                        windowManager.updateViewLayout(this, layoutParams);
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    if (isDragging) {
                        snapToEdge();
                    } else {
                        long now = System.currentTimeMillis();
                        if (now - lastClickTime > DEBOUNCE_MS) {
                            lastClickTime = now;
                            if (onExpandListener != null) onExpandListener.onClick(this);
                        }
                    }
                    return true;
            }
            return false;
        });
    }

    private void snapToEdge() {
        if (getWidth() <= 0) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int centerX = layoutParams.x + getWidth() / 2;
        int newX = centerX < screenW / 2 ? 0 : screenW - getWidth();

        layoutParams.x = newX;
        windowManager.updateViewLayout(this, layoutParams);
    }

    public void show() {
        setVisibility(VISIBLE);
        setAlpha(1f);
        setScaleX(1f);
        setScaleY(1f);
    }

    public void hide() {
        setVisibility(GONE);
    }

    public void animateOut(Runnable onEnd) {
        animate()
            .alpha(0f)
            .scaleX(0.5f)
            .scaleY(0.5f)
            .setDuration(200)
            .setListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    setVisibility(GONE);
                    if (onEnd != null) onEnd.run();
                }
            })
            .start();
    }

    public void animateIn() {
        setAlpha(0f);
        setScaleX(0.5f);
        setScaleY(0.5f);
        setVisibility(VISIBLE);
        animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .start();
    }
}
