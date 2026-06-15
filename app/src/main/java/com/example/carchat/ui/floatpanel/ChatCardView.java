package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.graphics.Rect;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;


import com.cornex.voicekit.VoiceKitManager;
import com.cornex.voicekit.asr.IAsrResultListener;
import com.cornex.voicekit.constants.VoiceKitDef;
import com.cornex.voicekit.tts.ITtsSynthesisListener;
import com.cornex.voicekit.tts.SynthesisError;
import com.cornex.voicekit.tts.SynthesisResult;
import com.example.carchat.R;
import com.example.carchat.domain.model.Message;
import com.example.carchat.ui.chat.MessageAdapter;
import com.example.carchat.ui.common.MarkdownRenderer;

import java.util.ArrayList;
import java.util.List;

public class ChatCardView extends LinearLayout {

    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private OnCloseListener onCloseListener;

    private FloatingChatViewModel viewModel;
    private MessageAdapter adapter;
    private MarkdownRenderer markdownRenderer;

    private RecyclerView messageList;
    private EditText editText;
    private ImageView btnVoice;
    private ImageView btnSend;
    private ImageButton btnClose;
    private View dragHandle;
    private View cardHeader;

    private float initialTouchX, initialTouchY;
    private float initialX, initialY;

    private Observer<List<Message>> messagesObserver;
    private Observer<Boolean> loadingObserver;
    private IAsrResultListener asrListener;
    private boolean isVoiceRecording = false;
    private boolean scrollToBottomPending = false;

    VoiceKitManager mVoiceKitManager;

    public interface OnCloseListener {
        void onClose();
    }

