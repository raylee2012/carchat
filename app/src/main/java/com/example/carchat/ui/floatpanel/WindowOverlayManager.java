package com.example.carchat.ui.floatpanel;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WindowOverlayManager {

    private WindowManager windowManager;
    private Context context;
    private boolean initialized = false;
    private boolean isAnimating = false;
    private final Handler mainHandler;
    private ObjectAnimator sheetAnimator;
    private State autoShowPreviousState = State.HIDDEN;

    private View panelView;
    private View maskView;
    private FrameLayout sheetContainer;
    private View sheetContentView;

    private WindowManager.LayoutParams panelParams;
    private WindowManager.LayoutParams maskParams;
    private WindowManager.LayoutParams sheetParams;

    private FloatingVehiclePanel floatingPanel;
    private VehicleControlSheet controlSheet;
    private VehicleControlDisplayState autoShowPreviousVehicleState;

    private final VehicleState vehicleState;
    private final VehicleChangeAutoShowCoordinator autoShowCoordinator;
    private final VehicleState.OnStateChangeListener autoShowStateListener;

    public enum State { HIDDEN, PANEL_SHOWN, SHEET_SHOWN }
    private State currentState = State.HIDDEN;

    @Inject
    public WindowOverlayManager(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.autoShowCoordinator = new VehicleChangeAutoShowCoordinator(
            (runnable, delayMillis) -> {
                mainHandler.postDelayed(runnable, delayMillis);
                return () -> mainHandler.removeCallbacks(runnable);
            },
            new VehicleChangeAutoShowCoordinator.Actions() {
                @Override
                public boolean isSheetShowing() {
                    return currentState == State.SHEET_SHOWN;
                }

                @Override
                public void showSheetForAutoChange() {
                    if (controlSheet != null) {
                        controlSheet.beginAutoChangePreview(autoShowPreviousVehicleState);
                    }
                    showSheet(true);
                }

                @Override
                public void highlightChangedFields(List<String> fields) {
                    if (controlSheet != null) {
                        controlSheet.highlightChangedFields(fields);
                    }
                }

                @Override
                public void hideAutoShownSheet() {
                    hideSheet(autoShowPreviousState);
                }
            }
        );
        this.autoShowStateListener = () -> {
            List<String> changedFields = vehicleState.getLastChangedFields();
            mainHandler.post(() -> {
                if (autoShowCoordinator.onVehicleStateChanged(changedFields)) {
                    vehicleState.clearLastChangedFields();
                }
            });
        };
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
        vehicleState.addOnStateChangeListener(autoShowStateListener);

        windowManager.addView(panelView, panelParams);
        windowManager.addView(maskView, maskParams);
        windowManager.addView(sheetContainer, sheetParams);
    }

    public void reinit() {
        if (initialized) return;
        if (context == null) return;
        if (!android.provider.Settings.canDrawOverlays(context)) return;

        initialized = true;
        createPanelView();
        createMaskView();
        createSheetView();
        vehicleState.addOnStateChangeListener(autoShowStateListener);

        windowManager.addView(panelView, panelParams);
        windowManager.addView(maskView, maskParams);
        windowManager.addView(sheetContainer, sheetParams);
    }

    public void release() {
        if (!initialized) return;
        initialized = false;

        if (floatingPanel != null) floatingPanel.detach();
        if (controlSheet != null) controlSheet.detach();
        vehicleState.removeOnStateChangeListener(autoShowStateListener);
        autoShowCoordinator.onSheetHidden();
        autoShowPreviousVehicleState = null;
        if (sheetAnimator != null) {
            sheetAnimator.cancel();
            sheetAnimator = null;
        }
        isAnimating = false;
        currentState = State.HIDDEN;
        autoShowPreviousState = State.HIDDEN;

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

    public void beginAutoShowVehicleChanges() {
        runOnMain(() -> {
            autoShowPreviousVehicleState = VehicleControlDisplayState.fromVehicleState(vehicleState);
            autoShowCoordinator.beginAutoShowVehicleChanges();
        });
    }

    public void endAutoShowVehicleChanges() {
        runOnMain(autoShowCoordinator::endAutoShowVehicleChanges);
    }

    public void showSheet() {
        showSheet(false);
    }

    private void showSheet(boolean fromAutoShow) {
        if (!initialized || currentState == State.SHEET_SHOWN || isAnimating) return;
        if (fromAutoShow) {
            autoShowPreviousState = currentState;
        }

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
                if (sheetAnimator != animation) return;
                sheetAnimator = null;
                isAnimating = false;
            }
            @Override public void onAnimationCancel(android.animation.Animator animation) {
                if (sheetAnimator == animation) {
                    sheetAnimator = null;
                    isAnimating = false;
                }
            }
        });
        isAnimating = true;
        sheetAnimator = anim;
        anim.start();

        currentState = State.SHEET_SHOWN;
    }

    public void hideSheet() {
        hideSheet(State.PANEL_SHOWN);
    }

    private void hideSheet(State nextState) {
        if (!initialized || currentState != State.SHEET_SHOWN || isAnimating) return;
        autoShowCoordinator.onSheetHidden();
        if (controlSheet != null) {
            controlSheet.endAutoChangePreview();
        }
        autoShowPreviousVehicleState = null;

        int sheetHeight = context.getResources().getDisplayMetrics().heightPixels * 65 / 100;
        final FrameLayout hidingSheet = sheetContainer;
        final View hidingMask = maskView;
        final View hidingPanel = panelView;

        ObjectAnimator anim = ObjectAnimator.ofFloat(hidingSheet, "translationY", 0, sheetHeight);
        anim.setDuration(250);
        anim.setInterpolator(new android.view.animation.AccelerateInterpolator(1.5f));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                if (sheetAnimator != animation) return;
                sheetAnimator = null;
                if (hidingSheet != null) hidingSheet.setVisibility(View.GONE);
                if (hidingMask != null) hidingMask.setVisibility(View.GONE);
                if (hidingPanel != null) {
                    hidingPanel.setVisibility(nextState == State.PANEL_SHOWN ? View.VISIBLE : View.GONE);
                }
                isAnimating = false;
            }
            @Override public void onAnimationCancel(android.animation.Animator animation) {
                if (sheetAnimator == animation) {
                    sheetAnimator = null;
                    isAnimating = false;
                }
            }
        });
        isAnimating = true;
        sheetAnimator = anim;
        anim.start();

        currentState = nextState;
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
        sheetContainer.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                autoShowCoordinator.onSheetTouchedByUser();
            }
            return false;
        });

        controlSheet.setOnDismissListener(this::hideSheet);
        controlSheet.setOnUserInteractionListener(autoShowCoordinator::onSheetTouchedByUser);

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

    private void runOnMain(Runnable runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run();
        } else {
            mainHandler.post(runnable);
        }
    }
}
