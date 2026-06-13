package com.example.carchat.ui.settings;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.carchat.R;
import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.remote.ArkApiService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SettingsActivity extends AppCompatActivity {

    @Inject
    ArkApiService arkApiService;

    private EditText apiKeyInput;
    private TextView statusText;
    private MaterialButton btnSave;
    private MaterialButton btnClear;
        private EditText systemPromptInput;
        private TextView promptStatusText;
        private MaterialButton btnSavePrompt;
        private MaterialButton btnResetPrompt;
        private EditText amapKeyInput;
        private MaterialButton btnSaveAmapKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        apiKeyInput = findViewById(R.id.apiKeyInput);
        statusText = findViewById(R.id.statusText);
        btnSave = findViewById(R.id.btnSave);
        btnClear = findViewById(R.id.btnClear);
        systemPromptInput = findViewById(R.id.systemPromptInput);
        promptStatusText = findViewById(R.id.promptStatusText);
        btnSavePrompt = findViewById(R.id.btnSavePrompt);
        btnResetPrompt = findViewById(R.id.btnResetPrompt);
        amapKeyInput = findViewById(R.id.amapKeyInput);
        btnSaveAmapKey = findViewById(R.id.btnSaveAmapKey);

        String currentKey = ApiKeyManager.getApiKey(this);
        if (!currentKey.isEmpty()) {
            apiKeyInput.setText(currentKey);
            statusText.setText(getString(R.string.settings_key_status_set, maskKey(currentKey)));
            statusText.setTextColor(getColor(R.color.primary));
        } else {
            statusText.setText(getString(R.string.settings_key_status_unset));
            statusText.setTextColor(getColor(R.color.text_secondary));
        }

        // Load system prompt
        String currentPrompt = ApiKeyManager.getSystemPrompt(this);
        systemPromptInput.setText(currentPrompt);
        promptStatusText.setText(getString(R.string.settings_prompt_loaded));
        promptStatusText.setTextColor(getColor(R.color.text_secondary));

        // Tool transparency spinner
        Spinner spinner = findViewById(R.id.spinner_tool_transparency);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,
            getResources().getStringArray(R.array.tool_transparency_modes));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        String savedMode = ApiKeyManager.getToolTransparencyMode(this);
        spinner.setSelection(savedMode.equals("silent") ? 1 : savedMode.equals("visible") ? 2 : 0);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String mode = position == 0 ? "smart" : position == 1 ? "silent" : "visible";
                ApiKeyManager.setToolTransparencyMode(SettingsActivity.this, mode);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Reply style spinner
        Spinner replyStyleSpinner = findViewById(R.id.spinner_reply_style);
        ArrayAdapter<String> replyStyleAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,
            getResources().getStringArray(R.array.reply_styles));
        replyStyleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        replyStyleSpinner.setAdapter(replyStyleAdapter);

        String savedReplyStyle = ApiKeyManager.getReplyStyle(this);
        replyStyleSpinner.setSelection(ApiKeyManager.REPLY_STYLE_HUMOR.equals(savedReplyStyle) ? 1 : 0);

        replyStyleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String style = position == 1
                    ? ApiKeyManager.REPLY_STYLE_HUMOR
                    : ApiKeyManager.REPLY_STYLE_NORMAL;
                ApiKeyManager.setReplyStyle(SettingsActivity.this, style);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Reasoning display switch
        SwitchMaterial reasoningDisplaySwitch = findViewById(R.id.switch_reasoning_display);
        reasoningDisplaySwitch.setChecked(ApiKeyManager.isReasoningDisplayEnabled(this));
        reasoningDisplaySwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
            ApiKeyManager.setReasoningDisplayEnabled(SettingsActivity.this, isChecked));

        // 视频搜索平台选择
        Spinner spinnerVideoPlatform = findViewById(R.id.spinner_video_platform);
        ArrayAdapter<String> videoPlatformAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,
            getResources().getStringArray(R.array.video_search_platforms));
        videoPlatformAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerVideoPlatform.setAdapter(videoPlatformAdapter);

        String savedPlatform = ApiKeyManager.getVideoSearchPlatform(this);
        int platformIndex;
        switch (savedPlatform) {
            case ApiKeyManager.PLATFORM_BILIBILI:  platformIndex = 1; break;
            case ApiKeyManager.PLATFORM_IQIYI:     platformIndex = 2; break;
            default:                                platformIndex = 0; break;
        }
        spinnerVideoPlatform.setSelection(platformIndex);

        spinnerVideoPlatform.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String platform;
                switch (position) {
                    case 1:  platform = ApiKeyManager.PLATFORM_BILIBILI; break;
                    case 2:  platform = ApiKeyManager.PLATFORM_IQIYI;    break;
                    default: platform = ApiKeyManager.PLATFORM_DOUYIN;   break;
                }
                ApiKeyManager.setVideoSearchPlatform(SettingsActivity.this, platform);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // 高德 Key
        String currentAmapKey = ApiKeyManager.getAmapKey(this);
        if (!currentAmapKey.isEmpty()) amapKeyInput.setText(currentAmapKey);
        btnSaveAmapKey.setOnClickListener(v -> {
            String key = amapKeyInput.getText().toString().trim();
            if (key.isEmpty()) {
                amapKeyInput.setError("请输入高德 Key");
                return;
            }
            ApiKeyManager.saveAmapKey(this, key);
            Toast.makeText(this, "高德 Key 已保存", Toast.LENGTH_SHORT).show();
        });

        btnSave.setOnClickListener(v -> {
            String key = apiKeyInput.getText().toString().trim();
            if (key.isEmpty()) {
                apiKeyInput.setError(getString(R.string.settings_api_key_empty));
                return;
            }
            try {
                ApiKeyManager.saveApiKey(this, key);
                arkApiService.setApiKey(key);
                Toast.makeText(this, R.string.settings_key_saved, Toast.LENGTH_SHORT).show();
                finish();
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.settings_save_failed, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });

        btnClear.setOnClickListener(v -> {
            ApiKeyManager.saveApiKey(this, "");
            arkApiService.setApiKey("");
            apiKeyInput.setText("");
            statusText.setText(getString(R.string.settings_key_cleared));
            statusText.setTextColor(getColor(R.color.text_secondary));
        });

        btnSavePrompt.setOnClickListener(v -> {
            String prompt = systemPromptInput.getText().toString().trim();
            if (prompt.isEmpty()) {
                systemPromptInput.setError(getString(R.string.settings_prompt_empty));
                return;
            }
            try {
                ApiKeyManager.saveSystemPrompt(this, prompt);
                promptStatusText.setText(getString(R.string.settings_prompt_saved));
                promptStatusText.setTextColor(getColor(R.color.primary));
                Toast.makeText(this, R.string.settings_prompt_saved, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.settings_save_failed, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });

        btnResetPrompt.setOnClickListener(v -> {
            ApiKeyManager.resetSystemPrompt(this);
            String defaultPrompt = ApiKeyManager.getSystemPrompt(this);
            systemPromptInput.setText(defaultPrompt);
            promptStatusText.setText(getString(R.string.settings_prompt_reset));
            promptStatusText.setTextColor(getColor(R.color.text_secondary));
            Toast.makeText(this, R.string.settings_prompt_reset, Toast.LENGTH_SHORT).show();
        });
    }

    private String maskKey(String key) {
        if (key.length() <= 8) return "****";
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }
}
