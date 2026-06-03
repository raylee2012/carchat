package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.cornex.voicekit.VoiceKitManager;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class ChatOverlayManager {

    private Context context;
    private WindowManager windowManager;
    private boolean initialized = false;

    private ChatBubbleView bubbleView;
    private ChatCardView cardView;

    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams cardParams;

    private final FloatingChatViewModel viewModel;
    private final VoiceKitManager voiceKitManager;
    private DefaultLifecycleObserver lifecycleObserver;

    public enum State { HIDDEN, BUBBLE_SHOWN, CARD_SHOWN }
    private State currentState = State.HIDDEN;

    @Inject
    public ChatOverlayManager(@ApplicationContext Context context,
                              FloatingChatViewModel viewModel,
                              VoiceKitManager voiceKitManager) {
        this.context = context;
        this.viewModel = viewModel;
        this.voiceKitManager = voiceKitManager;
    }

    public void init() {
        if (initialized) return;
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

        if (!android.provider.Settings.canDrawOverlays(context)) return;

        initialized = true;

        createBubbleView();
        createCardView();

        windowManager.addView(bubbleView, bubbleParams);
        windowManager.addView(cardView, cardParams);

        lifecycleObserver = new DefaultLifecycleObserver() {
            @Override public void onStop(@NonNull LifecycleOwner owner) {
                showBubble();
            }
            @Override public void onStart(@NonNull LifecycleOwner owner) {
                hideAll();
            }
        };
        ProcessLifecycleOwner.get().getLifecycle().addObserver(lifecycleObserver);
    }

    public void release() {
        if (!initialized) return;
        initialized = false;

        if (lifecycleObserver != null) {
            ProcessLifecycleOwner.get().getLifecycle().removeObserver(lifecycleObserver);
            lifecycleObserver = null;
        }

        if (cardView != null) cardView.release();
        if (bubbleView != null && bubbleView.getWindowToken() != null) {
            windowManager.removeView(bubbleView);
        }
        if (cardView != null && cardView.getWindowToken() != null) {
            windowManager.removeView(cardView);
        }
        bubbleView = null;
        cardView = null;
    }

    private void showBubble() {
        if (!initialized || currentState == State.BUBBLE_SHOWN) return;
        bubbleView.show();
        cardView.hide();
        currentState = State.BUBBLE_SHOWN;
    }

    private void showCard() {
        if (!initialized || currentState == State.CARD_SHOWN) return;
        viewModel.init();
        bubbleView.hide();
        cardView.show();
        currentState = State.CARD_SHOWN;
    }

    private void hideCard() {
        if (!initialized || currentState != State.CARD_SHOWN) return;
        cardView.hide();
        bubbleView.show();
        currentState = State.BUBBLE_SHOWN;
    }

    private void hideAll() {
        if (!initialized || currentState == State.HIDDEN) return;
        if (cardView != null) cardView.release();
        if (bubbleView != null) bubbleView.hide();
        if (cardView != null) cardView.hide();
        currentState = State.HIDDEN;
    }

    private void createBubbleView() {
        bubbleView = new ChatBubbleView(context);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int screenW = context.getResources().getDisplayMetrics().widthPixels;
        int screenH = context.getResources().getDisplayMetrics().heightPixels;
        int size = (int) (56 * context.getResources().getDisplayMetrics().density);

        bubbleParams = new WindowManager.LayoutParams(
            size, size,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 0;
        bubbleParams.y = (screenH - size) / 2;

        bubbleView.setWindowParams(windowManager, bubbleParams);
        bubbleView.setOnExpandListener(v -> showCard());
        bubbleView.hide();
    }

    private void createCardView() {
        cardView = new ChatCardView(context);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int screenW = context.getResources().getDisplayMetrics().widthPixels;
        int screenH = context.getResources().getDisplayMetrics().heightPixels;
        int cardW = (int) (screenW * 0.3);
        int cardMaxHeight = (int) (screenH * 0.6);

        cardParams = new WindowManager.LayoutParams(
            cardW,
            cardMaxHeight,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        cardParams.gravity = Gravity.TOP | Gravity.START;
        cardParams.x = cardW < screenW ? screenW - cardW - (int) (8 * context.getResources().getDisplayMetrics().density) : 0;
        cardParams.y = (screenH - cardMaxHeight) / 2;

        cardView.init(viewModel, windowManager, cardParams, voiceKitManager);
        cardView.setMaxContentHeight(0); // no-op: RecyclerView fills available space via weight
        cardView.setOnCloseListener(() -> hideCard());
        cardView.hide();
    }
}
