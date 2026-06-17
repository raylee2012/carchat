package com.example.carchat.ui.floatpanel

import android.Manifest
import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Rect
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.cornex.voicekit.VoiceKitManager
import com.cornex.voicekit.asr.IAsrResultListener
import com.cornex.voicekit.constants.VoiceKitDef
import com.example.carchat.R
import com.example.carchat.domain.model.Message
import com.example.carchat.ui.chat.MessageAdapter
import com.example.carchat.ui.common.AsrInputGate
import com.example.carchat.ui.common.MarkdownRenderer
import kotlin.math.max

class ChatCardView(context: Context) : LinearLayout(ContextThemeWrapper(context, R.style.Theme_CarChat)) {
    private var windowManager: WindowManager? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var onCloseListener: OnCloseListener? = null

    private lateinit var viewModel: FloatingChatViewModel
    private lateinit var adapter: MessageAdapter
    private lateinit var markdownRenderer: MarkdownRenderer

    private lateinit var messageList: RecyclerView
    private lateinit var editText: EditText
    private lateinit var btnVoice: ImageView
    private lateinit var btnSend: ImageView
    private lateinit var btnClose: ImageButton
    private lateinit var cardHeader: View

    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var initialX = 0f
    private var initialY = 0f

    private var messagesObserver: Observer<List<Message>>? = null
    private var loadingObserver: Observer<Boolean>? = null
    private var asrListener: IAsrResultListener? = null
    private var isVoiceRecording = false
    private val asrInputGate = AsrInputGate()
    private var scrollToBottomPending = false

    private lateinit var voiceKitManager: VoiceKitManager

    fun interface OnCloseListener {
        fun onClose()
    }

    fun init(
        vm: FloatingChatViewModel,
        wm: WindowManager,
        params: WindowManager.LayoutParams,
        voiceKitManager: VoiceKitManager,
    ) {
        viewModel = vm
        windowManager = wm
        overlayLayoutParams = params
        this.voiceKitManager = voiceKitManager

        LayoutInflater.from(context).inflate(R.layout.view_chat_card, this, true)

        markdownRenderer = MarkdownRenderer(context)

        messageList = findViewById(R.id.messageList)
        editText = findViewById(R.id.editText)
        btnVoice = findViewById(R.id.btnVoice)
        btnSend = findViewById(R.id.btnSend)
        btnClose = findViewById(R.id.btnClose)
        cardHeader = findViewById(R.id.cardHeader)

        adapter = MessageAdapter(ArrayList(), markdownRenderer)
        messageList.layoutManager = LinearLayoutManager(context)
        messageList.adapter = adapter
        (messageList.itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false

        messagesObserver = Observer { messages -> updateMessages(messages) }
        viewModel.getMessages().observeForever(messagesObserver!!)

        loadingObserver = Observer { loading ->
            btnSend.isEnabled = loading != true
        }
        viewModel.getIsLoading().observeForever(loadingObserver!!)

        btnSend.setOnClickListener { sendMessage() }
        btnClose.setOnClickListener {
            onCloseListener?.onClose()
        }

        btnVoice.setOnClickListener {
            if (isVoiceRecording) {
                stopVoiceRecording()
            } else if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                startVoiceRecording()
            } else {
                editText.hint = "请先到主界面授权麦克风权限"
            }
        }

        asrListener = object : IAsrResultListener {
            override fun onFail(errorMsg: String?) {
                stopVoiceRecording()
                asrInputGate.cancelSession()
            }

            override fun onStart() {
                btnVoice.post { btnVoice.setBackgroundResource(R.drawable.bg_disable_circle) }
            }

            override fun onResult(@VoiceKitDef.AsrResultStatus status: Int, result: String?) {
                editText.post {
                    val acceptedResult = asrInputGate.acceptResult(result) ?: return@post
                    editText.setText(acceptedResult)
                }
            }

            override fun onFinish() {
                btnVoice.post {
                    isVoiceRecording = false
                    asrInputGate.cancelSession()
                    stopPulseAnimation(btnVoice)
                    btnVoice.setBackgroundResource(R.drawable.bg_send_circle)
                }
            }
        }

        setupDrag()
    }

