package com.example.carchat.ui.sessionlist;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carchat.R;
import com.example.carchat.domain.model.Session;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.ViewHolder> {

    private List<Session> sessions;
    private OnSessionClickListener listener;

    public interface OnSessionClickListener {
        void onSessionClick(String sessionId, String title);
        void onSessionDelete(String sessionId);
    }

    public SessionAdapter(List<Session> sessions, OnSessionClickListener listener) {
        this.sessions = sessions;
        this.listener = listener;
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_session, parent, false);
        return new ViewHolder(view);
    }

    @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Session session = sessions.get(position);
        String rawTitle = session.getTitle();
        final String title = (rawTitle == null || rawTitle.isEmpty()) ? holder.itemView.getContext().getString(R.string.new_session) : rawTitle;
        holder.title.setText(title);
        holder.time.setText(formatTime(session.getUpdatedAt()));
        holder.itemView.setOnClickListener(v ->
            listener.onSessionClick(session.getId(), title));
        holder.deleteBtn.setOnClickListener(v ->
            listener.onSessionDelete(session.getId()));
    }

    @Override public int getItemCount() {
        return sessions != null ? sessions.size() : 0;
    }

    public void updateSessions(List<Session> newSessions) {
        this.sessions = newSessions;
        notifyDataSetChanged();
    }

    private String formatTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, time;
        ImageButton deleteBtn;

        ViewHolder(View v) {
            super(v);
            title = v.findViewById(R.id.sessionTitle);
            time = v.findViewById(R.id.sessionTime);
            deleteBtn = v.findViewById(R.id.btnDeleteSession);
        }
    }
}
