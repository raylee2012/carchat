package com.example.carchat.di;

import android.content.Context;

import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.data.repository.SessionRepository;
import com.example.carchat.domain.usecase.DeleteSessionUseCase;
import com.example.carchat.domain.usecase.DeleteSessionUseCaseImpl;
import com.example.carchat.domain.usecase.GetSessionsUseCase;
import com.example.carchat.domain.usecase.GetSessionsUseCaseImpl;
import com.example.carchat.domain.usecase.SendMessageUseCase;
import com.example.carchat.domain.usecase.SendMessageUseCaseImpl;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class RepositoryModule {

    @Provides
    @Singleton
    public ArkApiService provideArkApiService(@ApplicationContext Context context) {
        String apiKey = ApiKeyManager.getApiKey(context);
        ArkApiService service = new ArkApiService(apiKey);
        return service;
    }

    @Provides
    @Singleton
    public ChatRepository provideChatRepository(@ApplicationContext Context context,
                                                 MessageDao messageDao,
                                                 SessionDao sessionDao,
                                                 ArkApiService arkApiService) {
        return new ChatRepository(context, messageDao, sessionDao, arkApiService);
    }

    @Provides
    @Singleton
    public SessionRepository provideSessionRepository(SessionDao sessionDao) {
        return new SessionRepository(sessionDao);
    }

    @Provides
    @Singleton
    public SendMessageUseCase provideSendMessageUseCase(ChatRepository repository) {
        return new SendMessageUseCaseImpl(repository);
    }

    @Provides
    @Singleton
    public GetSessionsUseCase provideGetSessionsUseCase(SessionRepository repository) {
        return new GetSessionsUseCaseImpl(repository);
    }

    @Provides
    @Singleton
    public DeleteSessionUseCase provideDeleteSessionUseCase(SessionRepository repository) {
        return new DeleteSessionUseCaseImpl(repository);
    }
}