    public ChatCardView(Context context) {
        super(new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat));
    }

    public void init(FloatingChatViewModel vm, WindowManager wm,
                     WindowManager.LayoutParams params, VoiceKitManager voiceKitManager) {
        this.viewModel = vm;
        this.windowManager = wm;
        this.layoutParams = params;
        this.mVoiceKitManager = voiceKitManager;

        LayoutInflater.from(getContext()).inflate(R.layout.view_chat_card, this, true);

        markdownRenderer = new MarkdownRenderer(getContext());

        messageList = findViewById(R.id.messageList);
        editText = findViewById(R.id.editText);
        btnVoice = findViewById(R.id.btnVoice);
        btnSend = findViewById(R.id.btnSend);
        btnClose = findViewById(R.id.btnClose);
        dragHandle = findViewById(R.id.dragHandle);
        cardHeader = findViewById(R.id.cardHeader);

        adapter = new MessageAdapter(new ArrayList<>(), markdownRenderer);
        messageList.setLayoutManager(new LinearLayoutManager(getContext()));
        messageList.setAdapter(adapter);
        ((SimpleItemAnimator) messageList.getItemAnimator()).setSupportsChangeAnimations(false);

        messagesObserver = messages -> updateMessages(messages);
        viewModel.getMessages().observeForever(messagesObserver);

        loadingObserver = loading -> {
            btnSend.setEnabled(!Boolean.TRUE.equals(loading));
        };
        viewModel.getIsLoading().observeForever(loadingObserver);

        btnSend.setOnClickListener(v -> sendMessage());
        btnClose.setOnClickListener(v -> {
            if (onCloseListener != null) onCloseListener.onClose();
        });

        btnVoice.setOnClickListener(v -> {
            if (isVoiceRecording) {
                stopVoiceRecording();
            } else if (androidx.core.content.ContextCompat.checkSelfPermission(
                    getContext(), android.Manifest.permission.RECORD_AUDIO)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startVoiceRecording();
            } else {
                editText.setHint("请先到主界面授权麦克风权限");
            }
        });

        asrListener = new IAsrResultListener() {
            @Override public void onFail(String errorMsg) {
                stopVoiceRecording();
            }
            @Override public void onStart() {
                btnVoice.post(() -> btnVoice.setBackgroundResource(R.drawable.bg_disable_circle));
            }
            @Override public void onResult(@VoiceKitDef.AsrResultStatus int status, String result) {
                editText.post(() -> editText.setText(result));
            }
            @Override public void onFinish() {
                btnVoice.post(() -> {
                    isVoiceRecording = false;
                    stopPulseAnimation(btnVoice);
                    btnVoice.setBackgroundResource(R.drawable.bg_send_circle);
                });
            }
        };

        setupDrag();
    }

    private void setupDrag() {
        cardHeader.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    if (isTouchOnView(event, btnClose)) return false;
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    initialX = layoutParams.x;
                    initialY = layoutParams.y;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - initialTouchX;
                    float dy = event.getRawY() - initialTouchY;
                    layoutParams.x = (int) (initialX + dx);
                    layoutParams.y = (int) (initialY + dy);
                    windowManager.updateViewLayout(this, layoutParams);
                    return true;
            }
            return false;
        });
    }

    private boolean isTouchOnView(MotionEvent event, View view) {
        Rect rect = new Rect();
        view.getHitRect(rect);
        return rect.contains((int) event.getX(), (int) event.getY());
    }

    public void setOnCloseListener(OnCloseListener listener) {
        this.onCloseListener = listener;
    }

    public void setMaxContentHeight(int maxPx) {
        // No longer needed; RecyclerView now uses 0dp + layout_weight=1 to fill space.
        // Height is capped by the WindowManager.LayoutParams.
    }

    public WindowManager.LayoutParams getLayoutParams() {
        return layoutParams;
    }

    private void sendMessage() {
        String text = editText.getText().toString().trim();
        if (text.isEmpty()) return;
        viewModel.sendText(text);
        editText.setText("");
    }

    private void startVoiceRecording() {
        isVoiceRecording = true;
        startPulseAnimation(btnVoice);
        mVoiceKitManager.asr().startRecord();
    }

    private void stopVoiceRecording() {
        isVoiceRecording = false;
        stopPulseAnimation(btnVoice);
        btnVoice.setBackgroundResource(R.drawable.bg_send_circle);
        mVoiceKitManager.asr().stopRecord();
    }

    private void startPulseAnimation(View view) {
        android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(1f, 0.4f);
        anim.setDuration(600);
        anim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        anim.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        anim.addUpdateListener(a -> view.setAlpha((float) a.getAnimatedValue()));
        view.setTag(R.id.btnSend, anim);
        anim.start();
    }

    private void stopPulseAnimation(View view) {
        android.animation.ValueAnimator anim = (android.animation.ValueAnimator) view.getTag(R.id.btnSend);
        if (anim != null) {
            anim.cancel();
            view.setTag(R.id.btnSend, null);
        }
        view.setAlpha(1f);
    }

    public void show() {
        setVisibility(VISIBLE);
        mVoiceKitManager.asr().setOnAsrResultListener(asrListener);
        // Re-register observers if they were removed by release()
        if (messagesObserver == null) {
            messagesObserver = messages -> updateMessages(messages);
            viewModel.getMessages().observeForever(messagesObserver);
        }
        if (loadingObserver == null) {
            loadingObserver = loading -> {
                btnSend.setEnabled(!Boolean.TRUE.equals(loading));
            };
            viewModel.getIsLoading().observeForever(loadingObserver);
        }
    }

    private void updateMessages(List<Message> messages) {
        if (messages == null) return;
        adapter.updateMessages(messages);
        scrollMessagesToBottom();
    }

    private void scrollMessagesToBottom() {
        if (messageList == null || adapter == null || adapter.getItemCount() == 0) return;
        if (scrollToBottomPending) return;
        scrollToBottomPending = true;
        messageList.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                scrollToBottomPending = false;
                if (!messageList.getViewTreeObserver().isAlive()) return true;
                messageList.getViewTreeObserver().removeOnPreDrawListener(this);
                int delta = calculateScrollToBottomDelta(
                    messageList.computeVerticalScrollRange(),
                    messageList.computeVerticalScrollExtent(),
                    messageList.computeVerticalScrollOffset()
                );
                if (delta > 0) {
                    messageList.scrollBy(0, delta);
                }
                return true;
            }
        });
    }

    static int calculateScrollToBottomDelta(int scrollRange, int scrollExtent, int scrollOffset) {
        int remaining = scrollRange - scrollExtent - scrollOffset;
        return Math.max(0, remaining);
    }

    public void hide() {
        setVisibility(GONE);
    }

    public void release() {
        mVoiceKitManager.asr().stopRecord();
        mVoiceKitManager.tts().stopPlay();

        if (messagesObserver != null) {
            viewModel.getMessages().removeObserver(messagesObserver);
            messagesObserver = null;
        }
        if (loadingObserver != null) {
            viewModel.getIsLoading().removeObserver(loadingObserver);
            loadingObserver = null;
        }
    }
}
