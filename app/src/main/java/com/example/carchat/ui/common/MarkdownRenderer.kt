package com.example.carchat.ui.common

import android.content.Context
import android.widget.TextView
import io.noties.markwon.Markwon

class MarkdownRenderer(context: Context) {
    private val markwon: Markwon = Markwon.create(context)

    fun render(textView: TextView, markdown: String?) {
        if (markdown == null) {
            textView.text = ""
            return
        }
        markwon.setMarkdown(textView, markdown)
    }
}
