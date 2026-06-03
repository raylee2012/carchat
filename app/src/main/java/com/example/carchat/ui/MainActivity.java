package com.example.carchat.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cornex.voicekit.VoiceKitManager;
import com.cornex.voicekit.constants.VoiceKitDef;
import com.example.carchat.R;
import com.example.carchat.data.repository.SessionRepository;
import com.example.carchat.databinding.ActivityMainBinding;
import com.example.carchat.domain.model.Session;
import com.example.carchat.ui.chat.ChatViewModel;
import com.example.carchat.ui.floatpanel.WindowOverlayManager;
import com.example.carchat.ui.sessionlist.SessionAdapter;
import com.example.carchat.ui.sessionlist.SessionListViewModel;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ChatViewModel chatViewModel;
    private RecyclerView sessionDrawerRecycler;
    private SessionAdapter sessionAdapter;
    private SessionListViewModel sessionListViewModel;

    @Inject
    SessionRepository sessionRepository;

    @Inject
    WindowOverlayManager overlayManager;

    @Inject
    VoiceKitManager mVoiceKitManager;

    public void toggleCarPanel() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
            return;
        }
        overlayManager.togglePanel();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Shared ViewModels (activity-scoped)
        chatViewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        sessionListViewModel = new ViewModelProvider(this).get(SessionListViewModel.class);

        // Setup session list sidebar
        sessionDrawerRecycler = binding.sessionDrawer;
        sessionDrawerRecycler.setLayoutManager(new LinearLayoutManager(this));
        sessionAdapter = new SessionAdapter(new ArrayList<>(),
            new SessionAdapter.OnSessionClickListener() {
                @Override
                public void onSessionClick(String sessionId, String title) {
                    chatViewModel.setCurrentSession(sessionId, title);
                }

                @Override
                public void onSessionDelete(String sessionId) {
                    new androidx.appcompat.app.AlertDialog.Builder(MainActivity.this)
                        .setTitle(R.string.delete_session_title)
                        .setMessage(R.string.delete_session_message)
                        .setPositiveButton(R.string.delete, (dialog, which) ->
                            sessionListViewModel.deleteSession(sessionId))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
                }
            });
        sessionDrawerRecycler.setAdapter(sessionAdapter);

        // Add divider between session items
        DividerItemDecoration divider = new DividerItemDecoration(this, DividerItemDecoration.VERTICAL);
        divider.setDrawable(getResources().getDrawable(R.drawable.divider_session, getTheme()));
        sessionDrawerRecycler.addItemDecoration(divider);

        sessionListViewModel.getSessions().observe(this, sessions -> {
            sessionAdapter.updateSessions(sessions);
        });

        // Auto-create initial session if none exists
        if (chatViewModel.getCurrentSessionId().getValue() == null) {
            sessionListViewModel.getSessions().observe(this, new androidx.lifecycle.Observer<List<com.example.carchat.domain.model.Session>>() {
                @Override
                public void onChanged(List<com.example.carchat.domain.model.Session> sessions) {
                    if (sessions != null && !sessions.isEmpty()) {
                        Session firstSession = sessions.get(0);
                        chatViewModel.setCurrentSession(firstSession.getId(), firstSession.getTitle());
                    } else {
                        sessionRepository.createSession(getString(R.string.new_session),
                            newId -> chatViewModel.setCurrentSession(newId, getString(R.string.new_session)));
                    }
                    sessionListViewModel.getSessions().removeObserver(this);
                }
            });
        }

        mVoiceKitManager.permissionRequest(this, VoiceKitDef.LOG_PERMISSION_LIST,
                new com.cornex.voicekit.api.IPermissionListener() {
                    @Override
                    public void hasPermission(@Nullable List<@Nullable String> granted, boolean all) {
                        Log.d("MainActivity", "hasPermission: " + granted + ", all: " + all);
                    }

                    @Override
                    public void noPermission(@Nullable List<@Nullable String> denied, boolean quick) {

                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mVoiceKitManager.dispose();
    }
}
