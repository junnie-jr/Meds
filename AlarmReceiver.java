package com.junniejr.meds;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;

/** Fires when an alarm is due and starts the alarm service (sound, vibration, lock-screen alert). */
public class AlarmReceiver extends BroadcastReceiver {
  static final String FALLBACK_CHANNEL = "med_alarm_v2";

  @Override
  public void onReceive(Context ctx, Intent in) {
    int id = in.getIntExtra("id", 0);
    String title = in.getStringExtra("title");
    String body = in.getStringExtra("body");
    String tag = in.getStringExtra("tag");
    AlarmStore.remove(ctx, id);

    Intent s = new Intent(ctx, AlarmService.class);
    s.putExtra("id", id);
    s.putExtra("title", title);
    s.putExtra("body", body);
    s.putExtra("tag", tag);
    try {
      if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(s);
      else ctx.startService(s);
    } catch (Exception e) {
      postFallback(ctx, id, title, body);
    }
  }

  /** Used only if the alarm service cannot start: a loud, repeating notification with the same tone. */
  static void postFallback(Context ctx, int id, String title, String body) {
    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    int res = ctx.getResources().getIdentifier("cat_alert", "raw", ctx.getPackageName());
    Uri sound = res != 0
        ? Uri.parse("android.resource://" + ctx.getPackageName() + "/" + res)
        : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
    long[] vib = new long[] {0, 600, 300, 600, 300, 600};

    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel ch = new NotificationChannel(FALLBACK_CHANNEL, "Medicine alarms (backup)", NotificationManager.IMPORTANCE_HIGH);
      ch.setSound(sound, new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ALARM)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build());
      ch.enableVibration(true);
      ch.setVibrationPattern(vib);
      ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
      nm.createNotificationChannel(ch);
    }

    Intent open = new Intent(ctx, MainActivity.class);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    PendingIntent pi = PendingIntent.getActivity(ctx, id, open,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    Notification n = new NotificationCompat.Builder(ctx, FALLBACK_CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(title == null ? "Reminder" : title)
        .setContentText(body == null ? "" : body)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setSound(sound)
        .setVibrate(vib)
        .setFullScreenIntent(pi, true)
        .setContentIntent(pi)
        .setAutoCancel(true)
        .build();
    n.flags |= Notification.FLAG_INSISTENT;
    nm.notify(id, n);
  }
}
