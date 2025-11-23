package com.example.sossenderosmdroid;

import android.location.Location;
import android.location.LocationListener;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

public class GPSReceiver implements LocationListener {
    private static final String TAG = "GPSReceiver";
    private MainActivity mainActivity;
    private double latitude = 0;
    private double longitude = 0;

    public GPSReceiver(MainActivity activity) {
        this.mainActivity = activity;
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (location != null) {
            latitude = location.getLatitude();
            longitude = location.getLongitude();
            if (mainActivity != null) {
                mainActivity.onLocationReceived(location, latitude, longitude);
                Toast.makeText(mainActivity.getApplicationContext(), "READY TO SEND!!!", Toast.LENGTH_LONG).show();
            }
        } else {
            if (mainActivity != null) {
                Toast.makeText(mainActivity.getApplicationContext(), "NOT READY YET...", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        if (mainActivity != null) {
            Toast.makeText(mainActivity.getApplicationContext(), "GPS Enabled!", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        if (mainActivity != null) {
            Toast.makeText(mainActivity.getApplicationContext(), "Please enable GPS!", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    @Deprecated
    public void onStatusChanged(String provider, int status, Bundle extras) {}
}
