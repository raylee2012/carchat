package com.example.carchat.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carchat.R;
import com.example.carchat.databinding.FragmentChatBinding;
import com.example.carchat.ui.common.MarkdownRenderer;
import com.example.carchat.ui.settings.SettingsActivity;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ChatFragment extends Fragment {

    private FragmentChatBinding binding;
    private ChatViewModel viewModel;
    private MessageAdapter adapter;
    private MarkdownRenderer markdownRenderer;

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

        // Setup Toolbar with web search toggle
        Toolbar toolbar = binding.toolbar;
        toolbar.setTitle("车机助手");
        toolbar.inflateMenu(R.menu.menu_chat);

        MenuItem searchItem = toolbar.getMenu().findItem(R.id.action_web_search);
        SwitchCompat toggle = new SwitchCompat(toolbar.getContext());
        toggle.setChecked(viewModel.isWebSearchEnabled());
        toggle.setOnCheckedChangeListener((buttonView, isChecked) ->
            viewModel.setWebSearchEnabled(isChecked));
        searchItem.setActionView(toggle);

        // Settings menu item
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(requireContext(), SettingsActivity.class));
                return true;
            }
            return false;
        });

        // Navigation drawer button
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_menu_overflow_material);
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

        // Observe messages
        viewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
            adapter.updateMessages(messages);
            if (messages != null && !messages.isEmpty()) {
                binding.messageList.smoothScrollToPosition(messages.size() - 1);
            }
        });

        // Observe loading state
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            binding.btnSend.setEnabled(!Boolean.TRUE.equals(loading));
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

        // Placeholder for image/file buttons
        binding.btnImage.setOnClickListener(v ->
            Snackbar.make(binding.getRoot(), "图片功能", Snackbar.LENGTH_SHORT).show());
        binding.btnFile.setOnClickListener(v ->
            Snackbar.make(binding.getRoot(), "文件功能", Snackbar.LENGTH_SHORT).show());
    }

    private void sendMessage() {
        String text = binding.editText.getText().toString().trim();
        if (text.isEmpty()) return;

        // Auto-create session ID if needed (first message)
        if (viewModel.getCurrentSessionId().getValue() == null) {
            viewModel.setCurrentSession(java.util.UUID.randomUUID().toString());
        }

        viewModel.sendText(text);
        binding.editText.setText("");
    }

    private void resendLastMessage() {
        viewModel.clearError();
        sendMessage();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
