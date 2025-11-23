package com.example.sossenderosmdroid;

import android.Manifest;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "SOSSender";
    private static final int PERMISSION_LOCATION = 1001;
    private static final int PERMISSION_SMS = 1002;
    private static final String PREFS_NAME = "SOSSenderPrefs";
    private static final String KEY_RECIPIENT = "recipient_number";
    private static final String KEY_SIM_SLOT = "sim_slot";
    private static final long MIN_TIME_UPDATE = 1000;
    private static final float MIN_DISTANCE = 5.0f;

    private LocationManager locationManager;
    private GPSReceiver gpsReceiver;
    private Location lastKnownLocation;
    private double latitude = 0;
    private double longitude = 0;

    private TextView latitudeText, longitudeText, accuracyText, providerText, timestampText;
    private View sosButton, settingsButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initializeViews();
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        gpsReceiver = new GPSReceiver(this);
        setupClickListeners();
        requestPermissionsIfNeeded();
    }

    private void initializeViews() {
        latitudeText = findViewById(R.id.latitudeText);
        longitudeText = findViewById(R.id.longitudeText);
        accuracyText = findViewById(R.id.accuracyText);
        providerText = findViewById(R.id.providerText);
        timestampText = findViewById(R.id.timestampText);
        sosButton = findViewById(R.id.sosButton);
        settingsButton = findViewById(R.id.settingsButton);
    }

    private void setupClickListeners() {
        sosButton.setOnClickListener(v -> {
            if (checkSmsPermission()) sendSOSMessage();
            else requestSmsPermission();
        });
        settingsButton.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }

    private void requestPermissionsIfNeeded() {
        if (checkLocationPermission()) startLocationUpdates();
        else requestLocationPermission();
    }

    private boolean checkLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.permission_required)
                    .setMessage(R.string.permission_location_rationale)
                    .setPositiveButton(R.string.grant_permission, (d, w) -> ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSION_LOCATION))
                    .setNegativeButton(R.string.cancel, null).show();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSION_LOCATION);
        }
    }

    private boolean checkSmsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestSmsPermission() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.SEND_SMS)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.permission_required)
                    .setMessage(R.string.permission_sms_rationale)
                    .setPositiveButton(R.string.grant_permission, (d, w) -> ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.SEND_SMS}, PERMISSION_SMS))
                    .setNegativeButton(R.string.cancel, null).show();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, PERMISSION_SMS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, R.string.permission_denied_location, Toast.LENGTH_LONG).show();
                showPermissionDeniedDialog(Manifest.permission.ACCESS_FINE_LOCATION);
            }
        } else if (requestCode == PERMISSION_SMS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                sendSOSMessage();
            } else {
                Toast.makeText(this, R.string.permission_denied_sms, Toast.LENGTH_LONG).show();
                showPermissionDeniedDialog(Manifest.permission.SEND_SMS);
            }
        }
    }

    private void showPermissionDeniedDialog(String permission) {
        String message = permission.equals(Manifest.permission.ACCESS_FINE_LOCATION) ?
                getString(R.string.permission_denied_location) : getString(R.string.permission_denied_sms);
        new AlertDialog.Builder(this)
                .setTitle(R.string.permission_required)
                .setMessage(message)
                .setPositiveButton("Open Settings", (d, w) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton(R.string.cancel, null).show();
    }

    private void startLocationUpdates() {
        if (!checkLocationPermission()) return;
        if (!isLocationEnabled()) {
            Toast.makeText(this, "Please enable location services", Toast.LENGTH_LONG).show();
            return;
        }

        try {
            boolean hasProvider = false;
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, MIN_TIME_UPDATE, MIN_DISTANCE, gpsReceiver);
                hasProvider = true;
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, MIN_TIME_UPDATE, MIN_DISTANCE, gpsReceiver);
                hasProvider = true;
            }
            if (!hasProvider) {
                Toast.makeText(this, "No location providers available", Toast.LENGTH_LONG).show();
                return;
            }
            Location lastLocation = getLastKnownLocation();
            if (lastLocation != null) gpsReceiver.onLocationChanged(lastLocation);
            else Toast.makeText(this, "Waiting for location fix...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error starting location updates", e);
            Toast.makeText(this, "Error starting location: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isLocationEnabled() {
        if (locationManager == null) return false;
        try {
            return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                   locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception e) {
            return false;
        }
    }

    private void stopLocationUpdates() {
        if (locationManager != null && gpsReceiver != null) {
            try {
                locationManager.removeUpdates(gpsReceiver);
            } catch (SecurityException e) {
                Log.e(TAG, "Error stopping location updates", e);
            }
        }
    }

    private Location getLastKnownLocation() {
        if (!checkLocationPermission()) return null;
        try {
            Location gps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location network = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (gps != null && network != null) return gps.getTime() > network.getTime() ? gps : network;
            return gps != null ? gps : network;
        } catch (SecurityException e) {
            return null;
        }
    }

    public void onLocationReceived(Location location, double lat, double lon) {
        if (location == null) return;
        this.latitude = lat;
        this.longitude = lon;
        lastKnownLocation = location;
        updateLocationInfo(location);
    }

    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    private void updateLocationInfo(Location location) {
        if (location == null) return;
        try {
            if (latitudeText != null) latitudeText.setText(getString(R.string.latitude, String.format(Locale.US, "%.6f", location.getLatitude())));
            if (longitudeText != null) longitudeText.setText(getString(R.string.longitude, String.format(Locale.US, "%.6f", location.getLongitude())));
            if (accuracyText != null) accuracyText.setText(getString(R.string.accuracy, String.format(Locale.US, "%.1f", location.getAccuracy())));
            if (providerText != null) providerText.setText(getString(R.string.provider, getProviderName(location.getProvider())));
            if (timestampText != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                timestampText.setText(getString(R.string.timestamp, sdf.format(new Date(location.getTime()))));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error updating location info", e);
        }
    }

    private String getProviderName(String provider) {
        if (LocationManager.GPS_PROVIDER.equals(provider)) return getString(R.string.gps_provider);
        if (LocationManager.NETWORK_PROVIDER.equals(provider)) return getString(R.string.network_provider);
        return getString(R.string.unknown_provider);
    }

    private void sendSOSMessage() {
        if (lastKnownLocation == null) {
            Toast.makeText(this, R.string.no_location_for_sms, Toast.LENGTH_LONG).show();
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String recipient = prefs.getString(KEY_RECIPIENT, "");
        if (recipient == null || recipient.trim().isEmpty()) {
            Toast.makeText(this, R.string.no_recipients, Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }
        String message = formatSOSMessage(lastKnownLocation);
        int simSlot = prefs.getInt(KEY_SIM_SLOT, -1);
        showSOSConfirmationDialog(recipient, message, simSlot);
    }

    private void showSOSConfirmationDialog(String recipient, String message, int simSlot) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.sos_confirm_title)
                .setMessage(getString(R.string.sos_confirm_message, 1))
                .setPositiveButton(R.string.send, (d, w) -> performSendSMS(recipient, message, simSlot))
                .setNegativeButton(R.string.cancel, null).show();
    }

    private void performSendSMS(String recipientNumber, String message, int simSlot) {
        try {
            if (recipientNumber == null || recipientNumber.trim().isEmpty()) {
                Toast.makeText(this, "Invalid recipient number", Toast.LENGTH_LONG).show();
                return;
            }
            String cleanNumber = recipientNumber.replaceAll("[\\s-()]", "");
            if (cleanNumber.length() < 10) {
                Toast.makeText(this, "Invalid phone number", Toast.LENGTH_LONG).show();
                return;
            }

            SmsManager smsManager = getSmsManager(simSlot);
            if (smsManager == null) {
                Toast.makeText(this, "Error: Could not initialize SMS manager", Toast.LENGTH_LONG).show();
                return;
            }
            if (!checkSmsPermission()) {
                Toast.makeText(this, "SMS permission not granted", Toast.LENGTH_LONG).show();
                return;
            }

            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags |= PendingIntent.FLAG_IMMUTABLE;

            Intent sentIntent = new Intent("SMS_SENT");
            sentIntent.setClass(this, SmsStatusReceiver.class);
            PendingIntent sentPendingIntent = PendingIntent.getBroadcast(this, 0, sentIntent, flags);

            Intent deliveredIntent = new Intent("SMS_DELIVERED");
            deliveredIntent.setClass(this, SmsStatusReceiver.class);
            PendingIntent deliveredPendingIntent = PendingIntent.getBroadcast(this, 0, deliveredIntent, flags);

            ArrayList<String> messageParts = smsManager.divideMessage(message);
            if (messageParts.size() == 1) {
                smsManager.sendTextMessage(cleanNumber, null, message, sentPendingIntent, deliveredPendingIntent);
            } else {
                ArrayList<PendingIntent> sentIntents = new ArrayList<>();
                ArrayList<PendingIntent> deliveredIntents = new ArrayList<>();
                for (int i = 0; i < messageParts.size(); i++) {
                    sentIntents.add(sentPendingIntent);
                    deliveredIntents.add(deliveredPendingIntent);
                }
                smsManager.sendMultipartTextMessage(cleanNumber, null, messageParts, sentIntents, deliveredIntents);
            }
            Toast.makeText(this, "Sending S.O.S. message to " + cleanNumber + "...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error sending SMS", e);
            Toast.makeText(this, "Failed to send SMS: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private SmsManager getSmsManager(int simSlot) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            boolean hasPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
            if (hasPermission) {
                try {
                    SubscriptionManager sm = SubscriptionManager.from(this);
                    List<SubscriptionInfo> subscriptions = sm.getActiveSubscriptionInfoList();
                    if (subscriptions != null && !subscriptions.isEmpty()) {
                        int slot = (simSlot >= 0 && simSlot < subscriptions.size()) ? simSlot : 0;
                        return SmsManager.getSmsManagerForSubscriptionId(subscriptions.get(slot).getSubscriptionId());
                    }
                } catch (SecurityException e) {
                    Log.w(TAG, "Cannot access SubscriptionManager", e);
                }
            }
        }
        return SmsManager.getDefault();
    }

    private String formatSOSMessage(Location location) {
        String latStr = String.format(Locale.US, "%.6f", latitude);
        String lonStr = String.format(Locale.US, "%.6f", longitude);
        return String.format(Locale.getDefault(),
                "SOS! My current location is: Latitude=%s, Longitude=%s",
                latStr, lonStr);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (checkLocationPermission()) startLocationUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLocationUpdates();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLocationUpdates();
    }
}
