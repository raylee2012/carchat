package com.example.carchat.ui.floatpanel;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class WindowOverlayService extends Service {

    @Inject
    WindowOverlayManager manager;

    @Inject
    ChatOverlayManager chatOverlayManager;

    @Override
    public void onCreate() {
        super.onCreate();
        manager.init(this);
        chatOverlayManager.init();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        manager.release();
        chatOverlayManager.release();
    }
}
