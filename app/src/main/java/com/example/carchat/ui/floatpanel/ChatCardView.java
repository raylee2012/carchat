package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.cornex.asr.IAsrManager;
import com.cornex.asr.api.IAsrResultListener;
import com.cornex.asr.constants.AsrDef;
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
    private ImageView btnClose;
    private View dragHandle;

    private float initialTouchX, initialTouchY;
    private float initialX, initialY;

    private Observer<List<Message>> messagesObserver;
    private Observer<Boolean> loadingObserver;
    private IAsrResultListener asrListener;

    public interface OnCloseListener {
        void onClose();
    }

    public ChatCardView(Context context) {
        super(new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat));
    }

    public void init(FloatingChatViewModel vm, WindowManager wm, WindowManager.LayoutParams params) {
        this.viewModel = vm;
        this.windowManager = wm;
        this.layoutParams = params;

        LayoutInflater.from(getContext()).inflate(R.layout.view_chat_card, this, true);

        markdownRenderer = new MarkdownRenderer(getContext());

        messageList = findViewById(R.id.messageList);
        editText = findViewById(R.id.editText);
        btnVoice = findViewById(R.id.btnVoice);
        btnSend = findViewById(R.id.btnSend);
        btnClose = findViewById(R.id.btnClose);
        dragHandle = findViewById(R.id.dragHandle);

        adapter = new MessageAdapter(new ArrayList<>(), markdownRenderer);
        messageList.setLayoutManager(new LinearLayoutManager(getContext()));
        messageList.setAdapter(adapter);
        ((SimpleItemAnimator) messageList.getItemAnimator()).setSupportsChangeAnimations(false);

        messagesObserver = messages -> {
            if (messages == null) return;
            adapter.updateMessages(messages);
            int last = messages.size() - 1;
            if (last >= 0) messageList.smoothScrollToPosition(last);
        };
        viewModel.getMessages().observeForever(messagesObserver);

        loadingObserver = loading -> {
            btnSend.setEnabled(!Boolean.TRUE.equals(loading));
        };
        viewModel.getIsLoading().observeForever(loadingObserver);

        btnSend.setOnClickListener(v -> sendMessage());
        btnClose.setOnClickListener(v -> {
            if (onCloseListener != null) onCloseListener.onClose();
        });

        btnVoice.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.setBackgroundResource(R.drawable.bg_disable_circle);
                    IAsrManager.getInstance().startRecord();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setBackgroundResource(R.drawable.bg_send_circle);
                    IAsrManager.getInstance().stopRecord();
                    return true;
            }
            return false;
        });

        asrListener = new IAsrResultListener() {
            @Override public void onFail(String errorMsg) { }
            @Override public void onStart() {
                btnVoice.post(() -> btnVoice.setBackgroundResource(R.drawable.bg_disable_circle));
            }
            @Override public void onResult(@AsrDef.AsrResultStatus int status, String result) {
                editText.post(() -> editText.setText(result));
            }
            @Override public void onFinish() {
                btnVoice.post(() -> btnVoice.setBackgroundResource(R.drawable.bg_send_circle));
            }
        };

        setupDrag();
    }

    private void setupDrag() {
        dragHandle.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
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

    public void setOnCloseListener(OnCloseListener listener) {
        this.onCloseListener = listener;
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

    public void show() {
        setVisibility(VISIBLE);
        IAsrManager.getInstance().setOnAsrResultListener(asrListener);
    }

    public void hide() {
        setVisibility(GONE);
    }

    public void release() {
        IAsrManager.getInstance().stopRecord();
        IAsrManager.getInstance().stopPlayTts();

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
