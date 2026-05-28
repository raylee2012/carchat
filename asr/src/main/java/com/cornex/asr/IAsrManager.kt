package com.cornex.asr

import android.content.Context
import com.cornex.asr.api.IAsr
import com.cornex.asr.api.IAsrResultListener
import com.cornex.asr.api.IInitResult
import com.cornex.asr.api.IPermissionListener
import com.cornex.asr.api.ITtsSynthesisListener

/**
 * ASR能力管理类
 * @author deng
 * @version 1.0.0
 * @since 2026/5/22
 */
@Suppress("unused")
class IAsrManager private constructor() {
    private val mAsr: IAsr = AsrImpl()

    fun init(appContext: Context, listener: IInitResult) {
        mAsr.init(appContext, listener)
    }

    fun permissionRequest(activityContext: Context, permissionList: MutableList<String?>?,
                          listener: IPermissionListener) {
        mAsr.permissionRequest(activityContext, permissionList, listener)
    }

    fun setOnAsrResultListener(listener: IAsrResultListener) {
        mAsr.setOnAsrResultListener(listener)
    }

    fun startRecord() {
        mAsr.startRecord()
    }

    fun stopRecord() {
        mAsr.stopRecord()
    }

    fun startPlayTts(ttsText: String) {
        mAsr.startPlay(ttsText)
    }

    fun stopPlayTts() {
        mAsr.stopPlay()
    }

    fun setOnTtsSynthesisListener(listener: ITtsSynthesisListener?) {
        mAsr.setOnTtsResultListener(listener)
    }

    fun dispose() {
        mAsr.dispose()
    }

    companion object {
        @JvmStatic
        val instance: IAsrManager by lazy {
            IAsrManager()
        }
    }
}
