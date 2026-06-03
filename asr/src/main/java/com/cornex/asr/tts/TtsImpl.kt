package com.cornex.asr.tts

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Message
import android.util.Log
import com.cornex.asr.api.ITts
import com.cornex.asr.api.ITtsSynthesisListener
import com.cornex.asr.api.SynthesisError
import com.cornex.asr.api.SynthesisResult
import com.cornex.asr.constants.AsrDef
import com.iflytek.sparkchain.core.tts.OnlineTTS
import com.iflytek.sparkchain.core.tts.TTS.TTSError
import com.iflytek.sparkchain.core.tts.TTS.TTSResult
import com.iflytek.sparkchain.core.tts.TTSCallbacks
import java.io.File
import java.util.Optional
import java.util.function.Consumer

/**
 * TTS合成并播报能力实现类
 * @author deng
 * @version 1.0.0
 * @since 2026/5/26
 */
class TtsImpl : ITts {
    private var mAudioTrack: AudioTrack? = null
    private var mIsPlaying = false
    private var mOnlineTTS: OnlineTTS? = null
    private var mTtsListener: ITtsSynthesisListener? = null
    private var mHandler: Handler? = null

    override fun initTts() {
        val folder = File(AsrDef.TTS_WORK_DIR)
        if (!folder.exists()) {
            val success = folder.mkdirs()
            if (!success) {
                Log.e(TAG, "tts create folder failed")
                return
            }
        }
        Log.d(TAG, "tts folder created, path: " + AsrDef.TTS_WORK_DIR)
        val dbThread = HandlerThread(TAG)
        dbThread.start()
        mHandler = object : Handler(dbThread.getLooper()) {
            override fun handleMessage(msg: Message) {
                super.handleMessage(msg)
                if (msg.what == AUDIO_PLAY_START) {
                    Log.d(TAG, "audio play start")
                    ensureAudioTrack()
                    mAudioTrack!!.play()
                } else if (msg.what == AUDIO_PLAY_WRITE) {
                    val bundle = msg.obj as Bundle
                    val audioData = bundle.getByteArray(AsrDef.AUDIO_DATA_KEY)
                    if (audioData != null && audioData.isNotEmpty()) {
                        mAudioTrack!!.write(audioData, 0, audioData.size)
                    }
                } else if (msg.what == AUDIO_PLAY_END) {
                    Log.d(TAG, "audio play end")
                    finishPlayback()
                }
            }
        }
    }

    private val mTTSCallback: TTSCallbacks = object : TTSCallbacks {
        override fun onResult(result: TTSResult, `object`: Any?) {
            val audio = result.data
            val audioLen = result.len
            val status = result.status
            Log.d(TAG, "tts onResult: status=" + result.status + " audioLen=" + audioLen)
            val bundle = Bundle()
            bundle.putByteArray(AsrDef.AUDIO_DATA_KEY, audio)
            val msg = mHandler!!.obtainMessage()
            msg.what = AUDIO_PLAY_WRITE
            msg.obj = bundle
            mHandler!!.sendMessage(msg)
            if (status == AsrDef.TTS_SYNTHESIS_STATUS_END) {
                Log.d(TAG, "tts synthesis completed")
                mHandler!!.sendEmptyMessage(AUDIO_PLAY_END)
            }
            Optional.ofNullable<ITtsSynthesisListener?>(mTtsListener)
                .ifPresent(Consumer { listener: ITtsSynthesisListener? ->
                    listener!!.onResult(
                        SynthesisResult(
                            result.seq, audio, audioLen,
                            status, result.engineType, result.ced, result.sid
                        )
                    )
                })
        }

        override fun onError(ttsError: TTSError, `object`: Any?) {
            val errCode = ttsError.code
            val errMsg = ttsError.errMsg
            val sid = ttsError.sid
            Log.e(TAG, "onError msg is $errMsg")
            if (mIsPlaying) {
                stopPlay()
            }
            Optional.ofNullable<ITtsSynthesisListener?>(mTtsListener)
                .ifPresent(Consumer { listener: ITtsSynthesisListener? ->
                    val error = SynthesisError(errMsg, errCode, sid, ttsError.engineType)
                    listener!!.onError(error)
                })
        }
    }

