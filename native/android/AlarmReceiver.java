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

/** Fires when a dose is due: posts a loud, full-screen alarm notification. */
public class AlarmReceiver extends BroadcastReceiver {
  static final String CHANNEL = "med_alarm_v1";

  @Override
  public void onReceive(Context ctx, Intent in) {
    int id = in.getIntExtra("id", 0);
    String title = in.getStringExtra("title");
    String body = in.getStringExtra("body");
    AlarmStore.remove(ctx, id);

    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
    long[] vib = new long[] {0, 600, 300, 600, 300, 600};

    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel ch = new NotificationChannel(CHANNEL, "Medicine alarms", NotificationManager.IMPORTANCE_HIGH);
      ch.setDescription("Rings when it is time to take a medicine");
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

    Notification n = new NotificationCompat.Builder(ctx, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(title == null ? "Time for your medicine" : title)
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
    n.flags |= Notification.FLAG_INSISTENT; // keep sounding until it is opened or dismissed
    nm.notify(id, n);
  }
}
