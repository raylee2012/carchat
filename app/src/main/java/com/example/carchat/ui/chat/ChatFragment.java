package com.example.carchat.ui.chat;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carchat.R;
import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.repository.SessionRepository;
import com.example.carchat.databinding.FragmentChatBinding;
import com.example.carchat.ui.common.FilePickerHelper;
import com.example.carchat.ui.common.MarkdownRenderer;
import com.example.carchat.ui.settings.SettingsActivity;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;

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
        toolbar.setTitle("车机助手");
        toolbar.inflateMenu(R.menu.menu_chat);

        // Extend Toolbar under status bar (immersive) — only apply status bar inset, do NOT consume IME
        ViewCompat.setOnApplyWindowInsetsListener(toolbar, (v, insets) -> {
            int statusBarTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), statusBarTop, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        // Settings menu item
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_new_session) {
                sessionRepository.createSession("新对话",
                    newId -> viewModel.setCurrentSession(newId));
                return true;
            }
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(requireContext(), SettingsActivity.class));
                return true;
            }
            return false;
        });

        // Navigation drawer button (hamburger)
        toolbar.setNavigationIcon(R.drawable.ic_hamburger);
        toolbar.setNavigationOnClickListener(v -> {
            DrawerLayout drawer = requireActivity().findViewById(R.id.drawerLayout);
            if (drawer != null) {
                drawer.openDrawer(Gravity.START);
            }
        });

        // Setup RecyclerView
        adapter = new MessageAdapter(new ArrayList<>(), markdownRenderer);
        binding.messageList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.messageList.setAdapter(adapter);

        // Observe messages — targeted updates to avoid full rebind
        viewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
            if (messages == null) return;
            int newCount = messages.size();
            int diff = newCount - previousMessageCount;
            if (newCount == 0) {
                adapter.setMessageList(messages);
                adapter.notifyDataSetChanged();
            } else if (diff > 0 && previousMessageCount > 0 && messages.get(0).getCreatedAt() < adapter.getOldestMessageTime()) {
                // Loaded more history messages (inserted at head)
                adapter.setMessageList(messages);
                adapter.notifyItemRangeInserted(0, diff);
            } else if (diff == 1) {
                // Single new message — sync list and notify insert
                adapter.setMessageList(messages);
                adapter.notifyItemInserted(newCount - 1);
                binding.messageList.smoothScrollToPosition(newCount - 1);
            } else if (newCount == previousMessageCount && newCount > 0) {
                // Streaming update — sync last item and notify change only
                adapter.setMessageList(messages);
                adapter.notifyItemChanged(newCount - 1);
            } else {
                // Session switch or bulk load — full refresh
                adapter.updateMessages(messages);
                if (newCount > 0) {
                    binding.messageList.smoothScrollToPosition(newCount - 1);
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

        // Setup scroll listener for pagination
        binding.messageList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                LinearLayoutManager layoutManager =
                    (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null && layoutManager.findFirstVisibleItemPosition() <= 2) {
                    viewModel.loadMoreMessages();
                }
            }
        });

        // Observe errors
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Snackbar.make(binding.getRoot(), error, Snackbar.LENGTH_LONG)
                    .setAction("重试", v -> resendLastMessage())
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

        // Handle edge-to-edge insets (navigation bar + IME keyboard)
        int originalInputPaddingBottom = getResources().getDimensionPixelSize(R.dimen.input_bar_padding_bottom);
        int originalMessagePadding = getResources().getDimensionPixelSize(R.dimen.message_list_padding);

        ViewCompat.setOnApplyWindowInsetsListener(binding.inputBar, (v, insets) -> {
            int bottom = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.ime()
            ).bottom;
            v.setPadding(
                v.getPaddingLeft(),
                v.getPaddingTop(),
                v.getPaddingRight(),
                originalInputPaddingBottom + bottom
            );
            return insets;
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.messageList, (v, insets) -> {
            int bottom = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.ime()
            ).bottom;
            v.setPadding(
                originalMessagePadding,
                originalMessagePadding,
                originalMessagePadding,
                originalMessagePadding + bottom
            );
            return insets;
        });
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
                Snackbar.make(binding.getRoot(), "图片读取失败", Snackbar.LENGTH_SHORT).show();
            }
        } else if (FilePickerHelper.isTextFile(mimeType) || FilePickerHelper.isPdfFile(mimeType)) {
            String content = FilePickerHelper.readTextContent(requireContext(), uri);
            if (content != null && !content.isEmpty()) {
                String fileName = getFileName(uri);
                viewModel.sendText("[文件: " + fileName + "]\n" + content);
            } else {
                Snackbar.make(binding.getRoot(), "文件读取失败", Snackbar.LENGTH_SHORT).show();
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
            while (maxDim / sampleSize > 720) {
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

    private void sendMessage() {
        String text = binding.editText.getText().toString().trim();
        if (text.isEmpty()) return;

        // Check API Key
        if (!ApiKeyManager.hasApiKey(requireContext())) {
            new AlertDialog.Builder(requireContext())
                .setTitle("未设置 API Key")
                .setMessage("请先设置火山引擎 Ark API Key")
                .setPositiveButton("去设置", (d, w) ->
                    startActivity(new Intent(requireContext(), SettingsActivity.class)))
                .setNegativeButton("取消", null)
                .show();
            return;
        }

        // Auto-create session ID if needed (first message)
        if (viewModel.getCurrentSessionId().getValue() == null) {
            viewModel.setCurrentSession(java.util.UUID.randomUUID().toString());
        }

        viewModel.sendText(text);
        binding.editText.setText("");
    }

    private void resendLastMessage() {
        viewModel.clearError();
        viewModel.retryLastMessage();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
