package com.example.carchat.ui.preview;

import android.os.Bundle;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.carchat.R;
import com.github.chrisbanes.photoview.PhotoView;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ImagePreviewActivity extends AppCompatActivity {

    public static final String EXTRA_MESSAGE_ID = "messageId";

    private ImagePreviewViewModel viewModel;
    private PhotoView photoView;
    private ProgressBar loadingIndicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_preview);

        photoView = findViewById(R.id.photoView);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        ImageButton btnClose = findViewById(R.id.btnClose);

        setupImmersiveMode();

        viewModel = new ViewModelProvider(this).get(ImagePreviewViewModel.class);

        btnClose.setOnClickListener(v -> finish());
        photoView.setOnClickListener(v -> finish());

        String messageId = getIntent().getStringExtra(EXTRA_MESSAGE_ID);
        if (messageId == null || messageId.isEmpty()) {
            Toast.makeText(this, R.string.image_read_failed, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        viewModel.loadMessage(messageId);

        viewModel.getImageUrl().observe(this, url -> {
            if (url != null && !url.isEmpty()) {
                Glide.with(this)
                    .load(url)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .into(photoView);
            }
        });

        viewModel.getLoading().observe(this, loading -> {
            loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        });

        viewModel.getError().observe(this, err -> {
            if (err != null) {
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void setupImmersiveMode() {
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller != null) {
            controller.hide(android.view.WindowInsets.Type.statusBars()
                | android.view.WindowInsets.Type.navigationBars());
            controller.setSystemBarsBehavior(
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
