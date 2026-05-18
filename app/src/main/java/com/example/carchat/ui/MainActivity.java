package com.example.carchat.ui;

import android.os.Bundle;
import android.view.Gravity;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carchat.R;
import com.example.carchat.data.repository.SessionRepository;
import com.example.carchat.databinding.ActivityMainBinding;
import com.example.carchat.ui.chat.ChatViewModel;
import com.example.carchat.ui.sessionlist.SessionAdapter;
import com.example.carchat.ui.sessionlist.SessionListViewModel;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DrawerLayout drawerLayout;
    private ChatViewModel chatViewModel;
    private RecyclerView sessionDrawerRecycler;
    private SessionAdapter sessionAdapter;
    private SessionListViewModel sessionListViewModel;

    @Inject
    SessionRepository sessionRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Immersive status bar — edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        drawerLayout = binding.drawerLayout;

        // Shared ViewModels (activity-scoped)
        chatViewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        sessionListViewModel = new ViewModelProvider(this).get(SessionListViewModel.class);

        // Setup session drawer
        sessionDrawerRecycler = binding.sessionDrawer;
        sessionDrawerRecycler.setLayoutManager(new LinearLayoutManager(this));
        sessionAdapter = new SessionAdapter(new ArrayList<>(),
            new SessionAdapter.OnSessionClickListener() {
                @Override
                public void onSessionClick(String sessionId) {
                    chatViewModel.setCurrentSession(sessionId);
                    drawerLayout.closeDrawer(Gravity.START);
                }

                @Override
                public void onSessionDelete(String sessionId) {
                    new androidx.appcompat.app.AlertDialog.Builder(MainActivity.this)
                        .setTitle("删除会话")
                        .setMessage("确定删除此会话？")
                        .setPositiveButton("删除", (dialog, which) ->
                            sessionListViewModel.deleteSession(sessionId))
                        .setNegativeButton("取消", null)
                        .show();
                }
            });
        sessionDrawerRecycler.setAdapter(sessionAdapter);

        // Handle edge-to-edge status bar inset for drawer
        ViewCompat.setOnApplyWindowInsetsListener(sessionDrawerRecycler, (v, insets) -> {
            int statusBarTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(
                v.getPaddingLeft(),
                statusBarTop,
                v.getPaddingRight(),
                v.getPaddingBottom()
            );
            return insets;
        });

        sessionListViewModel.getSessions().observe(this, sessions -> {
            sessionAdapter.updateSessions(sessions);
        });

        // Auto-create initial session if none exists
        if (chatViewModel.getCurrentSessionId().getValue() == null) {
            sessionListViewModel.getSessions().observe(this, new androidx.lifecycle.Observer<List<com.example.carchat.domain.model.Session>>() {
                @Override
                public void onChanged(List<com.example.carchat.domain.model.Session> sessions) {
                    if (sessions != null && !sessions.isEmpty()) {
                        chatViewModel.setCurrentSession(sessions.get(0).getId());
                    } else {
                        sessionRepository.createSession("新对话",
                            chatViewModel::setCurrentSession);
                    }
                    sessionListViewModel.getSessions().removeObserver(this);
                }
            });
        }
    }
}
