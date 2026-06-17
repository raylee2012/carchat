package com.example.carchat.ui.sessionlist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.carchat.R
import com.example.carchat.databinding.FragmentSessionListBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SessionListFragment : Fragment() {
    private var binding: FragmentSessionListBinding? = null
    private lateinit var viewModel: SessionListViewModel
    private lateinit var adapter: SessionAdapter

    interface OnSessionSelectedListener {
        fun onSessionSelected(sessionId: String)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentSessionListBinding.inflate(inflater, container, false)
        return requireNotNull(binding).root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(this)[SessionListViewModel::class.java]

        adapter = SessionAdapter(
            ArrayList(),
            object : SessionAdapter.OnSessionClickListener {
                override fun onSessionClick(sessionId: String, title: String) {
                    val parentListener = parentFragment as? OnSessionSelectedListener
                    val activityListener = activity as? OnSessionSelectedListener
                    parentListener?.onSessionSelected(sessionId)
                        ?: activityListener?.onSessionSelected(sessionId)
                }

                override fun onSessionDelete(sessionId: String) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.delete_session_title)
                        .setMessage(R.string.delete_session_message)
                        .setPositiveButton(R.string.delete) { _, _ ->
                            viewModel.deleteSession(sessionId)
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }
            },
        )

        val currentBinding = requireNotNull(binding)
        currentBinding.sessionRecycler.layoutManager = LinearLayoutManager(requireContext())
        currentBinding.sessionRecycler.adapter = adapter

        viewModel.getSessions().observe(viewLifecycleOwner) { sessions ->
            adapter.updateSessions(sessions)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
