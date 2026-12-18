package com.junniejr.meds;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores scheduled alarms after the phone restarts or the app is updated. */
public class BootReceiver extends BroadcastReceiver {
  @Override
  public void onReceive(Context context, Intent intent) {
    AlarmStore.rescheduleAll(context);
  }
}
