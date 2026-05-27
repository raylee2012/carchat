package com.example.carchat.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.animation.ObjectAnimator;
import android.view.animation.DecelerateInterpolator;

public class VehicleGaugeView extends View {
    private int progress = 0; // 0-100
    private float strokeWidthDp = 3f;
    private int colorLow = 0xFFF44336;
    private int colorMid = 0xFFFFC107;
    private int colorHigh = 0xFF4CAF50;
    private int colorTrack = 0xFFE0E0E0;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectF = new RectF();
    private ObjectAnimator progressAnimator;
    private boolean isDragging = false;
    private OnProgressChangeListener progressListener;

    public VehicleGaugeView(Context context) { this(context, null); }
    public VehicleGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        float strokePx = strokeWidthDp * getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokePx);
        trackPaint.setColor(colorTrack);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokePx);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(0xFF212121);
        textPaint.setTextSize(14f * getResources().getDisplayMetrics().scaledDensity);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        int size = Math.min(w, h);
        float padding = progressPaint.getStrokeWidth();
        rectF.set(padding, padding, size - padding, size - padding);

        canvas.drawArc(rectF, 135f, 270f, false, trackPaint);

        progressPaint.setColor(getProgressColor());
        float sweep = 270f * progress / 100f;
        canvas.drawArc(rectF, 135f, sweep, false, progressPaint);

        String text = progress + "%";
        float centerX = size / 2f;
        float centerY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;
        canvas.drawText(text, centerX, centerY, textPaint);
    }

    private int getProgressColor() {
        if (progress < 20) return colorLow;
        if (progress < 50) return colorMid;
        return colorHigh;
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        invalidate();
    }

    public void animateProgress(int target) {
        if (progressAnimator != null && progressAnimator.isRunning()) {
            progressAnimator.cancel();
        }
        progressAnimator = ObjectAnimator.ofInt(this, "progress", this.progress, target);
        progressAnimator.setDuration(400);
        progressAnimator.setInterpolator(new DecelerateInterpolator(1.5f));
        progressAnimator.start();
    }

    public void setColors(int low, int mid, int high) {
        this.colorLow = low;
        this.colorMid = mid;
        this.colorHigh = high;
        invalidate();
    }

    public void setTrackColor(int color) {
        this.colorTrack = color;
        trackPaint.setColor(color);
        invalidate();
    }

    public void setTextColor(int color) {
        textPaint.setColor(color);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = Math.min(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec));
        setMeasuredDimension(size, size);
    }

    public interface OnProgressChangeListener {
        void onProgressChanged(int progress);
        void onProgressConfirmed(int progress);
    }

    public void setOnProgressChangeListener(OnProgressChangeListener listener) {
        this.progressListener = listener;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float x = event.getX() - cx;
        float y = event.getY() - cy;

        double angle = Math.toDegrees(Math.atan2(y, x));
        if (angle < 0) angle += 360;

        // Arc: 135° to 405° (45°), subtract 135° offset
        double arcAngle = angle - 135;
        if (arcAngle < 0) arcAngle += 360;
        if (arcAngle > 270 && angle < 135) arcAngle = 0;
        if (arcAngle > 270) arcAngle = 270;

        int newProgress = Math.round((float)(arcAngle / 270.0 * 100.0));
        newProgress = Math.max(0, Math.min(100, newProgress));

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                isDragging = true;
                setProgress(newProgress);
                if (progressListener != null) progressListener.onProgressChanged(this.progress);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (isDragging) {
                    setProgress(newProgress);
                    if (progressListener != null) progressListener.onProgressChanged(this.progress);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isDragging) {
                    isDragging = false;
                    if (progressListener != null) progressListener.onProgressConfirmed(this.progress);
                }
                return true;
        }
        return super.onTouchEvent(event);
    }
}
