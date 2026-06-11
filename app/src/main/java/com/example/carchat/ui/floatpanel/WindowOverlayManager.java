package com.example.carchat.ui.floatpanel;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WindowOverlayManager {

    private WindowManager windowManager;
    private Context context;
    private boolean initialized = false;
    private boolean isAnimating = false;

    private View panelView;
    private View maskView;
    private FrameLayout sheetContainer;
    private View sheetContentView;

    private WindowManager.LayoutParams panelParams;
    private WindowManager.LayoutParams maskParams;
    private WindowManager.LayoutParams sheetParams;

    private FloatingVehiclePanel floatingPanel;
    private VehicleControlSheet controlSheet;

    private final VehicleState vehicleState;

    public enum State { HIDDEN, PANEL_SHOWN, SHEET_SHOWN }
    private State currentState = State.HIDDEN;

    @Inject
    public WindowOverlayManager(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    public void init(Context context) {
        if (initialized) return;
        this.context = context;
        this.windowManager = (WindowManager) this.context.getSystemService(Context.WINDOW_SERVICE);

        if (!android.provider.Settings.canDrawOverlays(context)) return;

        initialized = true;
        createPanelView();
        createMaskView();
        createSheetView();

        windowManager.addView(panelView, panelParams);
        windowManager.addView(maskView, maskParams);
        windowManager.addView(sheetContainer, sheetParams);
    }

    public void reinit() {
        if (initialized) return;
        if (!android.provider.Settings.canDrawOverlays(context)) return;

        initialized = true;
        createPanelView();
        createMaskView();
        createSheetView();

        windowManager.addView(panelView, panelParams);
        windowManager.addView(maskView, maskParams);
        windowManager.addView(sheetContainer, sheetParams);
    }

    public void release() {
        if (!initialized) return;
        initialized = false;

        if (floatingPanel != null) floatingPanel.detach();
        if (controlSheet != null) controlSheet.detach();

        if (panelView != null && panelView.getWindowToken() != null) {
            windowManager.removeView(panelView);
        }
        if (maskView != null && maskView.getWindowToken() != null) {
            windowManager.removeView(maskView);
        }
        if (sheetContainer != null && sheetContainer.getWindowToken() != null) {
            windowManager.removeView(sheetContainer);
        }

        panelView = null;
        maskView = null;
        sheetContainer = null;
    }

    public void togglePanel() {
        if (!initialized) {
            reinit();
            if (!initialized) return;
        }
        switch (currentState) {
            case HIDDEN:
                showPanel();
                break;
            case PANEL_SHOWN:
                hidePanel();
                break;
            case SHEET_SHOWN:
                hideSheet();
                break;
        }
    }

    public void showSheet() {
        if (!initialized || currentState == State.SHEET_SHOWN || isAnimating) return;

        bringToFront(maskView, maskParams);
        bringToFront(sheetContainer, sheetParams);
        if (panelView != null) panelView.setVisibility(View.GONE);
        maskView.setVisibility(View.VISIBLE);
        sheetContainer.setVisibility(View.VISIBLE);

        int sheetHeight = context.getResources().getDisplayMetrics().heightPixels * 65 / 100;
        sheetContainer.setTranslationY(sheetHeight);

        ObjectAnimator anim = ObjectAnimator.ofFloat(sheetContainer, "translationY", sheetHeight, 0);
        anim.setDuration(250);
        anim.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                isAnimating = false;
            }
        });
        isAnimating = true;
        anim.start();

        currentState = State.SHEET_SHOWN;
    }

    public void hideSheet() {
        if (!initialized || currentState != State.SHEET_SHOWN || isAnimating) return;

        int sheetHeight = context.getResources().getDisplayMetrics().heightPixels * 65 / 100;

        ObjectAnimator anim = ObjectAnimator.ofFloat(sheetContainer, "translationY", 0, sheetHeight);
        anim.setDuration(250);
        anim.setInterpolator(new android.view.animation.AccelerateInterpolator(1.5f));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                sheetContainer.setVisibility(View.GONE);
                maskView.setVisibility(View.GONE);
                if (panelView != null) panelView.setVisibility(View.VISIBLE);
                isAnimating = false;
            }
        });
        isAnimating = true;
        anim.start();

        currentState = State.PANEL_SHOWN;
    }

    public boolean isPanelShowing() {
        return currentState == State.PANEL_SHOWN;
    }

    public State getState() {
        return currentState;
    }

    private void showPanel() {
        if (panelView == null) return;
        bringToFront(panelView, panelParams);
        panelView.setVisibility(View.VISIBLE);
        currentState = State.PANEL_SHOWN;
    }

    private void hidePanel() {
        if (panelView == null) return;
        panelView.setVisibility(View.GONE);
        currentState = State.HIDDEN;
    }

    private void createPanelView() {
        floatingPanel = new FloatingVehiclePanel(context, vehicleState);
        panelView = floatingPanel.createView();

        floatingPanel.setOnExpandListener(this::showSheet);
        floatingPanel.setOnCloseListener(this::hidePanel);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int screenW = context.getResources().getDisplayMetrics().widthPixels;
        int screenH = context.getResources().getDisplayMetrics().heightPixels;
        int panelW = (int) (280 * context.getResources().getDisplayMetrics().density);

        panelParams = new WindowManager.LayoutParams(
            panelW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.START;
        panelParams.x = screenW - panelW - 32;
        panelParams.y = screenH / 3;

        floatingPanel.setWindowParams(windowManager, panelParams);
        floatingPanel.attach();

        panelView.setVisibility(View.GONE);
    }

    private void createMaskView() {
        maskView = new View(context);
        maskView.setBackgroundColor(0x80000000);
        maskView.setVisibility(View.GONE);
        maskView.setOnClickListener(v -> hideSheet());

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        maskParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
    }

    private void createSheetView() {
        controlSheet = new VehicleControlSheet(context, vehicleState);
        sheetContentView = controlSheet.createView();

        int sheetHeight = context.getResources().getDisplayMetrics().heightPixels * 50 / 100;

        sheetContainer = new FrameLayout(context);
        sheetContainer.setBackgroundResource(R.drawable.sheet_rounded_top);
        sheetContainer.addView(sheetContentView,
            new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        sheetContainer.setVisibility(View.GONE);

        controlSheet.setOnDismissListener(this::hideSheet);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        sheetParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            sheetHeight,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        sheetParams.gravity = Gravity.BOTTOM;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sheetParams.setFitInsetsTypes(0);
        }

        controlSheet.attach();
    }

    private void bringToFront(View view, WindowManager.LayoutParams params) {
        if (view == null || params == null) return;
        if (view.getWindowToken() != null) {
            windowManager.removeView(view);
        }
        windowManager.addView(view, params);
    }
}
