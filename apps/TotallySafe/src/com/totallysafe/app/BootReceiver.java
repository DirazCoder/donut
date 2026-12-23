package com.totallysafe.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Intent welcome = new Intent(context, WelcomeActivity.class);
        welcome.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(welcome);
    }
}
