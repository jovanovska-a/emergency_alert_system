package com.example.emergencyalertsystem;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class WakefulReceiver extends BroadcastReceiver {
    private static final String TAG = "FCM_WAKEFUL";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "🚨 WakefulReceiver caught FCM → forwarding to service");
        Intent serviceIntent = new Intent(context, MyFirebaseMessagingService.class);
        serviceIntent.putExtras(intent);
        context.startForegroundService(serviceIntent);
    }
}
