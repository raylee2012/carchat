package com.example.carchat.ui.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.bumptech.glide.Glide
import com.example.carchat.R
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.domain.model.Message
import com.example.carchat.ui.common.MarkdownRenderer
import com.example.carchat.ui.common.NavigationHelper
import com.example.carchat.ui.common.VideoSearchHelper
import com.google.android.material.button.MaterialButton
import java.util.Locale
import java.util.function.Consumer

class MessageAdapter(
    private var messages: MutableList<Message>,
    private val markdownRenderer: MarkdownRenderer?,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var imageClickListener: OnImageClickListener? = null
    private var isLoadingMore = false
    private val canceledNaviConfirmIds = HashSet<String>()

    fun interface OnImageClickListener {
        fun onImageClick(messageId: String, sessionId: String)
    }

    fun setOnImageClickListener(listener: OnImageClickListener?) {
        imageClickListener = listener
    }

    fun setLoadingMore(loading: Boolean) {
        val changed = isLoadingMore != loading
        isLoadingMore = loading
        if (changed) {
            if (loading) notifyItemInserted(0) else notifyItemRemoved(0)
        }
    }

    override fun getItemCount(): Int = messages.size + if (isLoadingMore) 1 else 0

    override fun getItemViewType(position: Int): Int {
        if (isLoadingMore && position == 0) return TYPE_LOADING_MORE
        val msgPos = if (isLoadingMore) position - 1 else position
        val message = messages[msgPos]
        return when (message.contentType) {
            "typing" -> TYPE_TYPING
            "image" -> if (message.role == "user") TYPE_USER_IMAGE else TYPE_ASSISTANT_IMAGE
            "pdf", "txt" -> TYPE_FILE
            "tool_plan" -> TYPE_TOOL_PLAN
            "video_search" -> TYPE_VIDEO_SEARCH
            "navi_confirm" -> TYPE_NAVI_CONFIRM
            else -> if (message.role == "user") TYPE_USER_TEXT else TYPE_ASSISTANT_TEXT
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_USER_TEXT -> TextViewHolder(inflater.inflate(R.layout.item_message_user_text, parent, false))
            TYPE_ASSISTANT_TEXT -> TextViewHolder(inflater.inflate(R.layout.item_message_assistant_text, parent, false))
            TYPE_USER_IMAGE -> ImageViewHolder(inflater.inflate(R.layout.item_message_user_image, parent, false))
            TYPE_ASSISTANT_IMAGE -> ImageViewHolder(inflater.inflate(R.layout.item_message_assistant_image, parent, false))
            TYPE_TYPING -> TypingViewHolder(inflater.inflate(R.layout.item_typing_indicator, parent, false))
            TYPE_LOADING_MORE -> LoadingMoreViewHolder(inflater.inflate(R.layout.item_loading_more, parent, false))
            TYPE_TOOL_PLAN -> ToolPlanViewHolder(inflater.inflate(R.layout.item_tool_plan, parent, false))
            TYPE_VIDEO_SEARCH -> VideoSearchViewHolder(inflater.inflate(R.layout.item_message_video_search, parent, false))
            TYPE_NAVI_CONFIRM -> NaviConfirmViewHolder(inflater.inflate(R.layout.item_message_navi_confirm, parent, false))
            else -> FileViewHolder(inflater.inflate(R.layout.item_message_file, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val viewType = holder.itemViewType
        if (viewType == TYPE_LOADING_MORE) return

        val msgPos = if (isLoadingMore) position - 1 else position
        val message = messages[msgPos]

        when (viewType) {
            TYPE_USER_TEXT,
            TYPE_ASSISTANT_TEXT -> {
                val textHolder = holder as TextViewHolder
                val content = message.content
                textHolder.bindReasoning(message, viewType == TYPE_ASSISTANT_TEXT, this)
                markdownRenderer?.render(textHolder.content, content) ?: textHolder.content.setText(content)
            }
            TYPE_USER_IMAGE,
            TYPE_ASSISTANT_IMAGE -> bindImage(holder as ImageViewHolder, message)
            TYPE_FILE -> bindFile(holder as FileViewHolder, message)
            TYPE_TYPING -> (holder as TypingViewHolder).bind()
            TYPE_TOOL_PLAN -> bindToolPlan(holder as ToolPlanViewHolder, message)
            TYPE_VIDEO_SEARCH -> (holder as VideoSearchViewHolder).bind(message.content)
            TYPE_NAVI_CONFIRM -> (holder as NaviConfirmViewHolder).bind(
                message.id,
                message.content,
                isNaviConfirmCanceled(message.id),
                this::markNaviConfirmCanceled,
            )
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        super.onViewRecycled(holder)
        if (holder is TypingViewHolder) holder.cancelAnimation()
    }

    fun updateMessages(newMessages: List<Message>) {
        messages = newMessages.toMutableList()
        notifyDataSetChanged()
    }

    fun addMessage(message: Message) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    fun updateLastItem(message: Message) {
        if (messages.isEmpty()) return
        val position = messages.size - 1
        messages[position] = message
        notifyItemChanged(position)
    }

    fun setMessageList(list: List<Message>) {
        messages = list.toMutableList()
    }

    fun getOldestMessageTime(): Long = messages.firstOrNull()?.createdAt ?: Long.MAX_VALUE

    fun isNaviConfirmCanceled(messageId: String?): Boolean =
        messageId != null && canceledNaviConfirmIds.contains(messageId)

    fun markNaviConfirmCanceled(messageId: String?) {
        if (messageId != null) canceledNaviConfirmIds.add(messageId)
    }

    private fun bindImage(holder: ImageViewHolder, message: Message) {
        val url = message.content
        if (!url.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(url)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(holder.imageView)
        }
        holder.itemView.setOnClickListener {
            imageClickListener?.onImageClick(message.id, message.sessionId)
        }
    }

    private fun bindFile(holder: FileViewHolder, message: Message) {
        val fileName = message.fileUrl
        if (fileName != null) {
            holder.fileName.text = fileName.substring(fileName.lastIndexOf('/') + 1)
        } else {
            holder.fileName.text = message.contentType.uppercase(Locale.getDefault())
        }
    }

    private fun bindToolPlan(holder: ToolPlanViewHolder, message: Message) {
        val toolCalls = message.toolCalls
        val decisionConsumer = message.decisionConsumer
        if (toolCalls != null && decisionConsumer != null) {
            holder.bind(toolCalls, decisionConsumer)
        } else {
            holder.bindCompleted(toolCalls)
        }
    }

    class TextViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val content: TextView = itemView.findViewById(R.id.messageContent)
        private val reasoningHeader: View? = itemView.findViewById(R.id.reasoningHeader)
        private val reasoningToggle: TextView? = itemView.findViewById(R.id.reasoningToggle)
        private val reasoningTitle: TextView? = itemView.findViewById(R.id.reasoningTitle)
        private val reasoningContent: TextView? = itemView.findViewById(R.id.reasoningContent)
        private val reasoningDivider: View? = itemView.findViewById(R.id.reasoningDivider)

        fun bindReasoning(message: Message, assistantText: Boolean, adapter: RecyclerView.Adapter<*>) {
            val showReasoning = assistantText && message.hasReasoning() && reasoningHeader != null
            if (!showReasoning) {
                reasoningHeader?.visibility = View.GONE
                reasoningContent?.visibility = View.GONE
                reasoningDivider?.visibility = View.GONE
                reasoningHeader?.setOnClickListener(null)
                return
            }

            reasoningHeader?.visibility = View.VISIBLE
            reasoningToggle?.text = if (message.isReasoningExpanded) "▼" else "▶"
            reasoningTitle?.text = message.getReasoningTitle()
            reasoningContent?.text = message.getReasoningDisplayText()
            reasoningContent?.visibility = if (message.isReasoningExpanded) View.VISIBLE else View.GONE
            reasoningDivider?.visibility = View.VISIBLE
            reasoningHeader?.setOnClickListener {
                val position = getBindingAdapterPosition()
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                message.isReasoningExpanded = !message.isReasoningExpanded
                adapter.notifyItemChanged(position)
            }
        }

        fun getBindingAdapterPosition(): Int = adapterPosition
    }

    class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.messageImage)
    }

    class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val fileName: TextView = itemView.findViewById(R.id.fileName)
    }

    class TypingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val lottieView: LottieAnimationView? = itemView.findViewById(R.id.lottieTyping)
        fun bind() { lottieView?.playAnimation() }
        fun cancelAnimation() { lottieView?.cancelAnimation() }
    }

    class LoadingMoreViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)

    class VideoSearchViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvVideoTitle)
        private val tvSubtitle: TextView = itemView.findViewById(R.id.tvVideoSubtitle)
        private val btnOpen: MaterialButton = itemView.findViewById(R.id.btnOpenVideo)

        fun bind(keyword: String?) {
            tvTitle.text = "🎬 搜索：$keyword"
            when (ApiKeyManager.getVideoSearchPlatform(itemView.context)) {
                ApiKeyManager.PLATFORM_BILIBILI -> {
                    tvSubtitle.text = "点击跳转B站查看搜索结果"
                    btnOpen.text = "打开B站 →"
                }
                ApiKeyManager.PLATFORM_IQIYI -> {
                    tvSubtitle.text = "点击跳转爱奇艺查看搜索结果"
                    btnOpen.text = "打开爱奇艺 →"
                }
                else -> {
                    tvSubtitle.text = "点击跳转抖音查看搜索结果"
                    btnOpen.text = "打开抖音 →"
                }
            }
            btnOpen.setOnClickListener { view -> VideoSearchHelper.openVideoSearch(view.context, keyword) }
        }
    }

    class NaviConfirmViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvNaviTitle)
        private val tvSubtitle: TextView = itemView.findViewById(R.id.tvNaviSubtitle)
        private val tvBatteryWarning: TextView = itemView.findViewById(R.id.tvBatteryWarning)
        private val btnCancel: MaterialButton = itemView.findViewById(R.id.btnCancel)
        private val btnStart: MaterialButton = itemView.findViewById(R.id.btnStartNavi)

        fun bind(messageId: String?, content: String?, canceled: Boolean, onCancel: Consumer<String?>?) {
            val data = parseNaviContent(content)
            if (data == null) {
                tvTitle.text = "导航信息异常"
                tvSubtitle.text = "请重新发起导航"
                tvBatteryWarning.visibility = View.GONE
                btnCancel.visibility = View.GONE
                btnStart.text = "无法开始"
                btnStart.isEnabled = false
                btnStart.setOnClickListener(null)
                btnCancel.setOnClickListener(null)
                return
            }

            btnStart.isEnabled = true
            btnStart.text = "开始导航 →"
            tvTitle.text = "🧭 导航到${data.dest}"
            tvSubtitle.text = "距离 ${data.dist} · 预计 ${data.eta}"

            if (canceled) {
                tvBatteryWarning.visibility = View.GONE
                btnCancel.visibility = View.GONE
                btnStart.text = "已取消"
                btnStart.isEnabled = false
                btnStart.setOnClickListener(null)
                btnCancel.setOnClickListener(null)
            } else if (data.battery < 10) {
                tvBatteryWarning.text = "⚠️ 当前电量仅${data.battery}%，续航${data.range}km，建议先充电再出发"
                tvBatteryWarning.visibility = View.VISIBLE
                btnCancel.visibility = View.VISIBLE
                btnStart.setOnClickListener { view -> NavigationHelper.startNavigation(view.context, data.dest, data.lat, data.lon) }
                btnCancel.setOnClickListener {
                    onCancel?.accept(messageId)
                    tvBatteryWarning.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    btnStart.text = "已取消"
                    btnStart.isEnabled = false
                    btnStart.setOnClickListener(null)
                    btnCancel.setOnClickListener(null)
                }
            } else {
                tvBatteryWarning.visibility = View.GONE
                btnCancel.visibility = View.GONE
                btnStart.setOnClickListener { view -> NavigationHelper.startNavigation(view.context, data.dest, data.lat, data.lon) }
                btnCancel.setOnClickListener(null)
            }
        }
    }

    data class NaviConfirmData(
        @JvmField val dest: String,
        @JvmField val dist: String,
        @JvmField val eta: String,
        @JvmField val lat: Double,
        @JvmField val lon: Double,
        @JvmField val battery: Int,
        @JvmField val range: Int,
    )

    companion object {
        private const val TYPE_USER_TEXT = 0
        private const val TYPE_ASSISTANT_TEXT = 1
        private const val TYPE_USER_IMAGE = 2
        private const val TYPE_ASSISTANT_IMAGE = 3
        private const val TYPE_FILE = 4
        private const val TYPE_TYPING = 5
        private const val TYPE_LOADING_MORE = 6
        private const val TYPE_TOOL_PLAN = 7
        private const val TYPE_VIDEO_SEARCH = 8
        private const val TYPE_NAVI_CONFIRM = 9

        @JvmStatic
        fun parseNaviContent(content: String?): NaviConfirmData? {
            if (content == null) return null
            val parts = content.split("|")
            if (parts.size < 7) return null
            return try {
                NaviConfirmData(parts[0], parts[1], parts[2], parts[3].toDouble(), parts[4].toDouble(), parts[5].toInt(), parts[6].toInt())
            } catch (e: NumberFormatException) {
                null
            }
        }
    }
}
