package com.example.carchat.di;

import android.content.Context;

import com.example.carchat.data.local.AppDatabase;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.dao.SessionDao;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public AppDatabase provideAppDatabase(@ApplicationContext Context context) {
        return AppDatabase.getInstance(context);
    }

    @Provides
    public SessionDao provideSessionDao(AppDatabase database) {
        return database.sessionDao();
    }

    @Provides
    public MessageDao provideMessageDao(AppDatabase database) {
        return database.messageDao();
    }
}
