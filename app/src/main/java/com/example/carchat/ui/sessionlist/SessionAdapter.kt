package com.example.carchat.ui.sessionlist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.carchat.R
import com.example.carchat.domain.model.Session
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionAdapter(
    private var sessions: List<Session>?,
    private val listener: OnSessionClickListener,
) : RecyclerView.Adapter<SessionAdapter.ViewHolder>() {

    interface OnSessionClickListener {
        fun onSessionClick(sessionId: String, title: String)
        fun onSessionDelete(sessionId: String)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_session, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val session = sessions?.get(position) ?: return
        val title = session.title.takeUnless { it.isNullOrEmpty() }
            ?: holder.itemView.context.getString(R.string.new_session)
        holder.title.text = title
        holder.time.text = formatTime(session.updatedAt)
        holder.itemView.setOnClickListener {
            listener.onSessionClick(session.id, title)
        }
        holder.deleteBtn.setOnClickListener {
            listener.onSessionDelete(session.id)
        }
    }

    override fun getItemCount(): Int = sessions?.size ?: 0

    fun updateSessions(newSessions: List<Session>?) {
        sessions = newSessions
        notifyDataSetChanged()
    }

    private fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.sessionTitle)
        val time: TextView = view.findViewById(R.id.sessionTime)
        val deleteBtn: ImageButton = view.findViewById(R.id.btnDeleteSession)
    }
}
