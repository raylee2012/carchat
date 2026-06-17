package com.example.carchat.data.repository

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import com.example.carchat.R
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.local.ReplyStylePromptBuilder
import com.example.carchat.data.local.dao.MessageDao
import com.example.carchat.data.local.dao.SessionDao
import com.example.carchat.data.local.entity.MessageEntity
import com.example.carchat.data.local.entity.SessionEntity
import com.example.carchat.data.remote.ArkApiService
import com.example.carchat.data.remote.dto.ChatRequest
import com.example.carchat.data.remote.dto.ChatResponse
import com.example.carchat.domain.model.Message
import com.example.carchat.domain.usecase.SendMessageUseCase
import com.google.gson.Gson
import java.util.Collections
import java.util.concurrent.Executors
import java.util.function.Consumer

open class ChatRepository(
    context: Context,
    private val messageDao: MessageDao,
    private val sessionDao: SessionDao,
    private val apiService: ArkApiService,
) {
    private val context: Context = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    open fun getMessages(sessionId: String): LiveData<List<Message>> =
        MediatorLiveData<List<Message>>().apply {
            val source = messageDao.getMessagesBySessionId(sessionId)
            addSource(source) { entities ->
                value = entities.map { entity -> entity.toDomainMessage() }
            }
        }

    open fun loadMessages(
        sessionId: String,
        page: Int,
        pageSize: Int,
        callback: MessageListCallback,
    ) {
        executor.execute {
            val offset = page * pageSize
            val entities = messageDao.getMessagesBySessionIdPaged(sessionId, pageSize, offset)
            Collections.reverse(entities)
            val list = entities.map { entity -> entity.toDomainMessage() }
            val totalCount = messageDao.getMessageCountSync(sessionId)
            val hasMore = totalCount > offset + entities.size
            mainHandler.post { callback.onLoaded(list, hasMore) }
        }
    }

    open fun sendMessage(
        sessionId: String,
        previousResponseId: String?,
        userText: String,
        contentType: String,
        webSearch: Boolean,
        callback: SendMessageUseCase.SendCallback,
    ) {
        executor.execute {
            if (sessionDao.getSessionByIdSync(sessionId) == null) {
                val sessionEntity = SessionEntity(truncateTitle(userText))
                sessionEntity.id = sessionId
                sessionDao.insertSession(sessionEntity)
            }

            val contentToSave = if (contentType == "image") userText else safeContent(userText)
            val userMessage = MessageEntity(sessionId, "user", contentType, contentToSave, null)
            messageDao.insertMessage(userMessage)

            val session = sessionDao.getSessionByIdSync(sessionId)
            if (session != null) {
                val title = session.title
                if (title.isNullOrEmpty() || context.getString(R.string.new_session) == title) {
                    session.title = truncateTitle(userText)
                    session.updatedAt = System.currentTimeMillis()
                    sessionDao.updateSession(session)
                }
            }

            val inputList = ArrayList<Map<String, Any>>()
            val systemPrompt = ApiKeyManager.getSystemPrompt(context)
            if (previousResponseId == null && systemPrompt.isNotEmpty()) {
                inputList.add(hashMapOf("role" to "system", "content" to systemPrompt))
            }

            val userItem = HashMap<String, Any>()
            userItem["role"] = "user"
            if (contentType == "image") {
                val imagePart = hashMapOf<String, Any>(
                    "type" to "input_image",
                    "image_url" to contentToSave,
                )
                userItem["content"] = arrayListOf(imagePart)
            } else {
                userItem["content"] = contentToSave
            }
            inputList.add(userItem)

            val request = ChatRequest(
                ArkApiService.MODEL_ID,
                ReplyStylePromptBuilder.buildInstruction(ApiKeyManager.getReplyStyle(context)),
                inputList,
                previousResponseId,
                null,
                webSearch,
                true,
                ApiKeyManager.isReasoningDisplayEnabled(context),
            )

            val assistantMessage = MessageEntity(sessionId, "assistant", "text", "", null)
            messageDao.insertMessage(assistantMessage)

            val fullContent = StringBuilder()
            apiService.streamChat(
                request,
                object : ArkApiService.StreamCallback {
                    override fun onStreamContent(delta: String) {
                        fullContent.append(delta)
                        mainHandler.post { callback.onStreamContent(delta) }
                    }

                    override fun onReasoningContent(delta: String) {
                        mainHandler.post { callback.onReasoningContent(delta) }
                    }

                    override fun onToolCalls(toolCalls: List<ChatResponse.ToolCall>) {
                        Log.d(TAG, "onToolCalls: $toolCalls")
                    }

                    override fun onComplete() {
                        val updated = MessageEntity()
                        updated.id = assistantMessage.id
                        updated.sessionId = sessionId
                        updated.role = "assistant"
                        updated.contentType = "text"
                        updated.content = safeContent(fullContent.toString())
                        updated.fileUrl = null
                        updated.createdAt = assistantMessage.createdAt
                        messageDao.insertMessage(updated)

                        val domainMessage = Message(
                            assistantMessage.id,
                            sessionId,
                            "assistant",
                            "text",
                            fullContent.toString(),
                            null,
                            assistantMessage.createdAt,
                        )
                        mainHandler.post { callback.onComplete(domainMessage) }
                    }

                    override fun onResponseId(responseId: String) {
                        Log.d(TAG, "sendMessage onResponseId session=$sessionId respId=$responseId")
                        sessionDao.updateLastResponseId(sessionId, responseId)
                    }

                    override fun onError(error: String) {
                        mainHandler.post { callback.onError(error) }
                    }
                },
            )
        }
    }

    open fun saveMessageSync(domainMessage: Message) {
        executor.execute {
            val entity = MessageEntity()
            entity.id = domainMessage.id
            entity.sessionId = domainMessage.sessionId
            entity.role = domainMessage.role
            entity.contentType = domainMessage.contentType
            entity.content = safeContent(domainMessage.content)
            entity.fileUrl = domainMessage.fileUrl
            entity.createdAt = domainMessage.createdAt
            entity.toolCallId = domainMessage.toolCallId
            if (!domainMessage.toolCalls.isNullOrEmpty()) {
                entity.toolCallsJson = Gson().toJson(domainMessage.toolCalls)
            }
            entity.mode = domainMessage.mode
            entity.originalUserText = domainMessage.originalUserText
            messageDao.insertMessage(entity)
        }
    }

    open fun getMessageById(messageId: String, callback: SingleMessageCallback) {
        executor.execute {
            val entity = messageDao.getMessageByIdSync(messageId)
            if (entity != null) {
                val message = entity.toDomainMessage()
                mainHandler.post { callback.onLoaded(message) }
            } else {
                mainHandler.post { callback.onError("消息未找到") }
            }
        }
    }

    open fun updateSessionTitle(sessionId: String, userText: String) {
        executor.execute {
            val session = sessionDao.getSessionByIdSync(sessionId)
            if (session != null) {
                val title = session.title
                if (title.isNullOrEmpty() || context.getString(R.string.new_session) == title) {
                    sessionDao.updateSessionTitleDirect(
                        sessionId,
                        truncateTitle(userText),
                        System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    open fun saveSessionLastResponseId(sessionId: String, responseId: String) {
        executor.execute { sessionDao.updateLastResponseId(sessionId, responseId) }
    }

    open fun getSessionLastResponseId(sessionId: String, callback: Consumer<String?>) {
        executor.execute {
            val lastId = sessionDao.getLastResponseId(sessionId)
            mainHandler.post { callback.accept(lastId) }
        }
    }

    private fun MessageEntity.toDomainMessage(): Message =
        Message(id, sessionId, role, contentType, content, fileUrl, createdAt)

    private fun safeContent(text: String?): String {
        if (text == null) return ""
        val maxLen = 1_048_576
        return if (text.length > maxLen) text.substring(0, maxLen) else text
    }

    private fun truncateTitle(text: String?): String {
        if (text == null) return context.getString(R.string.new_session)
        return if (text.length > 20) text.substring(0, 20) + "..." else text
    }

    fun interface MessageListCallback {
        fun onLoaded(messages: List<Message>, hasMore: Boolean)
    }

    interface SingleMessageCallback {
        fun onLoaded(message: Message)
        fun onError(error: String)
    }

    companion object {
        private const val TAG = "ChatRepository"
    }
}
