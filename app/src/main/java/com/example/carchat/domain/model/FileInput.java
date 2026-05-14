package com.example.carchat.domain.model;

import android.net.Uri;

public abstract class FileInput {
    private final Uri uri;
    private final String mimeType;

    public FileInput(Uri uri, String mimeType) {
        this.uri = uri;
        this.mimeType = mimeType;
    }

    public Uri getUri() { return uri; }
    public String getMimeType() { return mimeType; }

    public static class ImageFile extends FileInput {
        private final String base64;

        public ImageFile(Uri uri, String base64) {
            super(uri, "image/*");
            this.base64 = base64;
        }

        public String getBase64() { return base64; }
    }

    public static class TxtFile extends FileInput {
        private final String text;

        public TxtFile(Uri uri, String text) {
            super(uri, "text/plain");
            this.text = text;
        }

        public String getText() { return text; }
    }

    public static class PdfFile extends FileInput {
        private final String text;

        public PdfFile(Uri uri, String text) {
            super(uri, "application/pdf");
            this.text = text;
        }

        public String getText() { return text; }
    }
}
