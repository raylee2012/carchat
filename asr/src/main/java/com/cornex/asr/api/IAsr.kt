package com.cornex.asr.api

import android.content.Context

/**
 * ASR能力接口
 * @author deng
 * @version 1.0.0
 * @since 2026/5/22
 */
interface IAsr: ITts {
    /**
     * 初始化ASR能力
     * @param appContext 应用上下文
     * @param listener 初始化结果监听器
     */
    fun init(appContext: Context, listener: IInitResult)

    /**
     * 申请权限
     * @param activityContext 活动上下文
     * @param permissionList 权限列表
     * @param listener 权限申请结果监听器
     */
    fun permissionRequest(
        activityContext: Context, permissionList: MutableList<String?>?,
        listener: IPermissionListener
    )

    /**
     * 设置ASR结果监听器
     * @param listener ASR结果监听器
     */
    fun setOnAsrResultListener(listener: IAsrResultListener?)

    /**
     * 开始录音
     */
    fun startRecord()

    /**
     * 停止录音
     */
    fun stopRecord()

    /**
     * 释放资源
     */
    override fun dispose()
}
