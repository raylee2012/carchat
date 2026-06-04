package com.example.carchat.data.local;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class LocationProvider {

    private static final int LOCATION_TIMEOUT_SECONDS = 5;
    /* 默认坐标：武汉（GPS 不可用时兜底） */
    private static final double DEFAULT_LNG = 114.264573;
    private static final double DEFAULT_LAT = 30.405298;

    private final Context context;

    @Inject
    public LocationProvider(@ApplicationContext Context context) {
        this.context = context;
    }

    /* 获取当前位置，先查缓存，缓存为空则主动请求新鲜定位（5秒超时），全部失败返回默认坐标 */
    public double[] getLastLocation() {
        if (!isPermissionGranted()) return new double[]{DEFAULT_LNG, DEFAULT_LAT};
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return new double[]{DEFAULT_LNG, DEFAULT_LAT};

        /* 先尝试缓存的最近定位（快速路径） */
        Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        if (loc != null) return new double[]{loc.getLongitude(), loc.getLatitude()};

        /* 缓存为空，主动请求新鲜定位 */
        loc = requestFreshLocation(lm, LocationManager.GPS_PROVIDER);
        if (loc == null) loc = requestFreshLocation(lm, LocationManager.NETWORK_PROVIDER);
        if (loc == null) return new double[]{DEFAULT_LNG, DEFAULT_LAT};
        return new double[]{loc.getLongitude(), loc.getLatitude()};
    }

    /* 主动请求一次定位更新，超时返回 null */
    @Nullable
    private Location requestFreshLocation(LocationManager lm, String provider) {
        if (!lm.isProviderEnabled(provider)) return null;
        final Location[] result = {null};
        final CountDownLatch latch = new CountDownLatch(1);

        LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location loc) { result[0] = loc; latch.countDown(); }
            @Override public void onStatusChanged(String p, int s, Bundle e) {}
            @Override public void onProviderEnabled(String p) {}
            @Override public void onProviderDisabled(String p) { latch.countDown(); }
        };

        try {
            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper());
            latch.await(LOCATION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            return null;
        } finally {
            lm.removeUpdates(listener);
        }
        return result[0];
    }

    /* 检查位置权限是否已授予 */
    public boolean isPermissionGranted() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }
}
