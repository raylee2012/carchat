package com.example.carchat

import android.app.Application
import android.content.Intent
import android.util.Log
import com.cornex.voicekit.VoiceKitManager
import com.cornex.voicekit.api.IInitResult
import com.example.carchat.ui.floatpanel.WindowOverlayService
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CarChatApp : Application() {
    @Inject
    lateinit var voiceKitManager: VoiceKitManager

    override fun onCreate() {
        super.onCreate()
        startService(Intent(this, WindowOverlayService::class.java))
        voiceKitManager.init(
            this,
            object : IInitResult {
                override fun onSuccess() {
                    Log.i(TAG, "asr init success")
                }

                override fun onFail(errorMsg: String?) {
                    Log.e(TAG, "asr init errorMsg = $errorMsg")
                }
            },
        )
    }

    companion object {
        private val TAG = CarChatApp::class.java.simpleName
    }
}
