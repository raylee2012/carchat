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

        String currentKey = ApiKeyManager.getApiKey(this);
        if (!currentKey.isEmpty()) {
            apiKeyInput.setText(currentKey);
            statusText.setText("当前密钥已设置（" + maskKey(currentKey) + "）");
            statusText.setTextColor(getColor(R.color.primary));
        } else {
            statusText.setText("尚未设置 API Key");
            statusText.setTextColor(getColor(R.color.text_secondary));
        }

        // Load system prompt
        String currentPrompt = ApiKeyManager.getSystemPrompt(this);
        systemPromptInput.setText(currentPrompt);
        promptStatusText.setText("提示词已加载");
        promptStatusText.setTextColor(getColor(R.color.text_secondary));

        // Tool transparency spinner
        Spinner spinner = findViewById(R.id.spinner_tool_transparency);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item,
            new String[]{"智能判断", "始终静默", "始终显式"});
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

        btnSave.setOnClickListener(v -> {
            String key = apiKeyInput.getText().toString().trim();
            if (key.isEmpty()) {
                apiKeyInput.setError("请输入 API Key");
                return;
            }
            try {
                ApiKeyManager.saveApiKey(this, key);
                arkApiService.setApiKey(key);
                Toast.makeText(this, "密钥保存成功", Toast.LENGTH_SHORT).show();
                finish();
            } catch (Exception e) {
                Toast.makeText(this, "保存失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnClear.setOnClickListener(v -> {
            ApiKeyManager.saveApiKey(this, "");
            arkApiService.setApiKey("");
            apiKeyInput.setText("");
            statusText.setText("密钥已清除");
            statusText.setTextColor(getColor(R.color.text_secondary));
        });

        btnSavePrompt.setOnClickListener(v -> {
            String prompt = systemPromptInput.getText().toString().trim();
            if (prompt.isEmpty()) {
                systemPromptInput.setError("提示词不能为空");
                return;
            }
            try {
                ApiKeyManager.saveSystemPrompt(this, prompt);
                promptStatusText.setText("提示词保存成功");
                promptStatusText.setTextColor(getColor(R.color.primary));
                Toast.makeText(this, "提示词保存成功", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "保存失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnResetPrompt.setOnClickListener(v -> {
            ApiKeyManager.resetSystemPrompt(this);
            String defaultPrompt = ApiKeyManager.getSystemPrompt(this);
            systemPromptInput.setText(defaultPrompt);
            promptStatusText.setText("已恢复默认提示词");
            promptStatusText.setTextColor(getColor(R.color.text_secondary));
            Toast.makeText(this, "已恢复默认提示词", Toast.LENGTH_SHORT).show();
        });
    }

    private String maskKey(String key) {
        if (key.length() <= 8) return "****";
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }
}
