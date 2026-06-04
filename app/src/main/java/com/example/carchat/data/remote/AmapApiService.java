package com.example.carchat.data.remote;

import android.util.Log;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Singleton
public class AmapApiService {

    private static final String TAG = "AmapApiService";
    private static final String BASE_URL = "https://restapi.amap.com/v3/place/around";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();

    private final Gson gson = new Gson();

    @Inject
    public AmapApiService() {}

    /* 搜索附近地点，返回 name/distance/address/坐标，无结果返回 null */
    @Nullable
    public SearchResult searchNearby(double lng, double lat, String keyword, String apiKey) {
        String encodedKeyword;
        try {
            encodedKeyword = java.net.URLEncoder.encode(keyword, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            encodedKeyword = keyword;
        }
        String url = BASE_URL + "?key=" + apiKey
                + "&location=" + lng + "," + lat
                + "&keywords=" + encodedKeyword
                + "&radius=50000&coordsys=gps&sortrule=distance";

        Request request = new Request.Builder().url(url).get().build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) return null;
            String body = response.body().string();
            JsonObject root = gson.fromJson(body, JsonObject.class);
            if (root == null) return null;
            if (!"1".equals(getJsonString(root, "status"))) return null;
            JsonArray pois = root.getAsJsonArray("pois");
            if (pois == null || pois.size() == 0) return null;
            JsonObject poi = pois.get(0).getAsJsonObject();
            String name = getJsonString(poi, "name");
            String address = getJsonString(poi, "address");
            String distance = getJsonString(poi, "distance");
            String location = getJsonString(poi, "location");
            if (name == null || distance == null) return null;
            double stationLng = lng;
            double stationLat = lat;
            if (location != null && location.contains(",")) {
                String[] parts = location.split(",");
                try {
                    stationLng = Double.parseDouble(parts[0]);
                    stationLat = Double.parseDouble(parts[1]);
                } catch (NumberFormatException ignored) {}
            }
            int distMeters = 0;
            try { distMeters = Integer.parseInt(distance); } catch (NumberFormatException ignored) {}
            String distText = distMeters >= 1000
                    ? String.format("%.1fkm", distMeters / 1000.0)
                    : distMeters + "m";
            return new SearchResult(
                    name, address != null ? address : "", distText,
                    stationLng, stationLat);
        } catch (IOException e) {
            Log.e(TAG, "searchNearby error", e);
            return null;
        }
    }

    private static String getJsonString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return null;
        if (!obj.get(key).isJsonPrimitive()) return null;
        return obj.get(key).getAsString();
    }

    public static class SearchResult {
        public final String name, address, distance;
        public final double lng, lat;

        public SearchResult(String name, String address, String distance, double lng, double lat) {
            this.name = name;
            this.address = address;
            this.distance = distance;
            this.lng = lng;
            this.lat = lat;
        }
    }
}
