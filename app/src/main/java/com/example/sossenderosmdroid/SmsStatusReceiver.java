package com.example.sossenderosmdroid;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Toast;

public class SmsStatusReceiver extends BroadcastReceiver {
    private static final String TAG = "SmsStatusReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if ("SMS_SENT".equals(action)) {
            int resultCode = getResultCode();
            switch (resultCode) {
                case android.app.Activity.RESULT_OK:
                    Toast.makeText(context, "SMS sent successfully!", Toast.LENGTH_LONG).show();
                    break;
                case SmsManager.RESULT_ERROR_GENERIC_FAILURE:
                    Toast.makeText(context, "SMS failed: Generic failure. Check SIM card and network.", Toast.LENGTH_LONG).show();
                    break;
                case SmsManager.RESULT_ERROR_NO_SERVICE:
                    Toast.makeText(context, "SMS failed: No network service. Check signal.", Toast.LENGTH_LONG).show();
                    break;
                case SmsManager.RESULT_ERROR_RADIO_OFF:
                    Toast.makeText(context, "SMS failed: Radio is off. Disable airplane mode.", Toast.LENGTH_LONG).show();
                    break;
                default:
                    Toast.makeText(context, "SMS failed with code: " + resultCode, Toast.LENGTH_LONG).show();
                    break;
            }
        } else if ("SMS_DELIVERED".equals(action)) {
            if (getResultCode() == android.app.Activity.RESULT_OK) {
                Toast.makeText(context, "SMS delivered !", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
