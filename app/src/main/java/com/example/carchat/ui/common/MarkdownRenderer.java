package com.example.carchat.ui.common;

import android.content.Context;
import android.widget.TextView;

import io.noties.markwon.Markwon;

public class MarkdownRenderer {
    private final Markwon markwon;

    public MarkdownRenderer(Context context) {
        this.markwon = Markwon.create(context);
    }

    public void render(TextView textView, String markdown) {
        if (markdown == null) {
            textView.setText("");
            return;
        }
        markwon.setMarkdown(textView, markdown);
    }
}
