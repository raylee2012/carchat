package com.example.carchat.ui.preview;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.domain.model.Message;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ImagePreviewViewModel extends ViewModel {

    private final ChatRepository chatRepository;
    private final MutableLiveData<String> imageUrl = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(true);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public ImagePreviewViewModel(ChatRepository chatRepository) {
        this.chatRepository = chatRepository;
    }

    public void loadMessage(String messageId) {
        loading.setValue(true);
        chatRepository.getMessageById(messageId, new ChatRepository.SingleMessageCallback() {
            @Override
            public void onLoaded(Message message) {
                if ("image".equals(message.getContentType())) {
                    imageUrl.setValue(message.getContent());
                } else {
                    error.setValue("消息不是图片类型");
                }
                loading.setValue(false);
            }

            @Override
            public void onError(String err) {
                error.setValue(err);
                loading.setValue(false);
            }
        });
    }

    public LiveData<String> getImageUrl() { return imageUrl; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<String> getError() { return error; }
}
