package com.example.carchat.ui.settings;

import android.os.Bundle;
import android.widget.EditText;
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

        String currentKey = ApiKeyManager.getApiKey(this);
        if (!currentKey.isEmpty()) {
            apiKeyInput.setText(currentKey);
            statusText.setText("当前密钥已设置（" + maskKey(currentKey) + "）");
            statusText.setTextColor(getColor(R.color.primary));
        } else {
            statusText.setText("尚未设置 API Key");
            statusText.setTextColor(getColor(R.color.text_secondary));
        }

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
    }

    private String maskKey(String key) {
        if (key.length() <= 8) return "****";
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }
}
