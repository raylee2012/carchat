package com.example.carchat.ui;

import android.os.Bundle;
import android.view.Gravity;

import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carchat.R;
import com.example.carchat.databinding.ActivityMainBinding;
import com.example.carchat.ui.chat.ChatFragment;
import com.example.carchat.ui.chat.ChatViewModel;
import com.example.carchat.ui.sessionlist.SessionAdapter;
import com.example.carchat.ui.sessionlist.SessionListFragment;
import com.example.carchat.ui.sessionlist.SessionListViewModel;

import java.util.ArrayList;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DrawerLayout drawerLayout;
    private ChatViewModel chatViewModel;
    private RecyclerView sessionDrawerRecycler;
    private SessionAdapter sessionAdapter;
    private SessionListViewModel sessionListViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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

        sessionListViewModel.getSessions().observe(this, sessions -> {
            sessionAdapter.updateSessions(sessions);
        });

        // Create initial session if none exists
        if (chatViewModel.getCurrentSessionId().getValue() == null) {
            sessionListViewModel.getSessions().observe(this, sessions -> {
                if (sessions != null && !sessions.isEmpty()) {
                    chatViewModel.setCurrentSession(sessions.get(0).getId());
                } else {
                    android.util.Log.d("MainActivity", "No sessions yet - create one through chat");
                }
            });
        }
    }
}
