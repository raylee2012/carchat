package com.example.carchat.ui.chat

import android.Manifest
import android.animation.ValueAnimator
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.TextUtils
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SimpleItemAnimator
import com.cornex.voicekit.VoiceKitManager
import com.cornex.voicekit.api.IPermissionListener
import com.cornex.voicekit.asr.IAsrResultListener
import com.cornex.voicekit.constants.VoiceKitDef
import com.cornex.voicekit.tts.ITtsSynthesisListener
import com.cornex.voicekit.tts.SynthesisError
import com.cornex.voicekit.tts.SynthesisResult
import com.example.carchat.R
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.databinding.FragmentChatBinding
import com.example.carchat.ui.MainActivity
import com.example.carchat.ui.common.AsrInputGate
import com.example.carchat.ui.common.FilePickerHelper
import com.example.carchat.ui.common.MarkdownRenderer
import com.example.carchat.ui.preview.ImagePreviewActivity
import com.example.carchat.ui.settings.SettingsActivity
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class ChatFragment : Fragment() {
    private var _binding: FragmentChatBinding? = null
    private val binding: FragmentChatBinding
        get() = _binding!!

    private lateinit var viewModel: ChatViewModel
    private lateinit var adapter: MessageAdapter
    private lateinit var markdownRenderer: MarkdownRenderer
    private lateinit var imagePickerLauncher: ActivityResultLauncher<String>
    private lateinit var filePickerLauncher: ActivityResultLauncher<Array<String>>
    private var previousMessageCount = 0
    private var isAtBottom = true
    private var isVoiceRecording = false
    private val asrInputGate = AsrInputGate()
    private var lastMessageContentType: String? = null

    @Inject
    lateinit var sessionRepository: SessionRepository

    @Inject
    lateinit var voiceKitManager: VoiceKitManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[ChatViewModel::class.java]
        markdownRenderer = MarkdownRenderer(requireContext())

        imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            handleFileResult(uri)
        }
        filePickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            handleFileResult(uri)
        }

        setupToolbar()
        observeTitle()
        setupRecyclerView()
        observeMessages()
        observeViewState()
        setupInput()
        setupVoice()
    }

    private fun setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_chat)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_new_session -> {
                    sessionRepository.createSession(getString(R.string.new_session)) { newId ->
                        viewModel.setCurrentSession(newId, getString(R.string.new_session))
                    }
                    true
                }
                R.id.action_car_panel -> {
                    (requireActivity() as? MainActivity)?.toggleCarPanel()
                    true
                }
                R.id.action_settings -> {
                    startActivity(Intent(requireContext(), SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun observeTitle() {
        viewModel.getCurrentSessionTitle().observe(viewLifecycleOwner) { title ->
            binding.toolbarTitle.text = if (!title.isNullOrEmpty()) {
                title
            } else {
                getString(R.string.chat_title)
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = MessageAdapter(ArrayList(), markdownRenderer)
        binding.messageList.layoutManager = LinearLayoutManager(requireContext())
        binding.messageList.adapter = adapter
        (binding.messageList.itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        binding.messageList.itemAnimator = null

        adapter.setOnImageClickListener { messageId, _ ->
            val intent = Intent(requireContext(), ImagePreviewActivity::class.java)
            intent.putExtra(ImagePreviewActivity.EXTRA_MESSAGE_ID, messageId)
            startActivity(intent)
            requireActivity().overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        binding.messageList.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return
                    if (layoutManager.findFirstVisibleItemPosition() <= 2) {
                        viewModel.loadMoreMessages()
                    }
                    val lastVisible = layoutManager.findLastCompletelyVisibleItemPosition()
                    val itemCount = adapter.itemCount
                    isAtBottom = lastVisible >= itemCount - 2
                }
            },
        )
    }

    private fun observeMessages() {
        viewModel.getMessages().observe(viewLifecycleOwner) { messages ->
            if (messages == null) return@observe
            val newCount = messages.size
            val diff = newCount - previousMessageCount
            when {
                newCount == 0 -> {
                    adapter.setMessageList(messages)
                    adapter.notifyDataSetChanged()
                    lastMessageContentType = null
                }
                diff > 0 && previousMessageCount > 0 &&
                    messages[0].createdAt < adapter.getOldestMessageTime() -> {
                    adapter.setMessageList(messages)
                    adapter.notifyItemRangeInserted(0, diff)
                    lastMessageContentType = messages[newCount - 1].contentType
                }
                diff == 1 -> {
                    adapter.setMessageList(messages)
                    adapter.notifyItemInserted(newCount - 1)
                    lastMessageContentType = messages[newCount - 1].contentType
                    if (isAtBottom) scrollToBottom()
                }
                newCount == previousMessageCount && newCount > 0 -> {
                    adapter.setMessageList(messages)
                    val newLastType = messages[newCount - 1].contentType
                    if (lastMessageContentType != null && lastMessageContentType != newLastType) {
                        adapter.notifyItemRemoved(newCount - 1)
                        adapter.notifyItemInserted(newCount - 1)
                    } else {
                        adapter.notifyItemChanged(newCount - 1)
                    }
                    lastMessageContentType = newLastType
                    if (isAtBottom) scrollToBottom()
                }
                else -> {
                    adapter.updateMessages(messages)
                    if (newCount > 0) {
                        lastMessageContentType = messages[newCount - 1].contentType
                        scrollToBottom()
                    }
                }
            }
            previousMessageCount = newCount
        }
    }

    private fun observeViewState() {
        viewModel.getLoadingMore().observe(viewLifecycleOwner) { loading ->
            adapter.setLoadingMore(loading == true)
        }
        viewModel.getIsLoading().observe(viewLifecycleOwner) { loading ->
            binding.btnSend.isEnabled = loading != true
        }
        viewModel.getError().observe(viewLifecycleOwner) { error ->
            if (error != null) {
                Snackbar.make(binding.root, error, Snackbar.LENGTH_LONG)
                    .setAction(R.string.retry) { resendLastMessage() }
                    .show()
            }
        }
    }

    private fun setupInput() {
        binding.btnSend.setOnClickListener { sendMessage() }
        binding.editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }
        binding.editText.setOnFocusChangeListener { _, hasFocus ->
            binding.editText.setBackgroundResource(
                if (hasFocus) R.drawable.bg_input_focused else R.drawable.bg_input,
            )
        }

        binding.btnImage.setOnClickListener { imagePickerLauncher.launch("image/*") }
        binding.btnFile.setOnClickListener {
            filePickerLauncher.launch(arrayOf("text/plain", "application/pdf"))
        }
    }

    private fun setupVoice() {
        viewModel.getLastAssistantText().observe(viewLifecycleOwner) { text ->
            Log.d(TAG, "getLastAssistantText fired: " + if (text == null) "null" else "length=${text.length}")
            if (!TextUtils.isEmpty(text)) {
                voiceKitManager.tts().startPlay(text.orEmpty())
            }
        }

        voiceKitManager.asr().setOnAsrResultListener(createAsrResultListener())
        voiceKitManager.tts().setOnTtsResultListener(
            object : ITtsSynthesisListener {
                override fun onResult(result: SynthesisResult) = Unit

                override fun onError(error: SynthesisError) {
                    Log.e(TAG, "TTS error: code=${error.code} msg=${error.errMsg}")
                    requireActivity().runOnUiThread {
                        Snackbar.make(
                            binding.root,
                            "语音播报失败: ${error.errMsg}",
                            Snackbar.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
        )

        binding.btnRecord.setOnClickListener {
            if (isVoiceRecording) {
                stopVoiceRecording()
            } else if (
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                startVoiceRecording()
            } else {
                voiceKitManager.permissionRequest(
                    requireActivity(),
                    mutableListOf(Manifest.permission.RECORD_AUDIO),
                    object : IPermissionListener {
                        override fun hasPermission(granted: MutableList<String?>?, all: Boolean) {
                            startVoiceRecording()
                        }

                        override fun noPermission(denied: MutableList<String?>?, quick: Boolean) = Unit
                    },
                )
            }
        }
    }

    private fun startVoiceRecording() {
        isVoiceRecording = true
        asrInputGate.startSession()
        startPulseAnimation(binding.btnRecord)
        voiceKitManager.asr().startRecord()
    }

    private fun stopVoiceRecording() {
        isVoiceRecording = false
        stopPulseAnimation(binding.btnRecord)
        binding.btnRecord.setBackgroundResource(R.drawable.bg_send_circle)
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

    private fun handleFileResult(uri: Uri?) {
        if (uri == null) return
        var mimeType = requireContext().contentResolver.getType(uri)
        if (mimeType == null) mimeType = ""

        if (mimeType.startsWith("image/")) {
            val base64 = readImageAsBase64(uri)
            if (base64 != null) {
                val dataUrl = "data:image/jpeg;base64,$base64"
                viewModel.sendImage(dataUrl)
            } else {
                Snackbar.make(binding.root, R.string.image_read_failed, Snackbar.LENGTH_SHORT).show()
            }
        } else if (FilePickerHelper.isTextFile(mimeType) || FilePickerHelper.isPdfFile(mimeType)) {
            val content = FilePickerHelper.readTextContent(requireContext(), uri)
            if (!content.isNullOrEmpty()) {
                val fileName = getFileName(uri)
                viewModel.sendText(getString(R.string.file_content_format, fileName, content))
            } else {
                Snackbar.make(binding.root, R.string.file_read_failed, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun readImageAsBase64(uri: Uri): String? {
        return try {
            var inputStream = requireContext().contentResolver.openInputStream(uri) ?: return null
            val opts = BitmapFactory.Options()
            opts.inJustDecodeBounds = true
            BitmapFactory.decodeStream(inputStream, null, opts)
            inputStream.close()

            val maxDim = maxOf(opts.outWidth, opts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1080) {
                sampleSize *= 2
            }

            opts.inJustDecodeBounds = false
            opts.inSampleSize = sampleSize
            inputStream = requireContext().contentResolver.openInputStream(uri) ?: return null
            val bitmap = BitmapFactory.decodeStream(inputStream, null, opts)
            inputStream.close()
            if (bitmap == null) return null

            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos)
            val bytes = baos.toByteArray()
            bitmap.recycle()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    private fun getFileName(uri: Uri): String? {
        var name: String? = null
        val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
        if (cursor != null) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) {
                cursor.moveToFirst()
                name = cursor.getString(index)
            }
            cursor.close()
        }
        return name ?: uri.lastPathSegment
    }

    private fun scrollToBottom() {
        val lastPosition = adapter.itemCount - 1
        if (lastPosition >= 0) {
            binding.messageList.scrollToPosition(lastPosition)
        }
    }

    private fun sendMessage() {
        val text = binding.editText.text.toString().trim()
        if (text.isEmpty()) return

        if (!ApiKeyManager.hasApiKey(requireContext())) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.api_key_not_set_title)
                .setMessage(R.string.api_key_not_set_message)
                .setPositiveButton(R.string.go_to_settings) { _, _ ->
                    startActivity(Intent(requireContext(), SettingsActivity::class.java))
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
            return
        }

        if (viewModel.getCurrentSessionId().value == null) {
            viewModel.setCurrentSession(UUID.randomUUID().toString(), getString(R.string.new_session))
        }

        viewModel.sendText(text)
        if (isVoiceRecording) {
            stopVoiceRecording()
        }
        asrInputGate.cancelSession()
        binding.editText.setText("")
    }

    private fun resendLastMessage() {
        viewModel.clearError()
        viewModel.retryLastMessage()
    }

    override fun onResume() {
        super.onResume()
        voiceKitManager.asr().setOnAsrResultListener(createAsrResultListener())
    }

    private fun createAsrResultListener(): IAsrResultListener =
        object : IAsrResultListener {
            override fun onFail(errorMsg: String?) {
                requireActivity().runOnUiThread {
                    isVoiceRecording = false
                    asrInputGate.cancelSession()
                    stopPulseAnimation(binding.btnRecord)
                    binding.btnRecord.setBackgroundResource(R.drawable.bg_send_circle)
                }
            }

            override fun onStart() {
                requireActivity().runOnUiThread {
                    binding.btnRecord.setBackgroundResource(R.drawable.bg_disable_circle)
                }
            }

            override fun onResult(@VoiceKitDef.AsrResultStatus status: Int, result: String?) {
                requireActivity().runOnUiThread {
                    val acceptedResult = asrInputGate.acceptResult(result) ?: return@runOnUiThread
                    binding.editText.setText(acceptedResult)
                }
            }

            override fun onFinish() {
                requireActivity().runOnUiThread {
                    isVoiceRecording = false
                    asrInputGate.cancelSession()
                    stopPulseAnimation(binding.btnRecord)
                    binding.btnRecord.setBackgroundResource(R.drawable.bg_send_circle)
                }
            }
        }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "ChatFragment"
    }
}
