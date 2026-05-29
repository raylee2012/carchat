package com.cornex.asr

import android.app.Activity
import android.content.Context
import android.util.Log
import com.cornex.asr.api.IAsr
import com.cornex.asr.api.IAsrResultListener
import com.cornex.asr.api.IInitResult
import com.cornex.asr.api.IPermissionListener
import com.cornex.asr.api.ITtsSynthesisListener
import com.cornex.asr.constants.AsrDef
import com.cornex.asr.tts.TtsImpl
import com.cornex.asr.util.AudioRecorderManager
import com.hjq.permissions.OnPermission
import com.hjq.permissions.XXPermissions
import com.iflytek.sparkchain.core.LogLvl
import com.iflytek.sparkchain.core.SparkChain
import com.iflytek.sparkchain.core.SparkChainConfig
import com.iflytek.sparkchain.core.asr.ASR
import com.iflytek.sparkchain.core.asr.ASR.ASRError
import com.iflytek.sparkchain.core.asr.ASR.ASRResult
import com.iflytek.sparkchain.core.asr.AsrCallbacks
import java.util.Optional
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.Consumer

/**
 * ASR能力实现类
 * @author deng
 * @version 1.0.0
 * @since 2026/5/22
 */
class AsrImpl : IAsr, AudioRecorderManager.AudioDataCallback {
    private val mSparkChainConfig: SparkChainConfig = SparkChainConfig.builder()
    private val mTts = TtsImpl()
    private val mIsRecordWrite = AtomicBoolean(false)
    private var mContext: Context? = null
    private var mAsrResultListener: IAsrResultListener? = null
    private var mAudioRecorderManager: AudioRecorderManager? = null
    private var mAsr: ASR? = null
    private var mRecordCount = 0

    override fun init(appContext: Context, listener: IInitResult) {
        this.mContext = appContext
        mSparkChainConfig.appID(AsrDef.APP_ID)
            .apiKey(AsrDef.APP_KEY)
            .apiSecret(AsrDef.APP_SECRET)
            .logLevel(LogLvl.VERBOSE.value)
            .logPath(AsrDef.SPARK_LOG_PATH)
        val ret = SparkChain.getInst().init(appContext, mSparkChainConfig)
        if (ret == 0) {
            initTts()
            listener.onSuccess()
        } else {
            listener.onFail(AsrDef.INIT_FAIL_MSG + ret)
        }
    }

    override fun permissionRequest(
        activityContext: Context, permissionList: MutableList<String?>?,
        listener: IPermissionListener
    ) {
        if (activityContext !is Activity) {
            Log.e(TAG, "please ensure activityContext is Activity")
            return
        }
        XXPermissions.with(activityContext).permission(permissionList)
            .request(object : OnPermission {
                override fun hasPermission(granted: MutableList<String?>, all: Boolean) {
                    if (HashSet(granted).containsAll(AsrDef.LOG_PERMISSION_LIST)) {
                        Log.i(TAG, "write and read log permission granted")
                    }
                    listener.hasPermission(granted, all)
                }

                override fun noPermission(denied: MutableList<String?>, quick: Boolean) {
                    if (quick) {
                        Log.e(
                            TAG,
                            "your request has been permanently rejected. please manually grant the permission"
                        )
                        XXPermissions.startPermissionActivity(activityContext, denied)
                    }
                    listener.noPermission(denied, quick)
                }
            })
    }

    override fun setOnAsrResultListener(listener: IAsrResultListener?) {
        this.mAsrResultListener = listener
    }

