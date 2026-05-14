package com.example.carchat.ui.common;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class FilePickerHelper {

    public static String readTextContent(Context context, Uri uri) {
        try (InputStream is = context.getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isTextFile(String mimeType) {
        return "text/plain".equals(mimeType);
    }

    public static boolean isPdfFile(String mimeType) {
        return "application/pdf".equals(mimeType);
    }

    public static boolean isImageFile(String mimeType) {
        return mimeType != null && mimeType.startsWith("image/");
    }
}
