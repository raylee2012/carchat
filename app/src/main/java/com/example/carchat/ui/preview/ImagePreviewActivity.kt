package com.example.carchat.ui.preview

import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.carchat.R
import com.github.chrisbanes.photoview.PhotoView
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ImagePreviewActivity : AppCompatActivity() {
    private lateinit var viewModel: ImagePreviewViewModel
    private lateinit var photoView: PhotoView
    private lateinit var loadingIndicator: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_preview)

        photoView = findViewById(R.id.photoView)
        loadingIndicator = findViewById(R.id.loadingIndicator)
        val btnClose = findViewById<ImageButton>(R.id.btnClose)

        setupImmersiveMode()

        viewModel = ViewModelProvider(this)[ImagePreviewViewModel::class.java]

        btnClose.setOnClickListener { finish() }
        photoView.setOnClickListener { finish() }

        val messageId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (messageId.isNullOrEmpty()) {
            Toast.makeText(this, R.string.image_read_failed, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        viewModel.loadMessage(messageId)

        viewModel.getImageUrl().observe(this) { url ->
            if (!url.isNullOrEmpty()) {
                Glide.with(this)
                    .load(url)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .into(photoView)
            }
        }

        viewModel.getLoading().observe(this) { loading ->
            loadingIndicator.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.getError().observe(this) { error ->
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun setupImmersiveMode() {
        window.setDecorFitsSystemWindows(false)
        val controller = window.insetsController
        if (controller != null) {
            controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            controller.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    companion object {
        const val EXTRA_MESSAGE_ID = "messageId"
    }
}
