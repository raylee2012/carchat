package com.example.carchat;

import android.app.Application;
import android.content.Intent;
import android.util.Log;

import com.cornex.asr.IAsrManager;
import com.cornex.asr.api.IInitResult;
import com.example.carchat.ui.floatpanel.WindowOverlayService;

import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class CarChatApp extends Application {
    private static final String TAG = CarChatApp.class.getSimpleName();
    @Override
    public void onCreate() {
        super.onCreate();
        startService(new Intent(this, WindowOverlayService.class));
        IAsrManager.getInstance().init(this, new IInitResult() {
            @Override
            public void onSuccess() {
                Log.i(TAG, "asr init success");
            }

            @Override
            public void onFail(String errorMsg) {
                Log.e(TAG, "asr init errorMsg = " + errorMsg);
            }
        });
    }
}
