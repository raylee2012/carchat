package com.example.carchat;

import android.app.Application;
import android.content.Intent;

import com.example.carchat.ui.floatpanel.WindowOverlayService;

import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class CarChatApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        startService(new Intent(this, WindowOverlayService.class));
    }
}
