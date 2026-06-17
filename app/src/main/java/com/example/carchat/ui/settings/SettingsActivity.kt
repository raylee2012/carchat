package com.example.carchat.ui.settings

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.example.carchat.R
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.remote.ArkApiService
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SettingsActivity : AppCompatActivity() {

    @Inject
    lateinit var arkApiService: ArkApiService

    private lateinit var apiKeyInput: EditText
    private lateinit var statusText: TextView
    private lateinit var btnSave: MaterialButton
    private lateinit var btnClear: MaterialButton
    private lateinit var systemPromptInput: EditText
    private lateinit var promptStatusText: TextView
    private lateinit var btnSavePrompt: MaterialButton
    private lateinit var btnResetPrompt: MaterialButton
    private lateinit var amapKeyInput: EditText
    private lateinit var btnSaveAmapKey: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_settings)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        toolbar.setNavigationOnClickListener { finish() }

        bindViews()
        setupApiKey()
        setupSystemPrompt()
        setupToolTransparencySpinner()
        setupReplyStyleSpinner()
        setupReasoningDisplaySwitch()
        setupVideoPlatformSpinner()
        setupAmapKey()
        setupApiKeyButtons()
        setupPromptButtons()
    }

    private fun bindViews() {
        apiKeyInput = findViewById(R.id.apiKeyInput)
        statusText = findViewById(R.id.statusText)
        btnSave = findViewById(R.id.btnSave)
        btnClear = findViewById(R.id.btnClear)
        systemPromptInput = findViewById(R.id.systemPromptInput)
        promptStatusText = findViewById(R.id.promptStatusText)
        btnSavePrompt = findViewById(R.id.btnSavePrompt)
        btnResetPrompt = findViewById(R.id.btnResetPrompt)
        amapKeyInput = findViewById(R.id.amapKeyInput)
        btnSaveAmapKey = findViewById(R.id.btnSaveAmapKey)
    }

    private fun setupApiKey() {
        val currentKey = ApiKeyManager.getApiKey(this)
        if (currentKey.isNotEmpty()) {
            apiKeyInput.setText(currentKey)
            statusText.text = getString(R.string.settings_key_status_set, maskKey(currentKey))
            statusText.setTextColor(getColor(R.color.primary))
        } else {
            statusText.text = getString(R.string.settings_key_status_unset)
            statusText.setTextColor(getColor(R.color.text_secondary))
        }
    }

    private fun setupSystemPrompt() {
        val currentPrompt = ApiKeyManager.getSystemPrompt(this)
        systemPromptInput.setText(currentPrompt)
        promptStatusText.text = getString(R.string.settings_prompt_loaded)
        promptStatusText.setTextColor(getColor(R.color.text_secondary))
    }

    private fun setupToolTransparencySpinner() {
        val spinner = findViewById<Spinner>(R.id.spinner_tool_transparency)
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            resources.getStringArray(R.array.tool_transparency_modes),
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        val savedMode = ApiKeyManager.getToolTransparencyMode(this)
        spinner.setSelection(
            when (savedMode) {
                "silent" -> 1
                "visible" -> 2
                else -> 0
            },
        )

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val mode = when (position) {
                    1 -> "silent"
                    2 -> "visible"
                    else -> "smart"
                }
                ApiKeyManager.setToolTransparencyMode(this@SettingsActivity, mode)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupReplyStyleSpinner() {
        val replyStyleSpinner = findViewById<Spinner>(R.id.spinner_reply_style)
        val replyStyleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            resources.getStringArray(R.array.reply_styles),
        )
        replyStyleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        replyStyleSpinner.adapter = replyStyleAdapter

        val savedReplyStyle = ApiKeyManager.getReplyStyle(this)
        replyStyleSpinner.setSelection(if (ApiKeyManager.REPLY_STYLE_HUMOR == savedReplyStyle) 1 else 0)

        replyStyleSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val style = if (position == 1) {
                    ApiKeyManager.REPLY_STYLE_HUMOR
                } else {
                    ApiKeyManager.REPLY_STYLE_NORMAL
                }
                ApiKeyManager.setReplyStyle(this@SettingsActivity, style)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupReasoningDisplaySwitch() {
        val reasoningDisplaySwitch = findViewById<SwitchMaterial>(R.id.switch_reasoning_display)
        reasoningDisplaySwitch.isChecked = ApiKeyManager.isReasoningDisplayEnabled(this)
        reasoningDisplaySwitch.setOnCheckedChangeListener { _, isChecked ->
            ApiKeyManager.setReasoningDisplayEnabled(this@SettingsActivity, isChecked)
        }
    }

    private fun setupVideoPlatformSpinner() {
        val spinnerVideoPlatform = findViewById<Spinner>(R.id.spinner_video_platform)
        val videoPlatformAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            resources.getStringArray(R.array.video_search_platforms),
        )
        videoPlatformAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerVideoPlatform.adapter = videoPlatformAdapter

        val savedPlatform = ApiKeyManager.getVideoSearchPlatform(this)
        val platformIndex = when (savedPlatform) {
            ApiKeyManager.PLATFORM_BILIBILI -> 1
            ApiKeyManager.PLATFORM_IQIYI -> 2
            else -> 0
        }
        spinnerVideoPlatform.setSelection(platformIndex)

        spinnerVideoPlatform.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val platform = when (position) {
                    1 -> ApiKeyManager.PLATFORM_BILIBILI
                    2 -> ApiKeyManager.PLATFORM_IQIYI
                    else -> ApiKeyManager.PLATFORM_DOUYIN
                }
                ApiKeyManager.setVideoSearchPlatform(this@SettingsActivity, platform)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupAmapKey() {
        val currentAmapKey = ApiKeyManager.getAmapKey(this)
        if (currentAmapKey.isNotEmpty()) amapKeyInput.setText(currentAmapKey)
        btnSaveAmapKey.setOnClickListener {
            val key = amapKeyInput.text.toString().trim()
            if (key.isEmpty()) {
                amapKeyInput.error = "????? Key"
                return@setOnClickListener
            }
            ApiKeyManager.saveAmapKey(this, key)
            Toast.makeText(this, "?? Key ???", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupApiKeyButtons() {
        btnSave.setOnClickListener {
            val key = apiKeyInput.text.toString().trim()
            if (key.isEmpty()) {
                apiKeyInput.error = getString(R.string.settings_api_key_empty)
                return@setOnClickListener
            }
            try {
                ApiKeyManager.saveApiKey(this, key)
                arkApiService.setApiKey(key)
                Toast.makeText(this, R.string.settings_key_saved, Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.settings_save_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }

        btnClear.setOnClickListener {
            ApiKeyManager.saveApiKey(this, "")
            arkApiService.setApiKey("")
            apiKeyInput.setText("")
            statusText.text = getString(R.string.settings_key_cleared)
            statusText.setTextColor(getColor(R.color.text_secondary))
        }
    }

    private fun setupPromptButtons() {
        btnSavePrompt.setOnClickListener {
            val prompt = systemPromptInput.text.toString().trim()
            if (prompt.isEmpty()) {
                systemPromptInput.error = getString(R.string.settings_prompt_empty)
                return@setOnClickListener
            }
            try {
                ApiKeyManager.saveSystemPrompt(this, prompt)
                promptStatusText.text = getString(R.string.settings_prompt_saved)
                promptStatusText.setTextColor(getColor(R.color.primary))
                Toast.makeText(this, R.string.settings_prompt_saved, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, getString(R.string.settings_save_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }

        btnResetPrompt.setOnClickListener {
            ApiKeyManager.resetSystemPrompt(this)
            val defaultPrompt = ApiKeyManager.getSystemPrompt(this)
            systemPromptInput.setText(defaultPrompt)
            promptStatusText.text = getString(R.string.settings_prompt_reset)
            promptStatusText.setTextColor(getColor(R.color.text_secondary))
            Toast.makeText(this, R.string.settings_prompt_reset, Toast.LENGTH_SHORT).show()
        }
    }

    private fun maskKey(key: String): String =
        if (key.length <= 8) "****" else key.substring(0, 4) + "****" + key.substring(key.length - 4)
}
