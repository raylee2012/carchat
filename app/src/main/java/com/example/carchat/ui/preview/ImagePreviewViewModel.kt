package com.example.carchat.ui.preview

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.carchat.data.repository.ChatRepository
import com.example.carchat.domain.model.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ImagePreviewViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
) : ViewModel() {
    private val imageUrl = MutableLiveData<String>()
    private val loading = MutableLiveData(true)
    private val error = MutableLiveData<String>()

    fun loadMessage(messageId: String) {
        loading.value = true
        chatRepository.getMessageById(
            messageId,
            object : ChatRepository.SingleMessageCallback {
                override fun onLoaded(message: Message) {
                    if (message.contentType == "image") {
                        imageUrl.value = message.content
                    } else {
                        error.value = "消息不是图片类型"
                    }
                    loading.value = false
                }

                override fun onError(error: String) {
                    this@ImagePreviewViewModel.error.value = error
                    loading.value = false
                }
            },
        )
    }

    fun getImageUrl(): LiveData<String> = imageUrl

    fun getLoading(): LiveData<Boolean> = loading

    fun getError(): LiveData<String> = error
}