    override fun startPlay(ttsText: String) {
        if (mHandler == null) {
            Log.w(TAG, "tts init failed, please check")
            return
        }
        if (mIsPlaying) {
            Log.w(TAG, "tts is playing, please stop first")
            stopPlay()
        }
        mIsPlaying = true
        Log.d(TAG, "tts startPlay begin, text length: " + ttsText.length)
        mHandler!!.sendEmptyMessage(AUDIO_PLAY_START)
        if (mOnlineTTS == null) {
            mOnlineTTS = OnlineTTS(AsrDef.VCN)
            mOnlineTTS!!.speed(AsrDef.SPEED)
            mOnlineTTS!!.pitch(AsrDef.PITCH)
            mOnlineTTS!!.volume(AsrDef.VOLUME)
            // 合成音频的背景音 0:无背景音（默认值） 1:有背景音
            mOnlineTTS!!.bgs(0)
            mOnlineTTS!!.registerCallbacks(mTTSCallback)
            Log.d(TAG, "tts OnlineTTS created, vcn=" + AsrDef.VCN + " speed=" + AsrDef.SPEED)
        }
        val ret = mOnlineTTS!!.aRun(ttsText)
        Log.d(TAG, "tts aRun returned: " + ret)
        if (ret != 0) {
            mIsPlaying = false
            Log.e(TAG, "tts aRun failed, ret is : $ret")
            Optional.ofNullable<ITtsSynthesisListener?>(mTtsListener)
                .ifPresent(Consumer { listener: ITtsSynthesisListener? ->
                    val error = SynthesisError("tts aRun failed", ret, "", 0)
                    listener!!.onError(error)
                })
        }
    }

    override fun stopPlay() {
        if (!mIsPlaying) {
            Log.w(TAG, "tts is not playing, please start first")
            return
        }
        mHandler!!.removeCallbacksAndMessages(null)
        mHandler!!.sendEmptyMessage(AUDIO_PLAY_END)
    }

    override fun setOnTtsResultListener(listener: ITtsSynthesisListener?) {
        this.mTtsListener = listener
    }

    override fun dispose() {
        if (mHandler != null) {
            stopPlay()
            mHandler!!.looper.quitSafely()
            mHandler = null
            finishPlayback()
        }
    }

    private fun ensureAudioTrack() {
        if (mAudioTrack != null) return
        val minBufferSize = AudioTrack.getMinBufferSize(
            AsrDef.SAMPLE_RATE,
            AsrDef.CHANNEL_CONFIG,
            AsrDef.AUDIO_FORMAT
        )
        mAudioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AsrDef.AUDIO_FORMAT)
                    .setSampleRate(AsrDef.SAMPLE_RATE)
                    .setChannelMask(AsrDef.CHANNEL_CONFIG)
                    .build()
            )
            .setBufferSizeInBytes(minBufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        Log.d(TAG, "tts AudioTrack created, state=" + mAudioTrack!!.state)
    }

    private fun finishPlayback() {
        TtsResourceCleaner.finishPlayback(
            mOnlineTTS?.let { tts -> TtsResourceCleaner.Engine { tts.stop() } },
            mAudioTrack?.let { audioTrack ->
                object : TtsResourceCleaner.AudioOutput {
                    override fun stop() {
                        audioTrack.stop()
                    }

                    override fun flush() {
                        audioTrack.flush()
                    }

                    override fun release() {
                        audioTrack.release()
                    }
                }
            }
        )
        mOnlineTTS = null
        mAudioTrack = null
        mIsPlaying = false
    }

    companion object {
        private val TAG: String = TtsImpl::class.java.getSimpleName()
        private const val AUDIO_PLAY_START = 1
        private const val AUDIO_PLAY_WRITE = 2
        private const val AUDIO_PLAY_END = 3
    }
}
