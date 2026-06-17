package com.example.carchat.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cornex.voicekit.VoiceKitManager
import com.cornex.voicekit.api.IPermissionListener
import com.cornex.voicekit.constants.VoiceKitDef
import com.example.carchat.R
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.databinding.ActivityMainBinding
import com.example.carchat.domain.model.Session
import com.example.carchat.ui.chat.ChatViewModel
import com.example.carchat.ui.floatpanel.WindowOverlayManager
import com.example.carchat.ui.sessionlist.SessionAdapter
import com.example.carchat.ui.sessionlist.SessionListViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var chatViewModel: ChatViewModel
    private lateinit var sessionDrawerRecycler: RecyclerView
    private lateinit var sessionAdapter: SessionAdapter
    private lateinit var sessionListViewModel: SessionListViewModel

    @Inject
    lateinit var sessionRepository: SessionRepository

    @Inject
    lateinit var overlayManager: WindowOverlayManager

    @Inject
    lateinit var voiceKitManager: VoiceKitManager

    fun toggleCarPanel() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                ),
            )
            return
        }
        overlayManager.togglePanel()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        chatViewModel = ViewModelProvider(this)[ChatViewModel::class.java]
        sessionListViewModel = ViewModelProvider(this)[SessionListViewModel::class.java]

        setupSessionDrawer()
        ensureInitialSession()
        requestVoicePermissions()
    }

    private fun setupSessionDrawer() {
        sessionDrawerRecycler = binding.sessionDrawer
        sessionDrawerRecycler.layoutManager = LinearLayoutManager(this)
        sessionAdapter = SessionAdapter(
            ArrayList(),
            object : SessionAdapter.OnSessionClickListener {
                override fun onSessionClick(sessionId: String, title: String) {
                    chatViewModel.setCurrentSession(sessionId, title)
                }

                override fun onSessionDelete(sessionId: String) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(R.string.delete_session_title)
                        .setMessage(R.string.delete_session_message)
                        .setPositiveButton(R.string.delete) { _, _ ->
                            sessionListViewModel.deleteSession(sessionId)
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }
            },
        )
        sessionDrawerRecycler.adapter = sessionAdapter

        val divider = DividerItemDecoration(this, DividerItemDecoration.VERTICAL)
        divider.setDrawable(resources.getDrawable(R.drawable.divider_session, theme))
        sessionDrawerRecycler.addItemDecoration(divider)

        sessionListViewModel.getSessions().observe(this) { sessions ->
            sessionAdapter.updateSessions(sessions)
        }
    }

    private fun ensureInitialSession() {
        if (chatViewModel.getCurrentSessionId().value != null) return

        val liveData = sessionListViewModel.getSessions()
        val observer = object : Observer<List<Session>> {
            override fun onChanged(value: List<Session>) {
                if (value.isNotEmpty()) {
                    val firstSession = value[0]
                    chatViewModel.setCurrentSession(firstSession.id, firstSession.title)
                } else {
                    sessionRepository.createSession(getString(R.string.new_session)) { newId ->
                        chatViewModel.setCurrentSession(newId, getString(R.string.new_session))
                    }
                }
                liveData.removeObserver(this)
            }
        }
        liveData.observe(this, observer)
    }

    private fun requestVoicePermissions() {
        voiceKitManager.permissionRequest(
            this,
            VoiceKitDef.LOG_PERMISSION_LIST,
            object : IPermissionListener {
                override fun hasPermission(granted: MutableList<String?>?, all: Boolean) {
                    Log.d(TAG, "hasPermission: $granted, all: $all")
                }

                override fun noPermission(denied: MutableList<String?>?, quick: Boolean) = Unit
            },
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceKitManager.dispose()
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
