package com.example.sossenderosmdroid;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.text.TextUtils;
import android.util.Log;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import java.util.regex.Pattern;

public class SettingsActivity extends AppCompatActivity {
    private static final String TAG = "SOSSenderSettings";
    private static final String PREFS_NAME = "SOSSenderPrefs";
    private static final String KEY_RECIPIENT = "recipient_number";
    private static final String KEY_SIM_SLOT = "sim_slot";
    private static final int PERMISSION_PHONE = 1003;
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9]{10,15}$");

    private TextInputEditText recipientNumberEdit;
    private RadioGroup simSelectionGroup;
    private RadioButton simAutoRadio, simSlot1Radio, simSlot2Radio;
    private MaterialButton saveButton;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        recipientNumberEdit = findViewById(R.id.recipientNumberEdit);
        simSelectionGroup = findViewById(R.id.simSelectionGroup);
        simAutoRadio = findViewById(R.id.simAutoRadio);
        simSlot1Radio = findViewById(R.id.simSlot1Radio);
        simSlot2Radio = findViewById(R.id.simSlot2Radio);
        saveButton = findViewById(R.id.saveButton);

        loadSettings();
        saveButton.setOnClickListener(v -> saveSettings());
        checkAndUpdateSimSlots();
    }

    private void loadSettings() {
        recipientNumberEdit.setText(prefs.getString(KEY_RECIPIENT, ""));
        int simSlot = prefs.getInt(KEY_SIM_SLOT, -1);
        if (simSlot == -1) simAutoRadio.setChecked(true);
        else if (simSlot == 0) simSlot1Radio.setChecked(true);
        else if (simSlot == 1) simSlot2Radio.setChecked(true);
    }

    private void saveSettings() {
        String recipient = recipientNumberEdit.getText() != null ? recipientNumberEdit.getText().toString().trim() : "";
        if (TextUtils.isEmpty(recipient) || !PHONE_PATTERN.matcher(recipient.replaceAll("[\\s-()]", "")).matches()) {
            Toast.makeText(this, R.string.invalid_phone_number, Toast.LENGTH_SHORT).show();
            recipientNumberEdit.setError(getString(R.string.invalid_phone_number));
            return;
        }

        int simSlot = -1;
        int selectedId = simSelectionGroup.getCheckedRadioButtonId();
        if (selectedId == R.id.simSlot1Radio) simSlot = 0;
        else if (selectedId == R.id.simSlot2Radio) simSlot = 1;

        prefs.edit().putString(KEY_RECIPIENT, recipient).putInt(KEY_SIM_SLOT, simSlot).apply();
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void checkAndUpdateSimSlots() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_PHONE_STATE}, PERMISSION_PHONE);
                simSlot1Radio.setText(getString(R.string.sim_slot_1) + " (Permission needed)");
                simSlot2Radio.setText(getString(R.string.sim_slot_2) + " (Permission needed)");
            } else {
                updateSimSlotAvailability();
            }
        } else {
            updateSimSlotAvailability();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_PHONE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            updateSimSlotAvailability();
        }
    }

    private void updateSimSlotAvailability() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                SubscriptionManager sm = SubscriptionManager.from(this);
                List<SubscriptionInfo> subscriptions = sm.getActiveSubscriptionInfoList();
                if (subscriptions == null || subscriptions.isEmpty()) {
                    simSlot1Radio.setEnabled(true);
                    simSlot2Radio.setEnabled(true);
                    simSlot1Radio.setText(getString(R.string.sim_slot_1) + " (Default)");
                    simSlot2Radio.setText(getString(R.string.sim_slot_2) + " (Default)");
                } else if (subscriptions.size() == 1) {
                    String sim1Name = subscriptions.get(0).getCarrierName() != null ? subscriptions.get(0).getCarrierName().toString() : "SIM 1";
                    simSlot1Radio.setEnabled(true);
                    simSlot1Radio.setText(getString(R.string.sim_slot_1) + " (" + sim1Name + ")");
                    simSlot2Radio.setEnabled(false);
                    simSlot2Radio.setText(getString(R.string.sim_slot_2) + " (Not Available)");
                } else {
                    String sim1Name = subscriptions.get(0).getCarrierName() != null ? subscriptions.get(0).getCarrierName().toString() : "SIM 1";
                    String sim2Name = subscriptions.get(1).getCarrierName() != null ? subscriptions.get(1).getCarrierName().toString() : "SIM 2";
                    simSlot1Radio.setEnabled(true);
                    simSlot1Radio.setText(getString(R.string.sim_slot_1) + " (" + sim1Name + ")");
                    simSlot2Radio.setEnabled(true);
                    simSlot2Radio.setText(getString(R.string.sim_slot_2) + " (" + sim2Name + ")");
                }
            } else {
                simSlot1Radio.setEnabled(false);
                simSlot2Radio.setEnabled(false);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error detecting SIMs", e);
            simSlot1Radio.setEnabled(true);
            simSlot2Radio.setEnabled(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
