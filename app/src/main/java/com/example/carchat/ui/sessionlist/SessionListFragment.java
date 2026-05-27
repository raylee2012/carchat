package com.example.carchat.ui.sessionlist;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carchat.R;
import com.example.carchat.databinding.FragmentSessionListBinding;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SessionListFragment extends Fragment {

    private FragmentSessionListBinding binding;
    private SessionListViewModel viewModel;
    private SessionAdapter adapter;
    private OnSessionSelectedListener listener;

    public interface OnSessionSelectedListener {
        void onSessionSelected(String sessionId);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSessionListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(SessionListViewModel.class);

        adapter = new SessionAdapter(new java.util.ArrayList<>(),
            new SessionAdapter.OnSessionClickListener() {
                @Override
                public void onSessionClick(String sessionId, String title) {
                    if (getParentFragment() instanceof OnSessionSelectedListener) {
                        ((OnSessionSelectedListener) getParentFragment()).onSessionSelected(sessionId);
                    } else if (getActivity() instanceof OnSessionSelectedListener) {
                        ((OnSessionSelectedListener) getActivity()).onSessionSelected(sessionId);
                    }
                }

                @Override
                public void onSessionDelete(String sessionId) {
                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle(R.string.delete_session_title)
                        .setMessage(R.string.delete_session_message)
                        .setPositiveButton(R.string.delete, (dialog, which) ->
                            viewModel.deleteSession(sessionId))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
                }
            });

        binding.sessionRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.sessionRecycler.setAdapter(adapter);

        viewModel.getSessions().observe(getViewLifecycleOwner(), sessions -> {
            adapter.updateSessions(sessions);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
