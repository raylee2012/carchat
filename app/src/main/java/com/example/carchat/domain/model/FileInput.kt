package com.example.carchat.domain.model

import android.net.Uri

sealed class FileInput(
    open val uri: Uri,
    open val mimeType: String,
) {
    data class ImageFile(
        override val uri: Uri,
        val base64: String,
    ) : FileInput(uri, "image/*")

    data class TxtFile(
        override val uri: Uri,
        val text: String,
    ) : FileInput(uri, "text/plain")

    data class PdfFile(
        override val uri: Uri,
        val text: String,
    ) : FileInput(uri, "application/pdf")
}
