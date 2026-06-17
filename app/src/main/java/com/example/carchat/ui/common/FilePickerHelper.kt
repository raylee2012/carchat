package com.example.carchat.ui.common

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader

object FilePickerHelper {
    @JvmStatic
    fun readTextContent(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                val builder = StringBuilder()
                var line = reader.readLine()
                while (line != null) {
                    builder.append(line).append("\n")
                    line = reader.readLine()
                }
                builder.toString().trim()
            }
        } catch (e: Exception) {
            null
        }
    }

    @JvmStatic
    fun isTextFile(mimeType: String?): Boolean = mimeType == "text/plain"

    @JvmStatic
    fun isPdfFile(mimeType: String?): Boolean = mimeType == "application/pdf"

    @JvmStatic
    fun isImageFile(mimeType: String?): Boolean = mimeType?.startsWith("image/") == true
}