    private fun setupDrag() {
        cardHeader.setOnTouchListener { _, event ->
            val params = overlayLayoutParams ?: return@setOnTouchListener false
            val manager = windowManager ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (isTouchOnView(event, btnClose)) return@setOnTouchListener false
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    initialX = params.x.toFloat()
                    initialY = params.y.toFloat()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    params.x = (initialX + dx).toInt()
                    params.y = (initialY + dy).toInt()
                    manager.updateViewLayout(this, params)
                    true
                }

                else -> false
            }
        }
    }

    private fun isTouchOnView(event: MotionEvent, view: View): Boolean {
        val rect = Rect()
        view.getHitRect(rect)
        return rect.contains(event.x.toInt(), event.y.toInt())
    }

    fun setOnCloseListener(listener: OnCloseListener?) {
        onCloseListener = listener
    }

    fun setMaxContentHeight(maxPx: Int) {
        // No longer needed; RecyclerView now uses 0dp + layout_weight=1 to fill space.
        // Height is capped by the WindowManager.LayoutParams.
    }

    override fun getLayoutParams(): WindowManager.LayoutParams? = overlayLayoutParams

    private fun sendMessage() {
        val text = editText.text.toString().trim()
        if (text.isEmpty()) return
        viewModel.sendText(text)
        if (isVoiceRecording) {
            stopVoiceRecording()
        }
        asrInputGate.cancelSession()
        editText.setText("")
    }

    private fun startVoiceRecording() {
        isVoiceRecording = true
        asrInputGate.startSession()
        startPulseAnimation(btnVoice)
        voiceKitManager.asr().startRecord()
    }

    private fun stopVoiceRecording() {
        isVoiceRecording = false
        stopPulseAnimation(btnVoice)
        btnVoice.setBackgroundResource(R.drawable.bg_send_circle)
        voiceKitManager.asr().stopRecord()
    }

    private fun startPulseAnimation(view: View) {
        val anim = ValueAnimator.ofFloat(1f, 0.4f)
        anim.duration = 600
        anim.repeatCount = ValueAnimator.INFINITE
        anim.repeatMode = ValueAnimator.REVERSE
        anim.addUpdateListener { animator -> view.alpha = animator.animatedValue as Float }
        view.setTag(R.id.btnSend, anim)
        anim.start()
    }

    private fun stopPulseAnimation(view: View) {
        val anim = view.getTag(R.id.btnSend) as? ValueAnimator
        if (anim != null) {
            anim.cancel()
            view.setTag(R.id.btnSend, null)
        }
        view.alpha = 1f
    }

    fun show() {
        visibility = VISIBLE
        voiceKitManager.asr().setOnAsrResultListener(asrListener)
        if (messagesObserver == null) {
            messagesObserver = Observer { messages -> updateMessages(messages) }
            viewModel.getMessages().observeForever(messagesObserver!!)
        }
        if (loadingObserver == null) {
            loadingObserver = Observer { loading ->
                btnSend.isEnabled = loading != true
            }
            viewModel.getIsLoading().observeForever(loadingObserver!!)
        }
    }

    private fun updateMessages(messages: List<Message>?) {
        if (messages == null) return
        adapter.updateMessages(messages)
        scrollMessagesToBottom()
    }

    private fun scrollMessagesToBottom() {
        if (messageList.adapter == null || adapter.itemCount == 0) return
        if (scrollToBottomPending) return
        scrollToBottomPending = true
        messageList.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                scrollToBottomPending = false
                if (!messageList.viewTreeObserver.isAlive) return true
                messageList.viewTreeObserver.removeOnPreDrawListener(this)
                val delta = calculateScrollToBottomDelta(
                    messageList.computeVerticalScrollRange(),
                    messageList.computeVerticalScrollExtent(),
                    messageList.computeVerticalScrollOffset(),
                )
                if (delta > 0) {
                    messageList.scrollBy(0, delta)
                }
                return true
            }
        })
    }

    fun hide() {
        visibility = GONE
    }

    fun release() {
        voiceKitManager.asr().stopRecord()
        voiceKitManager.tts().stopPlay()

        val currentMessagesObserver = messagesObserver
        if (currentMessagesObserver != null) {
            viewModel.getMessages().removeObserver(currentMessagesObserver)
            messagesObserver = null
        }
        val currentLoadingObserver = loadingObserver
        if (currentLoadingObserver != null) {
            viewModel.getIsLoading().removeObserver(currentLoadingObserver)
            loadingObserver = null
        }
    }

    companion object {
        @JvmStatic
        fun calculateScrollToBottomDelta(scrollRange: Int, scrollExtent: Int, scrollOffset: Int): Int {
            val remaining = scrollRange - scrollExtent - scrollOffset
            return max(0, remaining)
        }
    }
}