    private val mAsrCallbacks: AsrCallbacks = object : AsrCallbacks {
        override fun onResult(asrResult: ASRResult, `object`: Any?) {
            val status = asrResult.status
            Log.i(TAG, "asr result statue is " + asrResult.status)
            val result = asrResult.bestMatchText
            Optional.ofNullable<IAsrResultListener?>(mAsrResultListener).ifPresent(
                Consumer { listener: IAsrResultListener? -> listener!!.onResult(status, result) })
            if (status == AsrDef.FINAL_PART) {
                Log.i(TAG, "asr result is final part")
                Optional.ofNullable<IAsrResultListener?>(mAsrResultListener)
                    .ifPresent(Consumer { obj: IAsrResultListener? -> obj!!.onFinish() })
                stopRecord()
            }
        }

        override fun onError(asrError: ASRError, `object`: Any?) {
            val code = asrError.code
            val msg = asrError.errMsg
            Optional.ofNullable<IAsrResultListener?>(mAsrResultListener).ifPresent(
                Consumer { listener: IAsrResultListener? -> listener!!.onFail("error code is $code and error msg is $msg") })
            stopRecord()
        }

        override fun onBeginOfSpeech() {
        }

        override fun onEndOfSpeech() {
        }
    }

    override fun startRecord() {
        if (mContext == null || !XXPermissions.hasPermission(mContext, AsrDef.RECORD_PERMISSION)) {
            Log.w(TAG, "please ensure app has record permission or init success")
            return
        }
        mTts.stopPlay()
        if (mAsr == null) {
            mAsr = ASR()
            mAsr!!.language(AsrDef.LANGUAGE_ZH_CN)
            // 应用领域,iat:日常用语
            mAsr!!.domain(AsrDef.APPLICATION_FIELD)
            // 方言，mandarin:普通话
            mAsr!!.accent(AsrDef.DIALECT_MANDARIN)
            // 返回子句结果对应的起始和结束的端点帧偏移值。
            mAsr!!.vinfo(true)
            // 开启结果动态纠正
            mAsr!!.dwa(AsrDef.DYNAMIC_CORRECTION)
            mAsr!!.registerCallbacks(mAsrCallbacks)
        }
        CompletableFuture.supplyAsync {
            Log.d(TAG, "start asr engine")
            mAsr!!.start((++mRecordCount).toString())
        }.thenAccept { ret ->
            Log.d(TAG, "start asr engine build complete")
            if (ret != RECORD_SUCCESS) {
                Log.w(TAG, "record start fail: error code is $ret")
                Optional.ofNullable(mAsrResultListener).ifPresent(
                    Consumer { listener -> listener.onFail("record start fail: error code is $ret") })
                return@thenAccept
            }
            mIsRecordWrite.set(true)
            if (mAudioRecorderManager == null) {
                mAudioRecorderManager = AudioRecorderManager.getInstance()
            }
            mAudioRecorderManager!!.startRecord()
            mAudioRecorderManager!!.registerCallBack(this)
            Optional.ofNullable<IAsrResultListener?>(mAsrResultListener)
                .ifPresent(Consumer { obj: IAsrResultListener? -> obj!!.onStart() })
        }
    }

    override fun stopRecord() {
        if (mAsr == null) {
            Log.w(TAG, "asr is null, please start record first")
            return
        }
        mIsRecordWrite.set(false)
        if (mAudioRecorderManager != null) {
            mAudioRecorderManager!!.stopRecord()
            mAudioRecorderManager = null
        }
        mAsr!!.stop(false)
        mAsr = null
        Log.i(TAG, "asr stop success")
    }

    override fun onAudioData(data: ByteArray?, size: Int) {
        if (mIsRecordWrite.get()) {
            val ret = mAsr!!.write(data)
            if (ret != 0) {
                mIsRecordWrite.set(false)
            }
        }
    }

    override fun onAudioVolume(db: Double, volume: Int) {
    }

    override fun initTts() {
        mTts.initTts()
    }

    override fun startPlay(ttsText: String) {
        mTts.startPlay(ttsText)
    }

    override fun stopPlay() {
        mTts.stopPlay()
    }

    override fun setOnTtsResultListener(listener: ITtsSynthesisListener?) {
        mTts.setOnTtsResultListener(listener)
    }

    override fun dispose() {
        SparkChain.getInst().unInit()
        mAsr = null
        mTts.dispose()
    }

    companion object {
        private val TAG: String = AsrImpl::class.java.getSimpleName()
        private const val RECORD_SUCCESS = 0
    }
}
