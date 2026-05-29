package com.example.carchat.ui.chat;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cornex.asr.IAsrManager;
import com.cornex.asr.api.IAsrResultListener;
import com.cornex.asr.api.IPermissionListener;
import com.cornex.asr.api.ITtsSynthesisListener;
import com.cornex.asr.api.SynthesisError;
import com.cornex.asr.api.SynthesisResult;
import com.cornex.asr.constants.AsrDef;
import com.example.carchat.R;
import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.repository.SessionRepository;
import com.example.carchat.databinding.FragmentChatBinding;
import com.example.carchat.ui.MainActivity;
import com.example.carchat.ui.common.FilePickerHelper;
import com.example.carchat.ui.common.MarkdownRenderer;
import com.example.carchat.ui.preview.ImagePreviewActivity;
import com.example.carchat.ui.settings.SettingsActivity;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ChatFragment extends Fragment {

    private FragmentChatBinding binding;
    private ChatViewModel viewModel;
    private MessageAdapter adapter;
    private MarkdownRenderer markdownRenderer;
    private ActivityResultLauncher<String> imagePickerLauncher;
    private ActivityResultLauncher<String[]> filePickerLauncher;
    private int previousMessageCount = 0;
    private boolean isAtBottom = true;
    private boolean isVoiceRecording = false;
    private String lastMessageContentType = null;

    @Inject
    SessionRepository sessionRepository;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        markdownRenderer = new MarkdownRenderer(requireContext());

        // Register pickers
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> handleFileResult(uri));
        filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> handleFileResult(uri));

        // Setup Toolbar
        Toolbar toolbar = binding.toolbar;
        toolbar.inflateMenu(R.menu.menu_chat);

        // Settings menu item
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_new_session) {
                    sessionRepository.createSession(getString(R.string.new_session),
                    newId -> viewModel.setCurrentSession(newId, getString(R.string.new_session)));
                return true;
            }
            if (item.getItemId() == R.id.action_car_panel) {
                if (requireActivity() instanceof MainActivity) {
                    ((MainActivity) requireActivity()).toggleCarPanel();
                }
                return true;
            }
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(requireContext(), SettingsActivity.class));
                return true;
            }
            return false;
        });

        // Observe session title changes
        viewModel.getCurrentSessionTitle().observe(getViewLifecycleOwner(), title -> {
            if (title != null && !title.isEmpty()) {
                binding.toolbarTitle.setText(title);
            } else {
                binding.toolbarTitle.setText(getString(R.string.chat_title));
            }
        });

        // Setup RecyclerView
        adapter = new MessageAdapter(new ArrayList<>(), markdownRenderer);
        binding.messageList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.messageList.setAdapter(adapter);
        ((androidx.recyclerview.widget.SimpleItemAnimator) binding.messageList.getItemAnimator())
            .setSupportsChangeAnimations(false);
        binding.messageList.setItemAnimator(null);

        adapter.setOnImageClickListener((messageId, sessionId) -> {
            Intent intent = new Intent(requireContext(), ImagePreviewActivity.class);
            intent.putExtra(ImagePreviewActivity.EXTRA_MESSAGE_ID, messageId);
            startActivity(intent);
            requireActivity().overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Observe messages — targeted updates to avoid full rebind
        viewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
            if (messages == null) return;
            int newCount = messages.size();
            int diff = newCount - previousMessageCount;
            if (newCount == 0) {
                adapter.setMessageList(messages);
                adapter.notifyDataSetChanged();
                lastMessageContentType = null;
            } else if (diff > 0 && previousMessageCount > 0 && messages.get(0).getCreatedAt() < adapter.getOldestMessageTime()) {
                // Loaded more history messages (inserted at head) — keep scroll position
                adapter.setMessageList(messages);
                adapter.notifyItemRangeInserted(0, diff);
                lastMessageContentType = messages.get(newCount - 1).getContentType();
            } else if (diff == 1) {
                // Single new message — sync list and notify insert
                adapter.setMessageList(messages);
                adapter.notifyItemInserted(newCount - 1);
                lastMessageContentType = messages.get(newCount - 1).getContentType();
                if (isAtBottom) scrollToBottom();
            } else if (newCount == previousMessageCount && newCount > 0) {
                // Streaming update — sync last item and notify change only
                adapter.setMessageList(messages);
                String newLastType = messages.get(newCount - 1).getContentType();
                if (lastMessageContentType != null && !lastMessageContentType.equals(newLastType)) {
                    // View type changed (e.g., typing → text), use remove+insert to avoid visual gap
                    adapter.notifyItemRemoved(newCount - 1);
                    adapter.notifyItemInserted(newCount - 1);
                } else {
                    adapter.notifyItemChanged(newCount - 1);
                }
                lastMessageContentType = newLastType;
                if (isAtBottom) scrollToBottom();
            } else {
                // Session switch or bulk load — full refresh, always scroll to bottom
                adapter.updateMessages(messages);
                if (newCount > 0) {
                    lastMessageContentType = messages.get(newCount - 1).getContentType();
                    scrollToBottom();
                }
            }
            previousMessageCount = newCount;
        });

        // Observe loading more state
        viewModel.getLoadingMore().observe(getViewLifecycleOwner(), loading -> {
            adapter.setLoadingMore(Boolean.TRUE.equals(loading));
        });

        // Observe loading state
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            binding.btnSend.setEnabled(!Boolean.TRUE.equals(loading));
        });

        // Setup scroll listener for pagination + track if user is at bottom
        binding.messageList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                LinearLayoutManager layoutManager =
                    (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager == null) return;
                // Pagination: load more when near top
                if (layoutManager.findFirstVisibleItemPosition() <= 2) {
                    viewModel.loadMoreMessages();
                }
                // Track if user is at bottom (last or second-last fully visible)
                int lastVisible = layoutManager.findLastCompletelyVisibleItemPosition();
                int itemCount = adapter.getItemCount();
                isAtBottom = lastVisible >= itemCount - 2;
            }
        });

        // Observe errors
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Snackbar.make(binding.getRoot(), error, Snackbar.LENGTH_LONG)
                    .setAction(R.string.retry, v -> resendLastMessage())
                    .show();
            }
        });

        // Setup input
        binding.btnSend.setOnClickListener(v -> sendMessage());
        binding.editText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
        binding.editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.editText.setBackgroundResource(R.drawable.bg_input_focused);
            } else {
                binding.editText.setBackgroundResource(R.drawable.bg_input);
            }
        });

        // Image/file picker buttons
        binding.btnImage.setOnClickListener(v ->
            imagePickerLauncher.launch("image/*"));
        binding.btnFile.setOnClickListener(v ->
            filePickerLauncher.launch(new String[]{"text/plain", "application/pdf"}));

        viewModel.getLastAssistantText().observe(getViewLifecycleOwner(), text -> {
            android.util.Log.d("ChatFragment", "getLastAssistantText fired: " +
                (text == null ? "null" : "length=" + text.length()));
            if (!TextUtils.isEmpty(text)) {
                IAsrManager.getInstance().startPlayTts(text);
            }
        });

        IAsrManager.getInstance().setOnAsrResultListener(createAsrResultListener());
        IAsrManager.getInstance().setOnTtsSynthesisListener(new ITtsSynthesisListener() {
            @Override
            public void onResult(SynthesisResult result) {}

            @Override
            public void onError(SynthesisError error) {
                android.util.Log.e("ChatFragment", "TTS error: code=" + error.getCode()
                    + " msg=" + error.getErrMsg());
                requireActivity().runOnUiThread(() ->
                    Snackbar.make(binding.getRoot(), "语音播报失败: " + error.getErrMsg(),
                        Snackbar.LENGTH_SHORT).show());
            }
        });
        binding.btnRecord.setOnClickListener(v -> {
            if (isVoiceRecording) {
                stopVoiceRecording();
            } else {
                if (androidx.core.content.ContextCompat.checkSelfPermission(
                        requireContext(), Manifest.permission.RECORD_AUDIO)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    startVoiceRecording();
                } else {
                    IAsrManager.getInstance().permissionRequest(requireActivity(),
                        java.util.List.of(Manifest.permission.RECORD_AUDIO),
                        new IPermissionListener() {
                            @Override public void hasPermission(java.util.List<String> g, boolean all) {
                                startVoiceRecording();
                            }
                            @Override public void noPermission(java.util.List<String> d, boolean q) {}
                        });
                }
            }
        });
    }

    private void startVoiceRecording() {
        isVoiceRecording = true;
        startPulseAnimation(binding.btnRecord);
        IAsrManager.getInstance().startRecord();
    }

    private void stopVoiceRecording() {
        isVoiceRecording = false;
        stopPulseAnimation(binding.btnRecord);
        binding.btnRecord.setBackgroundResource(R.drawable.bg_send_circle);
        IAsrManager.getInstance().stopRecord();
    }

    private void startPulseAnimation(android.view.View view) {
        android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(1f, 0.4f);
        anim.setDuration(600);
        anim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        anim.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        anim.addUpdateListener(a -> view.setAlpha((float) a.getAnimatedValue()));
        view.setTag(R.id.btnSend, anim);
        anim.start();
    }

    private void stopPulseAnimation(android.view.View view) {
        android.animation.ValueAnimator anim = (android.animation.ValueAnimator) view.getTag(R.id.btnSend);
        if (anim != null) {
            anim.cancel();
            view.setTag(R.id.btnSend, null);
        }
        view.setAlpha(1f);
    }

    private void handleFileResult(Uri uri) {
        if (uri == null) return;
        String mimeType = requireContext().getContentResolver().getType(uri);
        if (mimeType == null) mimeType = "";

        if (mimeType.startsWith("image/")) {
            String base64 = readImageAsBase64(uri);
            if (base64 != null) {
                String dataUrl = "data:image/jpeg;base64," + base64;
                viewModel.sendImage(dataUrl);
            } else {
                Snackbar.make(binding.getRoot(), R.string.image_read_failed, Snackbar.LENGTH_SHORT).show();
            }
        } else if (FilePickerHelper.isTextFile(mimeType) || FilePickerHelper.isPdfFile(mimeType)) {
            String content = FilePickerHelper.readTextContent(requireContext(), uri);
            if (content != null && !content.isEmpty()) {
                String fileName = getFileName(uri);
                viewModel.sendText(getString(R.string.file_content_format, fileName, content));
            } else {
                Snackbar.make(binding.getRoot(), R.string.file_read_failed, Snackbar.LENGTH_SHORT).show();
            }
        }
    }

    private String readImageAsBase64(Uri uri) {
        try {
            java.io.InputStream is = requireContext().getContentResolver().openInputStream(uri);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is, null, opts);
            is.close();

            // Calculate sample size to limit max dimension to 1024px
            int maxDim = Math.max(opts.outWidth, opts.outHeight);
            int sampleSize = 1;
            while (maxDim / sampleSize > 1080) {
                sampleSize *= 2;
            }

            opts.inJustDecodeBounds = false;
            opts.inSampleSize = sampleSize;
            is = requireContext().getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(is, null, opts);
            is.close();

            if (bitmap == null) return null;

            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos);
            byte[] bytes = baos.toByteArray();
            bitmap.recycle();
            return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private String getFileName(Uri uri) {
        String name = null;
        android.database.Cursor cursor = requireContext().getContentResolver()
            .query(uri, null, null, null, null);
        if (cursor != null) {
            int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            if (idx >= 0) {
                cursor.moveToFirst();
                name = cursor.getString(idx);
            }
            cursor.close();
        }
        return name != null ? name : uri.getLastPathSegment();
    }

    private void scrollToBottom() {
        int lastPosition = adapter.getItemCount() - 1;
        if (lastPosition >= 0) {
            binding.messageList.scrollToPosition(lastPosition);
        }
    }

    private void sendMessage() {
        String text = binding.editText.getText().toString().trim();
        if (text.isEmpty()) return;

        // Check API Key
        if (!ApiKeyManager.hasApiKey(requireContext())) {
            new AlertDialog.Builder(requireContext())
                .setTitle(R.string.api_key_not_set_title)
                .setMessage(R.string.api_key_not_set_message)
                .setPositiveButton(R.string.go_to_settings, (d, w) ->
                    startActivity(new Intent(requireContext(), SettingsActivity.class)))
                .setNegativeButton(R.string.cancel, null)
                .show();
            return;
        }

        // Auto-create session ID if needed (first message)
        if (viewModel.getCurrentSessionId().getValue() == null) {
            viewModel.setCurrentSession(java.util.UUID.randomUUID().toString(), getString(R.string.new_session));
        }

        viewModel.sendText(text);
        binding.editText.setText("");
    }

    private void resendLastMessage() {
        viewModel.clearError();
        viewModel.retryLastMessage();
    }

    @Override
    public void onResume() {
        super.onResume();
        IAsrManager.getInstance().setOnAsrResultListener(createAsrResultListener());
    }

    private IAsrResultListener createAsrResultListener() {
        return new IAsrResultListener() {
            @Override
            public void onFail(String errorMsg) {
                requireActivity().runOnUiThread(() -> {
                    isVoiceRecording = false;
                    stopPulseAnimation(binding.btnRecord);
                    binding.btnRecord.setBackgroundResource(R.drawable.bg_send_circle);
                });
            }

            @Override
            public void onStart() {
                requireActivity().runOnUiThread(() -> {
                    binding.btnRecord.setBackgroundResource(R.drawable.bg_disable_circle);
                });
            }

            @Override
            public void onResult(@AsrDef.AsrResultStatus int status, String result) {
                requireActivity().runOnUiThread(() -> binding.editText.setText(result));
            }

            @Override
            public void onFinish() {
                requireActivity().runOnUiThread(() -> {
                    isVoiceRecording = false;
                    stopPulseAnimation(binding.btnRecord);
                    binding.btnRecord.setBackgroundResource(R.drawable.bg_send_circle);
                });
            }
        };
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
