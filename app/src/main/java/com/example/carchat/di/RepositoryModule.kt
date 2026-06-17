package com.example.carchat.di

import android.content.Context
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.local.dao.MessageDao
import com.example.carchat.data.local.dao.SessionDao
import com.example.carchat.data.remote.ArkApiService
import com.example.carchat.data.repository.ChatRepository
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.domain.usecase.DeleteSessionUseCase
import com.example.carchat.domain.usecase.DeleteSessionUseCaseImpl
import com.example.carchat.domain.usecase.GetSessionsUseCase
import com.example.carchat.domain.usecase.GetSessionsUseCaseImpl
import com.example.carchat.domain.usecase.SendMessageUseCase
import com.example.carchat.domain.usecase.SendMessageUseCaseImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun provideArkApiService(@ApplicationContext context: Context): ArkApiService =
        ArkApiService(ApiKeyManager.getApiKey(context))

    @Provides
    @Singleton
    fun provideChatRepository(
        @ApplicationContext context: Context,
        messageDao: MessageDao,
        sessionDao: SessionDao,
        arkApiService: ArkApiService,
    ): ChatRepository = ChatRepository(context, messageDao, sessionDao, arkApiService)

    @Provides
    @Singleton
    fun provideSessionRepository(sessionDao: SessionDao): SessionRepository =
        SessionRepository(sessionDao)

    @Provides
    @Singleton
    fun provideSendMessageUseCase(repository: ChatRepository): SendMessageUseCase =
        SendMessageUseCaseImpl(repository)

    @Provides
    @Singleton
    fun provideGetSessionsUseCase(repository: SessionRepository): GetSessionsUseCase =
        GetSessionsUseCaseImpl(repository)

    @Provides
    @Singleton
    fun provideDeleteSessionUseCase(repository: SessionRepository): DeleteSessionUseCase =
        DeleteSessionUseCaseImpl(repository)
}
