package com.example.carchat.ui.common;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public class NavigationHelper {

    private static final String AMAP_PACKAGE = "com.autonavi.minimap";
    private static final String AMAP_URI = "amapuri://route/plan?dlat=%s&dlon=%s&dname=%s&dev=0&t=0";
    private static final String AMAP_WEB = "https://uri.amap.com/navigation?to=%s,%s,%s";

    public static void startNavigation(Context context, String destination, double lat, double lon) {
        Intent appIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildAmapAppUri(destination, lat, lon)));
        appIntent.setPackage(AMAP_PACKAGE);
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(appIntent);
            Toast.makeText(context, "\u6b63\u5728\u8df3\u8f6c\u9ad8\u5fb7\u5bfc\u822a", Toast.LENGTH_SHORT).show();
            return;
        } catch (Exception ignored) {
            // Fall back to the web URL only when the native AMap intent cannot be started.
        }

        Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildAmapWebUri(destination, lat, lon)));
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(webIntent);
            Toast.makeText(context, "\u672a\u5b89\u88c5\u9ad8\u5fb7\u5730\u56fe\uff0c\u5df2\u6253\u5f00\u7f51\u9875\u7248", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(context, "\u5bfc\u822a\u542f\u52a8\u5931\u8d25", Toast.LENGTH_SHORT).show();
        }
    }

    static String buildAmapAppUri(String destination, double lat, double lon) {
        return String.format(AMAP_URI,
            String.valueOf(lat),
            String.valueOf(lon),
            encode(destination));
    }

    static String buildAmapWebUri(String destination, double lat, double lon) {
        return String.format(AMAP_WEB,
            String.valueOf(lon),
            String.valueOf(lat),
            encode(destination));
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value != null ? value : "", "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }
}